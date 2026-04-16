package com.multichat.client;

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
 * Cửa sổ chat chính – WebSocket version.
 * UI giữ nguyên, chỉ thay đổi cách xử lý message (dùng MessageUtil thay ObjectStream).
 */
public class ChatFrame extends JFrame {

    // ── Colors ────────────────────────────────────────────
    private static final Color BG_SIDEBAR = new Color(30, 30, 47);
    private static final Color BG_HEADER  = new Color(24, 24, 38);
    private static final Color BG_CHAT    = new Color(245, 245, 250);
    private static final Color ACCENT     = new Color(0, 132, 255);
    private static final Color TEXT_SIDE  = new Color(200, 200, 220);

    // ── Components ────────────────────────────────────────
    private final JPanel     chatPanel;
    private final JScrollPane chatScroll;
    private final JTextField  inputField;
    private final DefaultListModel<RoomInfo> roomListModel;
    private final JList<RoomInfo>            roomList;
    private final JLabel     statusLabel;

    // ── State ─────────────────────────────────────────────
    private final ChatClient            client;
    private final String                username;
    private       String                currentRoomId;
    private final Map<String, MessageBubble> bubbleMap = new LinkedHashMap<>();

    // ══════════════════════════════════════════════════════

    public ChatFrame(ChatClient client, String username, List<RoomInfo> initialRooms) {
        this.client   = client;
        this.username = username;

        setTitle("MultiChat – " + username);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setExtendedState(JFrame.MAXIMIZED_BOTH); // Mở full màn hình desktop

        chatPanel = new JPanel();
        chatPanel.setLayout(new BoxLayout(chatPanel, BoxLayout.Y_AXIS));
        chatPanel.setBackground(BG_CHAT);
        chatPanel.setBorder(new EmptyBorder(10, 6, 10, 6));

        chatScroll = new JScrollPane(chatPanel);
        chatScroll.setBorder(null);
        chatScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        chatScroll.getVerticalScrollBar().setUnitIncrement(16);

        roomListModel = new DefaultListModel<>();
        if (initialRooms != null) initialRooms.forEach(roomListModel::addElement);

        roomList = new JList<>(roomListModel);
        roomList.setBackground(BG_SIDEBAR);
        roomList.setForeground(TEXT_SIDE);
        roomList.setSelectionBackground(ACCENT);
        roomList.setSelectionForeground(Color.WHITE);
        roomList.setCellRenderer(new RoomCellRenderer());
        roomList.setFixedCellHeight(48);

        inputField = new JTextField();
        inputField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        inputField.setBorder(new CompoundBorder(
                new LineBorder(new Color(210, 210, 220), 1, true),
                new EmptyBorder(8, 12, 8, 12)));

        statusLabel = new JLabel("Chưa vào phòng nào", SwingConstants.RIGHT);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(150, 160, 200));

        setLayout(new BorderLayout());
        add(buildHeader(),  BorderLayout.NORTH);
        add(buildSidebar(), BorderLayout.WEST);
        add(buildChat(),    BorderLayout.CENTER);

        attachListeners();
        registerHandler();

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { confirmExit(); }
        });
    }

    // ── Build Layout ──────────────────────────────────────

    private JPanel buildHeader() {
        JPanel h = new JPanel(new BorderLayout(12, 0));
        h.setBackground(BG_HEADER);
        h.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel logo = new JLabel("💬 MultiChat");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 16));
        logo.setForeground(Color.WHITE);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        JLabel userLbl = new JLabel("👤 " + username);
        userLbl.setForeground(new Color(180, 190, 220));
        userLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JButton exitBtn = makeBtn("Thoát", new Color(200, 60, 60));
        exitBtn.addActionListener(e -> confirmExit());

        right.add(userLbl);
        right.add(exitBtn);
        h.add(logo,  BorderLayout.WEST);
        h.add(right, BorderLayout.EAST);
        return h;
    }

    private JPanel buildSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(BG_SIDEBAR);
        side.setPreferredSize(new Dimension(260, 0));

        JLabel title = new JLabel("  Phòng Chat");
        title.setFont(new Font("Segoe UI", Font.BOLD, 13));
        title.setForeground(new Color(130, 140, 180));
        title.setBorder(new EmptyBorder(12, 8, 8, 8));

        JScrollPane rs = new JScrollPane(roomList);
        rs.setBorder(null);
        rs.setBackground(BG_SIDEBAR);

        JPanel btns = new JPanel(new GridLayout(2, 1, 0, 4));
        btns.setBackground(BG_SIDEBAR);
        btns.setBorder(new EmptyBorder(8, 8, 12, 8));

        JButton createBtn = makeBtn("＋ Tạo phòng", ACCENT);
        JButton leaveBtn  = makeBtn("← Rời phòng", new Color(80, 80, 110));
        createBtn.addActionListener(e -> showCreateRoom());
        leaveBtn.addActionListener(e -> leaveRoom());

        btns.add(createBtn);
        btns.add(leaveBtn);

        side.add(title, BorderLayout.NORTH);
        side.add(rs,    BorderLayout.CENTER);
        side.add(btns,  BorderLayout.SOUTH);
        return side;
    }

    private JPanel buildChat() {
        JPanel area = new JPanel(new BorderLayout());
        area.setBackground(BG_CHAT);

        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBackground(new Color(235, 237, 245));
        statusBar.setBorder(new EmptyBorder(6, 16, 6, 16));
        statusBar.add(statusLabel, BorderLayout.CENTER);

        JPanel inputArea = new JPanel(new BorderLayout(8, 0));
        inputArea.setBackground(Color.WHITE);
        inputArea.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(210, 210, 220)),
                new EmptyBorder(10, 12, 10, 12)));

        JButton fileBtn = makeBtn("📎", new Color(240, 240, 245));
        fileBtn.setForeground(new Color(80, 80, 100));
        fileBtn.setPreferredSize(new Dimension(42, 38));
        fileBtn.addActionListener(e -> sendFile());

        JButton sendBtn = makeBtn("Gửi", ACCENT);
        sendBtn.setPreferredSize(new Dimension(80, 38));
        sendBtn.addActionListener(e -> sendMessage());

        inputArea.add(fileBtn,    BorderLayout.WEST);
        inputArea.add(inputField, BorderLayout.CENTER);
        inputArea.add(sendBtn,    BorderLayout.EAST);

        area.add(statusBar,  BorderLayout.NORTH);
        area.add(chatScroll, BorderLayout.CENTER);
        area.add(inputArea,  BorderLayout.SOUTH);
        return area;
    }

    // ── Events ────────────────────────────────────────────

    private void attachListeners() {
        inputField.addActionListener(e -> sendMessage());
        roomList.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    RoomInfo sel = roomList.getSelectedValue();
                    if (sel != null) joinRoom(sel.getRoomId());
                }
            }
        });
        chatPanel.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) showMsgMenu(e);
            }
        });
    }

    private void registerHandler() {
        client.setMessageHandler(msg -> SwingUtilities.invokeLater(() -> handleMsg(msg)));
        client.setDisconnectHandler(() -> SwingUtilities.invokeLater(this::onDisconnect));
    }

    // ── Message Handler ───────────────────────────────────

    private void handleMsg(Message msg) {
        switch (msg.getType()) {

            case ROOM_JOINED: {
                RoomInfo info = MessageUtil.getDataAs(msg, RoomInfo.class);
                currentRoomId = info.getRoomId();
                statusLabel.setText("📍 " + info.getRoomName() + " – " + info.getUserCount() + " người");
                clearChat();
                addSysMsg("Bạn đã vào phòng: " + info.getRoomName());
                inputField.requestFocus();
                break;
            }
            case CHAT: {
                String content = MessageUtil.getDataAsString(msg);
                boolean mine   = username.equals(msg.getSender());
                addBubble(new MessageBubble(msg.getMessageId(), msg.getSender(),
                        content, msg.getTimestamp(),
                        mine ? MessageBubble.BubbleType.MINE : MessageBubble.BubbleType.OTHERS));
                break;
            }
            case SEND_FILE: {
                FileData fd  = MessageUtil.getDataAs(msg, FileData.class);
                boolean mine = username.equals(msg.getSender());
                addBubble(new MessageBubble(msg.getMessageId(), msg.getSender(),
                        fd, msg.getTimestamp(),
                        mine ? MessageBubble.BubbleType.MINE : MessageBubble.BubbleType.OTHERS));
                break;
            }
            case MESSAGE_RECALLED: {
                MessageBubble b = bubbleMap.get(MessageUtil.getDataAsString(msg));
                if (b != null) b.markAsRecalled();
                break;
            }
            case SERVER_MESSAGE:
                addSysMsg((String) MessageUtil.getDataAsString(msg));
                break;

            case ROOM_LIST_UPDATE:
                updateRoomList(MessageUtil.getDataAsRoomList(msg));
                break;

            case ERROR:
                JOptionPane.showMessageDialog(this, MessageUtil.getDataAsString(msg), "Lỗi", JOptionPane.WARNING_MESSAGE);
                break;

            default: break;
        }
    }

    // ── Actions ───────────────────────────────────────────

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;
        if (currentRoomId == null) { JOptionPane.showMessageDialog(this, "Vào phòng trước!"); return; }

        client.sendMessage(MessageUtil.create(MessageType.CHAT, username, UserRole.USER, currentRoomId, text));
        inputField.setText("");
    }

    private void sendFile() {
        if (currentRoomId == null) { JOptionPane.showMessageDialog(this, "Vào phòng trước!"); return; }

        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        if (file.length() > 5 * 1024 * 1024) {
            JOptionPane.showMessageDialog(this, "File tối đa 5MB!", "Quá lớn", JOptionPane.WARNING_MESSAGE);
            return;
        }

        new Thread(() -> {
            try {
                byte[] bytes  = Files.readAllBytes(file.toPath());
                String b64    = Base64.getEncoder().encodeToString(bytes);
                String type   = isImg(file.getName()) ? "IMAGE" : "FILE";
                FileData fd   = new FileData(file.getName(), b64, type);
                client.sendMessage(MessageUtil.create(MessageType.SEND_FILE, username, UserRole.USER, currentRoomId, fd));
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Lỗi: " + ex.getMessage()));
            }
        }).start();
    }

    private void joinRoom(String roomId) {
        Message msg = MessageUtil.create(MessageType.JOIN_ROOM, username, UserRole.USER, null, null);
        msg.setRoomId(roomId);
        client.sendMessage(msg);
    }

    private void leaveRoom() {
        if (currentRoomId == null) return;
        client.sendMessage(MessageUtil.create(MessageType.LEAVE_ROOM, username, UserRole.USER, currentRoomId, null));
        currentRoomId = null;
        statusLabel.setText("Chưa vào phòng nào");
        clearChat();
    }

    private void showCreateRoom() {
        String name = JOptionPane.showInputDialog(this, "Tên phòng mới:", "Tạo phòng", JOptionPane.PLAIN_MESSAGE);
        if (name != null && !name.trim().isEmpty()) {
            client.sendMessage(MessageUtil.create(MessageType.CREATE_ROOM, username, UserRole.USER, null, name.trim()));
        }
    }

    private void showMsgMenu(MouseEvent e) {
        Component comp = chatPanel.getComponentAt(e.getPoint());
        MessageBubble bubble = findBubble(comp);
        if (bubble == null || bubble.isRecalled()) return;

        JPopupMenu menu = new JPopupMenu();

        JMenuItem recallItem = new JMenuItem("🚫 Thu hồi tin nhắn");
        recallItem.addActionListener(ev -> {
            client.sendMessage(MessageUtil.create(MessageType.RECALL_MESSAGE,
                    username, UserRole.USER, currentRoomId, bubble.getMessageId()));
        });
        menu.add(recallItem);

        JMenuItem deleteItem = new JMenuItem("🗑 Xóa khỏi màn hình");
        deleteItem.addActionListener(ev -> {
            chatPanel.remove(bubble);
            bubbleMap.remove(bubble.getMessageId());
            chatPanel.revalidate();
            chatPanel.repaint();
        });
        menu.add(deleteItem);
        menu.show(chatPanel, e.getX(), e.getY());
    }

    // ── UI Helpers ────────────────────────────────────────

    private void addBubble(MessageBubble b) {
        bubbleMap.put(b.getMessageId(), b);
        chatPanel.add(b);
        chatPanel.add(Box.createVerticalStrut(4));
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
        chatPanel.add(Box.createVerticalStrut(4));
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
                    roomList.setSelectedIndex(i); break;
                }
            }
        }
    }

    private MessageBubble findBubble(Component comp) {
        if (comp instanceof MessageBubble) return (MessageBubble) comp;
        Container parent = (comp != null) ? comp.getParent() : null;
        while (parent != null) {
            if (parent instanceof MessageBubble) return (MessageBubble) parent;
            parent = parent.getParent();
        }
        return null;
    }

    private void confirmExit() {
        if (JOptionPane.showConfirmDialog(this, "Thoát?", "Thoát",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            client.close();
            dispose();
            System.exit(0);
        }
    }

    private void onDisconnect() {
        JOptionPane.showMessageDialog(this, "Mất kết nối!", "Lỗi", JOptionPane.ERROR_MESSAGE);
        dispose();
        new LoginFrame().setVisible(true);
    }

    private JButton makeBtn(String text, Color bg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        b.setBorder(new EmptyBorder(8, 14, 8, 14));
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private boolean isImg(String name) {
        String l = name.toLowerCase();
        return l.endsWith(".png")||l.endsWith(".jpg")||l.endsWith(".jpeg")
                ||l.endsWith(".gif")||l.endsWith(".bmp")||l.endsWith(".webp");
    }

    // ── Room cell renderer ────────────────────────────────
    private static class RoomCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int idx, boolean sel, boolean focus) {
            super.getListCellRendererComponent(list, value, idx, sel, focus);
            RoomInfo r = (RoomInfo) value;
            setText("<html><b>" + r.getRoomName() + "</b><br><small style='color:#aaa;'>"
                    + r.getUserCount() + " người</small></html>");
            setBorder(new EmptyBorder(8, 12, 8, 12));
            if (!sel) { setBackground(new Color(30,30,47)); setForeground(new Color(200,200,220)); }
            return this;
        }
    }
}
