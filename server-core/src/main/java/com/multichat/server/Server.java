package com.multichat.server;

import com.multichat.common.*;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

import java.net.InetSocketAddress;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * ═══════════════════════════════════════════════════════════
 *  MultiChat Core Server – WebSocket Edition
 * ═══════════════════════════════════════════════════════════
 *
 * Kiến trúc:
 *  - Extends WebSocketServer (org.java_websocket)
 *  - Mỗi WebSocket connection = 1 client session
 *  - Giao tiếp bằng JSON string (Gson serialize/deserialize)
 *  - Port đọc từ biến môi trường PORT (cho Render/cloud)
 *
 * Thread model (do library quản lý):
 *  - 1 thread accept connections
 *  - N threads xử lý messages (configurable)
 *  - onMessage() gọi từ các worker threads → dùng ConcurrentHashMap
 *
 * Deploy:
 *   - Docker: docker build & docker run
 *   - Render: tự động set PORT env var, server đọc và lắng nghe
 */
public class Server extends WebSocketServer {

    // ── State ─────────────────────────────────────────────

    /** Tất cả kết nối đang active: WebSocket → thông tin user */
    private final Map<WebSocket, ClientInfo> connMap = new ConcurrentHashMap<>();

    /** Username → WebSocket (để lookup nhanh khi kick) */
    private final Map<String, WebSocket> userMap = new ConcurrentHashMap<>();

    /** Danh sách admin connections (broadcast admin update nhanh) */
    private final List<WebSocket> adminConns = new CopyOnWriteArrayList<>();

    private final RoomManager roomManager = new RoomManager();

    // ── Constructor / Entry point ─────────────────────────

    public Server(int port) {
        super(new InetSocketAddress(port));
        setReuseAddr(true);
        setConnectionLostTimeout(60); // ping mỗi 60s để giữ kết nối
    }

    public static void main(String[] args) {
        // Đọc PORT từ env var (Render tự set), fallback về 5000 cho local
        String portEnv = System.getenv("PORT");
        int port = (portEnv != null && !portEnv.isEmpty()) ? Integer.parseInt(portEnv) : 5000;

        printBanner(port);
        Server server = new Server(port);
        server.start();
    }

    // ── WebSocketServer callbacks ─────────────────────────

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        System.out.println("[CONNECT] " + conn.getRemoteSocketAddress());
        // Chưa đăng nhập → chưa thêm vào connMap
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        handleDisconnect(conn);
    }

    @Override
    public void onMessage(WebSocket conn, String rawJson) {
        try {
            Message msg = MessageUtil.fromJson(rawJson);
            if (msg != null) routeMessage(conn, msg);
        } catch (Exception e) {
            System.err.println("[ERROR] Parse message: " + e.getMessage());
        }
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        String addr = (conn != null) ? String.valueOf(conn.getRemoteSocketAddress()) : "unknown";
        System.err.println("[WS_ERROR] " + addr + " : " + ex.getMessage());
    }

    @Override
    public void onStart() {
        System.out.println("✅ WebSocket server lắng nghe trên port " + getPort());
    }

    // ── Message Router ────────────────────────────────────

    private void routeMessage(WebSocket conn, Message msg) {
        if (msg.getType() == null) return;
        switch (msg.getType()) {
            case LOGIN:          handleLogin(conn, msg);      break;
            case LOGOUT:         handleDisconnect(conn);      break;
            case CREATE_ROOM:    handleCreateRoom(conn, msg); break;
            case JOIN_ROOM:      handleJoinRoom(conn, msg);   break;
            case LEAVE_ROOM:     handleLeaveRoom(conn);       break;
            case CHAT:           handleChat(conn, msg);       break;
            case RECALL_MESSAGE: handleRecall(conn, msg);     break;
            case SEND_FILE:      handleSendFile(conn, msg);   break;
            case KICK_USER:      handleKickUser(conn, msg);   break;
            case DELETE_ROOM:    handleDeleteRoom(conn, msg); break;
            case PING:           send(conn, MessageUtil.pong()); break;
            default:             break;
        }
    }

    // ── Handlers ──────────────────────────────────────────

    private void handleLogin(WebSocket conn, Message msg) {
        String username = MessageUtil.getDataAsString(msg);
        if (username == null || username.trim().isEmpty()) {
            send(conn, MessageUtil.errorMsg("Tên người dùng không hợp lệ"));
            return;
        }
        username = username.trim();

        if (userMap.containsKey(username)) {
            send(conn, MessageUtil.errorMsg("Tên '" + username + "' đã được dùng. Chọn tên khác!"));
            return;
        }

        UserRole role = (msg.getRole() == UserRole.ADMIN) ? UserRole.ADMIN : UserRole.USER;

        ClientInfo info = new ClientInfo(username, role);
        connMap.put(conn, info);
        userMap.put(username, conn);

        if (role == UserRole.ADMIN) {
            adminConns.add(conn);
            System.out.println("[ADMIN_LOGIN] " + username);
        }

        // Gửi LOGIN_SUCCESS kèm danh sách phòng hiện tại
        List<RoomInfo> rooms = roomManager.getAllRoomInfos();
        send(conn, MessageUtil.create(MessageType.LOGIN_SUCCESS, "SERVER", UserRole.USER, null, rooms));

        System.out.printf("[LOGIN] %s (%s)%n", username, role);
        broadcastAdminUpdate();
    }

    private void handleCreateRoom(WebSocket conn, Message msg) {
        ClientInfo info = getInfo(conn);
        if (info == null) return;

        String roomName = MessageUtil.getDataAsString(msg);
        if (roomName == null || roomName.trim().isEmpty()) {
            send(conn, MessageUtil.errorMsg("Tên phòng không được để trống"));
            return;
        }

        leaveCurrentRoom(conn, info, false);

        ChatRoom room = roomManager.createRoom(roomName.trim(), info.getUsername());
        room.addMember(info.getUsername(), conn);
        info.setCurrentRoomId(room.getRoomId());

        send(conn, MessageUtil.create(MessageType.ROOM_JOINED, "SERVER", UserRole.USER,
                room.getRoomId(), room.toRoomInfo()));

        broadcastAdminUpdate();
        broadcastRoomListUpdate();
    }

    private void handleJoinRoom(WebSocket conn, Message msg) {
        ClientInfo info = getInfo(conn);
        if (info == null) return;

        String roomId = msg.getRoomId();
        ChatRoom room = roomManager.getRoom(roomId);
        if (room == null) {
            send(conn, MessageUtil.errorMsg("Phòng không tồn tại"));
            return;
        }

        leaveCurrentRoom(conn, info, false);

        room.addMember(info.getUsername(), conn);
        info.setCurrentRoomId(roomId);

        // Xác nhận vào phòng thành công
        send(conn, MessageUtil.create(MessageType.ROOM_JOINED, "SERVER", UserRole.USER,
                roomId, room.toRoomInfo()));

        // Thông báo cho các thành viên khác
        String joinJson = MessageUtil.toJson(
                MessageUtil.serverMsg(roomId, "👋 " + info.getUsername() + " đã vào phòng"));
        room.broadcast(joinJson, conn);

        broadcastAdminUpdate();
    }

    private void handleLeaveRoom(WebSocket conn) {
        ClientInfo info = getInfo(conn);
        if (info == null) return;
        leaveCurrentRoom(conn, info, true);
    }

    private void handleChat(WebSocket conn, Message msg) {
        ClientInfo info = getInfo(conn);
        if (info == null || !info.isInRoom()) {
            send(conn, MessageUtil.errorMsg("Bạn chưa ở trong phòng nào"));
            return;
        }

        ChatRoom room = roomManager.getRoom(info.getCurrentRoomId());
        if (room == null) return;

        // Broadcast đến TẤT CẢ trong phòng (kể cả người gửi để đồng bộ messageId)
        room.broadcastAll(MessageUtil.toJson(msg));
    }

    private void handleRecall(WebSocket conn, Message msg) {
        ClientInfo info = getInfo(conn);
        if (info == null || !info.isInRoom()) return;

        // Chỉ người gửi mới được thu hồi tin nhắn của mình
        if (!info.getUsername().equals(msg.getSender())) {
            send(conn, MessageUtil.errorMsg("Không thể thu hồi tin nhắn của người khác"));
            return;
        }

        ChatRoom room = roomManager.getRoom(info.getCurrentRoomId());
        if (room == null) return;

        // data = messageId cần thu hồi
        Message recalled = MessageUtil.create(MessageType.MESSAGE_RECALLED, "SERVER",
                UserRole.USER, info.getCurrentRoomId(), MessageUtil.getDataAsString(msg));
        room.broadcastAll(MessageUtil.toJson(recalled));
    }

    private void handleSendFile(WebSocket conn, Message msg) {
        ClientInfo info = getInfo(conn);
        if (info == null || !info.isInRoom()) {
            send(conn, MessageUtil.errorMsg("Bạn chưa ở trong phòng nào"));
            return;
        }

        ChatRoom room = roomManager.getRoom(info.getCurrentRoomId());
        if (room == null) return;

        // Forward file đến tất cả trong phòng
        room.broadcastAll(MessageUtil.toJson(msg));
    }

    private void handleKickUser(WebSocket conn, Message msg) {
        ClientInfo info = getInfo(conn);
        if (info == null || !info.isAdmin()) {
            send(conn, MessageUtil.errorMsg("Không có quyền thực hiện thao tác này"));
            return;
        }

        String targetUsername = MessageUtil.getDataAsString(msg);
        String targetRoomId   = msg.getRoomId(); // null = kick khỏi hệ thống

        WebSocket targetConn = userMap.get(targetUsername);
        if (targetConn == null) {
            send(conn, MessageUtil.errorMsg("Không tìm thấy user: " + targetUsername));
            return;
        }

        ClientInfo targetInfo = connMap.get(targetConn);

        if (targetRoomId != null) {
            // Kick khỏi phòng cụ thể
            ChatRoom room = roomManager.getRoom(targetRoomId);
            if (room != null && room.hasMember(targetUsername)) {
                room.removeMember(targetUsername);
                if (targetInfo != null) targetInfo.setCurrentRoomId(null);

                send(targetConn, MessageUtil.serverMsg(targetRoomId, "⛔ Bạn đã bị Admin kick khỏi phòng"));

                String kickNotif = MessageUtil.toJson(
                        MessageUtil.serverMsg(targetRoomId, "⛔ " + targetUsername + " đã bị Admin kick"));
                room.broadcastAll(kickNotif);
            }
        } else {
            // Kick khỏi hệ thống
            send(targetConn, MessageUtil.serverMsg(null, "⛔ Bạn đã bị Admin kick khỏi hệ thống"));
            try { targetConn.close(); } catch (Exception ignored) {}
        }

        System.out.println("[KICK] " + info.getUsername() + " kicked " + targetUsername);
        broadcastAdminUpdate();
    }

    private void handleDeleteRoom(WebSocket conn, Message msg) {
        ClientInfo info = getInfo(conn);
        if (info == null || !info.isAdmin()) {
            send(conn, MessageUtil.errorMsg("Không có quyền thực hiện thao tác này"));
            return;
        }

        String roomId = msg.getRoomId();
        ChatRoom room = roomManager.getRoom(roomId);
        if (room == null) {
            send(conn, MessageUtil.errorMsg("Phòng không tồn tại"));
            return;
        }

        // Thông báo và reset currentRoom cho tất cả thành viên
        String notifJson = MessageUtil.toJson(
                MessageUtil.serverMsg(roomId, "🗑 Phòng này đã bị Admin xóa"));
        for (WebSocket ws : room.getConnections()) {
            try { ws.send(notifJson); } catch (Exception ignored) {}
            ClientInfo memberInfo = connMap.get(ws);
            if (memberInfo != null) memberInfo.setCurrentRoomId(null);
        }

        roomManager.deleteRoom(roomId);
        System.out.println("[DELETE_ROOM] " + info.getUsername() + " deleted room " + roomId);

        broadcastAdminUpdate();
        broadcastRoomListUpdate();
    }

    // ── Ngắt kết nối ─────────────────────────────────────

    private void handleDisconnect(WebSocket conn) {
        ClientInfo info = connMap.remove(conn);
        if (info == null) return; // chưa login

        String username = info.getUsername();

        // Rời phòng nếu đang ở
        leaveCurrentRoom(conn, info, false);

        // Dọn dẹp
        userMap.remove(username);
        adminConns.remove(conn);

        System.out.println("[DISCONNECT] " + username);
        broadcastAdminUpdate();
    }

    private void leaveCurrentRoom(WebSocket conn, ClientInfo info, boolean notifyAdmin) {
        if (!info.isInRoom()) return;

        ChatRoom room = roomManager.getRoom(info.getCurrentRoomId());
        if (room != null) {
            room.removeMember(info.getUsername());
            String leaveJson = MessageUtil.toJson(
                    MessageUtil.serverMsg(info.getCurrentRoomId(),
                            "👋 " + info.getUsername() + " đã rời phòng"));
            room.broadcastAll(leaveJson);
        }

        info.setCurrentRoomId(null);

        if (notifyAdmin) broadcastAdminUpdate();
    }

    // ── Broadcast helpers ─────────────────────────────────

    /**
     * Gửi trạng thái hệ thống realtime đến TẤT CẢ Admin.
     * Gọi sau mọi thay đổi: login/logout, tạo/xóa phòng, kick...
     */
    public void broadcastAdminUpdate() {
        if (adminConns.isEmpty()) return;

        List<RoomInfo> rooms    = roomManager.getAllRoomInfos();
        List<String>   userList = new ArrayList<>(userMap.keySet());
        AdminUpdateData data    = new AdminUpdateData(rooms, userList, connMap.size());

        String json = MessageUtil.toJson(
                MessageUtil.create(MessageType.ADMIN_UPDATE, "SERVER", UserRole.USER, null, data));

        for (WebSocket admin : adminConns) {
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
        List<RoomInfo> rooms = roomManager.getAllRoomInfos();
        String json = MessageUtil.toJson(
                MessageUtil.create(MessageType.ROOM_LIST_UPDATE, "SERVER", UserRole.USER, null, rooms));

        for (WebSocket ws : new ArrayList<>(connMap.keySet())) {
            if (ws.isOpen()) {
                try { ws.send(json); } catch (Exception ignored) {}
            }
        }
    }

    // ── Utilities ─────────────────────────────────────────

    private ClientInfo getInfo(WebSocket conn) {
        return connMap.get(conn);
    }

    private void send(WebSocket conn, Message msg) {
        if (conn != null && conn.isOpen()) {
            try { conn.send(MessageUtil.toJson(msg)); } catch (Exception ignored) {}
        }
    }

    private static void printBanner(int port) {
        System.out.println("╔═══════════════════════════════════════════╗");
        System.out.println("║   MultiChat Server – WebSocket Edition    ║");
        System.out.println("║   Java-WebSocket + Gson – No Framework    ║");
        System.out.println("╚═══════════════════════════════════════════╝");
        System.out.println("Port   : " + port);
        System.out.println("Render : wss://your-app.onrender.com");
        System.out.println("Local  : ws://localhost:" + port);
        System.out.println("─────────────────────────────────────────────");
    }
}
