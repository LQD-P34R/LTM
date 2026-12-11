package com.voicechat.ui;

import com.voicechat.common.model.ChatMessage;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * VoiceLink ChatConversationView: vùng trò chuyện dùng chung cho chat 1-1 và chat nhóm.
 * <p>Gộp 3 phần trước đây tách rời vào một lớp duy nhất, tái sử dụng bởi
 * {@link DirectChatPanel} và {@link GroupChatPanel}:</p>
 * <ul>
 *   <li>bản tin cuộn (JScrollPane + transcript tự co giãn theo viewport),</li>
 *   <li>hàng bong bóng tin nhắn ({@link ChatBubbleRenderer}),</li>
 *   <li>ô soạn tin nhắn ở đáy ({@link InputComposer}).</li>
 * </ul>
 * <p>Lớp chỉ vẽ và điều phối giao diện — không gửi yêu cầu mạng.</p>
 */
public final class ChatConversationView extends JPanel {

    /** Vùng chứa các hàng tin nhắn (BoxLayout dọc, tự cuộn theo JScrollPane). */
    private final JPanel messageContainer = new JPanel();
    /** Bề rộng transcript bám theo viewport để bong bóng cuộn sát mép phải. */
    private final JPanel messageStack = new MessageViewportPanel();
    /** Người dùng local — xác định bong bóng "của tôi" bên phải, của người khác bên trái. */
    private final String localUserId;
    private final InputComposer composer;
    private JScrollPane scrollPane;
    /** Ngày gần nhất đã vẽ badge — dùng chèn badge ngày mới khi đổi ngày. */
    private LocalDate lastRenderedDate;

    /**
     * @param localUserId id người dùng local để phân biệt tin gửi/nhận
     * @param onSend     callback gửi tin khi người dùng bấm Enter hoặc nút Gửi
     */
    public ChatConversationView(String localUserId, InputComposer.SendListener onSend) {
        this.localUserId = localUserId;
        composer = new InputComposer(onSend);
        initUi(onSend);
    }

    /** Dựng toàn bộ giao diện: vùng cuộn tin nhắn + ô soạn tin ở đáy. */
    private void initUi(InputComposer.SendListener onSend) {
        setLayout(new BorderLayout());
        setBackground(UiUtils.C_CARD_BG);
        setOpaque(true);

        add(buildTranscript(), BorderLayout.CENTER);
        add(composer, BorderLayout.SOUTH);
    }

    /** Vùng cuộn tin nhắn: nền kem, không viền, cuộn dọc mượt 16px/lần. */
    private JScrollPane buildTranscript() {
        messageContainer.setLayout(new BoxLayout(messageContainer, BoxLayout.Y_AXIS));
        messageContainer.setBackground(UiUtils.C_CARD_BG);
        messageContainer.setOpaque(true);
        messageContainer.setBorder(new EmptyBorder(12, 16, 12, 4));

        messageStack.setBackground(UiUtils.C_CARD_BG);
        messageStack.setOpaque(true);
        messageStack.add(messageContainer, BorderLayout.CENTER);

        scrollPane = new JScrollPane(messageStack);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setBackground(UiUtils.C_CARD_BG);
        scrollPane.setOpaque(true);
        scrollPane.getViewport().setBackground(UiUtils.C_CARD_BG);
        scrollPane.getViewport().setOpaque(true);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setViewportBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        return scrollPane;
    }

    // ── Thao tác trên bản tin ─────────────────────────────────────

    /** Thêm một tin nhắn vào cuối bản tin, tự cuộn xuống đáy. */
    public void appendMessage(ChatMessage msg) {
        appendRow(msg);
        messageContainer.revalidate();
        scrollToBottom();
    }

    /** Tải lại toàn bộ bản tin (xóa cũ, vẽ lại theo thứ tự thời gian). */
    public void loadHistory(java.util.List<ChatMessage> history) {
        messageContainer.removeAll();
        lastRenderedDate = null;
        for (ChatMessage msg : history) {
            appendRow(msg);
        }
        messageContainer.revalidate();
        messageContainer.repaint();
        scrollToBottom();
    }

    public void setInputEnabled(boolean enabled) { composer.setInputEnabled(enabled); }

    public void restoreDraft(String text) { composer.restoreDraft(text); }

    public void requestInputFocus() { composer.requestInputFocus(); }

    /** Vẽ một hàng: badge ngày (nếu đổi ngày) + bong bóng + khoảng cách 8px. */
    private void appendRow(ChatMessage msg) {
        LocalDate date = msg.sentAt().atZone(ZoneId.systemDefault()).toLocalDate();
        if (!date.equals(lastRenderedDate)) {
            messageContainer.add(dateBadge(date));
            lastRenderedDate = date;
        }
        ChatBubbleRenderer bubble = new ChatBubbleRenderer(msg, localUserId);
        boolean sentByMe = msg.senderId().equals(localUserId);
        JPanel row = new JPanel(new FlowLayout(sentByMe ? FlowLayout.RIGHT : FlowLayout.LEFT, 20, 4));
        row.setOpaque(false);
        row.add(bubble);
        messageContainer.add(row);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        messageContainer.add(Box.createVerticalStrut(8));
    }

    /** Badge ngày "T2 01/12/2026" dạng viên thuốc căn giữa giữa hai ngày khác nhau. */
    private JComponent dateBadge(LocalDate date) {
        String[] days = {"CN", "T2", "T3", "T4", "T5", "T6", "T7"};
        String label = days[date.getDayOfWeek().getValue() % 7] + " "
                + date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        JPanel outer = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 10));
        outer.setOpaque(false);
        UiUtils.RoundedButton pill = new UiUtils.RoundedButton(
                label, UiUtils.C_PRIMARY_LIGHT, UiUtils.C_TEXT_PRIMARY, 12);
        pill.setFont(UiTheme.SEMIBOLD_FONT.deriveFont(11.5f));
        pill.setBorder(new EmptyBorder(4, 12, 4, 12));
        pill.setFocusable(false);
        outer.add(pill);
        outer.setMaximumSize(new Dimension(Integer.MAX_VALUE, pill.getPreferredSize().height + 20));
        return outer;
    }

    /** Cuộn thanh dọc xuống tận đáy sau khi thêm tin (trên EDT). */
    private void scrollToBottom() {
        SwingUtilities.invokeLater(() -> {
            JScrollBar v = scrollPane.getVerticalScrollBar();
            v.setValue(v.getMaximum());
        });
    }

    /**
     * Bề rộng transcript bám theo viewport thật: luôn theo dõi chiều rộng cửa sổ
     * cuộn để các bong bóng tự đóng khung đúng mép phải sau khi resize.
     */
    private static final class MessageViewportPanel extends JPanel implements Scrollable {
        MessageViewportPanel() { super(new BorderLayout()); }

        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return Math.max(16, r.height - 16); }
    }
}

/**
 * Ô soạn tin nhắn dạng viên thuốc ở đáy khung chat: nút đính kèm, ô nhập bo tròn,
 * nút biểu tượng cảm xúc và nút gửi tròn xanh ở bên phải.
 * <p>Enter trong ô nhập hoặc bấm nút Gửi đều gọi {@link SendListener}; tin rỗng bị bỏ qua.</p>
 */
final class InputComposer extends JPanel {

    @FunctionalInterface
    public interface SendListener { void onSend(String text); }

    private final JTextField inputField = new JTextField() {
        @Override protected void paintComponent(Graphics g) {
            UiUtils.paintWithAntiAliasing(g, super::paintComponent);
        }
    };
    private final SendListener sendListener;

    InputComposer(SendListener listener) {
        this.sendListener = listener;
        initUi();
        bindEvents();
    }

    /** Dựng bố cục: nút đính kèm (trái) — ô nhập bo tròn (giữa) — nút gửi (phải). */
    private void initUi() {
        setLayout(new BorderLayout(10, 0));
        setBackground(UiUtils.C_CARD_BG);
        setBorder(BorderFactory.createCompoundBorder(
                new javax.swing.border.MatteBorder(1, 0, 0, 0, UiUtils.C_BORDER),
                new EmptyBorder(8, 14, 8, 14)));

        add(iconButton(AppIcons.Kind.ATTACH, "Đính kèm", UiUtils.C_TEXT_MUTED, 32), BorderLayout.WEST);
        add(buildFieldShell(), BorderLayout.CENTER);
        add(buildSendButton(), BorderLayout.EAST);

        setPreferredSize(new Dimension(0, 64));
    }

    /** Vùng ô nhập: nền be bo tròn 12px vẽ bằng Java2D + ô chữ + nút cảm xúc. */
    private JPanel buildFieldShell() {
        JPanel shell = new JPanel(new BorderLayout());
        shell.setOpaque(false);
        shell.setBorder(new EmptyBorder(0, 2, 0, 2));

        JPanel fieldSurface = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UiUtils.enableAntiAliasing(g2);
                g2.setColor(UiUtils.C_BEIGE_FIELD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(UiUtils.C_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        fieldSurface.setOpaque(false);
        fieldSurface.setBorder(new EmptyBorder(0, 4, 0, 4));

        inputField.setFont(UiUtils.F_BODY);
        inputField.setForeground(UiUtils.C_TEXT_PRIMARY);
        inputField.setOpaque(false);
        inputField.setBorder(new EmptyBorder(8, 12, 8, 4));
        inputField.setToolTipText("Nhập tin nhắn");

        fieldSurface.add(inputField, BorderLayout.CENTER);
        fieldSurface.add(iconButton(AppIcons.Kind.SMILE, "Biểu tượng cảm xúc", UiUtils.C_TEXT_MUTED, 30),
                BorderLayout.EAST);
        shell.add(fieldSurface, BorderLayout.CENTER);
        return shell;
    }

    /** Nút gửi tròn xanh: nền tròn tự vẽ bằng Java2D, icon máy giấy vector. */
    private JButton buildSendButton() {
        JButton send = new JButton(new AppIcons(AppIcons.Kind.SEND, 17, UiUtils.C_TEXT_PRIMARY)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UiUtils.enableAntiAliasing(g2);
                g2.setColor(UiUtils.C_PRIMARY);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        send.setPreferredSize(new Dimension(38, 38));
        send.setMinimumSize(new Dimension(38, 38));
        send.setOpaque(false);
        send.setContentAreaFilled(false);
        send.setBorderPainted(false);
        send.setFocusPainted(false);
        send.setToolTipText("Gửi tin nhắn (Enter)");
        send.addActionListener(e -> handleSend());
        sendButton = send;
        return send;
    }

    /** Nút icon nhỏ bo tròn: nền trong suốt, chỉ giữ tooltip và con trỏ tay. */
    private JButton iconButton(AppIcons.Kind kind, String tooltip, Color color, int size) {
        JButton button = new JButton(new AppIcons(kind, 16, color));
        button.setToolTipText(tooltip);
        button.setPreferredSize(new Dimension(size, size));
        button.setMinimumSize(new Dimension(size, size));
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** Gắn sự kiện: Enter trong ô nhập và nút gửi đều gọi handleSend(). */
    private void bindEvents() {
        inputField.addActionListener(e -> handleSend());
    }

    /** Gửi tin (bỏ qua rỗng), xóa ô và giữ focus để gõ tiếp. */
    private void handleSend() {
        if (!inputField.isEnabled() || !sendButton.isEnabled()) return;
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;
        if (sendListener != null) sendListener.onSend(text);
        inputField.setText("");
        inputField.requestFocusInWindow();
    }

    /** Lấy nội dung hiện tại của ô nhập (đã trim). */
    public String getText() { return inputField.getText().trim(); }

    /** Đặt nội dung cho ô nhập (dùng khi khôi phục bản nháp). */
    public void setText(String text) { inputField.setText(text == null ? "" : text); }

    public void setInputEnabled(boolean enabled) {
        inputField.setEnabled(enabled);
        sendButton.setEnabled(enabled);
    }

    private JButton sendButton;

    public void restoreDraft(String text) {
        if (inputField.getText().isEmpty()) setText(text);
    }

    public void requestInputFocus() { inputField.requestFocusInWindow(); }

}

/**
 * Một hàng bong bóng tin nhắn responsive: tin của tôi bám mép phải, tin người khác
 * có avatar bên trái. Tự đo chiều rộng theo viewport (72%) và đóng khung lại sau khi resize.
 */
final class ChatBubbleRenderer extends JPanel {

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
    private static final int ARC = 20;
    private static final int PAD_WIDTH = 32;

    private final boolean mine;
    private final JPanel bubble;
    private final JTextArea content;
    private final JLabel sender;
    private final JLabel timestamp;

    ChatBubbleRenderer(ChatMessage msg, String localUserId) {
        this.mine = msg.senderId() != null && msg.senderId().equalsIgnoreCase(localUserId);
        setLayout(new BorderLayout());
        setOpaque(false);
        // Cách lề phải 12px, cách lề trái 16px.
        setBorder(new EmptyBorder(4, 12, 4, 2));

        bubble = buildBubble();
        sender = buildSender(msg);
        content = buildContent(msg);
        timestamp = buildTimestamp(msg);
        buildBody();

        if (mine) {
            // Đẩy trực tiếp sát sang mép phải.
            add(bubble, BorderLayout.EAST);
        } else {
            add(buildIncomingGroup(msg), BorderLayout.WEST);
        }

        updateForAvailableWidth(650);
    }

    /** Nền bong bóng bo tròn 20px: xanh pastel (nhận) hoặc đỏ rượu (gửi). */
    private JPanel buildBubble() {
        JPanel panel = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UiUtils.enableAntiAliasing(g2);
                g2.setColor(mine ? UiUtils.C_BUBBLE_OUTGOING : UiUtils.C_BUBBLE_INCOMING);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), ARC, ARC);
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(10, 16, 10, 16));
        return panel;
    }

    /** Tên người gửi — chỉ hiển thị trên bong bóng của người khác. */
    private JLabel buildSender(ChatMessage msg) {
        JLabel lbl = new JLabel(msg.senderId());
        lbl.setFont(UiUtils.F_SMALL_BOLD);
        lbl.setForeground(UiUtils.C_TEXT_PRIMARY);
        lbl.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        return lbl;
    }

    /** Nội dung tin: JTextArea không sửa được, tự xuống dòng theo từ, chữ AA mượt. */
    private JTextArea buildContent(ChatMessage msg) {
        JTextArea area = new JTextArea(msg.text() == null ? "" : msg.text().trim()) {
            @Override protected void paintComponent(Graphics g) {
                UiUtils.paintWithAntiAliasing(g, super::paintComponent);
            }
        };
        area.setFont(UiUtils.F_BODY);
        area.setForeground(mine ? Color.WHITE : UiUtils.C_TEXT_PRIMARY);
        area.setOpaque(false);
        area.setEditable(false);
        area.setFocusable(false);
        area.setMargin(new Insets(0, 0, 0, 0));
        area.setBorder(new EmptyBorder(0, 0, 4, 0));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        return area;
    }

    /** Dưới cùng bong bóng: thời gian gửi "HH:mm". */
    private JLabel buildTimestamp(ChatMessage msg) {
        JLabel lbl = new JLabel(TIME_FMT.format(msg.sentAt()), SwingConstants.LEFT);
        lbl.setFont(UiTheme.REGULAR_FONT.deriveFont(11f));
        lbl.setForeground(mine ? new Color(255, 251, 242, 220) : UiUtils.C_TEXT_MUTED);
        lbl.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        return lbl;
    }

    /** Ghép nội dung + thời gian vào bong bóng. */
    private void buildBody() {
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(content, BorderLayout.CENTER);
        body.add(timestamp, BorderLayout.SOUTH);
        bubble.add(body, BorderLayout.CENTER);
        if (!mine) {
            sender.setBorder(new EmptyBorder(0, 0, 4, 0));
            bubble.add(sender, BorderLayout.NORTH);
        }
    }

    /** Cụm trái: avatar 28px + bong bóng (chỉ dùng cho tin của người khác). */
    private JPanel buildIncomingGroup(ChatMessage msg) {
        JPanel leftGroup = new JPanel(new BorderLayout(8, 0));
        leftGroup.setOpaque(false);
        JPanel avatarWrap = new JPanel(new BorderLayout());
        avatarWrap.setOpaque(false);
        avatarWrap.add(new UiUtils.AvatarBadge(msg.senderId(), 28, false, false, false),
                BorderLayout.NORTH);
        leftGroup.add(avatarWrap, BorderLayout.WEST);
        leftGroup.add(bubble, BorderLayout.CENTER);
        return leftGroup;
    }

    /** Chiều rộng viewport thật (đủ để bong bóng bám sát mép phải), mặc định 650px. */
    private int availableWidth() {
        Container parent = getParent();
        while (parent != null) {
            if (parent instanceof JViewport viewport && viewport.getWidth() > 0) {
                return viewport.getWidth();
            }
            parent = parent.getParent();
        }
        return 650;
    }

    /** Đo và đóng khung bong bóng theo độ rộng cho trước: 72% viewport, tối thiểu 140px. */
    private void updateForAvailableWidth(int viewportWidth) {
        int maxBubbleWidth = Math.max(140, (int) (viewportWidth * 0.72));
        FontMetrics metrics = content.getFontMetrics(content.getFont());
        FontMetrics timeMetrics = timestamp.getFontMetrics(timestamp.getFont());

        int maxTextWidth = Math.max(60, maxBubbleWidth - PAD_WIDTH - (!mine ? 36 : 0));
        String[] lines = content.getText().split("\\R", -1);
        int widestLine = Math.max(timeMetrics.stringWidth(timestamp.getText()),
                UiUtils.measureTextWidth(timestamp.getFont(), timestamp.getText())) + 8;
        for (String line : lines) {
            int lineWidth = Math.max(metrics.stringWidth(line),
                    UiUtils.measureTextWidth(content.getFont(), line)) + 8;
            widestLine = Math.max(widestLine, lineWidth);
        }

        int textWidth = Math.min(maxTextWidth, widestLine);
        content.setPreferredSize(null);
        content.setSize(new Dimension(textWidth, Short.MAX_VALUE));
        Dimension pref = content.getPreferredSize();
        int textHeight = Math.max(metrics.getHeight(), pref.height) + 4;
        content.setPreferredSize(new Dimension(textWidth, textHeight));

        int bubbleWidth = textWidth + PAD_WIDTH;
        int senderHeight = mine ? 0 : sender.getPreferredSize().height + 4;
        int timeHeight = timeMetrics.getHeight() + 2;
        int bubbleHeight = textHeight + senderHeight + timeHeight + 20;

        Dimension bubbleDim = new Dimension(bubbleWidth, bubbleHeight);
        bubble.setPreferredSize(bubbleDim);
        bubble.setMinimumSize(bubbleDim);
        bubble.setMaximumSize(bubbleDim);
        revalidate();
    }

    @Override
    public Dimension getPreferredSize() {
        updateForAvailableWidth(availableWidth());
        return super.getPreferredSize();
    }

    /** Giới hạn chiều cao hàng theo bong bóng vừa đo. */
    private void refreshHeightConstraint(int width) {
        updateForAvailableWidth(width);
        Dimension preferred = super.getPreferredSize();
        setMaximumSize(new Dimension(Integer.MAX_VALUE, preferred.height));
    }

    /** Sau khi lên cây giao diện: theo dõi viewport để đo lại sau mỗi lần resize. */
    @Override
    public void addNotify() {
        super.addNotify();
        SwingUtilities.invokeLater(() -> {
            Container p = getParent();
            while (p != null && !(p instanceof JViewport)) {
                p = p.getParent();
            }
            if (p instanceof JViewport viewport) {
                viewport.addComponentListener(new java.awt.event.ComponentAdapter() {
                    @Override public void componentResized(java.awt.event.ComponentEvent e) {
                        refreshHeightConstraint(viewport.getWidth());
                    }
                });
                refreshHeightConstraint(viewport.getWidth());
            }
        });
    }
}
