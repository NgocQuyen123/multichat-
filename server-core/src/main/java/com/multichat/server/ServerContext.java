package com.multichat.server;

import com.multichat.common.Message;
import com.multichat.common.MessageUtil;
import org.java_websocket.WebSocket;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import com.multichat.common.JoinRequestInfo;

/**
 * Lưu trữ toàn bộ trạng thái runtime của server.
 * Được inject vào các handler để tránh coupling trực tiếp vào Server.
 */
public class ServerContext {

    /** WebSocket → thông tin session của user */
    public final Map<WebSocket, ClientInfo> connMap    = new ConcurrentHashMap<>();

    /** Username → WebSocket (lookup nhanh khi kick) */
    public final Map<String, WebSocket>     userMap    = new ConcurrentHashMap<>();

    /** Danh sách kết nối admin (broadcast ADMIN_UPDATE) */
    public final List<WebSocket>            adminConns = new CopyOnWriteArrayList<>();

    /** Quản lý tất cả phòng chat */
    public final RoomManager                roomManager = new RoomManager();

    /** roomId:username -> yêu cầu vào phòng đang chờ admin xử lý */
    public final Map<String, JoinRequestInfo> pendingJoinRequests = new ConcurrentHashMap<>();

    // ── Helpers dùng chung bởi nhiều handler ──────────────

    public ClientInfo getInfo(WebSocket conn) {
        return connMap.get(conn);
    }

    public void send(WebSocket conn, Message msg) {
        if (conn != null && conn.isOpen()) {
            try { conn.send(MessageUtil.toJson(msg)); } catch (Exception ignored) {}
        }
    }

    public static String joinRequestKey(String roomId, String username) {
        return roomId + ":" + username;
    }
}
