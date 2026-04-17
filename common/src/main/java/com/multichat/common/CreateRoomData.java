package com.multichat.common;

/**
 * Payload khi tạo phòng mới.
 */
public class CreateRoomData {
    private String roomName;
    private RoomAccessType accessType = RoomAccessType.DIRECT;

    public CreateRoomData() {}

    public CreateRoomData(String roomName, RoomAccessType accessType) {
        this.roomName = roomName;
        this.accessType = (accessType != null) ? accessType : RoomAccessType.DIRECT;
    }

    public String getRoomName() {
        return roomName;
    }

    public RoomAccessType getAccessType() {
        return accessType;
    }
}
