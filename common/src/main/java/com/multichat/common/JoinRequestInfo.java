package com.multichat.common;

/**
 * Thông tin một yêu cầu vào phòng đang chờ admin xử lý.
 */
public class JoinRequestInfo {
    private String username;
    private String roomId;
    private String roomName;
    private long requestedAt;

    public JoinRequestInfo() {}

    public JoinRequestInfo(String username, String roomId, String roomName) {
        this.username = username;
        this.roomId = roomId;
        this.roomName = roomName;
        this.requestedAt = System.currentTimeMillis();
    }

    public String getUsername() {
        return username;
    }

    public String getRoomId() {
        return roomId;
    }

    public String getRoomName() {
        return roomName;
    }

    public long getRequestedAt() {
        return requestedAt;
    }
}
