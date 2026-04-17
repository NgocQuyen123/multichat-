package com.multichat.server.handler;

import com.multichat.common.*;
import com.multichat.server.ChatRoom;
import com.multichat.server.ClientInfo;
import com.multichat.server.ServerContext;
import org.java_websocket.WebSocket;

/**
 * Xử lý gửi tin nhắn, gửi file, và thu hồi tin nhắn.
 */
public class ChatHandler {

    private final ServerContext ctx;

    public ChatHandler(ServerContext ctx) {
        this.ctx = ctx;
    }

    public void handleChat(WebSocket conn, Message msg) {
        ClientInfo info = ctx.getInfo(conn);
        if (info == null || !info.isInRoom()) {
            ctx.send(conn, MessageUtil.errorMsg("Bạn chưa ở trong phòng nào"));
            return;
        }

        ChatRoom room = ctx.roomManager.getRoom(info.getCurrentRoomId());
        if (room == null) return;

        // Broadcast đến TẤT CẢ trong phòng (kể cả người gửi để đồng bộ messageId)
        room.broadcastAll(MessageUtil.toJson(msg));
    }

    public void handleRecall(WebSocket conn, Message msg) {
        ClientInfo info = ctx.getInfo(conn);
        if (info == null || !info.isInRoom()) return;

        // Chỉ người gửi mới được thu hồi tin nhắn của mình
        if (!info.getUsername().equals(msg.getSender())) {
            ctx.send(conn, MessageUtil.errorMsg("Không thể thu hồi tin nhắn của người khác"));
            return;
        }

        ChatRoom room = ctx.roomManager.getRoom(info.getCurrentRoomId());
        if (room == null) return;

        // data = messageId cần thu hồi
        Message recalled = MessageUtil.create(MessageType.MESSAGE_RECALLED, "SERVER",
                UserRole.USER, info.getCurrentRoomId(), MessageUtil.getDataAsString(msg));
        room.broadcastAll(MessageUtil.toJson(recalled));
    }

    public void handleSendFile(WebSocket conn, Message msg) {
        ClientInfo info = ctx.getInfo(conn);
        if (info == null || !info.isInRoom()) {
            ctx.send(conn, MessageUtil.errorMsg("Bạn chưa ở trong phòng nào"));
            return;
        }

        ChatRoom room = ctx.roomManager.getRoom(info.getCurrentRoomId());
        if (room == null) return;

        // Forward file đến tất cả trong phòng
        room.broadcastAll(MessageUtil.toJson(msg));
    }
}
