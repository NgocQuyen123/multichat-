package com.multichat.common;

import com.google.gson.JsonElement;

/**
 * Đơn vị giao tiếp duy nhất trong hệ thống WebSocket.
 *
 * Thay vì Serializable object qua ObjectStream, Message được
 * serialize thành JSON string và gửi qua WebSocket text frame.
 *
 * field "data" dùng kiểu JsonElement để hỗ trợ bất kỳ payload nào:
 *   - String  → JsonPrimitive
 *   - Object  → JsonObject  (RoomInfo, AdminUpdateData, FileData...)
 *   - List    → JsonArray   (List<RoomInfo>)
 *   - null    → null / JsonNull
 *
 * Dùng MessageUtil.create(...) để tạo Message – tự động convert data sang JsonElement.
 * Dùng MessageUtil.getDataAs(msg, Type.class) để đọc data.
 */
public class Message {

    private String      messageId;
    private MessageType type;
    private String      sender;
    private UserRole    role;
    private String      roomId;
    private JsonElement data;      // payload linh hoạt
    private long        timestamp;

    public Message() {}

    // ── Getters / Setters ─────────────────────────────────

    public String      getMessageId()                   { return messageId; }
    public void        setMessageId(String id)          { this.messageId = id; }

    public MessageType getType()                        { return type; }
    public void        setType(MessageType type)        { this.type = type; }

    public String      getSender()                      { return sender; }
    public void        setSender(String sender)         { this.sender = sender; }

    public UserRole    getRole()                        { return role; }
    public void        setRole(UserRole role)           { this.role = role; }

    public String      getRoomId()                      { return roomId; }
    public void        setRoomId(String roomId)         { this.roomId = roomId; }

    public JsonElement getData()                        { return data; }
    public void        setData(JsonElement data)        { this.data = data; }

    public long        getTimestamp()                   { return timestamp; }
    public void        setTimestamp(long ts)            { this.timestamp = ts; }

    @Override
    public String toString() {
        return "Message{type=" + type + ", sender=" + sender + ", room=" + roomId + "}";
    }
}
