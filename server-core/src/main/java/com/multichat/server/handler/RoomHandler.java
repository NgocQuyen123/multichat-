package com.multichat.server.handler;

import com.multichat.common.*;
import com.multichat.server.BroadcastService;
import com.multichat.server.ChatRoom;
import com.multichat.server.ClientInfo;
import com.multichat.server.ServerContext;
import org.java_websocket.WebSocket;

/**
 * Xử lý tạo phòng, vào phòng, rời phòng.
 * Cũng cung cấp leaveCurrentRoom() được dùng bởi AuthHandler và RoomHandler.
 */
public class RoomHandler {

    private final ServerContext    ctx;
    private final BroadcastService broadcast;

    public RoomHandler(ServerContext ctx, BroadcastService broadcast) {
        this.ctx       = ctx;
        this.broadcast = broadcast;
    }

    public void handleCreateRoom(WebSocket conn, Message msg) {
        ClientInfo info = ctx.getInfo(conn);
        if (info == null) return;

        CreateRoomData createData = MessageUtil.getDataAs(msg, CreateRoomData.class);
        String roomName = (createData != null) ? createData.getRoomName() : MessageUtil.getDataAsString(msg);
        RoomAccessType accessType = (createData != null) ? createData.getAccessType() : RoomAccessType.DIRECT;
        if (roomName == null || roomName.trim().isEmpty()) {
            ctx.send(conn, MessageUtil.errorMsg("Tên phòng không được để trống"));
            return;
        }

        leaveCurrentRoom(conn, info, false);

        ChatRoom room = ctx.roomManager.createRoom(roomName.trim(), info.getUsername(), accessType);
        room.addMember(info.getUsername(), conn);
        info.joinRoom(room.getRoomId());

        ctx.send(conn, MessageUtil.create(MessageType.ROOM_JOINED, "SERVER", UserRole.USER,
                room.getRoomId(), room.toRoomInfo()));

        broadcast.broadcastAdminUpdate();
        broadcast.broadcastRoomListUpdate();
    }

    public void handleJoinRoom(WebSocket conn, Message msg) {
        ClientInfo info = ctx.getInfo(conn);
        if (info == null) return;

        String roomId = msg.getRoomId();
        ChatRoom room = ctx.roomManager.getRoom(roomId);
        if (room == null) {
            ctx.send(conn, MessageUtil.errorMsg("Phòng không tồn tại"));
            return;
        }

        if (room.hasMember(info.getUsername()) || info.hasJoinedRoom(roomId)) {
            info.setCurrentRoomId(roomId);
            ctx.send(conn, MessageUtil.create(MessageType.ROOM_JOINED, "SERVER", UserRole.USER,
                    roomId, room.toRoomInfo()));
            return;
        }

        String providedCode = MessageUtil.getDataAsString(msg);
        if (room.getAccessType() != RoomAccessType.DIRECT) {
            if (providedCode == null || providedCode.trim().isEmpty()) {
                ctx.send(conn, MessageUtil.errorMsg("Bạn phải nhập mã phòng để vào phòng này"));
                return;
            }
            if (!roomId.equalsIgnoreCase(providedCode.trim())) {
                ctx.send(conn, MessageUtil.errorMsg("Mã phòng không đúng"));
                return;
            }
        }

        if (room.getAccessType() == RoomAccessType.CODE_REQUIRED_APPROVAL) {
            String requestKey = ServerContext.joinRequestKey(roomId, info.getUsername());
            if (ctx.pendingJoinRequests.containsKey(requestKey)) {
                ctx.send(conn, MessageUtil.create(MessageType.JOIN_ROOM_PENDING, "SERVER", UserRole.USER,
                        roomId, new JoinRequestInfo(info.getUsername(), roomId, room.getRoomName())));
                return;
            }

            JoinRequestInfo request = new JoinRequestInfo(info.getUsername(), roomId, room.getRoomName());
            ctx.pendingJoinRequests.put(requestKey, request);
            ctx.send(conn, MessageUtil.create(MessageType.JOIN_ROOM_PENDING, "SERVER", UserRole.USER,
                    roomId, request));
            broadcast.broadcastAdminUpdate();
            return;
        }

        joinRoomImmediately(conn, info, room);
    }

    public void handleApproveJoinRequest(WebSocket conn, Message msg) {
        ClientInfo admin = ctx.getInfo(conn);
        if (admin == null || !admin.isAdmin()) {
            ctx.send(conn, MessageUtil.errorMsg("Không có quyền duyệt yêu cầu vào phòng"));
            return;
        }

        JoinRequestInfo request = MessageUtil.getDataAs(msg, JoinRequestInfo.class);
        if (request == null) {
            ctx.send(conn, MessageUtil.errorMsg("Yêu cầu vào phòng không hợp lệ"));
            return;
        }

        String requestKey = ServerContext.joinRequestKey(request.getRoomId(), request.getUsername());
        JoinRequestInfo stored = ctx.pendingJoinRequests.remove(requestKey);
        if (stored == null) {
            ctx.send(conn, MessageUtil.errorMsg("Yêu cầu này đã được xử lý hoặc không còn tồn tại"));
            broadcast.broadcastAdminUpdate();
            return;
        }

        ChatRoom room = ctx.roomManager.getRoom(request.getRoomId());
        WebSocket targetConn = ctx.userMap.get(request.getUsername());
        ClientInfo targetInfo = (targetConn != null) ? ctx.getInfo(targetConn) : null;
        if (room == null || targetConn == null || targetInfo == null) {
            broadcast.broadcastAdminUpdate();
            return;
        }

        joinRoomImmediately(targetConn, targetInfo, room);
        ctx.send(conn, MessageUtil.serverMsg(room.getRoomId(),
                "Da duyet cho " + request.getUsername() + " vao phong " + room.getRoomName()));
        broadcast.broadcastAdminUpdate();
    }

    public void handleRejectJoinRequest(WebSocket conn, Message msg) {
        ClientInfo admin = ctx.getInfo(conn);
        if (admin == null || !admin.isAdmin()) {
            ctx.send(conn, MessageUtil.errorMsg("Không có quyền từ chối yêu cầu vào phòng"));
            return;
        }

        JoinRequestInfo request = MessageUtil.getDataAs(msg, JoinRequestInfo.class);
        if (request == null) {
            ctx.send(conn, MessageUtil.errorMsg("Yêu cầu vào phòng không hợp lệ"));
            return;
        }

        String requestKey = ServerContext.joinRequestKey(request.getRoomId(), request.getUsername());
        JoinRequestInfo removed = ctx.pendingJoinRequests.remove(requestKey);
        if (removed == null) {
            ctx.send(conn, MessageUtil.errorMsg("Yêu cầu này đã được xử lý hoặc không còn tồn tại"));
            broadcast.broadcastAdminUpdate();
            return;
        }

        WebSocket targetConn = ctx.userMap.get(request.getUsername());
        ChatRoom room = ctx.roomManager.getRoom(request.getRoomId());
        if (targetConn != null) {
            String roomName = (room != null) ? room.getRoomName() : request.getRoomName();
            ctx.send(targetConn, MessageUtil.errorMsg(
                    "Yeu cau vao phong \"" + roomName + "\" da bi admin tu choi"));
        }

        ctx.send(conn, MessageUtil.serverMsg(request.getRoomId(),
                "Da tu choi yeu cau cua " + request.getUsername()));
        broadcast.broadcastAdminUpdate();
    }

    private void joinRoomImmediately(WebSocket conn, ClientInfo info, ChatRoom room) {
        String roomId = room.getRoomId();
        room.addMember(info.getUsername(), conn);
        info.joinRoom(roomId);
        ctx.pendingJoinRequests.remove(ServerContext.joinRequestKey(roomId, info.getUsername()));

        ctx.send(conn, MessageUtil.create(MessageType.ROOM_JOINED, "SERVER", UserRole.USER,
                roomId, room.toRoomInfo()));

        String joinJson = MessageUtil.toJson(
                MessageUtil.serverMsg(roomId, "👋 " + info.getUsername() + " đã vào phòng"));
        room.broadcast(joinJson, conn);

        broadcast.broadcastAdminUpdate();
        broadcast.broadcastRoomListUpdate();
    }

    public void handleLeaveRoom(WebSocket conn) {
        ClientInfo info = ctx.getInfo(conn);
        if (info == null) return;
        leaveCurrentRoom(conn, info, true);
    }

    /**
     * Cho user rời phòng hiện tại nếu đang ở trong phòng.
     * Dùng chung bởi AuthHandler (disconnect) và các method khác.
     *
     * @param notifyAdmin true → gửi broadcastAdminUpdate sau khi rời
     */
    public void leaveCurrentRoom(WebSocket conn, ClientInfo info, boolean notifyAdmin) {
        if (!info.isInRoom()) return;

        String roomId = info.getCurrentRoomId();
        ChatRoom room = ctx.roomManager.getRoom(roomId);
        if (room != null) {
            room.removeMember(info.getUsername());
            String leaveJson = MessageUtil.toJson(
                    MessageUtil.serverMsg(roomId,
                            "👋 " + info.getUsername() + " đã rời phòng"));
            room.broadcastAll(leaveJson);
        }

        info.leaveRoom(roomId);

        if (notifyAdmin) {
            broadcast.broadcastAdminUpdate();
            broadcast.broadcastRoomListUpdate();
        }
    }

    public void leaveAllRooms(WebSocket conn, ClientInfo info, boolean notifyAdmin) {
        for (String roomId : info.getJoinedRoomIds()) {
            ChatRoom room = ctx.roomManager.getRoom(roomId);
            if (room != null) {
                room.removeMember(info.getUsername());
                String leaveJson = MessageUtil.toJson(
                        MessageUtil.serverMsg(roomId, "👋 " + info.getUsername() + " đã rời phòng"));
                room.broadcastAll(leaveJson);
            }
            info.leaveRoom(roomId);
        }

        if (notifyAdmin) {
            broadcast.broadcastAdminUpdate();
            broadcast.broadcastRoomListUpdate();
        }
    }
}
