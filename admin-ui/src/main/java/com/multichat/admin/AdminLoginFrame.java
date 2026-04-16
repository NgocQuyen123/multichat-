package com.multichat.admin;

import com.multichat.common.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Màn hình đăng nhập Admin – WebSocket version.
 * Dùng URL thay vì IP + Port.
 */
public class AdminLoginFrame extends JFrame {

    private static final Color BG_DARK   = new Color(12, 14, 26);
    private static final Color BG_CARD   = new Color(22, 24, 42);
    private static final Color ACCENT    = new Color(220, 120, 0);
    private static final Color TEXT_MAIN = new Color(230, 230, 240);
    private static final Color TEXT_HINT = new Color(130, 140, 170);

    private final JTextField urlField;
    private final JTextField adminNameField;
    private final JButton    connectBtn;
    private final JLabel     statusLabel;

    public AdminLoginFrame() {
        setTitle("MultiChat Admin – Đăng nhập");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(500, 500));
        setExtendedState(JFrame.MAXIMIZED_BOTH); // Full màn hình desktop

        JPanel bg = new JPanel(new GridBagLayout());
        bg.setBackground(BG_DARK);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(BG_CARD);
        card.setBorder(new EmptyBorder(48, 56, 48, 56));
        card.setMaximumSize(new Dimension(520, 680));

        JLabel logo = new JLabel("⚙", SwingConstants.CENTER);
        logo.setFont(new Font("Segoe UI", Font.PLAIN, 72));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Admin Panel", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 36));
        title.setForeground(ACCENT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("WebSocket Edition", SwingConstants.CENTER);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(new Color(180, 100, 0));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        urlField       = createField("ws://localhost:5000  hoặc  wss://app.onrender.com");
        adminNameField = createField("Tên Admin");
        urlField.setText("ws://localhost:5000");

        connectBtn = makeBtn("Đăng nhập Admin");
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
        card.add(makeLabel("Server URL"));
        card.add(Box.createVerticalStrut(4));
        card.add(urlField);
        card.add(Box.createVerticalStrut(16));
        card.add(makeLabel("Tên Admin"));
        card.add(Box.createVerticalStrut(4));
        card.add(adminNameField);
        card.add(Box.createVerticalStrut(24));
        card.add(connectBtn);
        card.add(Box.createVerticalStrut(10));
        card.add(statusLabel);

        bg.add(card);
        setContentPane(bg);
        getRootPane().setDefaultButton(connectBtn);
    }

    private void attemptConnect() {
        String wsUrl     = urlField.getText().trim();
        String adminName = adminNameField.getText().trim();

        if (wsUrl.isEmpty() || adminName.isEmpty()) {
            showStatus("Vui lòng điền đầy đủ!", true); return;
        }
        if (!wsUrl.startsWith("ws://") && !wsUrl.startsWith("wss://")) {
            showStatus("URL phải bắt đầu bằng ws:// hoặc wss://", true); return;
        }

        connectBtn.setEnabled(false);
        showStatus("Đang kết nối...", false);

        final String finalUrl  = wsUrl;
        final String finalName = adminName;

        new Thread(() -> {
            try {
                AdminClient adminClient = AdminClient.create(finalUrl);

                CountDownLatch latch = new CountDownLatch(1);
                AtomicReference<Message> ref = new AtomicReference<>();
                adminClient.setMessageHandler(msg -> { ref.set(msg); latch.countDown(); });

                boolean connected = adminClient.connectBlocking(8, TimeUnit.SECONDS);
                if (!connected) {
                    SwingUtilities.invokeLater(() -> {
                        showStatus("Không thể kết nối!", true);
                        connectBtn.setEnabled(true);
                    });
                    return;
                }

                // Gửi LOGIN với role ADMIN
                adminClient.sendMessage(MessageUtil.create(
                        MessageType.LOGIN, finalName, UserRole.ADMIN, null, finalName));

                boolean got = latch.await(5, TimeUnit.SECONDS);
                Message response = ref.get();

                if (!got || response == null) {
                    SwingUtilities.invokeLater(() -> {
                        showStatus("Server không phản hồi!", true);
                        connectBtn.setEnabled(true);
                    });
                    adminClient.close();
                    return;
                }

                if (response.getType() == MessageType.LOGIN_ERROR) {
                    SwingUtilities.invokeLater(() -> {
                        showStatus(MessageUtil.getDataAsString(response), true);
                        connectBtn.setEnabled(true);
                    });
                    adminClient.close();
                    return;
                }

                // Thành công → mở Dashboard
                SwingUtilities.invokeLater(() -> {
                    new AdminDashboard(adminClient, finalName).setVisible(true);
                    dispose();
                });

            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    showStatus("Lỗi: " + ex.getMessage(), true);
                    connectBtn.setEnabled(true);
                });
            }
        }, "admin-login").start();
    }

    private JTextField createField(String hint) {
        JTextField f = new JTextField();
        f.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        f.setBackground(new Color(18, 20, 36));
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

    private JButton makeBtn(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(ACCENT);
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

    private void showStatus(String text, boolean err) {
        statusLabel.setText(text);
        statusLabel.setForeground(err ? new Color(255, 90, 90) : new Color(80, 200, 120));
    }
}
