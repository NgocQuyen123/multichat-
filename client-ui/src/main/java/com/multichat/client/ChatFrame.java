// package com.multichat.client;

// import com.multichat.client.ui.RoomCellRenderer;
// import com.multichat.common.*;

// import javax.swing.*;
// import javax.swing.border.*;
// import java.awt.*;
// import java.awt.event.*;
// import java.io.File;
// import java.nio.file.Files;
// import java.util.*;
// import java.util.Base64;
// import java.util.List;

// /**
//  * Cửa sổ chat chính – WebSocket version.
//  * UI giữ nguyên, chỉ thay đổi cách xử lý message (dùng MessageUtil thay ObjectStream).
//  */
// public class ChatFrame extends JFrame {

//     // ── Colors ────────────────────────────────────────────
//     private static final Color BG_SIDEBAR = new Color(30, 30, 47);
//     private static final Color BG_HEADER  = new Color(24, 24, 38);
//     private static final Color BG_CHAT    = new Color(245, 245, 250);
//     private static final Color ACCENT     = new Color(0, 132, 255);
//     private static final Color TEXT_SIDE  = new Color(200, 200, 220);

//     // ── Components ────────────────────────────────────────
//     private final JPanel     chatPanel;
//     private final JScrollPane chatScroll;
//     private final JTextField  inputField;
//     private final DefaultListModel<RoomInfo> roomListModel;
//     private final JList<RoomInfo>            roomList;
//     private final JLabel     statusLabel;

//     // ── State ─────────────────────────────────────────────
//     private final ChatClient            client;
//     private final String                username;
//     private       String                currentRoomId;
//     private final Map<String, MessageBubble> bubbleMap = new LinkedHashMap<>();

//     // ══════════════════════════════════════════════════════

//     public ChatFrame(ChatClient client, String username, List<RoomInfo> initialRooms) {
//         this.client   = client;
//         this.username = username;

//         setTitle("MultiChat – " + username);
//         setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
//         setMinimumSize(new Dimension(900, 600));
//         setExtendedState(JFrame.MAXIMIZED_BOTH); // Mở full màn hình desktop

//         chatPanel = new JPanel();
//         chatPanel.setLayout(new BoxLayout(chatPanel, BoxLayout.Y_AXIS));
//         chatPanel.setBackground(BG_CHAT);
//         chatPanel.setBorder(new EmptyBorder(10, 6, 10, 6));

//         chatScroll = new JScrollPane(chatPanel);
//         chatScroll.setBorder(null);
//         chatScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
//         chatScroll.getVerticalScrollBar().setUnitIncrement(16);

//         roomListModel = new DefaultListModel<>();
//         if (initialRooms != null) initialRooms.forEach(roomListModel::addElement);

//         roomList = new JList<>(roomListModel);
//         roomList.setBackground(BG_SIDEBAR);
//         roomList.setForeground(TEXT_SIDE);
//         roomList.setSelectionBackground(ACCENT);
//         roomList.setSelectionForeground(Color.WHITE);
//         roomList.setCellRenderer(new RoomCellRenderer());
//         roomList.setFixedCellHeight(48);

//         inputField = new JTextField();
//         inputField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
//         inputField.setBorder(new CompoundBorder(
//                 new LineBorder(new Color(210, 210, 220), 1, true),
//                 new EmptyBorder(8, 12, 8, 12)));

//         statusLabel = new JLabel("Chưa vào phòng nào", SwingConstants.RIGHT);
//         statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
//         statusLabel.setForeground(new Color(150, 160, 200));

//         setLayout(new BorderLayout());
//         add(buildHeader(),  BorderLayout.NORTH);
//         add(buildSidebar(), BorderLayout.WEST);
//         add(buildChat(),    BorderLayout.CENTER);

//         attachListeners();
//         registerHandler();

//         addWindowListener(new WindowAdapter() {
//             @Override public void windowClosing(WindowEvent e) { confirmExit(); }
//         });
//     }

//     // ── Build Layout ──────────────────────────────────────

//     private JPanel buildHeader() {
//         JPanel h = new JPanel(new BorderLayout(12, 0));
//         h.setBackground(BG_HEADER);
//         h.setBorder(new EmptyBorder(12, 16, 12, 16));

//         JLabel logo = new JLabel("💬 MultiChat");
//         logo.setFont(new Font("Segoe UI", Font.BOLD, 16));
//         logo.setForeground(Color.WHITE);

//         JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
//         right.setOpaque(false);

//         JLabel userLbl = new JLabel("👤 " + username);
//         userLbl.setForeground(new Color(180, 190, 220));
//         userLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));

//         JButton exitBtn = makeBtn("Thoát", new Color(200, 60, 60));
//         exitBtn.addActionListener(e -> confirmExit());

//         right.add(userLbl);
//         right.add(exitBtn);
//         h.add(logo,  BorderLayout.WEST);
//         h.add(right, BorderLayout.EAST);
//         return h;
//     }

//     private JPanel buildSidebar() {
//         JPanel side = new JPanel(new BorderLayout());
//         side.setBackground(BG_SIDEBAR);
//         side.setPreferredSize(new Dimension(260, 0));

//         JLabel title = new JLabel("  Phòng Chat");
//         title.setFont(new Font("Segoe UI", Font.BOLD, 13));
//         title.setForeground(new Color(130, 140, 180));
//         title.setBorder(new EmptyBorder(12, 8, 8, 8));

//         JScrollPane rs = new JScrollPane(roomList);
//         rs.setBorder(null);
//         rs.setBackground(BG_SIDEBAR);

//         JPanel btns = new JPanel(new GridLayout(2, 1, 0, 4));
//         btns.setBackground(BG_SIDEBAR);
//         btns.setBorder(new EmptyBorder(8, 8, 12, 8));

//         JButton createBtn = makeBtn("＋ Tạo phòng", ACCENT);
//         JButton leaveBtn  = makeBtn("← Rời phòng", new Color(80, 80, 110));
//         createBtn.addActionListener(e -> showCreateRoom());
//         leaveBtn.addActionListener(e -> leaveRoom());

//         btns.add(createBtn);
//         btns.add(leaveBtn);

//         side.add(title, BorderLayout.NORTH);
//         side.add(rs,    BorderLayout.CENTER);
//         side.add(btns,  BorderLayout.SOUTH);
//         return side;
//     }

//     private JPanel buildChat() {
//         JPanel area = new JPanel(new BorderLayout());
//         area.setBackground(BG_CHAT);

//         JPanel statusBar = new JPanel(new BorderLayout());
//         statusBar.setBackground(new Color(235, 237, 245));
//         statusBar.setBorder(new EmptyBorder(6, 16, 6, 16));
//         statusBar.add(statusLabel, BorderLayout.CENTER);

//         JPanel inputArea = new JPanel(new BorderLayout(8, 0));
//         inputArea.setBackground(Color.WHITE);
//         inputArea.setBorder(new CompoundBorder(
//                 new MatteBorder(1, 0, 0, 0, new Color(210, 210, 220)),
//                 new EmptyBorder(10, 12, 10, 12)));

//         JButton fileBtn = makeBtn("📎", new Color(240, 240, 245));
//         fileBtn.setForeground(new Color(80, 80, 100));
//         fileBtn.setPreferredSize(new Dimension(42, 38));
//         fileBtn.addActionListener(e -> sendFile());

//         JButton sendBtn = makeBtn("Gửi", ACCENT);
//         sendBtn.setPreferredSize(new Dimension(80, 38));
//         sendBtn.addActionListener(e -> sendMessage());

//         inputArea.add(fileBtn,    BorderLayout.WEST);
//         inputArea.add(inputField, BorderLayout.CENTER);
//         inputArea.add(sendBtn,    BorderLayout.EAST);

//         area.add(statusBar,  BorderLayout.NORTH);
//         area.add(chatScroll, BorderLayout.CENTER);
//         area.add(inputArea,  BorderLayout.SOUTH);
//         return area;
//     }

//     // ── Events ────────────────────────────────────────────

//     private void attachListeners() {
//         inputField.addActionListener(e -> sendMessage());
//         roomList.addMouseListener(new MouseAdapter() {
//             @Override public void mouseClicked(MouseEvent e) {
//                 if (e.getClickCount() == 2) {
//                     RoomInfo sel = roomList.getSelectedValue();
//                     if (sel != null) joinRoom(sel.getRoomId());
//                 }
//             }
//         });
//         chatPanel.addMouseListener(new MouseAdapter() {
//             @Override public void mouseClicked(MouseEvent e) {
//                 if (SwingUtilities.isRightMouseButton(e)) showMsgMenu(e);
//             }
//         });
//     }

//     private void registerHandler() {
//         client.setMessageHandler(msg -> SwingUtilities.invokeLater(() -> handleMsg(msg)));
//         client.setDisconnectHandler(() -> SwingUtilities.invokeLater(this::onDisconnect));
//     }

//     // ── Message Handler ───────────────────────────────────

//     private void handleMsg(Message msg) {
//         switch (msg.getType()) {

//             case ROOM_JOINED: {
//                 RoomInfo info = MessageUtil.getDataAs(msg, RoomInfo.class);
//                 currentRoomId = info.getRoomId();
//                 statusLabel.setText("📍 " + info.getRoomName() + " – " + info.getUserCount() + " người");
//                 clearChat();
//                 addSysMsg("Bạn đã vào phòng: " + info.getRoomName());
//                 inputField.requestFocus();
//                 break;
//             }
//             case CHAT: {
//                 String content = MessageUtil.getDataAsString(msg);
//                 boolean mine   = username.equals(msg.getSender());
//                 addBubble(new MessageBubble(msg.getMessageId(), msg.getSender(),
//                         content, msg.getTimestamp(),
//                         mine ? MessageBubble.BubbleType.MINE : MessageBubble.BubbleType.OTHERS));
//                 break;
//             }
//             case SEND_FILE: {
//                 FileData fd  = MessageUtil.getDataAs(msg, FileData.class);
//                 boolean mine = username.equals(msg.getSender());
//                 addBubble(new MessageBubble(msg.getMessageId(), msg.getSender(),
//                         fd, msg.getTimestamp(),
//                         mine ? MessageBubble.BubbleType.MINE : MessageBubble.BubbleType.OTHERS));
//                 break;
//             }
//             case MESSAGE_RECALLED: {
//                 MessageBubble b = bubbleMap.get(MessageUtil.getDataAsString(msg));
//                 if (b != null) b.markAsRecalled();
//                 break;
//             }
//             case SERVER_MESSAGE:
//                 addSysMsg((String) MessageUtil.getDataAsString(msg));
//                 break;

//             case ROOM_LIST_UPDATE:
//                 updateRoomList(MessageUtil.getDataAsRoomList(msg));
//                 break;

//             case ERROR:
//                 JOptionPane.showMessageDialog(this, MessageUtil.getDataAsString(msg), "Lỗi", JOptionPane.WARNING_MESSAGE);
//                 break;

//             default: break;
//         }
//     }

//     // ── Actions ───────────────────────────────────────────

//     private void sendMessage() {
//         String text = inputField.getText().trim();
//         if (text.isEmpty()) return;
//         if (currentRoomId == null) { JOptionPane.showMessageDialog(this, "Vào phòng trước!"); return; }

//         client.sendMessage(MessageUtil.create(MessageType.CHAT, username, UserRole.USER, currentRoomId, text));
//         inputField.setText("");
//     }

//     private void sendFile() {
//         if (currentRoomId == null) { JOptionPane.showMessageDialog(this, "Vào phòng trước!"); return; }

//         JFileChooser chooser = new JFileChooser();
//         if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

//         File file = chooser.getSelectedFile();
//         if (file.length() > 5 * 1024 * 1024) {
//             JOptionPane.showMessageDialog(this, "File tối đa 5MB!", "Quá lớn", JOptionPane.WARNING_MESSAGE);
//             return;
//         }

//         new Thread(() -> {
//             try {
//                 byte[] bytes  = Files.readAllBytes(file.toPath());
//                 String b64    = Base64.getEncoder().encodeToString(bytes);
//                 String type   = isImg(file.getName()) ? "IMAGE" : "FILE";
//                 FileData fd   = new FileData(file.getName(), b64, type);
//                 client.sendMessage(MessageUtil.create(MessageType.SEND_FILE, username, UserRole.USER, currentRoomId, fd));
//             } catch (Exception ex) {
//                 SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Lỗi: " + ex.getMessage()));
//             }
//         }).start();
//     }

//     private void joinRoom(String roomId) {
//         Message msg = MessageUtil.create(MessageType.JOIN_ROOM, username, UserRole.USER, null, null);
//         msg.setRoomId(roomId);
//         client.sendMessage(msg);
//     }

//     private void leaveRoom() {
//         if (currentRoomId == null) return;
//         client.sendMessage(MessageUtil.create(MessageType.LEAVE_ROOM, username, UserRole.USER, currentRoomId, null));
//         currentRoomId = null;
//         statusLabel.setText("Chưa vào phòng nào");
//         clearChat();
//     }

//     private void showCreateRoom() {
//         String name = JOptionPane.showInputDialog(this, "Tên phòng mới:", "Tạo phòng", JOptionPane.PLAIN_MESSAGE);
//         if (name != null && !name.trim().isEmpty()) {
//             client.sendMessage(MessageUtil.create(MessageType.CREATE_ROOM, username, UserRole.USER, null, name.trim()));
//         }
//     }

//     private void showMsgMenu(MouseEvent e) {
//         Component comp = chatPanel.getComponentAt(e.getPoint());
//         MessageBubble bubble = findBubble(comp);
//         if (bubble == null || bubble.isRecalled()) return;

//         JPopupMenu menu = new JPopupMenu();

//         JMenuItem recallItem = new JMenuItem("🚫 Thu hồi tin nhắn");
//         recallItem.addActionListener(ev -> {
//             client.sendMessage(MessageUtil.create(MessageType.RECALL_MESSAGE,
//                     username, UserRole.USER, currentRoomId, bubble.getMessageId()));
//         });
//         menu.add(recallItem);

//         JMenuItem deleteItem = new JMenuItem("🗑 Xóa khỏi màn hình");
//         deleteItem.addActionListener(ev -> {
//             chatPanel.remove(bubble);
//             bubbleMap.remove(bubble.getMessageId());
//             chatPanel.revalidate();
//             chatPanel.repaint();
//         });
//         menu.add(deleteItem);
//         menu.show(chatPanel, e.getX(), e.getY());
//     }

//     // ── UI Helpers ────────────────────────────────────────

//     private void addBubble(MessageBubble b) {
//         bubbleMap.put(b.getMessageId(), b);
//         chatPanel.add(b);
//         chatPanel.add(Box.createVerticalStrut(4));
//         chatPanel.revalidate();
//         SwingUtilities.invokeLater(() -> {
//             JScrollBar bar = chatScroll.getVerticalScrollBar();
//             bar.setValue(bar.getMaximum());
//         });
//     }

//     private void addSysMsg(String text) {
//         MessageBubble b = new MessageBubble(UUID.randomUUID().toString(), "SERVER",
//                 text, System.currentTimeMillis(), MessageBubble.BubbleType.SYSTEM);
//         chatPanel.add(b);
//         chatPanel.add(Box.createVerticalStrut(4));
//         chatPanel.revalidate();
//         chatPanel.repaint();
//     }

//     private void clearChat() {
//         chatPanel.removeAll();
//         bubbleMap.clear();
//         chatPanel.revalidate();
//         chatPanel.repaint();
//     }

//     private void updateRoomList(List<RoomInfo> rooms) {
//         RoomInfo sel = roomList.getSelectedValue();
//         roomListModel.clear();
//         rooms.forEach(roomListModel::addElement);
//         if (sel != null) {
//             for (int i = 0; i < roomListModel.size(); i++) {
//                 if (roomListModel.get(i).getRoomId().equals(sel.getRoomId())) {
//                     roomList.setSelectedIndex(i); break;
//                 }
//             }
//         }
//     }

//     private MessageBubble findBubble(Component comp) {
//         if (comp instanceof MessageBubble) return (MessageBubble) comp;
//         Container parent = (comp != null) ? comp.getParent() : null;
//         while (parent != null) {
//             if (parent instanceof MessageBubble) return (MessageBubble) parent;
//             parent = parent.getParent();
//         }
//         return null;
//     }

//     private void confirmExit() {
//         if (JOptionPane.showConfirmDialog(this, "Thoát?", "Thoát",
//                 JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
//             client.close();
//             dispose();
//             System.exit(0);
//         }
//     }

//     private void onDisconnect() {
//         JOptionPane.showMessageDialog(this, "Mất kết nối!", "Lỗi", JOptionPane.ERROR_MESSAGE);
//         dispose();
//         new LoginFrame().setVisible(true);
//     }

//     private JButton makeBtn(String text, Color bg) {
//         JButton b = new JButton(text);
//         b.setBackground(bg);
//         b.setForeground(Color.WHITE);
//         b.setFont(new Font("Segoe UI", Font.PLAIN, 13));
//         b.setBorder(new EmptyBorder(8, 14, 8, 14));
//         b.setFocusPainted(false);
//         b.setOpaque(true);
//         b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
//         return b;
//     }

//     private boolean isImg(String name) {
//         String l = name.toLowerCase();
//         return l.endsWith(".png")||l.endsWith(".jpg")||l.endsWith(".jpeg")
//                 ||l.endsWith(".gif")||l.endsWith(".bmp")||l.endsWith(".webp");
//     }

// }

package com.multichat.client;

import com.multichat.client.ui.RoomCellRenderer;
import com.multichat.common.*;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.Base64;
import java.util.List;

/**
 * Giao diện Chat Chính - Modern UI Version
 * Tone màu: Slate & Indigo (Dark Mode)
 */
public class ChatFrame extends JFrame {

    // --- Hệ màu Modern Slate/Indigo ---
    private static final Color BG_DARK = new Color(15, 23, 42); // Slate 900 (Nền chính)
    private static final Color BG_SIDEBAR = new Color(30, 41, 59); // Slate 800 (Sidebar)
    private static final Color BG_CHAT = new Color(241, 245, 249); // Slate 50 (Nền chat sáng để dễ đọc)
    private static final Color ACCENT = new Color(79, 70, 229); // Indigo 600
    private static final Color TEXT_WHITE = new Color(248, 250, 252);
    private static final Color TEXT_DIM = new Color(148, 163, 184);

    private final JPanel chatPanel;
    private final JScrollPane chatScroll;
    private final JTextField inputField;
    private final DefaultListModel<RoomInfo> roomListModel;
    private final JList<RoomInfo> roomList;
    private final JLabel statusLabel;
    private final JLabel currentRoomLabel;

    private final ChatClient client;
    private final String username;
    private String currentRoomId;
    private final Map<String, MessageBubble> bubbleMap = new LinkedHashMap<>();

    public ChatFrame(ChatClient client, String username, List<RoomInfo> initialRooms) {
        this.client = client;
        this.username = username;

        setTitle("MultiChat - " + username);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 700));
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        // Khởi tạo Chat Panel
        chatPanel = new JPanel();
        chatPanel.setLayout(new BoxLayout(chatPanel, BoxLayout.Y_AXIS));
        chatPanel.setBackground(BG_CHAT);
        chatPanel.setBorder(new EmptyBorder(20, 25, 20, 25));

        chatScroll = new JScrollPane(chatPanel);
        chatScroll.setBorder(null);
        chatScroll.getVerticalScrollBar().setUnitIncrement(16);
        chatScroll.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));

        roomListModel = new DefaultListModel<>();
        if (initialRooms != null)
            initialRooms.forEach(roomListModel::addElement);

        roomList = new JList<>(roomListModel);
        roomList.setBackground(BG_SIDEBAR);
        roomList.setCellRenderer(new RoomCellRenderer());
        roomList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        roomList.setFixedCellHeight(60); // Cao hơn cho thoáng

        inputField = new JTextField();
        inputField.setFont(new Font("Inter", Font.PLAIN, 14));
        inputField.setBorder(new EmptyBorder(10, 15, 10, 15));

        statusLabel = new JLabel("Chọn một phòng để bắt đầu trò chuyện");
        statusLabel.setFont(new Font("Inter", Font.PLAIN, 12));
        statusLabel.setForeground(TEXT_DIM);

        currentRoomLabel = new JLabel("Chưa có phòng");
        currentRoomLabel.setFont(new Font("Inter", Font.BOLD, 16));
        currentRoomLabel.setForeground(TEXT_WHITE);

        // Build Layout
        setLayout(new BorderLayout());
        add(buildSidebar(), BorderLayout.WEST);
        add(buildMainChatArea(), BorderLayout.CENTER);

        attachListeners();
        registerHandler();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                confirmExit();
            }
        });
    }

    private JPanel buildSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(BG_SIDEBAR);
        side.setPreferredSize(new Dimension(280, 0));
        side.setBorder(new MatteBorder(0, 0, 0, 1, new Color(51, 65, 85)));

        // Header Sidebar
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(20, 20, 15, 20));

        JLabel logo = new JLabel("MULTICHAT");
        logo.setFont(new Font("Inter", Font.BOLD, 18));
        logo.setForeground(TEXT_WHITE);
        header.add(logo, BorderLayout.NORTH);

        JLabel userLabel = new JLabel("● " + username);
        userLabel.setFont(new Font("Inter", Font.BOLD, 13));
        userLabel.setForeground(new Color(52, 211, 153)); // Emerald green
        header.add(userLabel, BorderLayout.SOUTH);

        // List
        JScrollPane rs = new JScrollPane(roomList);
        rs.setBorder(new EmptyBorder(10, 0, 10, 0));
        rs.setOpaque(false);
        rs.getViewport().setOpaque(false);

        // Footer Sidebar
        JPanel footer = new JPanel(new GridLayout(2, 1, 0, 8));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(15, 15, 20, 15));

        JButton createBtn = createModernBtn("＋ Tạo phòng mới", ACCENT);
        JButton exitBtn = createModernBtn("Thoát ứng dụng", new Color(225, 29, 72));

        createBtn.addActionListener(e -> showCreateRoom());
        exitBtn.addActionListener(e -> confirmExit());

        footer.add(createBtn);
        footer.add(exitBtn);

        side.add(header, BorderLayout.NORTH);
        side.add(rs, BorderLayout.CENTER);
        side.add(footer, BorderLayout.SOUTH);
        return side;
    }

    private JPanel buildMainChatArea() {
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(BG_CHAT);

        // Header Chat
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_DARK);
        header.setBorder(new EmptyBorder(15, 25, 15, 25));

        header.add(currentRoomLabel, BorderLayout.WEST);
        header.add(statusLabel, BorderLayout.EAST);

        // Input Area
        JPanel inputWrapper = new JPanel(new BorderLayout(12, 0));
        inputWrapper.setBackground(Color.WHITE);
        inputWrapper.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(226, 232, 240)),
                new EmptyBorder(15, 25, 15, 25)));

        JPanel fieldContainer = new JPanel(new BorderLayout());
        fieldContainer.setBackground(new Color(241, 245, 249));
        fieldContainer.setBorder(new LineBorder(new Color(203, 213, 225), 1, true));

        JButton fileBtn = new JButton("📎");
        fileBtn.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        fileBtn.setBorder(new EmptyBorder(0, 15, 0, 10));
        fileBtn.setContentAreaFilled(false);
        fileBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        fileBtn.addActionListener(e -> sendFile());

        fieldContainer.add(fileBtn, BorderLayout.WEST);
        fieldContainer.add(inputField, BorderLayout.CENTER);

        JButton sendBtn = createModernBtn("Gửi", ACCENT);
        sendBtn.setPreferredSize(new Dimension(100, 42));
        sendBtn.addActionListener(e -> sendMessage());

        inputWrapper.add(fieldContainer, BorderLayout.CENTER);
        inputWrapper.add(sendBtn, BorderLayout.EAST);

        main.add(header, BorderLayout.NORTH);
        main.add(chatScroll, BorderLayout.CENTER);
        main.add(inputWrapper, BorderLayout.SOUTH);
        return main;
    }

    private JButton createModernBtn(String text, Color bg) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Inter", Font.BOLD, 13));
        btn.setContentAreaFilled(false);
        btn.setBorder(new EmptyBorder(10, 15, 10, 15));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // --- Logic Handlers (Giữ nguyên Business Logic) ---

    private void attachListeners() {
        inputField.addActionListener(e -> sendMessage());
        roomList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    RoomInfo sel = roomList.getSelectedValue();
                    if (sel != null)
                        joinRoom(sel);
                }
            }
        });
        chatPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e))
                    showMsgMenu(e);
            }
        });
    }

    private void registerHandler() {
        client.setMessageHandler(msg -> SwingUtilities.invokeLater(() -> handleMsg(msg)));
        client.setDisconnectHandler(() -> SwingUtilities.invokeLater(this::onDisconnect));
    }

    private void handleMsg(Message msg) {
        switch (msg.getType()) {
            case ROOM_JOINED: {
                RoomInfo info = MessageUtil.getDataAs(msg, RoomInfo.class);
                currentRoomId = info.getRoomId();
                currentRoomLabel.setText("# " + info.getRoomName());
                statusLabel.setText(buildRoomStatus(info));
                clearChat();
                addSysMsg("Bạn đã gia nhập kênh này. Chào mừng!");
                inputField.requestFocus();
                break;
            }
            case JOIN_ROOM_PENDING: {
                JoinRequestInfo request = MessageUtil.getDataAs(msg, JoinRequestInfo.class);
                if (request != null) {
                    currentRoomLabel.setText("# " + request.getRoomName());
                    statusLabel.setText("Đang chờ admin duyệt yêu cầu vào phòng");
                    addSysMsg("Đã gửi yêu cầu vào phòng \"" + request.getRoomName() + "\". Vui lòng chờ admin xác nhận.");
                }
                break;
            }
            case CHAT: {
                if (!Objects.equals(msg.getRoomId(), currentRoomId)) {
                    break;
                }
                String content = MessageUtil.getDataAsString(msg);
                boolean mine = username.equals(msg.getSender());
                addBubble(new MessageBubble(msg.getMessageId(), msg.getSender(),
                        content, msg.getTimestamp(),
                        mine ? MessageBubble.BubbleType.MINE : MessageBubble.BubbleType.OTHERS));
                break;
            }
            case SEND_FILE: {
                if (!Objects.equals(msg.getRoomId(), currentRoomId)) {
                    break;
                }
                FileData fd = MessageUtil.getDataAs(msg, FileData.class);
                boolean mine = username.equals(msg.getSender());
                addBubble(new MessageBubble(msg.getMessageId(), msg.getSender(),
                        fd, msg.getTimestamp(),
                        mine ? MessageBubble.BubbleType.MINE : MessageBubble.BubbleType.OTHERS));
                break;
            }
            case MESSAGE_RECALLED: {
                if (!Objects.equals(msg.getRoomId(), currentRoomId)) {
                    break;
                }
                MessageBubble b = bubbleMap.get(MessageUtil.getDataAsString(msg));
                if (b != null)
                    b.markAsRecalled();
                break;
            }
            case SERVER_MESSAGE:
                if (msg.getRoomId() == null || Objects.equals(msg.getRoomId(), currentRoomId)) {
                    addSysMsg(MessageUtil.getDataAsString(msg));
                }
                break;
            case ROOM_LIST_UPDATE:
                updateRoomList(MessageUtil.getDataAsRoomList(msg));
                break;
            case ERROR:
                JOptionPane.showMessageDialog(this, MessageUtil.getDataAsString(msg), "Thông báo",
                        JOptionPane.WARNING_MESSAGE);
                break;
            default:
                break;
        }
    }

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (text.isEmpty())
            return;
        if (currentRoomId == null) {
            JOptionPane.showMessageDialog(this, "Hãy chọn hoặc tạo một phòng trước!");
            return;
        }
        client.sendMessage(MessageUtil.create(MessageType.CHAT, username, UserRole.USER, currentRoomId, text));
        inputField.setText("");
    }

    private void sendFile() {
        if (currentRoomId == null) {
            JOptionPane.showMessageDialog(this, "Vào phòng trước!");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION)
            return;
        File file = chooser.getSelectedFile();
        if (file.length() > 5 * 1024 * 1024) {
            JOptionPane.showMessageDialog(this, "File quá lớn! Giới hạn là 5MB.", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }
        new Thread(() -> {
            try {
                byte[] bytes = Files.readAllBytes(file.toPath());
                String b64 = Base64.getEncoder().encodeToString(bytes);
                String type = isImg(file.getName()) ? "IMAGE" : "FILE";
                FileData fd = new FileData(file.getName(), b64, type);
                client.sendMessage(
                        MessageUtil.create(MessageType.SEND_FILE, username, UserRole.USER, currentRoomId, fd));
            } catch (Exception ex) {
                SwingUtilities
                        .invokeLater(() -> JOptionPane.showMessageDialog(this, "Lỗi đọc file: " + ex.getMessage()));
            }
        }).start();
    }

    private void joinRoom(RoomInfo room) {
        if (room == null) {
            return;
        }
        if (room.getRoomId().equals(currentRoomId)) {
            statusLabel.setText(buildRoomStatus(room));
            return;
        }
        Object payload = null;
        if (room.getAccessType() != RoomAccessType.DIRECT) {
            String accessCode = JOptionPane.showInputDialog(
                    this,
                    "Nhập mã phòng để vào \"" + room.getRoomName() + "\"",
                    "Mã phòng",
                    JOptionPane.QUESTION_MESSAGE);
            if (accessCode == null) {
                return;
            }
            accessCode = accessCode.trim();
            if (accessCode.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Bạn phải nhập mã phòng.", "Thiếu mã phòng",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            payload = accessCode;
        }
        Message msg = MessageUtil.create(MessageType.JOIN_ROOM, username, UserRole.USER, null, payload);
        msg.setRoomId(room.getRoomId());
        client.sendMessage(msg);
    }

    private void showCreateRoom() {
        String name = JOptionPane.showInputDialog(this, "Nhập tên phòng muốn tạo:", "Tạo phòng mới",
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
        CreateRoomData data = new CreateRoomData(name.trim(), accessType);
        client.sendMessage(MessageUtil.create(MessageType.CREATE_ROOM, username, UserRole.USER, null, data));
    }

    private void showMsgMenu(MouseEvent e) {
        Component comp = chatPanel.getComponentAt(e.getPoint());
        MessageBubble bubble = findBubble(comp);
        if (bubble == null || bubble.isRecalled())
            return;

        JPopupMenu menu = new JPopupMenu();
        JMenuItem recallItem = new JMenuItem("Thu hồi tin nhắn");
        recallItem.addActionListener(ev -> {
            client.sendMessage(MessageUtil.create(MessageType.RECALL_MESSAGE,
                    username, UserRole.USER, currentRoomId, bubble.getMessageId()));
        });
        menu.add(recallItem);
        menu.show(chatPanel, e.getX(), e.getY());
    }

    private void addBubble(MessageBubble b) {
        bubbleMap.put(b.getMessageId(), b);
        chatPanel.add(b);
        chatPanel.add(Box.createVerticalStrut(10)); // Khoảng cách giữa các bong bóng chat
        chatPanel.revalidate();
        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = chatScroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    private void addSysMsg(String text) {
        MessageBubble b = new MessageBubble(UUID.randomUUID().toString(), "SERVER",
                text, System.currentTimeMillis(), MessageBubble.BubbleType.SYSTEM);
        chatPanel.add(b);
        chatPanel.add(Box.createVerticalStrut(8));
        chatPanel.revalidate();
        chatPanel.repaint();
    }

    private void clearChat() {
        chatPanel.removeAll();
        bubbleMap.clear();
        chatPanel.revalidate();
        chatPanel.repaint();
    }

    private void updateRoomList(List<RoomInfo> rooms) {
        RoomInfo sel = roomList.getSelectedValue();
        roomListModel.clear();
        rooms.forEach(roomListModel::addElement);
        if (sel != null) {
            for (int i = 0; i < roomListModel.size(); i++) {
                if (roomListModel.get(i).getRoomId().equals(sel.getRoomId())) {
                    roomList.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private String buildRoomStatus(RoomInfo room) {
        String accessText;
        if (room.getAccessType() == RoomAccessType.CODE_REQUIRED) {
            accessText = "Nhập mã phòng";
        } else if (room.getAccessType() == RoomAccessType.CODE_REQUIRED_APPROVAL) {
            accessText = "Nhập mã và chờ duyệt";
        } else {
            accessText = "Vào ngay";
        }
        return room.getUserCount() + " người đang online • " + accessText + " • Mã " + room.getRoomId();
    }

    private MessageBubble findBubble(Component comp) {
        if (comp instanceof MessageBubble)
            return (MessageBubble) comp;
        Container parent = (comp != null) ? comp.getParent() : null;
        while (parent != null) {
            if (parent instanceof MessageBubble)
                return (MessageBubble) parent;
            parent = parent.getParent();
        }
        return null;
    }

    private void confirmExit() {
        int opt = JOptionPane.showConfirmDialog(this, "Bạn có chắc chắn muốn thoát MultiChat?", "Thoát ứng dụng",
                JOptionPane.YES_NO_OPTION);
        if (opt == JOptionPane.YES_OPTION) {
            client.close();
            dispose();
            System.exit(0);
        }
    }

    private void onDisconnect() {
        JOptionPane.showMessageDialog(this, "Bạn đã bị ngắt kết nối khỏi máy chủ!", "Lỗi kết nối",
                JOptionPane.ERROR_MESSAGE);
        dispose();
        new LoginFrame().setVisible(true);
    }

    private boolean isImg(String name) {
        String l = name.toLowerCase();
        return l.endsWith(".png") || l.endsWith(".jpg") || l.endsWith(".jpeg")
                || l.endsWith(".gif") || l.endsWith(".bmp") || l.endsWith(".webp");
    }
}