package com.multichat.server;

import com.multichat.common.UserRole;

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

    public ClientInfo(String username, UserRole role) {
        this.username = username;
        this.role     = role;
    }

    public String   getUsername()                      { return username; }
    public UserRole getRole()                          { return role; }

    public String   getCurrentRoomId()                 { return currentRoomId; }
    public void     setCurrentRoomId(String roomId)   { this.currentRoomId = roomId; }

    public boolean  isAdmin()                          { return role == UserRole.ADMIN; }
    public boolean  isInRoom()                         { return currentRoomId != null; }
}
