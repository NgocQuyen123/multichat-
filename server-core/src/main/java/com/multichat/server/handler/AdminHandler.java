package com.multichat.server.handler;

import com.multichat.common.*;
import com.multichat.server.BroadcastService;
import com.multichat.server.ChatRoom;
import com.multichat.server.ClientInfo;
import com.multichat.server.ServerContext;
import org.java_websocket.WebSocket;

/**
 * Xử lý các thao tác chỉ dành cho Admin: kick user, xóa phòng.
 */
public class AdminHandler {

    private final ServerContext    ctx;
    private final BroadcastService broadcast;

    public AdminHandler(ServerContext ctx, BroadcastService broadcast) {
        this.ctx       = ctx;
        this.broadcast = broadcast;
    }

    public void handleKickUser(WebSocket conn, Message msg) {
        ClientInfo info = ctx.getInfo(conn);
        if (info == null || !info.isAdmin()) {
            ctx.send(conn, MessageUtil.errorMsg("Không có quyền thực hiện thao tác này"));
            return;
        }

        String targetUsername = MessageUtil.getDataAsString(msg);
        String targetRoomId   = msg.getRoomId(); // null = kick khỏi hệ thống

        WebSocket targetConn = ctx.userMap.get(targetUsername);
        if (targetConn == null) {
            ctx.send(conn, MessageUtil.errorMsg("Không tìm thấy user: " + targetUsername));
            return;
        }

        ClientInfo targetInfo = ctx.connMap.get(targetConn);

        if (targetRoomId != null) {
            // Kick khỏi phòng cụ thể
            ChatRoom room = ctx.roomManager.getRoom(targetRoomId);
            if (room != null && room.hasMember(targetUsername)) {
                room.removeMember(targetUsername);
                if (targetInfo != null) targetInfo.leaveRoom(targetRoomId);

                ctx.send(targetConn, MessageUtil.serverMsg(targetRoomId, "⛔ Bạn đã bị Admin kick khỏi phòng"));

                String kickNotif = MessageUtil.toJson(
                        MessageUtil.serverMsg(targetRoomId, "⛔ " + targetUsername + " đã bị Admin kick"));
                room.broadcastAll(kickNotif);
            }
            ctx.pendingJoinRequests.remove(ServerContext.joinRequestKey(targetRoomId, targetUsername));
        } else {
            // Kick khỏi hệ thống
            ctx.send(targetConn, MessageUtil.serverMsg(null, "⛔ Bạn đã bị Admin kick khỏi hệ thống"));
            ctx.pendingJoinRequests.entrySet().removeIf(e -> targetUsername.equals(e.getValue().getUsername()));
            try { targetConn.close(); } catch (Exception ignored) {}
        }

        System.out.println("[KICK] " + info.getUsername() + " kicked " + targetUsername);
        broadcast.broadcastAdminUpdate();
    }

    public void handleDeleteRoom(WebSocket conn, Message msg) {
        ClientInfo info = ctx.getInfo(conn);
        if (info == null || !info.isAdmin()) {
            ctx.send(conn, MessageUtil.errorMsg("Không có quyền thực hiện thao tác này"));
            return;
        }

        String roomId = msg.getRoomId();
        ChatRoom room = ctx.roomManager.getRoom(roomId);
        if (room == null) {
            ctx.send(conn, MessageUtil.errorMsg("Phòng không tồn tại"));
            return;
        }

        // Thông báo và reset currentRoom cho tất cả thành viên
        String notifJson = MessageUtil.toJson(
                MessageUtil.serverMsg(roomId, "🗑 Phòng này đã bị Admin xóa"));
        for (WebSocket ws : room.getConnections()) {
            try { ws.send(notifJson); } catch (Exception ignored) {}
            ClientInfo memberInfo = ctx.connMap.get(ws);
            if (memberInfo != null) memberInfo.leaveRoom(roomId);
        }
        ctx.pendingJoinRequests.entrySet().removeIf(e -> roomId.equals(e.getValue().getRoomId()));

        ctx.roomManager.deleteRoom(roomId);
        System.out.println("[DELETE_ROOM] " + info.getUsername() + " deleted room " + roomId);

        broadcast.broadcastAdminUpdate();
        broadcast.broadcastRoomListUpdate();
    }
}
