package com.voicechat.ui;

import com.voicechat.integration.DesktopSession;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;

/**
 * VoiceLink LoginFrame: Màn hình đăng nhập phong cách VoiceLink hiện đại.
 * <p>Bố cục chia đôi 50% - 50% (GridLayout(1,2,0,0), cửa sổ 1000 x 720 căn giữa màn hình):
 * nửa trái là banner thương hiệu + linh vật vẽ bằng Java2D trên nền xanh xám #98B4CA;
 * nửa phải giữ nguyên 100% thẻ RoundedPanel đăng nhập hiện tại trên nền kem #FBF8EE.
 * Sử dụng RoundedTextField và RoundedButton full-width nổi bật.</p>
 */
public final class LoginFrame extends JFrame {

    static {
        UiUtils.installGlobalTypography();
        UIManager.put("Button.arc", 999);
    }

    // ── Widgets ───────────────────────────────────────────────────
    private final UiUtils.RoundedTextField tfUsername     = new UiUtils.RoundedTextField("Nhập tên người dùng...");
    private final UiUtils.RoundedTextField tfIp           = new UiUtils.RoundedTextField("Ví dụ: 127.0.0.1");
    private final UiUtils.RoundedTextField tfPort         = new UiUtils.RoundedTextField("Mặc định: 5000");
    private final JCheckBox                chkGroupServer = new JCheckBox("Chat nhóm qua máy chủ");
    private final UiUtils.RoundedTextField tfLocalTcp     = new UiUtils.RoundedTextField("Mặc định: 5101");
    private final UiUtils.RoundedTextField tfLocalUdp     = new UiUtils.RoundedTextField("Mặc định: 6101");
    private final JCheckBox                chkWaitForPeer = new JCheckBox("Chờ peer kết nối đến");
    private final UiUtils.RoundedButton    btnConnect     = new UiUtils.RoundedButton(
            "Kết nối / Đăng nhập", UiUtils.C_PRIMARY, UiUtils.C_TEXT_PRIMARY, UiUtils.ARC_MD);
    private final JProgressBar             progress       = new JProgressBar();
    private final JLabel                   lblError       = new JLabel(" ");

    public LoginFrame() {
        super("VoiceChat P2P — Đăng nhập");
        initUi();
    }

    /** Dựng cửa sổ đăng nhập: chia đôi 50/50 — banner trái + thẻ đăng nhập phải. */
    private void initUi() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 720);
        setMinimumSize(new Dimension(940, 660));
        setLocationRelativeTo(null);

        // Chia đôi màn hình 50% - 50%, khoảng cách 0 để 2 nửa liền mạch (không hở giữa).
        JPanel root = new JPanel(new GridLayout(1, 2, 0, 0));
        root.setBackground(UiUtils.C_APP_BG);
        root.add(buildBanner());
        root.add(buildRightColumn());
        setContentPane(root);

        bindEvents();
    }

    /** Gắn sự kiện: đồng bộ 2 checkbox và Enter trên mọi ô đều kích hoạt kết nối. */
    private void bindEvents() {
        // Đồng bộ trạng thái checkbox và 2 ô IP/Cổng máy chủ
        chkWaitForPeer.addActionListener(e -> {
            if (chkWaitForPeer.isSelected()) {
                chkGroupServer.setSelected(false);
            }
            updateRemoteFieldsEnabled();
        });
        chkGroupServer.addActionListener(e -> {
            if (chkGroupServer.isSelected()) {
                chkWaitForPeer.setSelected(false);
            }
            updateRemoteFieldsEnabled();
        });

        // Nhấn Enter trên bất kỳ field nào cũng kích hoạt kết nối
        ActionListener connectAction = e -> attemptConnect();
        tfUsername.addActionListener(connectAction);
        tfIp.addActionListener(connectAction);
        tfPort.addActionListener(connectAction);
        tfLocalTcp.addActionListener(connectAction);
        tfLocalUdp.addActionListener(connectAction);
        btnConnect.addActionListener(connectAction);
    }

    // ── Bảng màu banner cột trái ─────────────────────────────────
    private static final Color C_BANNER    = new Color(0x98, 0xB4, 0xCA); // xanh xám dịu
    private static final Color C_BRAND_RED = new Color(0x9E, 0x2A, 0x32); // đỏ đậm thương hiệu
    private static final Color C_INK       = new Color(0x3A, 0x1D, 0x20); // nâu đen
    private static final Color C_CREAM     = new Color(0xFC, 0xF9, 0xF0); // trắng kem
    private static final Color C_BRICK     = new Color(0xA8, 0x38, 0x3B); // đỏ gạch
    private static final Color C_PLATE     = new Color(0xD4, 0xE0, 0xEB); // xanh nhạt
    private static final Color C_BLUSH     = new Color(0xE6, 0xB8, 0xB8); // hồng nhạt
    private static final Color C_SUBTEXT   = new Color(0x4A, 0x35, 0x37); // nâu xám
    private static final Color C_DASH      = new Color(0xE8, 0xEF, 0xF5); // gạch đứt
    private static final Color C_RIGHT_BG  = new Color(0xFB, 0xF8, 0xEE); // kem ấm cột phải

    // ── Cột phải: form đăng nhập nguyên bản, căn giữa ────────────
    private JPanel buildRightColumn() {
        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(C_RIGHT_BG);
        right.add(buildLoginCard());
        return right;
    }

    // ── Nửa trái (50%): banner giới thiệu & linh vật ─────────────
    private JPanel buildBanner() {
        JPanel banner = new JPanel(new BorderLayout(0, 12));
        banner.setBackground(C_BANNER);
        banner.setBorder(new EmptyBorder(26, 26, 16, 26));
        banner.add(buildBrandRow(), BorderLayout.NORTH);
        banner.add(buildBannerCenter(), BorderLayout.CENTER);
        banner.add(buildDashStrip(), BorderLayout.SOUTH);
        return banner;
    }

    /** Cụm thương hiệu góc trên bên trái: badge vuông bo tròn + tên VoiceChat P2P. */
    private JPanel buildBrandRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        row.setOpaque(false);

        JPanel badge = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                UiUtils.enableAntiAliasing(g2);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.setColor(C_BRAND_RED);
                g2.fillRoundRect(0, 0, 36, 36, 10, 10);
                g2.translate(8, 8);
                g2.scale(20 / 24.0, 20 / 24.0);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D wave = new Path2D.Double();
                wave.moveTo(1, 12); wave.lineTo(4, 12); wave.lineTo(7, 7); wave.lineTo(10, 17);
                wave.lineTo(13, 4); wave.lineTo(16, 20); wave.lineTo(19, 9); wave.lineTo(22, 12); wave.lineTo(23, 12);
                g2.draw(wave);
                g2.dispose();
            }
        };
        badge.setOpaque(false);
        badge.setPreferredSize(new Dimension(36, 36));
        badge.setMinimumSize(new Dimension(36, 36));
        badge.setMaximumSize(new Dimension(36, 36));
        row.add(badge);

        JLabel brand = new JLabel("VoiceChat P2P");
        brand.setFont(UiTheme.SEMIBOLD_FONT.deriveFont(18f));
        brand.setForeground(C_INK);
        row.add(brand);
        return row;
    }

    /** Khối giữa cột trái: linh vật + tiêu đề + phụ đề, căn giữa theo cả 2 trục. */
    private JPanel buildBannerCenter() {
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        center.add(Box.createVerticalGlue());
        MascotPanel mascot = new MascotPanel();
        mascot.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(mascot);
        center.add(Box.createVerticalStrut(20));

        JLabel title1 = bannerLine("Nói chuyện trực tiếp,", UiTheme.SEMIBOLD_FONT.deriveFont(24f), C_INK);
        JLabel title2 = bannerLine("ấm như ngồi cạnh nhau.", UiTheme.SEMIBOLD_FONT.deriveFont(24f), C_INK);
        center.add(title1);
        center.add(title2);
        center.add(Box.createVerticalStrut(14));

        JLabel sub = new JLabel(
                "<html><div style='text-align:center;'>" +
                "Gọi thoại và nhắn tin ngang hàng giữa các máy.</div></html>",
                SwingConstants.CENTER);
        sub.setFont(UiTheme.REGULAR_FONT.deriveFont(13f));
        sub.setForeground(C_SUBTEXT);
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(sub);
        center.add(Box.createVerticalGlue());
        return center;
    }

    private JLabel bannerLine(String text, Font font, Color color) {
        JLabel lbl = new JLabel(text, SwingConstants.CENTER);
        lbl.setFont(font);
        lbl.setForeground(color);
        lbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        return lbl;
    }

    /** Dải gạch đứt trang trí màu trắng kem mờ ở đáy cột trái. */
    private JPanel buildDashStrip() {
        JPanel strip = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                UiUtils.paintWithAntiAliasing(g, g2 -> {
                    g2.setColor(C_DASH);
                    for (int x = 4; x < getWidth() - 16; x += 20) {
                        g2.fillRoundRect(x, 6, 14, 6, 3, 3);
                    }
                });
            }
        };
        strip.setOpaque(false);
        strip.setPreferredSize(new Dimension(0, 18));
        strip.setMinimumSize(new Dimension(0, 18));
        strip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        return strip;
    }

    // ── Thẻ Card đăng nhập trung tâm ──────────────────────────────
    private JPanel buildLoginCard() {
        UiUtils.RoundedPanel card = new UiUtils.RoundedPanel(
                UiUtils.ARC_LG, UiUtils.C_CARD_BG, UiUtils.C_BORDER, true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(26, 34, 24, 34));
        card.setPreferredSize(new Dimension(450, 650));
        card.setMaximumSize(new Dimension(450, 650));

        // 1. Logo Badge hình tròn
        JPanel logoPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                UiUtils.enableAntiAliasing(g2);
                g2.setColor(UiUtils.C_DANGER);
                g2.fillOval((getWidth() - 56) / 2, 0, 56, 56);
                g2.dispose();
            }
        };
        logoPanel.setLayout(new GridBagLayout());
        logoPanel.setOpaque(false);
        logoPanel.setPreferredSize(new Dimension(450, 58));
        logoPanel.setMaximumSize(new Dimension(450, 58));
        logoPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel logoIcon = new JLabel(new AppIcons(AppIcons.Kind.LOGO, 30, Color.WHITE));
        logoPanel.add(logoIcon);

        card.add(logoPanel);
        card.add(Box.createVerticalStrut(10));

        // 2. Tiêu đề chính & Tiêu đề phụ
        JLabel titleLbl = new JLabel("VoiceChat P2P", SwingConstants.CENTER);
        titleLbl.setFont(UiUtils.F_TITLE_XL);
        titleLbl.setForeground(UiUtils.C_TEXT_PRIMARY);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(titleLbl);
        card.add(Box.createVerticalStrut(4));

        JLabel subLbl = new JLabel("Gọi thoại và nhắn tin trực tiếp giữa các máy", SwingConstants.CENTER);
        subLbl.setFont(UiUtils.F_SMALL);
        subLbl.setForeground(UiUtils.C_TEXT_MUTED);
        subLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(subLbl);
        card.add(Box.createVerticalStrut(18));

        // 3. Các ô nhập liệu & cấu hình mạng
        tfUsername.setText("User_A");
        tfIp.setText("127.0.0.1");
        tfPort.setText("5000");
        tfLocalTcp.setText("5101");
        tfLocalUdp.setText("6101");

        // Hàng 1: Tên người dùng (1 cột full-width)
        card.add(buildFieldGroup("Tên người dùng", AppIcons.Kind.USER, tfUsername));
        card.add(Box.createVerticalStrut(12));

        // Hàng 2: Địa chỉ IP máy chủ / peer | Cổng TCP máy chủ / peer (2 cột bằng nhau tuyệt đối)
        card.add(buildTwoColumnRow(
                buildFieldGroup("Địa chỉ IP máy chủ / peer", AppIcons.Kind.HOST, tfIp),
                buildFieldGroup("Cổng TCP máy chủ / peer", AppIcons.Kind.PORT, tfPort)));
        card.add(Box.createVerticalStrut(14));

        // Đường kẻ phân cách ngang
        JPanel separator = new JPanel();
        separator.setBackground(UiUtils.C_BORDER);
        separator.setOpaque(true);
        separator.setPreferredSize(new Dimension(0, 1));
        separator.setMinimumSize(new Dimension(0, 1));
        separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        separator.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(separator);
        card.add(Box.createVerticalStrut(12));

        // Hàng 3: Checkbox Chat nhóm qua máy chủ
        card.add(buildCheckboxRow(chkGroupServer));
        card.add(Box.createVerticalStrut(10));

        // Hàng 4: TCP máy này | UDP máy này (2 cột bằng nhau tuyệt đối)
        card.add(buildTwoColumnRow(
                buildFieldGroup("TCP máy này", AppIcons.Kind.PORT, tfLocalTcp),
                buildFieldGroup("UDP máy này", AppIcons.Kind.PORT, tfLocalUdp)));
        card.add(Box.createVerticalStrut(10));

        // Hàng 5: Checkbox Chờ peer kết nối đến
        card.add(buildCheckboxRow(chkWaitForPeer));
        card.add(Box.createVerticalStrut(16));

        // Hàng 6: Nút đăng nhập Full-width + tiến trình + lỗi
        btnConnect.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnConnect.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btnConnect.setPreferredSize(new Dimension(382, 44));
        card.add(btnConnect);
        card.add(Box.createVerticalStrut(10));

        progress.setIndeterminate(true);
        progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 4));
        progress.setPreferredSize(new Dimension(382, 4));
        progress.setAlignmentX(Component.CENTER_ALIGNMENT);
        progress.setVisible(false);
        progress.setBorderPainted(false);
        progress.setForeground(UiUtils.C_PRIMARY_TEXT);
        card.add(progress);
        card.add(Box.createVerticalStrut(6));

        lblError.setFont(UiUtils.F_SMALL);
        lblError.setForeground(UiUtils.C_DANGER);
        lblError.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblError.setHorizontalAlignment(SwingConstants.CENTER);
        card.add(lblError);

        return card;
    }

    /**
     * Linh vật VoiceLink vẽ bằng Java2D trong không gian tọa độ 300x300:
     * bong bóng thoại, 2 ngôi sao lấp lánh, đĩa đệm, thân vòm trắng kem,
     * tai nghe đỏ gạch, khuôn mặt và 2 sóng âm bên phải.
     */
    private static final class MascotPanel extends JPanel {
        MascotPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(300, 300));
            setMinimumSize(new Dimension(300, 300));
            setMaximumSize(new Dimension(300, 300));
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            UiUtils.enableAntiAliasing(g2);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            double scale = Math.min(getWidth() / 300.0, getHeight() / 300.0);
            g2.translate((getWidth() - 300 * scale) / 2.0, (getHeight() - 300 * scale) / 2.0);
            g2.scale(scale, scale);
            drawMascot(g2);
            g2.dispose();
        }

        private void drawMascot(Graphics2D g) {
            // 1. Bong bóng thoại phía trên bên trái đầu nhân vật, đuôi chỉ xuống dưới bên phải
            java.awt.geom.Area speechBubble = new java.awt.geom.Area(
                    new java.awt.geom.RoundRectangle2D.Double(18, 8, 120, 46, 14, 14));
            speechBubble.add(new java.awt.geom.Area(
                    new java.awt.Polygon(new int[]{98, 126, 120}, new int[]{52, 52, 74}, 3)));

            g.setColor(C_CREAM);
            g.fill(speechBubble);
            g.setColor(C_INK);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(speechBubble);
            g.setFont(UiTheme.SEMIBOLD_FONT.deriveFont(15f));
            FontMetrics fm = g.getFontMetrics();
            String hello = "Xin chào!";
            g.drawString(hello, 18 + (120 - fm.stringWidth(hello)) / 2,
                    8 + (46 - fm.getHeight()) / 2 + fm.getAscent());

            // 2. Hai ngôi sao 4 cánh lấp lánh
            g.setColor(C_BRICK);
            g.fill(sparkle(54, 94, 13));
            g.setColor(C_INK);
            g.fill(sparkle(250, 74, 11));

            // 3. Đĩa đệm elip dẹt bên dưới
            g.setColor(C_PLATE);
            g.fillOval(40, 206, 220, 54);
            g.setColor(C_INK);
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawOval(40, 206, 220, 54);

            // 4. Thân nhân vật: khối vòm tròn trắng kem, đáy cong ngồi trên đĩa
            Path2D body = new Path2D.Double();
            body.moveTo(88, 220);
            body.quadTo(88, 110, 150, 110);
            body.quadTo(212, 110, 212, 220);
            body.quadTo(150, 248, 88, 220);
            body.closePath();
            g.setColor(C_CREAM);
            g.fill(body);
            g.setColor(C_INK);
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(body);

            // 5. Tai nghe chụp đầu: quai vòng đỏ gạch ôm đỉnh đầu (viền nâu đen)
            g.setStroke(new BasicStroke(13f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(C_INK);
            g.drawArc(78, 104, 144, 76, 180, -180);
            g.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(C_BRICK);
            g.drawArc(78, 104, 144, 76, 180, -180);

            // 6. Hai củ tai hình bán nguyệt bo tròn áp hai bên má
            g.setColor(C_BRICK);
            g.fillRoundRect(66, 140, 28, 46, 13, 13);
            g.fillRoundRect(206, 140, 28, 46, 13, 13);
            g.setColor(C_INK);
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawRoundRect(66, 140, 28, 46, 13, 13);
            g.drawRoundRect(206, 140, 28, 46, 13, 13);

            // 7. Khuôn mặt: 2 mắt chấm, má hồng, miệng cười chữ u
            g.setColor(C_INK);
            g.fillOval(126, 164, 14, 14);
            g.fillOval(160, 164, 14, 14);
            g.setColor(C_BLUSH);
            g.fillOval(112, 190, 15, 12);
            g.fillOval(173, 190, 15, 12);
            g.setColor(C_INK);
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawArc(141, 180, 18, 16, 0, -180);

            // 8. 2 sóng âm tỏa ra bên phải củ tai phải
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawArc(240, 146, 22, 42, -70, 140);
            g.drawArc(254, 138, 34, 58, -70, 140);
        }

        /** Ngôi sao 4 cánh lấp lánh (đường cong xiên qua tâm). */
        private static Path2D sparkle(double cx, double cy, double r) {
            double w = r * 0.22;
            Path2D p = new Path2D.Double();
            p.moveTo(cx, cy - r);
            p.quadTo(cx + w, cy - w, cx + r, cy);
            p.quadTo(cx + w, cy + w, cx, cy + r);
            p.quadTo(cx - w, cy + w, cx - r, cy);
            p.quadTo(cx - w, cy - w, cx, cy - r);
            p.closePath();
            return p;
        }
    }

    private JPanel buildTwoColumnRow(JPanel left, JPanel right) {
        JPanel row = new JPanel(new GridLayout(1, 2, 12, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        row.add(left);
        row.add(right);
        return row;
    }

    private JPanel buildCheckboxRow(JCheckBox checkBox) {
        checkBox.setOpaque(false);
        checkBox.setFocusPainted(false);
        checkBox.setFont(UiTheme.REGULAR_FONT.deriveFont(13f));
        checkBox.setForeground(UiUtils.C_TEXT_PRIMARY);
        checkBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        checkBox.setBorder(new EmptyBorder(0, 0, 0, 0));

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        row.add(checkBox, BorderLayout.WEST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Math.max(24, checkBox.getPreferredSize().height)));
        return row;
    }

    private JPanel buildFieldGroup(String labelText, AppIcons.Kind fieldIcon, JTextField field) {
        JPanel group = new JPanel(new BorderLayout(0, 5));
        group.setOpaque(false);
        group.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lbl = new JLabel(labelText, new AppIcons(fieldIcon, 14, UiUtils.C_TEXT_MUTED), SwingConstants.LEFT);
        lbl.setFont(UiUtils.F_SMALL_BOLD);
        lbl.setForeground(UiUtils.C_TEXT_PRIMARY);
        group.add(lbl, BorderLayout.NORTH);

        field.setPreferredSize(new Dimension(10, 40));
        field.setMinimumSize(new Dimension(10, 40));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        group.add(field, BorderLayout.CENTER);

        group.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        return group;
    }

    private void updateRemoteFieldsEnabled() {
        boolean formEnabled = tfUsername.isEnabled();
        boolean groupMode = chkGroupServer.isSelected();
        boolean remoteEditable = formEnabled && !chkWaitForPeer.isSelected();
        tfIp.setEnabled(remoteEditable);
        tfPort.setEnabled(remoteEditable);
        tfLocalTcp.setEnabled(formEnabled && !groupMode);
        tfLocalUdp.setEnabled(formEnabled && !groupMode);
        chkWaitForPeer.setEnabled(formEnabled && !groupMode);
    }

    // ── Logic kết nối ─────────────────────────────────────────────
    /** Kiểm tra dữ liệu form rồi mở phiên {@link DesktopSession} (EDT, không chặn UI). */
    private void attemptConnect() {
        showError("");

        String username    = tfUsername.getText().trim();
        String ip          = tfIp.getText().trim();
        boolean groupMode  = chkGroupServer.isSelected();
        boolean waitForPeer = chkWaitForPeer.isSelected();

        // Validate username
        if (username.isEmpty()) {
            showError("Tên người dùng không được để trống.");
            tfUsername.requestFocusInWindow();
            return;
        }
        if (username.length() < 2) {
            showError("Tên người dùng phải có ít nhất 2 ký tự.");
            tfUsername.requestFocusInWindow();
            return;
        }

        // Validate remote IP & TCP port when connecting to peer or group server
        int remoteTcp = 0;
        if (!waitForPeer) {
            if (!ip.matches("^[\\w.:\\-]+$")) {
                showError("Địa chỉ IP không hợp lệ.");
                tfIp.requestFocusInWindow();
                return;
            }
            Integer parsedRemotePort = parsePort(tfPort, "Cổng TCP máy chủ / peer");
            if (parsedRemotePort == null) return;
            remoteTcp = parsedRemotePort;
        }

        setFormEnabled(false);
        progress.setVisible(true);
        try {
            if (groupMode) {
                com.voicechat.integration.GroupDesktopSession.open(username, ip, remoteTcp,
                        () -> {
                            progress.setVisible(false);
                            dispose();
                        },
                        error -> {
                            progress.setVisible(false);
                            setFormEnabled(true);
                            showError("Không thể kết nối: " + error.getMessage());
                        });
                return;
            }

            // Validate local TCP & UDP ports only for direct P2P mode.
            Integer localTcp = parsePort(tfLocalTcp, "TCP máy này");
            if (localTcp == null) {
                setFormEnabled(true);
                progress.setVisible(false);
                return;
            }
            Integer localUdp = parsePort(tfLocalUdp, "UDP máy này");
            if (localUdp == null) {
                setFormEnabled(true);
                progress.setVisible(false);
                return;
            }

            DesktopSession session = new DesktopSession(username);
            session.open(localTcp, localUdp, waitForPeer, ip, remoteTcp,
                    () -> {
                        progress.setVisible(false);
                        dispose();
                    },
                    error -> {
                        progress.setVisible(false);
                        setFormEnabled(true);
                        showError("Không thể kết nối: " + error.getMessage());
                    });
        } catch (RuntimeException ex) {
            progress.setVisible(false);
            setFormEnabled(true);
            showError("Không thể khởi tạo: " + ex.getMessage());
        }
    }

    private Integer parsePort(JTextField field, String fieldLabel) {
        try {
            int port = Integer.parseInt(field.getText().trim());
            if (port < 1 || port > 65535) throw new NumberFormatException();
            return port;
        } catch (NumberFormatException ex) {
            showError(fieldLabel + " phải là số nguyên từ 1 đến 65535.");
            field.requestFocusInWindow();
            return null;
        }
    }

    private void setFormEnabled(boolean enabled) {
        tfUsername.setEnabled(enabled);
        tfLocalTcp.setEnabled(enabled);
        tfLocalUdp.setEnabled(enabled);
        chkGroupServer.setEnabled(enabled);
        chkWaitForPeer.setEnabled(enabled);
        updateRemoteFieldsEnabled();
        btnConnect.setEnabled(enabled);
    }

    private void showError(String msg) {
        lblError.setText(msg.isEmpty() ? " " : msg);
    }
}
