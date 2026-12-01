package com.voicechat.ui;

import com.voicechat.integration.DesktopSession;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;

/**
 * VoiceLink LoginFrame: Màn hình đăng nhập phong cách VoiceLink hiện đại.
 * <p>Căn giữa một thẻ RoundedPanel bo góc lớn trên nền tổng thể sáng dịu mắt (C_APP_BG),
 * sử dụng RoundedTextField và RoundedButton full-width nổi bật.</p>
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
        super("VoiceLink P2P — Đăng nhập");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(520, 720);
        setMinimumSize(new Dimension(500, 700));
        setLocationRelativeTo(null);

        // Nền tổng thể sáng dịu mắt (Slate-50)
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(UiUtils.C_APP_BG);

        root.add(buildLoginCard());
        setContentPane(root);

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
        JLabel titleLbl = new JLabel("VoiceLink P2P", SwingConstants.CENTER);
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
        boolean remoteEditable = tfUsername.isEnabled() && !chkWaitForPeer.isSelected();
        tfIp.setEnabled(remoteEditable);
        tfPort.setEnabled(remoteEditable);
    }

    // ── Logic kết nối ─────────────────────────────────────────────
    private void attemptConnect() {
        showError("");

        String username    = tfUsername.getText().trim();
        String ip          = tfIp.getText().trim();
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

        // Validate local TCP & UDP ports
        Integer localTcp = parsePort(tfLocalTcp, "TCP máy này");
        if (localTcp == null) return;

        Integer localUdp = parsePort(tfLocalUdp, "UDP máy này");
        if (localUdp == null) return;

        setFormEnabled(false);
        progress.setVisible(true);
        try {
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
