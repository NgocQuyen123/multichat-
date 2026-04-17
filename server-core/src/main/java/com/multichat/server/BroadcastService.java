package com.multichat.server;

import com.multichat.common.*;
import org.java_websocket.WebSocket;

import java.util.ArrayList;
import java.util.List;

/**
 * Phụ trách gửi broadcast đến admin và toàn bộ client.
 * Tách riêng để các handler không phải biết chi tiết về việc broadcast.
 */
public class BroadcastService {

    private final ServerContext ctx;

    public BroadcastService(ServerContext ctx) {
        this.ctx = ctx;
    }

    /**
     * Gửi trạng thái hệ thống realtime đến TẤT CẢ Admin.
     * Gọi sau mọi thay đổi: login/logout, tạo/xóa phòng, kick...
     */
    public void broadcastAdminUpdate() {
        if (ctx.adminConns.isEmpty()) return;

        List<RoomInfo> rooms = ctx.roomManager.getAllRoomInfos();
        List<String> userList = new ArrayList<>(ctx.userMap.keySet());
        List<JoinRequestInfo> pending = new ArrayList<>(ctx.pendingJoinRequests.values());
        AdminUpdateData data = new AdminUpdateData(rooms, userList, pending, ctx.connMap.size());

        String json = MessageUtil.toJson(
                MessageUtil.create(MessageType.ADMIN_UPDATE, "SERVER", UserRole.USER, null, data));

        for (WebSocket admin : ctx.adminConns) {
            if (admin.isOpen()) {
                try { admin.send(json); } catch (Exception ignored) {}
            }
        }
    }

    /**
     * Broadcast danh sách phòng mới nhất đến TẤT CẢ client.
     * Gọi khi phòng mới được tạo hoặc bị xóa.
     */
    public void broadcastRoomListUpdate() {
        List<RoomInfo> rooms = ctx.roomManager.getAllRoomInfos();
        String json = MessageUtil.toJson(
                MessageUtil.create(MessageType.ROOM_LIST_UPDATE, "SERVER", UserRole.USER, null, rooms));

        for (WebSocket ws : new ArrayList<>(ctx.connMap.keySet())) {
            if (ws.isOpen()) {
                try { ws.send(json); } catch (Exception ignored) {}
            }
        }
    }
}
