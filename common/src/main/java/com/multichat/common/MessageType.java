package com.multichat.common;

/**
 * Toàn bộ loại message trong hệ thống.
 * Server, Client và Admin đều dùng chung enum này.
 */
public enum MessageType {

    // ── Xác thực ──────────────────────────────────────────
    LOGIN,           // Client → Server: đăng nhập
    LOGOUT,          // Client → Server: thoát
    LOGIN_SUCCESS,   // Server → Client: đăng nhập thành công (data = List<RoomInfo>)
    LOGIN_ERROR,     // Server → Client: lỗi đăng nhập (data = error message)

    // ── Chat ──────────────────────────────────────────────
    CHAT,            // Client ↔ Server ↔ Client: gửi tin nhắn văn bản
    RECALL_MESSAGE,  // Client → Server: yêu cầu thu hồi tin nhắn (data = messageId)
    MESSAGE_RECALLED,// Server → Client: thông báo tin nhắn đã bị thu hồi (data = messageId)

    // ── Phòng chat ────────────────────────────────────────
    CREATE_ROOM,        // Client → Server: tạo phòng mới (data = tên phòng)
    JOIN_ROOM,          // Client → Server: vào phòng (roomId trong message)
    LEAVE_ROOM,         // Client → Server: rời phòng
    ROOM_JOINED,        // Server → Client: xác nhận vào phòng thành công (data = RoomInfo)
    ROOM_LIST_UPDATE,   // Server → All: cập nhật danh sách phòng (data = List<RoomInfo>)
    JOIN_ROOM_PENDING,  // Server → Client: yêu cầu vào phòng đã được gửi và đang chờ duyệt
    APPROVE_JOIN_REQUEST, // Admin → Server: duyệt yêu cầu vào phòng
    REJECT_JOIN_REQUEST,  // Admin → Server: từ chối yêu cầu vào phòng

    // ── File / Ảnh ────────────────────────────────────────
    SEND_FILE,       // Client ↔ Server ↔ Client: gửi file/ảnh (data = FileData)

    // ── Admin ─────────────────────────────────────────────
    KICK_USER,       // Admin → Server: kick user (data = username, roomId = phòng cần kick khỏi, null = kick toàn hệ thống)
    DELETE_ROOM,     // Admin → Server: xóa phòng (roomId trong message)
    ADMIN_UPDATE,    // Server → Admin: cập nhật trạng thái hệ thống realtime (data = AdminUpdateData)

    // ── Hệ thống ──────────────────────────────────────────
    SERVER_MESSAGE,  // Server → Client: thông báo hệ thống (data = String)
    ERROR,           // Server → Client: lỗi (data = error message)
    PING,            // Client → Server: kiểm tra kết nối
    PONG             // Server → Client: phản hồi ping
}
