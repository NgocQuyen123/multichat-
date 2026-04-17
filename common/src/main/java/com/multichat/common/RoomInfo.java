package com.multichat.common;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO thông tin một phòng chat.
 * Được Gson serialize/deserialize để gửi qua WebSocket.
 * (Không cần implements Serializable trong WebSocket edition)
 */
public class RoomInfo {

    private String       roomId;
    private String       roomName;
    private String       createdBy;
    private long         createdAt;
    private RoomAccessType accessType = RoomAccessType.DIRECT;
    private List<String> users = new ArrayList<>();

    public RoomInfo() {}

    public RoomInfo(String roomId, String roomName, String createdBy) {
        this.roomId    = roomId;
        this.roomName  = roomName;
        this.createdBy = createdBy;
        this.createdAt = System.currentTimeMillis();
    }

    public String       getRoomId()                    { return roomId; }
    public void         setRoomId(String roomId)       { this.roomId = roomId; }

    public String       getRoomName()                  { return roomName; }
    public void         setRoomName(String n)          { this.roomName = n; }

    public String       getCreatedBy()                 { return createdBy; }
    public long         getCreatedAt()                 { return createdAt; }
    public RoomAccessType getAccessType()              { return accessType; }
    public void           setAccessType(RoomAccessType accessType) {
        this.accessType = (accessType != null) ? accessType : RoomAccessType.DIRECT;
    }

    public List<String> getUsers()                     { return new ArrayList<>(users); }
    public void         setUsers(List<String> users)   { this.users = new ArrayList<>(users); }

    public int          getUserCount()                 { return users.size(); }

    @Override
    public String toString() {
        return roomName + " (" + users.size() + " người)";
    }
}
