package com.multichat.server;

import com.multichat.common.RoomInfo;
import com.multichat.common.RoomAccessType;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý tất cả phòng chat trên server.
 */
public class RoomManager {

    private final Map<String, ChatRoom> rooms = new ConcurrentHashMap<>();

    public ChatRoom createRoom(String roomName, String createdBy, RoomAccessType accessType) {
        String roomId = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        ChatRoom room = new ChatRoom(roomId, roomName, createdBy, accessType);
        rooms.put(roomId, room);
        System.out.println("[ROOM] Tạo phòng: " + roomName + " (ID=" + roomId + ", access=" + accessType + ") by " + createdBy);
        return room;
    }

    public ChatRoom getRoom(String roomId) {
        return rooms.get(roomId);
    }

    public boolean deleteRoom(String roomId) {
        ChatRoom removed = rooms.remove(roomId);
        if (removed != null) {
            System.out.println("[ROOM] Xóa phòng: " + removed.getRoomName());
            return true;
        }
        return false;
    }

    public boolean roomExists(String roomId) {
        return rooms.containsKey(roomId);
    }

    public Collection<ChatRoom> getAllRooms() {
        return new ArrayList<>(rooms.values());
    }

    public List<RoomInfo> getAllRoomInfos() {
        List<RoomInfo> infos = new ArrayList<>();
        for (ChatRoom room : rooms.values()) {
            infos.add(room.toRoomInfo());
        }
        return infos;
    }
}
