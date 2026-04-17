// package com.multichat.admin;

// import com.multichat.common.*;

// import javax.swing.*;
// import javax.swing.border.*;
// import javax.swing.table.*;
// import java.awt.*;
// import java.awt.event.*;
// import java.text.SimpleDateFormat;
// import java.util.*;
// import java.util.List;

// /**
//  * Admin Dashboard realtime – WebSocket version.
//  * Nhận ADMIN_UPDATE từ server → cập nhật UI ngay lập tức (SwingUtilities.invokeLater).
//  */
// public class AdminDashboard extends JFrame {

//     private static final Color BG_DARK    = new Color(15, 16, 28);
//     private static final Color BG_PANEL   = new Color(22, 24, 40);
//     private static final Color BG_CARD    = new Color(30, 32, 55);
//     private static final Color ACCENT     = new Color(0, 132, 255);
//     private static final Color ACCENT_RED = new Color(220, 50, 50);
//     private static final Color ACCENT_GRN = new Color(40, 180, 100);
//     private static final Color TEXT_MAIN  = new Color(220, 225, 240);
//     private static final Color TEXT_DIM   = new Color(130, 140, 170);

//     private final JLabel statUsersLabel;
//     private final JLabel statRoomsLabel;
//     private final JLabel lastUpdateLabel;

//     private final DefaultTableModel roomTableModel;
//     private final JTable            roomTable;
//     private final DefaultTableModel userTableModel;
//     private final JTable            userTable;
//     private final JTextArea         logArea;

//     private final AdminClient  client;
//     private final String       adminName;
//     private       List<RoomInfo> currentRooms = new ArrayList<>();
//     private       List<String>   currentUsers = new ArrayList<>();

//     public AdminDashboard(AdminClient client, String adminName) {
//         this.client    = client;
//         this.adminName = adminName;

//         setTitle("MultiChat Admin – " + adminName);
//         setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
//         setMinimumSize(new Dimension(1000, 650));
//         setExtendedState(JFrame.MAXIMIZED_BOTH); // Full màn hình desktop
//         getContentPane().setBackground(BG_DARK);

//         statUsersLabel  = makeStatNum("0");
//         statRoomsLabel  = makeStatNum("0");
//         lastUpdateLabel = new JLabel("Chờ dữ liệu...");
//         lastUpdateLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
//         lastUpdateLabel.setForeground(TEXT_DIM);

//         roomTableModel = new DefaultTableModel(
//                 new String[]{"ID Phòng", "Tên phòng", "Người tạo", "Thành viên"}, 0) {
//             @Override public boolean isCellEditable(int r, int c) { return false; }
//         };
//         roomTable = buildTable(roomTableModel);
//         roomTable.getSelectionModel().addListSelectionListener(e -> {
//             if (!e.getValueIsAdjusting()) onRoomSelected();
//         });

//         userTableModel = new DefaultTableModel(new String[]{"Username", "Trạng thái"}, 0) {
//             @Override public boolean isCellEditable(int r, int c) { return false; }
//         };
//         userTable = buildTable(userTableModel);

//         logArea = new JTextArea(5, 0);
//         logArea.setEditable(false);
//         logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
//         logArea.setBackground(new Color(10, 12, 22));
//         logArea.setForeground(new Color(150, 200, 150));
//         logArea.setBorder(new EmptyBorder(6, 10, 6, 10));

//         setLayout(new BorderLayout());
//         add(buildHeader(),   BorderLayout.NORTH);
//         add(buildMain(),     BorderLayout.CENTER);
//         add(buildLog(),      BorderLayout.SOUTH);

//         // Đăng ký handler – mọi cập nhật từ server đều qua đây
//         client.setMessageHandler(msg -> SwingUtilities.invokeLater(() -> handleMsg(msg)));
//         client.setDisconnectHandler(() -> SwingUtilities.invokeLater(this::onDisconnect));

//         addWindowListener(new WindowAdapter() {
//             @Override public void windowClosing(WindowEvent e) { confirmExit(); }
//         });

//         log("Dashboard sẵn sàng. Admin: " + adminName);
//     }

//     // ── Build Layout ──────────────────────────────────────

//     private JPanel buildHeader() {
//         JPanel h = new JPanel(new BorderLayout(16, 0));
//         h.setBackground(BG_PANEL);
//         h.setBorder(new EmptyBorder(14, 20, 14, 20));

//         JLabel logo = new JLabel("⚙ MultiChat Admin");
//         logo.setFont(new Font("Segoe UI", Font.BOLD, 20));
//         logo.setForeground(Color.WHITE);

//         JPanel stats = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
//         stats.setOpaque(false);
//         stats.add(makeStatCard("👤 Online", statUsersLabel));
//         stats.add(makeStatCard("🏠 Phòng",  statRoomsLabel));

//         JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
//         right.setOpaque(false);
//         right.add(lastUpdateLabel);

//         JButton createRoom = makeBtn("＋ Tạo phòng", ACCENT_GRN);
//         createRoom.addActionListener(e -> doCreateRoom());
//         right.add(createRoom);

//         JButton exitBtn = makeBtn("Thoát", ACCENT_RED);
//         exitBtn.addActionListener(e -> confirmExit());
//         right.add(exitBtn);

//         JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
//         left.setOpaque(false);
//         left.add(logo);
//         left.add(new JLabel("  👤 " + adminName) {{
//             setFont(new Font("Segoe UI", Font.PLAIN, 13));
//             setForeground(TEXT_DIM);
//         }});

//         h.add(left,  BorderLayout.WEST);
//         h.add(stats, BorderLayout.CENTER);
//         h.add(right, BorderLayout.EAST);
//         return h;
//     }

//     private JPanel buildMain() {
//         // Left: room panel
//         JPanel roomPanel = new JPanel(new BorderLayout(0, 8));
//         roomPanel.setBackground(BG_PANEL);
//         roomPanel.setBorder(new EmptyBorder(12, 12, 12, 6));

//         JScrollPane rs = new JScrollPane(roomTable);
//         styleScroll(rs);

//         JPanel roomBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
//         roomBtns.setOpaque(false);
//         JButton delRoom = makeBtn("🗑 Xóa phòng", ACCENT_RED);
//         delRoom.addActionListener(e -> doDeleteRoom());
//         roomBtns.add(delRoom);

//         roomPanel.add(secHeader("🏠 Danh sách phòng"), BorderLayout.NORTH);
//         roomPanel.add(rs,       BorderLayout.CENTER);
//         roomPanel.add(roomBtns, BorderLayout.SOUTH);

//         // Right: user panel
//         JPanel userPanel = new JPanel(new BorderLayout(0, 8));
//         userPanel.setBackground(BG_PANEL);
//         userPanel.setBorder(new EmptyBorder(12, 6, 12, 12));

//         JScrollPane us = new JScrollPane(userTable);
//         styleScroll(us);

//         JPanel userBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
//         userBtns.setOpaque(false);
//         JButton kickRoom   = makeBtn("⛔ Kick khỏi phòng",    ACCENT_RED);
//         JButton kickSystem = makeBtn("🚫 Kick khỏi hệ thống", new Color(160, 30, 30));
//         kickRoom.addActionListener(e ->   doKick(true));
//         kickSystem.addActionListener(e -> doKick(false));
//         userBtns.add(kickRoom);
//         userBtns.add(kickSystem);

//         userPanel.add(secHeader("👥 Người dùng"), BorderLayout.NORTH);
//         userPanel.add(us,       BorderLayout.CENTER);
//         userPanel.add(userBtns, BorderLayout.SOUTH);

//         JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, roomPanel, userPanel);
//         split.setDividerLocation(550);
//         split.setDividerSize(4);
//         split.setBorder(null);

//         JPanel wrap = new JPanel(new BorderLayout());
//         wrap.setBackground(BG_DARK);
//         wrap.add(split);
//         return wrap;
//     }

//     private JPanel buildLog() {
//         JPanel p = new JPanel(new BorderLayout());
//         p.setBackground(BG_PANEL);
//         p.setBorder(new CompoundBorder(
//                 new MatteBorder(1, 0, 0, 0, new Color(40, 45, 70)),
//                 new EmptyBorder(4, 12, 4, 12)));
//         p.setPreferredSize(new Dimension(0, 130));

//         JLabel hdr = new JLabel("📋 Activity Log");
//         hdr.setFont(new Font("Segoe UI", Font.BOLD, 12));
//         hdr.setForeground(TEXT_DIM);
//         hdr.setBorder(new EmptyBorder(4, 0, 4, 0));

//         p.add(hdr, BorderLayout.NORTH);
//         p.add(new JScrollPane(logArea), BorderLayout.CENTER);
//         return p;
//     }

//     // ── Message Handler ───────────────────────────────────

//     private void handleMsg(Message msg) {
//         switch (msg.getType()) {
//             case ADMIN_UPDATE:
//                 updateDashboard(MessageUtil.getDataAs(msg, AdminUpdateData.class));
//                 break;
//             case SERVER_MESSAGE:
//                 log("SERVER: " + MessageUtil.getDataAsString(msg));
//                 break;
//             case ERROR:
//                 JOptionPane.showMessageDialog(this, MessageUtil.getDataAsString(msg),
//                         "Lỗi", JOptionPane.ERROR_MESSAGE);
//                 break;
//             default: break;
//         }
//     }

//     /** Cập nhật toàn bộ dashboard từ AdminUpdateData mới nhất */
//     private void updateDashboard(AdminUpdateData data) {
//         if (data == null) return;
//         currentRooms = data.getRooms();
//         currentUsers = data.getOnlineUsers();

//         statUsersLabel.setText(String.valueOf(data.getTotalClients()));
//         statRoomsLabel.setText(String.valueOf(data.getRooms().size()));
//         lastUpdateLabel.setText("Cập nhật: " + new SimpleDateFormat("HH:mm:ss").format(new Date(data.getTimestamp())));

//         // Lưu selection hiện tại
//         String selRoomId = getSelRoomId();

//         roomTableModel.setRowCount(0);
//         for (RoomInfo r : data.getRooms()) {
//             roomTableModel.addRow(new Object[]{r.getRoomId(), r.getRoomName(), r.getCreatedBy(), r.getUserCount() + " người"});
//         }

//         // Khôi phục selection
//         if (selRoomId != null) {
//             for (int i = 0; i < roomTableModel.getRowCount(); i++) {
//                 if (selRoomId.equals(roomTableModel.getValueAt(i, 0))) {
//                     roomTable.setRowSelectionInterval(i, i); break;
//                 }
//             }
//         }
//         onRoomSelected();

//         log(String.format("[UPDATE] %d online, %d phòng", data.getTotalClients(), data.getRooms().size()));
//     }

//     // ── Admin Actions ─────────────────────────────────────

//     private void doCreateRoom() {
//         String name = JOptionPane.showInputDialog(this, "Tên phòng mới:", "Tạo phòng", JOptionPane.PLAIN_MESSAGE);
//         if (name != null && !name.trim().isEmpty()) {
//             client.sendMessage(MessageUtil.create(MessageType.CREATE_ROOM, adminName, UserRole.ADMIN, null, name.trim()));
//             log("[ADMIN] Tạo phòng: " + name.trim());
//         }
//     }

//     private void doDeleteRoom() {
//         int row = roomTable.getSelectedRow();
//         if (row < 0) { JOptionPane.showMessageDialog(this, "Chọn phòng cần xóa!"); return; }

//         String roomId   = (String) roomTableModel.getValueAt(row, 0);
//         String roomName = (String) roomTableModel.getValueAt(row, 1);

//         if (JOptionPane.showConfirmDialog(this, "Xóa phòng \"" + roomName + "\"?",
//                 "Xác nhận", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION) {
//             Message msg = MessageUtil.create(MessageType.DELETE_ROOM, adminName, UserRole.ADMIN, null, null);
//             msg.setRoomId(roomId);
//             client.sendMessage(msg);
//             log("[ADMIN] Xóa phòng: " + roomName);
//         }
//     }

//     private void doKick(boolean fromRoomOnly) {
//         int userRow = userTable.getSelectedRow();
//         if (userRow < 0) { JOptionPane.showMessageDialog(this, "Chọn user cần kick!"); return; }

//         String target = (String) userTableModel.getValueAt(userRow, 0);
//         String roomId = null;

//         if (fromRoomOnly) {
//             int roomRow = roomTable.getSelectedRow();
//             if (roomRow < 0) { JOptionPane.showMessageDialog(this, "Chọn phòng trước!"); return; }
//             roomId = (String) roomTableModel.getValueAt(roomRow, 0);
//         }

//         String action = fromRoomOnly ? "kick khỏi phòng" : "kick khỏi hệ thống";
//         if (JOptionPane.showConfirmDialog(this, "Xác nhận " + action + " user \"" + target + "\"?",
//                 "Xác nhận", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;

//         Message msg = MessageUtil.create(MessageType.KICK_USER, adminName, UserRole.ADMIN, roomId, target);
//         client.sendMessage(msg);
//         log("[ADMIN] " + action + " user: " + target);
//     }

//     private void onRoomSelected() {
//         userTableModel.setRowCount(0);
//         int row = roomTable.getSelectedRow();

//         if (row < 0) {
//             // Không chọn phòng → hiện tất cả user online
//             for (String u : currentUsers) userTableModel.addRow(new Object[]{u, "Online"});
//             return;
//         }

//         String selRoomId = (String) roomTableModel.getValueAt(row, 0);
//         for (RoomInfo r : currentRooms) {
//             if (r.getRoomId().equals(selRoomId)) {
//                 for (String u : r.getUsers()) userTableModel.addRow(new Object[]{u, "Trong phòng"});
//                 return;
//             }
//         }
//     }

//     private String getSelRoomId() {
//         int row = roomTable.getSelectedRow();
//         if (row < 0 || row >= roomTableModel.getRowCount()) return null;
//         return (String) roomTableModel.getValueAt(row, 0);
//     }

//     // ── UI Helpers ────────────────────────────────────────

//     private void log(String text) {
//         logArea.append("[" + new SimpleDateFormat("HH:mm:ss").format(new Date()) + "] " + text + "\n");
//         logArea.setCaretPosition(logArea.getDocument().getLength());
//     }

//     private void onDisconnect() {
//         JOptionPane.showMessageDialog(this, "Mất kết nối!", "Lỗi", JOptionPane.ERROR_MESSAGE);
//         dispose();
//         new AdminLoginFrame().setVisible(true);
//     }

//     private void confirmExit() {
//         if (JOptionPane.showConfirmDialog(this, "Thoát Admin Dashboard?",
//                 "Thoát", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
//             client.close();
//             dispose();
//             System.exit(0);
//         }
//     }

//     private JPanel makeStatCard(String label, JLabel numLabel) {
//         JPanel c = new JPanel();
//         c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
//         c.setBackground(BG_CARD);
//         c.setBorder(new CompoundBorder(
//                 new LineBorder(new Color(50, 55, 90), 1, true),
//                 new EmptyBorder(8, 20, 8, 20)));
//         JLabel lbl = new JLabel(label, SwingConstants.CENTER);
//         lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
//         lbl.setForeground(TEXT_DIM);
//         lbl.setAlignmentX(CENTER_ALIGNMENT);
//         numLabel.setAlignmentX(CENTER_ALIGNMENT);
//         c.add(lbl); c.add(numLabel);
//         return c;
//     }

//     private JLabel makeStatNum(String v) {
//         JLabel l = new JLabel(v, SwingConstants.CENTER);
//         l.setFont(new Font("Segoe UI", Font.BOLD, 28));
//         l.setForeground(ACCENT);
//         return l;
//     }

//     private JTable buildTable(DefaultTableModel model) {
//         JTable t = new JTable(model);
//         t.setBackground(BG_CARD);
//         t.setForeground(TEXT_MAIN);
//         t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
//         t.setRowHeight(32);
//         t.setShowGrid(false);
//         t.setIntercellSpacing(new Dimension(0, 2));
//         t.setSelectionBackground(ACCENT);
//         t.setSelectionForeground(Color.WHITE);
//         t.getTableHeader().setBackground(new Color(25, 27, 48));
//         t.getTableHeader().setForeground(TEXT_DIM);
//         t.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
//         t.setFillsViewportHeight(true);
//         return t;
//     }

//     private void styleScroll(JScrollPane sp) {
//         sp.setBorder(new LineBorder(new Color(45, 50, 80), 1));
//         sp.getViewport().setBackground(BG_CARD);
//     }

//     private JLabel secHeader(String text) {
//         JLabel l = new JLabel(text);
//         l.setFont(new Font("Segoe UI", Font.BOLD, 14));
//         l.setForeground(TEXT_MAIN);
//         l.setBorder(new EmptyBorder(0, 0, 8, 0));
//         return l;
//     }

//     private JButton makeBtn(String text, Color bg) {
//         JButton b = new JButton(text);
//         b.setBackground(bg);
//         b.setForeground(Color.WHITE);
//         b.setFont(new Font("Segoe UI", Font.PLAIN, 12));
//         b.setBorder(new EmptyBorder(7, 14, 7, 14));
//         b.setFocusPainted(false);
//         b.setOpaque(true);
//         b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
//         return b;
//     }
// }

package com.multichat.admin;

import com.multichat.common.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

/**
 * Admin Dashboard - Phiên bản UI Hiện đại (Modern UI Version)
 * Giữ nguyên logic WebSocket, chỉ thay đổi diện mạo.
 */
public class AdminDashboard extends JFrame {

    // Bảng màu hiện đại (Modern Slate/Deep Sea palette)
    private static final Color BG_SIDEBAR = new Color(17, 24, 39); // Darker
    private static final Color BG_MAIN = new Color(31, 41, 55);
    private static final Color CARD_INNER = new Color(55, 65, 81);
    private static final Color ACCENT_RED = new Color(239, 68, 68);
    private static final Color ACCENT_EMERALD = new Color(16, 185, 129);
    private static final Color TEXT_WHITE = new Color(243, 244, 246);
    private static final Color TEXT_GRAY = new Color(156, 163, 175);

    private final JLabel statUsersLabel;
    private final JLabel statRoomsLabel;
    private final JLabel lastUpdateLabel;

    private final DefaultTableModel roomTableModel;
    private final JTable roomTable;
    private final DefaultTableModel userTableModel;
    private final JTable userTable;
    private final DefaultTableModel joinRequestTableModel;
    private final JTable joinRequestTable;
    private final JTextArea logArea;

    private final AdminClient client;
    private final String adminName;
    private List<RoomInfo> currentRooms = new ArrayList<>();
    private List<String> currentUsers = new ArrayList<>();
    private List<JoinRequestInfo> pendingJoinRequests = new ArrayList<>();

    public AdminDashboard(AdminClient client, String adminName) {
        this.client = client;
        this.adminName = adminName;

        // Cấu hình chung
        setTitle("MultiChat Admin Console");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        getContentPane().setBackground(BG_MAIN);

        // Khởi tạo Stats
        statUsersLabel = makeStatNum("0");
        statRoomsLabel = makeStatNum("0");
        lastUpdateLabel = new JLabel("Chờ dữ liệu...");
        lastUpdateLabel.setFont(new Font("Inter", Font.ITALIC, 11));
        lastUpdateLabel.setForeground(TEXT_GRAY);

        // Tables
        roomTableModel = new DefaultTableModel(new String[] { "ID PHÒNG", "TÊN PHÒNG", "LOẠI", "QUẢN TRỊ", "SL" }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        roomTable = buildModernTable(roomTableModel);
        roomTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting())
                onRoomSelected();
        });

        userTableModel = new DefaultTableModel(new String[] { "TÊN NGƯỜI DÙNG", "TRẠNG THÁI" }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        userTable = buildModernTable(userTableModel);

        joinRequestTableModel = new DefaultTableModel(new String[] { "USER", "PHÒNG", "MÃ PHÒNG", "TRẠNG THÁI" }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        joinRequestTable = buildModernTable(joinRequestTableModel);

        // Log Area xịn hơn
        logArea = new JTextArea(5, 0);
        logArea.setEditable(false);
        logArea.setFont(new Font("JetBrains Mono", Font.PLAIN, 12));
        logArea.setBackground(new Color(17, 24, 39));
        logArea.setForeground(new Color(110, 231, 183));
        logArea.setBorder(new EmptyBorder(10, 15, 10, 15));

        // Main Layout
        setLayout(new BorderLayout());
        add(buildModernHeader(), BorderLayout.NORTH);
        add(buildModernMain(), BorderLayout.CENTER);
        add(buildModernLog(), BorderLayout.SOUTH);

        // Logic (Giữ nguyên)
        client.setMessageHandler(msg -> SwingUtilities.invokeLater(() -> handleMsg(msg)));
        client.setDisconnectHandler(() -> SwingUtilities.invokeLater(this::onDisconnect));

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                confirmExit();
            }
        });
    }

    private JPanel buildModernHeader() {
        JPanel h = new JPanel(new BorderLayout(20, 0));
        h.setBackground(BG_SIDEBAR);
        h.setBorder(new EmptyBorder(15, 25, 15, 25));

        // Brand
        JLabel logo = new JLabel("WEBTOP ADMIN");
        logo.setFont(new Font("Inter", Font.BOLD, 22));
        logo.setForeground(TEXT_WHITE);

        // Stats Panel (Center)
        JPanel statsContainer = new JPanel(new FlowLayout(FlowLayout.CENTER, 25, 0));
        statsContainer.setOpaque(false);
        statsContainer.add(makeStatCard("USERS ONLINE", statUsersLabel));
        statsContainer.add(makeStatCard("ACTIVE ROOMS", statRoomsLabel));

        // Right Actions
        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightActions.setOpaque(false);

        JButton createRoom = makeModernBtn("＋ Tạo phòng", ACCENT_EMERALD);
        createRoom.addActionListener(e -> doCreateRoom());

        JButton logout = makeModernBtn("Đăng xuất", ACCENT_RED);
        logout.addActionListener(e -> confirmExit());

        rightActions.add(lastUpdateLabel);
        rightActions.add(createRoom);
        rightActions.add(logout);

        h.add(logo, BorderLayout.WEST);
        h.add(statsContainer, BorderLayout.CENTER);
        h.add(rightActions, BorderLayout.EAST);
        return h;
    }

    private JPanel buildModernMain() {
        // Room Panel
        JPanel left = new JPanel(new BorderLayout(0, 15));
        left.setBackground(BG_MAIN);
        left.setBorder(new EmptyBorder(20, 25, 20, 10));

        JPanel roomActionWrapper = new JPanel(new BorderLayout());
        roomActionWrapper.setOpaque(false);
        roomActionWrapper.add(secHeader("🏠 Quản lý phòng"), BorderLayout.WEST);

        JButton delBtn = makeModernBtn("🗑 Xóa phòng", ACCENT_RED);
        delBtn.addActionListener(e -> doDeleteRoom());
        roomActionWrapper.add(delBtn, BorderLayout.EAST);

        left.add(roomActionWrapper, BorderLayout.NORTH);
        left.add(new JScrollPane(roomTable) {
            {
                setBorder(new LineBorder(CARD_INNER, 1));
                getViewport().setBackground(BG_SIDEBAR);
            }
        }, BorderLayout.CENTER);

        // User Panel
        JPanel right = new JPanel(new BorderLayout(0, 15));
        right.setBackground(BG_MAIN);
        right.setBorder(new EmptyBorder(20, 10, 20, 25));

        JPanel userActionWrapper = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        userActionWrapper.setOpaque(false);
        JButton kickR = makeModernBtn("Kick Phòng", new Color(245, 158, 11));
        JButton kickS = makeModernBtn("Banned", ACCENT_RED);
        kickR.addActionListener(e -> doKick(true));
        kickS.addActionListener(e -> doKick(false));
        userActionWrapper.add(kickR);
        userActionWrapper.add(kickS);

        JPanel userHeader = new JPanel(new BorderLayout());
        userHeader.setOpaque(false);
        userHeader.add(secHeader("👥 Danh sách thành viên"), BorderLayout.WEST);
        userHeader.add(userActionWrapper, BorderLayout.EAST);

        right.add(userHeader, BorderLayout.NORTH);

        JPanel rightContent = new JPanel(new GridLayout(2, 1, 0, 15));
        rightContent.setOpaque(false);
        rightContent.add(new JScrollPane(userTable) {
            {
                setBorder(new LineBorder(CARD_INNER, 1));
                getViewport().setBackground(BG_SIDEBAR);
            }
        });
        rightContent.add(buildJoinRequestPanel());
        right.add(rightContent, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setDividerLocation(600);
        split.setDividerSize(2);
        split.setBorder(null);
        split.setOpaque(false);

        return new JPanel(new BorderLayout()) {
            {
                add(split);
                setOpaque(false);
            }
        };
    }

    private JPanel buildJoinRequestPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(secHeader("⏳ Yêu cầu vào phòng"), BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton approveBtn = makeModernBtn("Duyệt", ACCENT_EMERALD);
        JButton rejectBtn = makeModernBtn("Từ chối", ACCENT_RED);
        approveBtn.addActionListener(e -> handleJoinRequest(true));
        rejectBtn.addActionListener(e -> handleJoinRequest(false));
        actions.add(approveBtn);
        actions.add(rejectBtn);
        header.add(actions, BorderLayout.EAST);

        panel.add(header, BorderLayout.NORTH);
        panel.add(new JScrollPane(joinRequestTable) {
            {
                setBorder(new LineBorder(CARD_INNER, 1));
                getViewport().setBackground(BG_SIDEBAR);
            }
        }, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildModernLog() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BG_SIDEBAR);
        p.setPreferredSize(new Dimension(0, 160));
        p.setBorder(new CompoundBorder(
                new MatteBorder(2, 0, 0, 0, CARD_INNER),
                new EmptyBorder(10, 25, 10, 25)));

        JLabel logTitle = new JLabel("CONSOLE OUTPUT");
        logTitle.setFont(new Font("Inter", Font.BOLD, 11));
        logTitle.setForeground(TEXT_GRAY);
        logTitle.setBorder(new EmptyBorder(0, 0, 5, 0));

        JScrollPane scroller = new JScrollPane(logArea);
        scroller.setBorder(null);

        p.add(logTitle, BorderLayout.NORTH);
        p.add(scroller, BorderLayout.CENTER);
        return p;
    }

    // --- UI FACTORIES ---

    private JTable buildModernTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setBackground(BG_SIDEBAR);
        t.setForeground(TEXT_WHITE);
        t.setFont(new Font("Inter", Font.PLAIN, 14));
        t.setRowHeight(45); // Row cao hơn cho thoáng
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setSelectionBackground(new Color(59, 130, 246, 100));
        t.setSelectionForeground(Color.WHITE);

        // Header
        JTableHeader header = t.getTableHeader();
        header.setBackground(BG_SIDEBAR);
        header.setForeground(TEXT_GRAY);
        header.setFont(new Font("Inter", Font.BOLD, 12));
        header.setPreferredSize(new Dimension(0, 40));
        ((DefaultTableCellRenderer) header.getDefaultRenderer()).setHorizontalAlignment(JLabel.LEFT);

        // Padding cho Cell
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                ((JLabel) c).setBorder(new EmptyBorder(0, 15, 0, 15));
                return c;
            }
        };
        t.setDefaultRenderer(Object.class, renderer);

        return t;
    }

    private JButton makeModernBtn(String text, Color bg) {
        JButton b = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isPressed())
                    g2.setColor(bg.darker());
                else if (getModel().isRollover())
                    g2.setColor(bg.brighter());
                else
                    g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Inter", Font.BOLD, 12));
        b.setContentAreaFilled(false);
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JPanel makeStatCard(String title, JLabel valueLabel) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(false);

        JLabel t = new JLabel(title);
        t.setFont(new Font("Inter", Font.BOLD, 10));
        t.setForeground(TEXT_GRAY);
        t.setAlignmentX(CENTER_ALIGNMENT);

        valueLabel.setAlignmentX(CENTER_ALIGNMENT);

        card.add(t);
        card.add(Box.createVerticalStrut(2));
        card.add(valueLabel);
        return card;
    }

    private JLabel makeStatNum(String val) {
        JLabel l = new JLabel(val);
        l.setFont(new Font("Inter", Font.BOLD, 24));
        l.setForeground(TEXT_WHITE);
        return l;
    }

    private JLabel secHeader(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Inter", Font.BOLD, 18));
        l.setForeground(TEXT_WHITE);
        return l;
    }

    // --- LOGIC METHODS (Giữ nguyên từ code gốc của bạn) ---

    private void handleMsg(Message msg) {
        switch (msg.getType()) {
            case ADMIN_UPDATE:
                updateDashboard(MessageUtil.getDataAs(msg, AdminUpdateData.class));
                break;
            case SERVER_MESSAGE:
                log("SERVER: " + MessageUtil.getDataAsString(msg));
                break;
            case ERROR:
                JOptionPane.showMessageDialog(this, MessageUtil.getDataAsString(msg), "Lỗi", JOptionPane.ERROR_MESSAGE);
                break;
            default:
                break;
        }
    }

    private void updateDashboard(AdminUpdateData data) {
        if (data == null)
            return;
        currentRooms = data.getRooms();
        currentUsers = data.getOnlineUsers();
        pendingJoinRequests = (data.getPendingJoinRequests() != null) ? data.getPendingJoinRequests() : new ArrayList<>();
        statUsersLabel.setText(String.valueOf(data.getTotalClients()));
        statRoomsLabel.setText(String.valueOf(data.getRooms().size()));
        lastUpdateLabel
                .setText("Đã đồng bộ: " + new SimpleDateFormat("HH:mm:ss").format(new Date(data.getTimestamp())));
        String selRoomId = getSelRoomId();
        roomTableModel.setRowCount(0);
        for (RoomInfo r : data.getRooms()) {
            roomTableModel.addRow(new Object[] {
                    r.getRoomId(),
                    r.getRoomName(),
                    getRoomAccessLabel(r.getAccessType()),
                    r.getCreatedBy(),
                    r.getUserCount()
            });
        }
        if (selRoomId != null) {
            for (int i = 0; i < roomTableModel.getRowCount(); i++) {
                if (selRoomId.equals(roomTableModel.getValueAt(i, 0))) {
                    roomTable.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }
        joinRequestTableModel.setRowCount(0);
        for (JoinRequestInfo request : pendingJoinRequests) {
            joinRequestTableModel.addRow(new Object[] {
                    request.getUsername(),
                    request.getRoomName(),
                    request.getRoomId(),
                    "Chờ duyệt"
            });
        }
        onRoomSelected();
        log(String.format("[HỆ THỐNG] Cập nhật: %d user, %d phòng, %d yêu cầu chờ",
                data.getTotalClients(), data.getRooms().size(), pendingJoinRequests.size()));
    }

    private void doCreateRoom() {
        String name = JOptionPane.showInputDialog(this, "Nhập tên phòng chat mới:", "Tạo phòng",
                JOptionPane.QUESTION_MESSAGE);
        if (name == null || name.trim().isEmpty()) {
            return;
        }

        Object[] options = { "Bấm vào là vào luôn", "Nhập mã phòng mới được vào", "Nhập mã phòng và chờ admin duyệt" };
        int choice = JOptionPane.showOptionDialog(this,
                "Chọn kiểu phòng cho \"" + name.trim() + "\"",
                "Kiểu phòng",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]);
        if (choice < 0) {
            return;
        }

        RoomAccessType accessType;
        if (choice == 1) {
            accessType = RoomAccessType.CODE_REQUIRED;
        } else if (choice == 2) {
            accessType = RoomAccessType.CODE_REQUIRED_APPROVAL;
        } else {
            accessType = RoomAccessType.DIRECT;
        }
        client.sendMessage(MessageUtil.create(MessageType.CREATE_ROOM, adminName, UserRole.ADMIN, null,
                new CreateRoomData(name.trim(), accessType)));
        log("[ADMIN] Tạo phòng: " + name.trim() + " (" + accessType + ")");
    }

    private void doDeleteRoom() {
        int row = roomTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một phòng!");
            return;
        }
        String roomId = (String) roomTableModel.getValueAt(row, 0);
        String roomName = (String) roomTableModel.getValueAt(row, 1);
        if (JOptionPane.showConfirmDialog(this, "Bạn có chắc muốn xóa phòng [" + roomName + "]?", "Xác nhận",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            Message msg = MessageUtil.create(MessageType.DELETE_ROOM, adminName, UserRole.ADMIN, null, null);
            msg.setRoomId(roomId);
            client.sendMessage(msg);
        }
    }

    private void doKick(boolean fromRoomOnly) {
        int userRow = userTable.getSelectedRow();
        if (userRow < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn thành viên!");
            return;
        }
        String target = (String) userTableModel.getValueAt(userRow, 0);
        String roomId = null;
        if (fromRoomOnly) {
            int roomRow = roomTable.getSelectedRow();
            if (roomRow < 0) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn phòng cụ thể!");
                return;
            }
            roomId = (String) roomTableModel.getValueAt(roomRow, 0);
        }
        String msgTxt = fromRoomOnly ? "Trục xuất khỏi phòng?" : "Khóa tài khoản hệ thống?";
        if (JOptionPane.showConfirmDialog(this, msgTxt + " [" + target + "]", "Cảnh báo",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            client.sendMessage(MessageUtil.create(MessageType.KICK_USER, adminName, UserRole.ADMIN, roomId, target));
        }
    }

    private void onRoomSelected() {
        userTableModel.setRowCount(0);
        int row = roomTable.getSelectedRow();
        if (row < 0) {
            for (String u : currentUsers)
                userTableModel.addRow(new Object[] { u, "Đang Online" });
            return;
        }
        String selRoomId = (String) roomTableModel.getValueAt(row, 0);
        for (RoomInfo r : currentRooms) {
            if (r.getRoomId().equals(selRoomId)) {
                for (String u : r.getUsers())
                    userTableModel.addRow(new Object[] { u, "Trong phòng" });
                return;
            }
        }
    }

    private void handleJoinRequest(boolean approve) {
        int row = joinRequestTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một yêu cầu vào phòng!");
            return;
        }

        JoinRequestInfo request = pendingJoinRequests.get(row);
        MessageType actionType = approve ? MessageType.APPROVE_JOIN_REQUEST : MessageType.REJECT_JOIN_REQUEST;
        client.sendMessage(MessageUtil.create(actionType, adminName, UserRole.ADMIN, request.getRoomId(), request));
        log("[ADMIN] " + (approve ? "Duyệt" : "Từ chối") + " yêu cầu của " + request.getUsername()
                + " vào phòng " + request.getRoomName());
    }

    private String getSelRoomId() {
        int row = roomTable.getSelectedRow();
        if (row < 0 || row >= roomTableModel.getRowCount())
            return null;
        return (String) roomTableModel.getValueAt(row, 0);
    }

    private String getRoomAccessLabel(RoomAccessType accessType) {
        if (accessType == RoomAccessType.CODE_REQUIRED) {
            return "Nhập mã";
        }
        if (accessType == RoomAccessType.CODE_REQUIRED_APPROVAL) {
            return "Mã + duyệt";
        }
        return "Vào ngay";
    }

    private void log(String text) {
        logArea.append("[" + new SimpleDateFormat("HH:mm:ss").format(new Date()) + "] " + text + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private void onDisconnect() {
        JOptionPane.showMessageDialog(this, "Mất kết nối tới Server!", "Lỗi", JOptionPane.ERROR_MESSAGE);
        dispose();
    }

    private void confirmExit() {
        if (JOptionPane.showConfirmDialog(this, "Xác nhận đóng bảng điều khiển?", "Thoát Admin",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            client.close();
            dispose();
            System.exit(0);
        }
    }
}