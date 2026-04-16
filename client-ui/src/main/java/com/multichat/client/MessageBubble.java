package com.multichat.client;

import com.multichat.common.FileData;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.Date;

/**
 * Component hiển thị một tin nhắn trong khung chat.
 * WebSocket version: FileData dùng Base64 thay vì byte[]
 */
public class MessageBubble extends JPanel {

    public enum BubbleType { MINE, OTHERS, SYSTEM }

    private static final Color COLOR_MINE_BG    = new Color(0, 132, 255);
    private static final Color COLOR_MINE_TEXT  = Color.WHITE;
    private static final Color COLOR_OTHER_BG   = new Color(240, 240, 240);
    private static final Color COLOR_OTHER_TEXT = new Color(30, 30, 30);
    private static final Color COLOR_SYSTEM     = new Color(150, 150, 150);
    private static final Font  FONT_MSG         = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font  FONT_SENDER      = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font  FONT_TIME        = new Font("Segoe UI", Font.PLAIN, 10);
    private static final Font  FONT_RECALLED    = new Font("Segoe UI", Font.ITALIC, 13);

    private final String     messageId;
    private final BubbleType bubbleType;
    private       JLabel     contentLabel;
    private       boolean    recalled = false;

    // ── Constructors ──────────────────────────────────────

    /** Tin nhắn văn bản */
    public MessageBubble(String messageId, String sender, String content,
                         long timestamp, BubbleType type) {
        this.messageId  = messageId;
        this.bubbleType = type;
        buildText(sender, content, timestamp, type);
    }

    /** Tin nhắn file/ảnh */
    public MessageBubble(String messageId, String sender, FileData fileData,
                         long timestamp, BubbleType type) {
        this.messageId  = messageId;
        this.bubbleType = type;
        buildFile(sender, fileData, timestamp, type);
    }

    // ── Build UI ──────────────────────────────────────────

    private void buildText(String sender, String content, long timestamp, BubbleType type) {
        setLayout(new BorderLayout());
        setOpaque(false);
        setBorder(new EmptyBorder(4, 8, 4, 8));

        if (type == BubbleType.SYSTEM) {
            JLabel lbl = new JLabel(content, SwingConstants.CENTER);
            lbl.setFont(FONT_RECALLED);
            lbl.setForeground(COLOR_SYSTEM);
            JPanel w = new JPanel(new FlowLayout(FlowLayout.CENTER));
            w.setOpaque(false);
            w.add(lbl);
            add(w, BorderLayout.CENTER);
            return;
        }

        JPanel bubble = makeBubble(type);
        JPanel inner  = new JPanel();
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setOpaque(false);

        if (type == BubbleType.OTHERS) {
            JLabel sLabel = new JLabel(sender);
            sLabel.setFont(FONT_SENDER);
            sLabel.setForeground(new Color(80, 80, 80));
            inner.add(sLabel);
            inner.add(Box.createVerticalStrut(2));
        }

        String html = "<html><body style='width:250px'>" + escHtml(content) + "</body></html>";
        contentLabel = new JLabel(html);
        contentLabel.setFont(FONT_MSG);
        contentLabel.setForeground(type == BubbleType.MINE ? COLOR_MINE_TEXT : COLOR_OTHER_TEXT);
        inner.add(contentLabel);

        inner.add(Box.createVerticalStrut(3));
        JLabel timeLabel = new JLabel(fmtTime(timestamp));
        timeLabel.setFont(FONT_TIME);
        timeLabel.setForeground(type == BubbleType.MINE ? new Color(200,230,255) : new Color(150,150,150));
        inner.add(timeLabel);

        bubble.add(inner);
        JPanel wrap = new JPanel(new FlowLayout(type == BubbleType.MINE ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        wrap.setOpaque(false);
        wrap.add(bubble);
        add(wrap, BorderLayout.CENTER);
    }

    private void buildFile(String sender, FileData fileData, long timestamp, BubbleType type) {
        setLayout(new BorderLayout());
        setOpaque(false);
        setBorder(new EmptyBorder(4, 8, 4, 8));

        JPanel bubble = makeBubble(type);
        JPanel inner  = new JPanel();
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setOpaque(false);

        if (type == BubbleType.OTHERS) {
            JLabel sLabel = new JLabel(sender);
            sLabel.setFont(FONT_SENDER);
            sLabel.setForeground(new Color(80, 80, 80));
            inner.add(sLabel);
            inner.add(Box.createVerticalStrut(2));
        }

        if (fileData.isImage()) {
            try {
                // Decode Base64 → byte[] → BufferedImage
                byte[] bytes = Base64.getDecoder().decode(fileData.getBase64Data());
                BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
                if (img != null) {
                    Image scaled = scaleImg(img, 250, 200);
                    JLabel imgLabel = new JLabel(new ImageIcon(scaled));
                    imgLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    imgLabel.setToolTipText("Click để lưu: " + fileData.getFileName());
                    imgLabel.addMouseListener(new java.awt.event.MouseAdapter() {
                        @Override
                        public void mouseClicked(java.awt.event.MouseEvent e) { saveFile(fileData); }
                    });
                    inner.add(imgLabel);
                }
            } catch (Exception ex) {
                inner.add(new JLabel("🖼 " + fileData.getFileName()));
            }
        } else {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            row.setOpaque(false);
            row.add(new JLabel("📎"));
            JLabel nameLabel = new JLabel(fileData.getFileName() + " (" + fileData.getSizeKB() + " KB)");
            nameLabel.setFont(FONT_MSG);
            nameLabel.setForeground(type == BubbleType.MINE ? COLOR_MINE_TEXT : COLOR_OTHER_TEXT);
            row.add(nameLabel);
            JButton saveBtn = new JButton("Tải về");
            saveBtn.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            saveBtn.addActionListener(e -> saveFile(fileData));
            row.add(saveBtn);
            inner.add(row);
        }

        inner.add(Box.createVerticalStrut(3));
        JLabel timeLabel = new JLabel(fmtTime(timestamp));
        timeLabel.setFont(FONT_TIME);
        timeLabel.setForeground(new Color(150, 150, 150));
        inner.add(timeLabel);

        bubble.add(inner);
        JPanel wrap = new JPanel(new FlowLayout(type == BubbleType.MINE ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        wrap.setOpaque(false);
        wrap.add(bubble);
        add(wrap, BorderLayout.CENTER);
    }

    // ── Thu hồi ───────────────────────────────────────────

    public void markAsRecalled() {
        if (recalled) return;
        recalled = true;
        if (contentLabel != null) {
            contentLabel.setText("🚫 Tin nhắn đã bị thu hồi");
            contentLabel.setFont(FONT_RECALLED);
            contentLabel.setForeground(new Color(180, 180, 180));
        }
        revalidate();
        repaint();
    }

    // ── Helpers ───────────────────────────────────────────

    private JPanel makeBubble(BubbleType type) {
        Color bg = (type == BubbleType.MINE) ? COLOR_MINE_BG : COLOR_OTHER_BG;
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.dispose();
            }
        };
        p.setLayout(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(8, 12, 8, 12));
        return p;
    }

    private void saveFile(FileData fileData) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(fileData.getFileName()));
        if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) return;
        try (FileOutputStream fos = new FileOutputStream(chooser.getSelectedFile())) {
            fos.write(Base64.getDecoder().decode(fileData.getBase64Data()));
            JOptionPane.showMessageDialog(null, "Đã lưu: " + chooser.getSelectedFile());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Lỗi: " + ex.getMessage());
        }
    }

    private Image scaleImg(BufferedImage img, int maxW, int maxH) {
        double s = Math.min((double) maxW / img.getWidth(), (double) maxH / img.getHeight());
        if (s >= 1) return img;
        return img.getScaledInstance((int)(img.getWidth()*s), (int)(img.getHeight()*s), Image.SCALE_SMOOTH);
    }

    private String fmtTime(long ts)   { return new SimpleDateFormat("HH:mm").format(new Date(ts)); }
    private String escHtml(String s) {
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\n","<br>");
    }

    public String  getMessageId() { return messageId; }
    public boolean isRecalled()   { return recalled; }
}
