package com.multichat.common;

import java.util.List;

/**
 * Payload của ADMIN_UPDATE message.
 * Server gửi object này đến tất cả Admin sau mỗi thay đổi hệ thống.
 */
public class AdminUpdateData {

    private List<RoomInfo> rooms;
    private List<String>   onlineUsers;
    private int            totalClients;
    private long           timestamp;

    public AdminUpdateData() {}

    public AdminUpdateData(List<RoomInfo> rooms, List<String> onlineUsers, int totalClients) {
        this.rooms        = rooms;
        this.onlineUsers  = onlineUsers;
        this.totalClients = totalClients;
        this.timestamp    = System.currentTimeMillis();
    }

    public List<RoomInfo> getRooms()       { return rooms; }
    public List<String>   getOnlineUsers() { return onlineUsers; }
    public int            getTotalClients(){ return totalClients; }
    public long           getTimestamp()   { return timestamp; }
}
