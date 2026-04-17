// package com.multichat.admin;

// import com.multichat.common.*;

// import javax.swing.*;
// import javax.swing.border.EmptyBorder;
// import java.awt.*;
// import java.util.concurrent.CountDownLatch;
// import java.util.concurrent.TimeUnit;
// import java.util.concurrent.atomic.AtomicReference;

// /**
//  * Màn hình đăng nhập Admin – WebSocket version.
//  * Dùng URL thay vì IP + Port.
//  */
// public class AdminLoginFrame extends JFrame {

//     private static final Color BG_DARK   = new Color(12, 14, 26);
//     private static final Color BG_CARD   = new Color(22, 24, 42);
//     private static final Color ACCENT    = new Color(220, 120, 0);
//     private static final Color TEXT_MAIN = new Color(230, 230, 240);
//     private static final Color TEXT_HINT = new Color(130, 140, 170);

//     private final JTextField urlField;
//     private final JTextField adminNameField;
//     private final JButton    connectBtn;
//     private final JLabel     statusLabel;

//     public AdminLoginFrame() {
//         setTitle("MultiChat Admin – Đăng nhập");
//         setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
//         setMinimumSize(new Dimension(500, 500));
//         setExtendedState(JFrame.MAXIMIZED_BOTH); // Full màn hình desktop

//         JPanel bg = new JPanel(new GridBagLayout());
//         bg.setBackground(BG_DARK);

//         JPanel card = new JPanel();
//         card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
//         card.setBackground(BG_CARD);
//         card.setBorder(new EmptyBorder(48, 56, 48, 56));
//         card.setMaximumSize(new Dimension(520, 680));

//         JLabel logo = new JLabel("⚙", SwingConstants.CENTER);
//         logo.setFont(new Font("Segoe UI", Font.PLAIN, 72));
//         logo.setAlignmentX(Component.CENTER_ALIGNMENT);

//         JLabel title = new JLabel("Admin Panel", SwingConstants.CENTER);
//         title.setFont(new Font("Segoe UI", Font.BOLD, 36));
//         title.setForeground(ACCENT);
//         title.setAlignmentX(Component.CENTER_ALIGNMENT);

//         JLabel subtitle = new JLabel("WebSocket Edition", SwingConstants.CENTER);
//         subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
//         subtitle.setForeground(new Color(180, 100, 0));
//         subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

//         urlField       = createField("ws://localhost:5000  hoặc  wss://app.onrender.com");
//         adminNameField = createField("Tên Admin");
//         urlField.setText("ws://localhost:5000");

//         connectBtn = makeBtn("Đăng nhập Admin");
//         connectBtn.addActionListener(e -> attemptConnect());

//         statusLabel = new JLabel(" ", SwingConstants.CENTER);
//         statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
//         statusLabel.setForeground(new Color(255, 100, 100));
//         statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

//         card.add(logo);
//         card.add(Box.createVerticalStrut(4));
//         card.add(title);
//         card.add(Box.createVerticalStrut(2));
//         card.add(subtitle);
//         card.add(Box.createVerticalStrut(28));
//         card.add(makeLabel("Server URL"));
//         card.add(Box.createVerticalStrut(4));
//         card.add(urlField);
//         card.add(Box.createVerticalStrut(16));
//         card.add(makeLabel("Tên Admin"));
//         card.add(Box.createVerticalStrut(4));
//         card.add(adminNameField);
//         card.add(Box.createVerticalStrut(24));
//         card.add(connectBtn);
//         card.add(Box.createVerticalStrut(10));
//         card.add(statusLabel);

//         bg.add(card);
//         setContentPane(bg);
//         getRootPane().setDefaultButton(connectBtn);
//     }

//     private void attemptConnect() {
//         String wsUrl     = urlField.getText().trim();
//         String adminName = adminNameField.getText().trim();

//         if (wsUrl.isEmpty() || adminName.isEmpty()) {
//             showStatus("Vui lòng điền đầy đủ!", true); return;
//         }
//         if (!wsUrl.startsWith("ws://") && !wsUrl.startsWith("wss://")) {
//             showStatus("URL phải bắt đầu bằng ws:// hoặc wss://", true); return;
//         }

//         connectBtn.setEnabled(false);
//         showStatus("Đang kết nối...", false);

//         final String finalUrl  = wsUrl;
//         final String finalName = adminName;

//         new Thread(() -> {
//             try {
//                 AdminClient adminClient = AdminClient.create(finalUrl);

//                 CountDownLatch latch = new CountDownLatch(1);
//                 AtomicReference<Message> ref = new AtomicReference<>();
//                 adminClient.setMessageHandler(msg -> { ref.set(msg); latch.countDown(); });

//                 boolean connected = adminClient.connectBlocking(8, TimeUnit.SECONDS);
//                 if (!connected) {
//                     SwingUtilities.invokeLater(() -> {
//                         showStatus("Không thể kết nối!", true);
//                         connectBtn.setEnabled(true);
//                     });
//                     return;
//                 }

//                 // Gửi LOGIN với role ADMIN
//                 adminClient.sendMessage(MessageUtil.create(
//                         MessageType.LOGIN, finalName, UserRole.ADMIN, null, finalName));

//                 boolean got = latch.await(5, TimeUnit.SECONDS);
//                 Message response = ref.get();

//                 if (!got || response == null) {
//                     SwingUtilities.invokeLater(() -> {
//                         showStatus("Server không phản hồi!", true);
//                         connectBtn.setEnabled(true);
//                     });
//                     adminClient.close();
//                     return;
//                 }

//                 if (response.getType() == MessageType.LOGIN_ERROR) {
//                     SwingUtilities.invokeLater(() -> {
//                         showStatus(MessageUtil.getDataAsString(response), true);
//                         connectBtn.setEnabled(true);
//                     });
//                     adminClient.close();
//                     return;
//                 }

//                 // Thành công → mở Dashboard
//                 SwingUtilities.invokeLater(() -> {
//                     new AdminDashboard(adminClient, finalName).setVisible(true);
//                     dispose();
//                 });

//             } catch (Exception ex) {
//                 SwingUtilities.invokeLater(() -> {
//                     showStatus("Lỗi: " + ex.getMessage(), true);
//                     connectBtn.setEnabled(true);
//                 });
//             }
//         }, "admin-login").start();
//     }

//     private JTextField createField(String hint) {
//         JTextField f = new JTextField();
//         f.setFont(new Font("Segoe UI", Font.PLAIN, 15));
//         f.setBackground(new Color(18, 20, 36));
//         f.setForeground(TEXT_MAIN);
//         f.setCaretColor(TEXT_MAIN);
//         f.setBorder(BorderFactory.createCompoundBorder(
//                 BorderFactory.createLineBorder(new Color(60, 60, 90), 1, true),
//                 new EmptyBorder(12, 14, 12, 14)));
//         f.setAlignmentX(Component.CENTER_ALIGNMENT);
//         f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
//         return f;
//     }

//     private JLabel makeLabel(String text) {
//         JLabel l = new JLabel(text);
//         l.setFont(new Font("Segoe UI", Font.PLAIN, 14));
//         l.setForeground(TEXT_HINT);
//         l.setAlignmentX(Component.LEFT_ALIGNMENT);
//         return l;
//     }

//     private JButton makeBtn(String text) {
//         JButton btn = new JButton(text);
//         btn.setBackground(ACCENT);
//         btn.setForeground(Color.WHITE);
//         btn.setFont(new Font("Segoe UI", Font.BOLD, 16));
//         btn.setBorder(new EmptyBorder(14, 0, 14, 0));
//         btn.setFocusPainted(false);
//         btn.setOpaque(true);
//         btn.setAlignmentX(Component.CENTER_ALIGNMENT);
//         btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
//         btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
//         return btn;
//     }

//     private void showStatus(String text, boolean err) {
//         statusLabel.setText(text);
//         statusLabel.setForeground(err ? new Color(255, 90, 90) : new Color(80, 200, 120));
//     }
// }

package com.multichat.admin;

import com.multichat.common.*;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Admin Login Frame - Modern Indigo UI Version
 * Giữ nguyên logic kết nối WebSocket.
 */
public class AdminLoginFrame extends JFrame {

    // Palette màu Indigo hiện đại
    private static final Color BG_DARK = new Color(15, 23, 42); // Slate 900
    private static final Color CARD_BG = new Color(30, 41, 59); // Slate 800
    private static final Color ACCENT_COLOR = new Color(99, 102, 241); // Indigo 500
    private static final Color INPUT_BG = new Color(15, 23, 42);
    private static final Color TEXT_WHITE = new Color(248, 250, 252);
    private static final Color TEXT_DIM = new Color(148, 163, 184);

    private final JTextField urlField;
    private final JTextField adminNameField;
    private final JButton connectBtn;
    private final JLabel statusLabel;

    public AdminLoginFrame() {
        setTitle("MultiChat Admin Console – Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(450, 600));
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        // Main Background với hiệu ứng Gradient giả
        JPanel mainPanel = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g;
                GradientPaint gp = new GradientPaint(0, 0, BG_DARK, 0, getHeight(), new Color(10, 15, 30));
                g2d.setPaint(gp);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        };

        // Login Card
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(CARD_BG);
        card.setBorder(new CompoundBorder(
                new LineBorder(new Color(51, 65, 85), 1, true), // Viền Slate 700
                new EmptyBorder(50, 60, 50, 60)));
        card.setPreferredSize(new Dimension(480, 580));
        card.setMaximumSize(new Dimension(480, 580));

        // Header Section
        JLabel iconLabel = new JLabel("⚡", SwingConstants.CENTER);
        iconLabel.setFont(new Font("Segoe UI", Font.PLAIN, 50));
        iconLabel.setForeground(ACCENT_COLOR);
        iconLabel.setAlignmentX(CENTER_ALIGNMENT);

        JLabel title = new JLabel("CHÀO MỪNG QUAY LẠI");
        title.setFont(new Font("Inter", Font.BOLD, 22));
        title.setForeground(TEXT_WHITE);
        title.setAlignmentX(CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Hệ thống quản trị MultiChat WebSocket");
        subtitle.setFont(new Font("Inter", Font.PLAIN, 13));
        subtitle.setForeground(TEXT_DIM);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);

        // Fields
        urlField = createModernField("ws://localhost:5000");
        adminNameField = createModernField("Admin");

        // Button
        connectBtn = createPrimaryBtn("ĐĂNG NHẬP HỆ THỐNG");
        connectBtn.addActionListener(e -> attemptConnect());

        // Status
        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Inter", Font.PLAIN, 12));
        statusLabel.setAlignmentX(CENTER_ALIGNMENT);

        // Assembly
        card.add(iconLabel);
        card.add(Box.createVerticalStrut(15));
        card.add(title);
        card.add(Box.createVerticalStrut(8));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(40));

        card.add(makeFieldLabel("ĐỊA CHỈ SERVER (URL)"));
        card.add(Box.createVerticalStrut(8));
        card.add(urlField);

        card.add(Box.createVerticalStrut(20));

        card.add(makeFieldLabel("TÊN ĐĂNG NHẬP"));
        card.add(Box.createVerticalStrut(8));
        card.add(adminNameField);

        card.add(Box.createVerticalStrut(35));
        card.add(connectBtn);
        card.add(Box.createVerticalStrut(15));
        card.add(statusLabel);

        mainPanel.add(card);
        setContentPane(mainPanel);
        getRootPane().setDefaultButton(connectBtn);
    }

    // --- UI FACTORIES ---

    private JTextField createModernField(String defaultVal) {
        JTextField f = new JTextField(defaultVal);
        f.setFont(new Font("Inter", Font.PLAIN, 14));
        f.setBackground(INPUT_BG);
        f.setForeground(TEXT_WHITE);
        f.setCaretColor(ACCENT_COLOR);
        f.setSelectionColor(ACCENT_COLOR);
        f.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(71, 85, 105), 1, true),
                new EmptyBorder(12, 15, 12, 15)));
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        return f;
    }

    private JLabel makeFieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Inter", Font.BOLD, 10));
        l.setForeground(TEXT_DIM);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private JButton createPrimaryBtn(String text) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed())
                    g2.setColor(ACCENT_COLOR.darker());
                else if (getModel().isRollover())
                    g2.setColor(ACCENT_COLOR.brighter());
                else
                    g2.setColor(ACCENT_COLOR);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Inter", Font.BOLD, 14));
        btn.setContentAreaFilled(false);
        btn.setBorder(new EmptyBorder(15, 0, 15, 0));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        btn.setAlignmentX(CENTER_ALIGNMENT);
        return btn;
    }

    // --- LOGIC (Giữ nguyên từ code gốc của bạn) ---

    private void attemptConnect() {
        String wsUrl = urlField.getText().trim();
        String adminName = adminNameField.getText().trim();

        if (wsUrl.isEmpty() || adminName.isEmpty()) {
            showStatus("Vui lòng không để trống thông tin!", true);
            return;
        }
        if (!wsUrl.startsWith("ws://") && !wsUrl.startsWith("wss://")) {
            showStatus("URL không hợp lệ (ws:// hoặc wss://)", true);
            return;
        }

        connectBtn.setEnabled(false);
        showStatus("Đang thiết lập kết nối...", false);

        new Thread(() -> {
            try {
                AdminClient adminClient = AdminClient.create(wsUrl);
                CountDownLatch latch = new CountDownLatch(1);
                AtomicReference<Message> ref = new AtomicReference<>();

                adminClient.setMessageHandler(msg -> {
                    ref.set(msg);
                    latch.countDown();
                });

                boolean connected = adminClient.connectBlocking(8, TimeUnit.SECONDS);
                if (!connected) {
                    updateUIStatus("Không thể kết nối tới server!", true);
                    return;
                }

                adminClient
                        .sendMessage(MessageUtil.create(MessageType.LOGIN, adminName, UserRole.ADMIN, null, adminName));

                boolean got = latch.await(5, TimeUnit.SECONDS);
                Message response = ref.get();

                if (!got || response == null) {
                    updateUIStatus("Server không phản hồi!", true);
                    adminClient.close();
                    return;
                }

                if (response.getType() == MessageType.LOGIN_ERROR) {
                    updateUIStatus(MessageUtil.getDataAsString(response), true);
                    adminClient.close();
                    return;
                }

                SwingUtilities.invokeLater(() -> {
                    new AdminDashboard(adminClient, adminName).setVisible(true);
                    dispose();
                });

            } catch (Exception ex) {
                updateUIStatus("Lỗi hệ thống: " + ex.getMessage(), true);
            }
        }, "admin-login").start();
    }

    private void updateUIStatus(String text, boolean isError) {
        SwingUtilities.invokeLater(() -> {
            showStatus(text, isError);
            connectBtn.setEnabled(true);
        });
    }

    private void showStatus(String text, boolean err) {
        statusLabel.setText(text);
        statusLabel.setForeground(err ? new Color(251, 113, 133) : new Color(52, 211, 153));
    }
}