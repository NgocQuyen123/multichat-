// package com.multichat.client.ui;

// import com.multichat.common.RoomInfo;

// import javax.swing.*;
// import javax.swing.border.EmptyBorder;
// import java.awt.*;

// /**
//  * Custom renderer cho JList phòng chat bên sidebar.
//  * Hiển thị tên phòng (bold) và số người (mờ).
//  */
// public class RoomCellRenderer extends DefaultListCellRenderer {

//     private static final Color BG_NORMAL   = new Color(30, 30, 47);
//     private static final Color BG_SELECTED = new Color(0, 132, 255);
//     private static final Color TEXT_NORMAL = new Color(200, 200, 220);

//     @Override
//     public Component getListCellRendererComponent(JList<?> list, Object value,
//             int idx, boolean selected, boolean focus) {
//         super.getListCellRendererComponent(list, value, idx, selected, focus);

//         RoomInfo r = (RoomInfo) value;
//         setText("<html><b>" + r.getRoomName() + "</b><br>"
//                 + "<small style='color:#aaa;'>" + r.getUserCount() + " người</small></html>");
//         setBorder(new EmptyBorder(8, 12, 8, 12));

//         if (!selected) {
//             setBackground(BG_NORMAL);
//             setForeground(TEXT_NORMAL);
//         }
//         return this;
//     }
// }

package com.multichat.client.ui;

import com.multichat.common.RoomInfo;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Custom renderer cho JList phòng chat - Modern Sidebar Version.
 * Hiển thị theo phong cách hiện đại: Icon tròn, Tên phòng đậm, Số người dùng
 * tinh tế.
 */
public class RoomCellRenderer extends JPanel implements ListCellRenderer<Object> {

    // Hệ màu đồng bộ với Admin UI
    private static final Color BG_SELECTED = new Color(79, 70, 229); // Indigo 600
    private static final Color TEXT_MAIN = new Color(241, 245, 249);
    private static final Color TEXT_DIM = new Color(148, 163, 184);
    private static final Color ICON_BG = new Color(30, 41, 59);

    private final JLabel iconLabel;
    private final JLabel nameLabel;
    private final JLabel countLabel;

    public RoomCellRenderer() {
        setLayout(new BorderLayout(12, 0));
        setBorder(new EmptyBorder(10, 12, 10, 12));
        setOpaque(true);

        // Icon đại diện cho phòng (Chữ cái đầu của tên phòng)
        iconLabel = new JLabel("", SwingConstants.CENTER);
        iconLabel.setPreferredSize(new Dimension(36, 36));
        iconLabel.setOpaque(true);
        iconLabel.setBackground(ICON_BG);
        iconLabel.setForeground(new Color(129, 140, 248)); // Light indigo
        iconLabel.setFont(new Font("Inter", Font.BOLD, 14));

        // Container cho text (Tên và số người)
        JPanel textPanel = new JPanel(new GridLayout(2, 1, 0, 2));
        textPanel.setOpaque(false);

        nameLabel = new JLabel();
        nameLabel.setFont(new Font("Inter", Font.BOLD, 14));
        nameLabel.setForeground(TEXT_MAIN);

        countLabel = new JLabel();
        countLabel.setFont(new Font("Inter", Font.PLAIN, 11));
        countLabel.setForeground(TEXT_DIM);

        textPanel.add(nameLabel);
        textPanel.add(countLabel);

        add(iconLabel, BorderLayout.WEST);
        add(textPanel, BorderLayout.CENTER);
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value,
            int index, boolean isSelected, boolean cellHasFocus) {
        RoomInfo r = (RoomInfo) value;

        // Set dữ liệu
        nameLabel.setText(r.getRoomName());
        String accessLabel;
        if (r.getAccessType() == null || r.getAccessType() == com.multichat.common.RoomAccessType.DIRECT) {
            accessLabel = "Vào ngay";
        } else if (r.getAccessType() == com.multichat.common.RoomAccessType.CODE_REQUIRED) {
            accessLabel = "Nhập mã phòng";
        } else {
            accessLabel = "Nhập mã + chờ duyệt";
        }
        countLabel.setText(r.getUserCount() + " online • " + accessLabel + " • Mã " + r.getRoomId());

        // Lấy chữ cái đầu làm icon
        String initial = r.getRoomName().isEmpty() ? "#" : r.getRoomName().substring(0, 1).toUpperCase();
        iconLabel.setText(initial);

        // Hiệu ứng Selection & Hover
        if (isSelected) {
            setBackground(BG_SELECTED);
            nameLabel.setForeground(Color.WHITE);
            countLabel.setForeground(new Color(199, 210, 254));
            iconLabel.setBackground(new Color(67, 56, 202));
            iconLabel.setForeground(Color.WHITE);
        } else {
            setBackground(list.getBackground()); // Sử dụng màu nền của JList
            nameLabel.setForeground(TEXT_MAIN);
            countLabel.setForeground(TEXT_DIM);
            iconLabel.setBackground(ICON_BG);
            iconLabel.setForeground(new Color(129, 140, 248));
        }

        return this;
    }

    // Ghi đè để vẽ bo góc cho icon phòng
    @Override
    protected void paintChildren(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Vẽ lại iconLabel với hình tròn hoặc bo góc sâu
        Point p = iconLabel.getLocation();
        g2.setColor(iconLabel.getBackground());
        g2.fillRoundRect(p.x, p.y, iconLabel.getWidth(), iconLabel.getHeight(), 12, 12);

        g2.dispose();
        super.paintChildren(g);
    }
}