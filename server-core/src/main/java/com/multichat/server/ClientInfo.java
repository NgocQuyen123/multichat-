package com.multichat.server;

import com.multichat.common.UserRole;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Thông tin session của một client đang kết nối.
 * Thay thế cho ClientHandler (TCP version).
 *
 * Trong WebSocket version, WebSocketServer tự quản lý thread và I/O.
 * ClientInfo chỉ là data class – lưu trạng thái của user.
 * Map WebSocket → ClientInfo nằm trong Server.java.
 */
public class ClientInfo {

    private final String   username;
    private final UserRole role;
    private       String   currentRoomId; // null nếu chưa vào phòng nào
    private final Set<String> joinedRoomIds = new LinkedHashSet<>();

    public ClientInfo(String username, UserRole role) {
        this.username = username;
        this.role     = role;
    }

    public String   getUsername()                      { return username; }
    public UserRole getRole()                          { return role; }

    public String   getCurrentRoomId()                 { return currentRoomId; }
    public void     setCurrentRoomId(String roomId)   { this.currentRoomId = roomId; }
    public Set<String> getJoinedRoomIds()              { return new LinkedHashSet<>(joinedRoomIds); }
    public void joinRoom(String roomId) {
        if (roomId != null) {
            joinedRoomIds.add(roomId);
            currentRoomId = roomId;
        }
    }
    public void leaveRoom(String roomId) {
        if (roomId == null) return;
        joinedRoomIds.remove(roomId);
        if (roomId.equals(currentRoomId)) {
            currentRoomId = joinedRoomIds.stream().reduce((first, second) -> second).orElse(null);
        }
    }
    public boolean hasJoinedRoom(String roomId)        { return roomId != null && joinedRoomIds.contains(roomId); }

    public boolean  isAdmin()                          { return role == UserRole.ADMIN; }
    public boolean  isInRoom()                         { return currentRoomId != null; }
}
