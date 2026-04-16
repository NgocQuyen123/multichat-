package com.multichat.client;

import com.multichat.common.Message;
import com.multichat.common.MessageUtil;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import javax.net.ssl.SSLSocketFactory;
import java.net.URI;
import java.util.function.Consumer;

/**
 * Tầng mạng của Client UI – WebSocket version.
 *
 * Thay thế hoàn toàn TCP Socket + ObjectStream bằng:
 *   WebSocketClient (org.java_websocket) + JSON (Gson)
 *
 * Hỗ trợ:
 *   ws://  – kết nối local (không mã hóa)
 *   wss:// – kết nối qua Render/cloud (TLS, port 443)
 *
 * Cách dùng:
 *   ChatClient client = new ChatClient(new URI("wss://app.onrender.com"));
 *   client.setMessageHandler(msg -> SwingUtilities.invokeLater(() -> handle(msg)));
 *   client.connectBlocking(5, TimeUnit.SECONDS);
 *   client.sendMessage(new Message(...));
 */
public class ChatClient extends WebSocketClient {

    private Consumer<Message> messageHandler;
    private Runnable          openHandler;
    private Runnable          disconnectHandler;

    public ChatClient(URI serverUri) {
        super(serverUri);
    }

    // ── WebSocketClient callbacks ─────────────────────────

    @Override
    public void onOpen(ServerHandshake handshake) {
        System.out.println("[CLIENT] Kết nối thành công: " + getURI());
        if (openHandler != null) openHandler.run();
    }

    @Override
    public void onMessage(String rawJson) {
        try {
            Message msg = MessageUtil.fromJson(rawJson);
            if (msg != null && messageHandler != null) {
                messageHandler.accept(msg);
            }
        } catch (Exception e) {
            System.err.println("[CLIENT] Lỗi parse message: " + e.getMessage());
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        System.out.println("[CLIENT] Kết nối đóng: code=" + code + " reason=" + reason);
        if (disconnectHandler != null) disconnectHandler.run();
    }

    @Override
    public void onError(Exception ex) {
        System.err.println("[CLIENT] Lỗi: " + ex.getMessage());
    }

    // ── Gửi message ───────────────────────────────────────

    public void sendMessage(Message msg) {
        if (isOpen()) {
            try {
                send(MessageUtil.toJson(msg));
            } catch (Exception e) {
                System.err.println("[CLIENT] Gửi lỗi: " + e.getMessage());
            }
        }
    }

    // ── Factory method có SSL ─────────────────────────────

    /**
     * Tạo ChatClient với SSL enabled nếu scheme là wss://.
     * Client nên dùng method này thay vì constructor trực tiếp.
     */
    public static ChatClient create(String wsUrl) throws Exception {
        URI uri = new URI(wsUrl);
        ChatClient client = new ChatClient(uri);

        if ("wss".equalsIgnoreCase(uri.getScheme())) {
            client.setSocketFactory(SSLSocketFactory.getDefault());
        }

        return client;
    }

    // ── Setters ───────────────────────────────────────────

    public void setMessageHandler(Consumer<Message> handler)  { this.messageHandler    = handler; }
    public void setOpenHandler(Runnable handler)               { this.openHandler       = handler; }
    public void setDisconnectHandler(Runnable handler)         { this.disconnectHandler = handler; }
}
