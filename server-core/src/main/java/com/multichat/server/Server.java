package com.multichat.server;

import com.multichat.common.Message;
import com.multichat.common.MessageUtil;
import com.multichat.server.handler.AdminHandler;
import com.multichat.server.handler.AuthHandler;
import com.multichat.server.handler.ChatHandler;
import com.multichat.server.handler.RoomHandler;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

import java.net.InetSocketAddress;

/**
 * ═══════════════════════════════════════════════════════════
 *  MultiChat Core Server – WebSocket Edition
 * ═══════════════════════════════════════════════════════════
 *
 * Kiến trúc sau khi tách module:
 *  - Server.java       : entry point + WS callbacks + message router
 *  - ServerContext     : shared state (connections, rooms)
 *  - BroadcastService  : broadcast đến admin / toàn bộ client
 *  - handler/Auth      : đăng nhập, đăng xuất, ngắt kết nối
 *  - handler/Room      : tạo/vào/rời phòng
 *  - handler/Chat      : gửi tin nhắn, file, thu hồi
 *  - handler/Admin     : kick user, xóa phòng
 */
public class Server extends WebSocketServer {

    // ── Shared state ──────────────────────────────────────
    private final ServerContext    ctx       = new ServerContext();
    private final BroadcastService broadcast = new BroadcastService(ctx);

    // ── Handler modules ───────────────────────────────────
    private final RoomHandler  roomHandler  = new RoomHandler(ctx, broadcast);
    private final AuthHandler  authHandler  = new AuthHandler(ctx, broadcast, roomHandler);
    private final ChatHandler  chatHandler  = new ChatHandler(ctx);
    private final AdminHandler adminHandler = new AdminHandler(ctx, broadcast);

    // ── Constructor / Entry point ─────────────────────────

    public Server(int port) {
        super(new InetSocketAddress(port));
        setReuseAddr(true);
        setConnectionLostTimeout(60);
    }

    public static void main(String[] args) {
        String portEnv = System.getenv("PORT");
        int port = (portEnv != null && !portEnv.isEmpty()) ? Integer.parseInt(portEnv) : 5000;

        printBanner(port);
        new Server(port).start();
    }

    // ── WebSocketServer callbacks ─────────────────────────

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        System.out.println("[CONNECT] " + conn.getRemoteSocketAddress());
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        authHandler.handleDisconnect(conn);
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
            case LOGIN:          authHandler.handleLogin(conn, msg);          break;
            case LOGOUT:         authHandler.handleDisconnect(conn);          break;
            case CREATE_ROOM:    roomHandler.handleCreateRoom(conn, msg);     break;
            case JOIN_ROOM:      roomHandler.handleJoinRoom(conn, msg);       break;
            case APPROVE_JOIN_REQUEST: roomHandler.handleApproveJoinRequest(conn, msg); break;
            case REJECT_JOIN_REQUEST:  roomHandler.handleRejectJoinRequest(conn, msg);  break;
            case LEAVE_ROOM:     roomHandler.handleLeaveRoom(conn);           break;
            case CHAT:           chatHandler.handleChat(conn, msg);           break;
            case RECALL_MESSAGE: chatHandler.handleRecall(conn, msg);         break;
            case SEND_FILE:      chatHandler.handleSendFile(conn, msg);       break;
            case KICK_USER:      adminHandler.handleKickUser(conn, msg);      break;
            case DELETE_ROOM:    adminHandler.handleDeleteRoom(conn, msg);    break;
            case PING:           ctx.send(conn, MessageUtil.pong());          break;
            default:             break;
        }
    }

    // ── Utilities ─────────────────────────────────────────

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
