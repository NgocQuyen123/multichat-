package com.multichat.common;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Tiện ích JSON cho hệ thống WebSocket.
 *
 * Chức năng:
 *  1. Tạo Message (factory methods)
 *  2. Serialize   Message → JSON string (gửi qua WebSocket)
 *  3. Deserialize JSON string → Message (nhận từ WebSocket)
 *  4. Đọc data từ Message (getDataAs, getDataAsString, ...)
 *
 * Dùng Gson vì:
 *  - Nhẹ, không cần annotation
 *  - Xử lý JsonElement natively
 *  - Serialize enum by name (MessageType.CHAT → "CHAT")
 */
public final class MessageUtil {

    private static final Gson GSON = new GsonBuilder()
            .serializeNulls()
            .create();

    private MessageUtil() {}

    // ── Factory: tạo Message ──────────────────────────────

    /**
     * Tạo Message mới với data là bất kỳ object nào.
     * Gson sẽ tự động convert data sang JsonElement phù hợp:
     *   String → JsonPrimitive
     *   POJO   → JsonObject
     *   List   → JsonArray
     *   null   → JsonNull
     */
    public static Message create(MessageType type, String sender, UserRole role,
                                 String roomId, Object data) {
        Message msg = new Message();
        msg.setMessageId(UUID.randomUUID().toString());
        msg.setType(type);
        msg.setSender(sender);
        msg.setRole(role);
        msg.setRoomId(roomId);
        msg.setTimestamp(System.currentTimeMillis());
        if (data != null) {
            msg.setData(GSON.toJsonTree(data));
        }
        return msg;
    }

    // ── Serialize / Deserialize ───────────────────────────

    /** Message → JSON string để gửi qua WebSocket */
    public static String toJson(Message msg) {
        return GSON.toJson(msg);
    }

    /** JSON string → Message khi nhận từ WebSocket */
    public static Message fromJson(String json) {
        return GSON.fromJson(json, Message.class);
    }

    // ── Đọc data từ Message ───────────────────────────────

    /** Lấy data dưới dạng String (dùng cho CHAT, RECALL, ERROR, SERVER_MESSAGE...) */
    public static String getDataAsString(Message msg) {
        if (msg == null || msg.getData() == null || msg.getData().isJsonNull()) return null;
        JsonElement el = msg.getData();
        return el.isJsonPrimitive() ? el.getAsString() : el.toString();
    }

    /** Lấy data dưới dạng kiểu cụ thể (RoomInfo, AdminUpdateData, FileData...) */
    public static <T> T getDataAs(Message msg, Class<T> type) {
        if (msg == null || msg.getData() == null || msg.getData().isJsonNull()) return null;
        return GSON.fromJson(msg.getData(), type);
    }

    /** Lấy data dưới dạng List<RoomInfo> (dùng cho LOGIN_SUCCESS, ROOM_LIST_UPDATE) */
    public static List<RoomInfo> getDataAsRoomList(Message msg) {
        if (msg == null || msg.getData() == null || msg.getData().isJsonNull()) return new ArrayList<>();
        Type listType = new TypeToken<List<RoomInfo>>() {}.getType();
        return GSON.fromJson(msg.getData(), listType);
    }

    // ── Shortcut factory methods ──────────────────────────

    public static Message serverMsg(String roomId, String text) {
        return create(MessageType.SERVER_MESSAGE, "SERVER", UserRole.USER, roomId, text);
    }

    public static Message errorMsg(String text) {
        return create(MessageType.ERROR, "SERVER", UserRole.USER, null, text);
    }

    public static Message pong() {
        return create(MessageType.PONG, "SERVER", UserRole.USER, null, null);
    }
}
