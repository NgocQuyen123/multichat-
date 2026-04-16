package com.multichat.admin;

import com.multichat.common.Message;
import com.multichat.common.MessageUtil;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import javax.net.ssl.SSLSocketFactory;
import java.net.URI;
import java.util.function.Consumer;

/**
 * Tầng mạng của Admin UI – WebSocket version.
 */
public class AdminClient extends WebSocketClient {

    private Consumer<Message> messageHandler;
    private Runnable          disconnectHandler;

    public AdminClient(URI uri) {
        super(uri);
    }

    @Override
    public void onOpen(ServerHandshake handshake) {
        System.out.println("[ADMIN_CLIENT] Kết nối thành công: " + getURI());
    }

    @Override
    public void onMessage(String rawJson) {
        try {
            Message msg = MessageUtil.fromJson(rawJson);
            if (msg != null && messageHandler != null) messageHandler.accept(msg);
        } catch (Exception e) {
            System.err.println("[ADMIN_CLIENT] Parse error: " + e.getMessage());
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        if (disconnectHandler != null) disconnectHandler.run();
    }

    @Override
    public void onError(Exception ex) {
        System.err.println("[ADMIN_CLIENT] Error: " + ex.getMessage());
    }

    public void sendMessage(Message msg) {
        if (isOpen()) {
            try { send(MessageUtil.toJson(msg)); } catch (Exception ignored) {}
        }
    }

    /** Factory với SSL support tự động theo scheme wss:// */
    public static AdminClient create(String wsUrl) throws Exception {
        URI uri = new URI(wsUrl);
        AdminClient client = new AdminClient(uri);
        if ("wss".equalsIgnoreCase(uri.getScheme())) {
            client.setSocketFactory(SSLSocketFactory.getDefault());
        }
        return client;
    }

    public void setMessageHandler(Consumer<Message> h)  { this.messageHandler    = h; }
    public void setDisconnectHandler(Runnable h)         { this.disconnectHandler = h; }
}
