package com.multichat.server;

import com.multichat.common.RoomInfo;
import com.multichat.common.RoomAccessType;
import org.java_websocket.WebSocket;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Một phòng chat trong hệ thống WebSocket.
 * Thread-safe nhờ ConcurrentHashMap.
 *
 * Thay vì lưu ClientHandler (TCP version), phòng lưu WebSocket connection.
 */
public class ChatRoom {

    private final String roomId;
    private final String roomName;
    private final String createdBy;
    private final long   createdAt;
    private final RoomAccessType accessType;

    /** Map username → WebSocket connection */
    private final Map<String, WebSocket> members = new ConcurrentHashMap<>();

    public ChatRoom(String roomId, String roomName, String createdBy, RoomAccessType accessType) {
        this.roomId    = roomId;
        this.roomName  = roomName;
        this.createdBy = createdBy;
        this.createdAt = System.currentTimeMillis();
        this.accessType = (accessType != null) ? accessType : RoomAccessType.DIRECT;
    }

    // ── Quản lý thành viên ─────────────────────────────────

    public void addMember(String username, WebSocket conn) {
        members.put(username, conn);
    }

    public void removeMember(String username) {
        members.remove(username);
    }

    public boolean hasMember(String username) {
        return members.containsKey(username);
    }

    public WebSocket getConnection(String username) {
        return members.get(username);
    }

    /** Trả về copy để tránh ConcurrentModification khi broadcast */
    public List<WebSocket> getConnections() {
        return new ArrayList<>(members.values());
    }

    public List<String> getUsernames() {
        return new ArrayList<>(members.keySet());
    }

    // ── Broadcast ──────────────────────────────────────────

    /**
     * Gửi JSON đến tất cả thành viên trong phòng.
     * @param json    chuỗi JSON đã serialize
     * @param exclude kết nối cần loại trừ (null = gửi tất cả)
     */
    public void broadcast(String json, WebSocket exclude) {
        for (WebSocket ws : getConnections()) {
            if (ws != exclude && ws.isOpen()) {
                try { ws.send(json); } catch (Exception ignored) {}
            }
        }
    }

    public void broadcastAll(String json) {
        broadcast(json, null);
    }

    // ── DTO ────────────────────────────────────────────────

    public RoomInfo toRoomInfo() {
        RoomInfo info = new RoomInfo(roomId, roomName, createdBy);
        info.setAccessType(accessType);
        info.setUsers(getUsernames());
        return info;
    }

    // ── Getters ────────────────────────────────────────────

    public String  getRoomId()      { return roomId; }
    public String  getRoomName()    { return roomName; }
    public String  getCreatedBy()   { return createdBy; }
    public long    getCreatedAt()   { return createdAt; }
    public RoomAccessType getAccessType() { return accessType; }
    public int     getMemberCount() { return members.size(); }
    public boolean isEmpty()        { return members.isEmpty(); }
}
