package com.multichat.client;

import com.multichat.common.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Màn hình đăng nhập Client – WebSocket version.
 *
 * Thay đổi so với TCP version:
 *  - URL WebSocket thay vì IP + Port riêng lẻ
 *  - Hỗ trợ ws:// (local) và wss:// (Render/cloud)
 *  - Kết nối bất đồng bộ với timeout 8 giây
 */
public class LoginFrame extends JFrame {

    private static final Color BG_DARK   = new Color(18, 18, 30);
    private static final Color BG_CARD   = new Color(30, 30, 50);
    private static final Color ACCENT    = new Color(0, 132, 255);
    private static final Color TEXT_MAIN = new Color(230, 230, 240);
    private static final Color TEXT_HINT = new Color(130, 140, 170);

    private final JTextField urlField;
    private final JTextField usernameField;
    private final JButton    connectBtn;
    private final JLabel     statusLabel;

    public LoginFrame() {
        setTitle("MultiChat – Kết nối");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setExtendedState(JFrame.MAXIMIZED_BOTH); // Full màn hình
        setMinimumSize(new Dimension(500, 500));

        JPanel bg = new JPanel(new GridBagLayout());
        bg.setBackground(BG_DARK);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(BG_CARD);
        card.setBorder(new EmptyBorder(48, 56, 48, 56));
        card.setMaximumSize(new Dimension(520, 700));

        JLabel logo = new JLabel("💬", SwingConstants.CENTER);
        logo.setFont(new Font("Segoe UI", Font.PLAIN, 72));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("MultiChat", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 36));
        title.setForeground(TEXT_MAIN);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("WebSocket Edition", SwingConstants.CENTER);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(new Color(0, 132, 255));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        urlField      = createField("ws://localhost:5000  hoặc  wss://app.onrender.com");
        usernameField = createField("Tên của bạn");
        urlField.setText("ws://localhost:5000");

        connectBtn = makeBtn("  🔗  Kết nối  ", ACCENT);
        connectBtn.addActionListener(e -> attemptConnect());

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(255, 100, 100));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(logo);
        card.add(Box.createVerticalStrut(4));
        card.add(title);
        card.add(Box.createVerticalStrut(2));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(28));
        card.add(makeLabel("Server URL (ws:// hoặc wss://)"));
        card.add(Box.createVerticalStrut(4));
        card.add(urlField);
        card.add(Box.createVerticalStrut(16));
        card.add(makeLabel("Tên người dùng"));
        card.add(Box.createVerticalStrut(4));
        card.add(usernameField);
        card.add(Box.createVerticalStrut(24));
        card.add(connectBtn);
        card.add(Box.createVerticalStrut(10));
        card.add(statusLabel);

        bg.add(card);
        setContentPane(bg);
        getRootPane().setDefaultButton(connectBtn);
    }

    // ── Kết nối WebSocket ─────────────────────────────────

    @SuppressWarnings("unchecked")
    private void attemptConnect() {
        String wsUrl    = urlField.getText().trim();
        String username = usernameField.getText().trim();

        if (wsUrl.isEmpty() || username.isEmpty()) {
            showStatus("Vui lòng điền đầy đủ thông tin!", true);
            return;
        }

        if (!wsUrl.startsWith("ws://") && !wsUrl.startsWith("wss://")) {
            showStatus("URL phải bắt đầu bằng ws:// hoặc wss://", true);
            return;
        }

        connectBtn.setEnabled(false);
        showStatus("Đang kết nối...", false);

        final String finalUrl      = wsUrl;
        final String finalUsername = username;

        new Thread(() -> {
            try {
                ChatClient client = ChatClient.create(finalUrl);

                // Lắng nghe response với CountDownLatch để không block mãi mãi
                CountDownLatch responseLatch = new CountDownLatch(1);
                AtomicReference<Message> responseRef = new AtomicReference<>();

                client.setMessageHandler(msg -> {
                    responseRef.set(msg);
                    responseLatch.countDown();
                });

                // Kết nối blocking – timeout 8 giây
                boolean connected = client.connectBlocking(8, TimeUnit.SECONDS);
                if (!connected) {
                    SwingUtilities.invokeLater(() -> {
                        showStatus("Không thể kết nối đến server!", true);
                        connectBtn.setEnabled(true);
                    });
                    return;
                }

                // Gửi LOGIN
                Message loginMsg = MessageUtil.create(
                        MessageType.LOGIN, finalUsername, UserRole.USER, null, finalUsername);
                client.sendMessage(loginMsg);

                // Chờ phản hồi (timeout 5 giây)
                boolean gotResponse = responseLatch.await(5, TimeUnit.SECONDS);
                Message response    = responseRef.get();

                if (!gotResponse || response == null) {
                    SwingUtilities.invokeLater(() -> {
                        showStatus("Server không phản hồi!", true);
                        connectBtn.setEnabled(true);
                    });
                    client.close();
                    return;
                }

                if (response.getType() == MessageType.LOGIN_ERROR) {
                    SwingUtilities.invokeLater(() -> {
                        showStatus(MessageUtil.getDataAsString(response), true);
                        connectBtn.setEnabled(true);
                    });
                    client.close();
                    return;
                }

                // LOGIN_SUCCESS → mở ChatFrame
                List<RoomInfo> rooms = MessageUtil.getDataAsRoomList(response);
                SwingUtilities.invokeLater(() -> {
                    ChatFrame chatFrame = new ChatFrame(client, finalUsername, rooms);
                    chatFrame.setVisible(true);
                    dispose();
                });

            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    showStatus("Lỗi: " + ex.getMessage(), true);
                    connectBtn.setEnabled(true);
                });
            }
        }, "login-thread").start();
    }

    // ── UI Helpers ────────────────────────────────────────

    private JTextField createField(String placeholder) {
        JTextField f = new JTextField();
        f.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        f.setBackground(new Color(22, 22, 38));
        f.setForeground(TEXT_MAIN);
        f.setCaretColor(TEXT_MAIN);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(60, 60, 90), 1, true),
                new EmptyBorder(12, 14, 12, 14)));
        f.setAlignmentX(Component.CENTER_ALIGNMENT);
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        return f;
    }

    private JLabel makeLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        l.setForeground(TEXT_HINT);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JButton makeBtn(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        btn.setBorder(new EmptyBorder(14, 0, 14, 0));
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void showStatus(String text, boolean isError) {
        statusLabel.setText(text);
        statusLabel.setForeground(isError ? new Color(255, 90, 90) : new Color(80, 200, 120));
    }
}
