package com.multichat.server.handler;

import com.multichat.common.*;
import com.multichat.server.BroadcastService;
import com.multichat.server.ClientInfo;
import com.multichat.server.ServerContext;
import org.java_websocket.WebSocket;

import java.util.List;

/**
 * Xử lý đăng nhập, đăng xuất, và ngắt kết nối.
 */
public class AuthHandler {

    private final ServerContext    ctx;
    private final BroadcastService broadcast;
    private final RoomHandler      roomHandler;

    public AuthHandler(ServerContext ctx, BroadcastService broadcast, RoomHandler roomHandler) {
        this.ctx         = ctx;
        this.broadcast   = broadcast;
        this.roomHandler = roomHandler;
    }

    public void handleLogin(WebSocket conn, Message msg) {
        String username = MessageUtil.getDataAsString(msg);
        if (username == null || username.trim().isEmpty()) {
            ctx.send(conn, MessageUtil.errorMsg("Tên người dùng không hợp lệ"));
            return;
        }
        username = username.trim();

        if (ctx.userMap.containsKey(username)) {
            ctx.send(conn, MessageUtil.errorMsg("Tên '" + username + "' đã được dùng. Chọn tên khác!"));
            return;
        }

        UserRole role = (msg.getRole() == UserRole.ADMIN) ? UserRole.ADMIN : UserRole.USER;

        ClientInfo info = new ClientInfo(username, role);
        ctx.connMap.put(conn, info);
        ctx.userMap.put(username, conn);

        if (role == UserRole.ADMIN) {
            ctx.adminConns.add(conn);
            System.out.println("[ADMIN_LOGIN] " + username);
        }

        List<RoomInfo> rooms = ctx.roomManager.getAllRoomInfos();
        ctx.send(conn, MessageUtil.create(MessageType.LOGIN_SUCCESS, "SERVER", UserRole.USER, null, rooms));

        System.out.printf("[LOGIN] %s (%s)%n", username, role);
        broadcast.broadcastAdminUpdate();
    }

    public void handleDisconnect(WebSocket conn) {
        ClientInfo info = ctx.connMap.remove(conn);
        if (info == null) return; // chưa login

        String username = info.getUsername();

        roomHandler.leaveAllRooms(conn, info, false);
        ctx.pendingJoinRequests.entrySet().removeIf(e -> username.equals(e.getValue().getUsername()));

        ctx.userMap.remove(username);
        ctx.adminConns.remove(conn);

        System.out.println("[DISCONNECT] " + username);
        broadcast.broadcastAdminUpdate();
    }
}
