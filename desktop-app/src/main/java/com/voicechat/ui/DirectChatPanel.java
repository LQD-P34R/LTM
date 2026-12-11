package com.voicechat.ui;

import com.voicechat.common.model.ChatMessage;
import com.voicechat.common.model.PeerInfo;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.util.List;

/**
 * VoiceLink DirectChatPanel: khung chat 1-1 với một peer.
 * <p>Bố cục ba lớp phẳng hiện đại: header (avatar + tên + trạng thái "Đang hoạt động"
 * với chấm xanh + nút "Gọi thoại" bo tròn) ở trên, {@link ChatConversationView}
 * dùng chung (bản tin cuộn + ô soạn tin viên thuốc) ở dưới.</p>
 * <p>Lớp chỉ dựng giao diện và chuyển sự kiện qua {@link ActionCallback} — không gửi mạng.</p>
 */
public final class DirectChatPanel extends JPanel {

    /** Callback giao tiếp với ChatFrame: gửi tin và yêu cầu gọi thoại. */
    public interface ActionCallback {
        void onSendMessage(PeerInfo peer, String text);
        void onCallRequested(PeerInfo peer);
    }

    /** Trạng thái online của peer — cập nhật qua setConnected(true/false). */
    private UiUtils.AvatarBadge avatar;
    private JLabel statusLbl;
    private String peerUsername;
    /** Vùng trò chuyện dùng chung: bản tin + ô soạn tin. */
    private ChatConversationView conversation;
    private boolean connected;
    private boolean sending;

    public DirectChatPanel(PeerInfo peer, String localUserId, ActionCallback callback) {
        initUi(peer, localUserId, callback);
    }

    /** Dựng giao diện: header ở trên, vùng trò chuyện ở giữa. */
    private void initUi(PeerInfo peer, String localUserId, ActionCallback callback) {
        setLayout(new BorderLayout());
        setBackground(UiUtils.C_CARD_BG);
        setOpaque(true);

        add(buildHeader(peer, callback), BorderLayout.NORTH);

        conversation = new ChatConversationView(localUserId, text -> {
            if (callback != null) callback.onSendMessage(peer, text);
        });
        add(conversation, BorderLayout.CENTER);
    }

    // ── Header phẳng hiện đại ─────────────────────────────────────
    private JPanel buildHeader(PeerInfo peer, ActionCallback callback) {
        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setBackground(UiUtils.C_CARD_BG);
        header.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, UiUtils.C_BORDER),
                new EmptyBorder(11, 20, 11, 20)
        ));

        // Bên trái: AvatarBadge + Tên + Trạng thái
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);

        peerUsername = peer.username();
        avatar = new UiUtils.AvatarBadge(peer.username(), 42, false, false, true);
        left.add(avatar);

        JPanel info = new JPanel(new GridLayout(2, 1, 0, 2));
        info.setOpaque(false);

        JLabel nameLbl = new JLabel(peer.username());
        nameLbl.setFont(UiUtils.F_HEADING);
        nameLbl.setForeground(UiUtils.C_TEXT_PRIMARY);

        statusLbl = new JLabel("Trạng thái chưa rõ  •  @" + peer.username());
        statusLbl.setFont(UiUtils.F_SMALL);
        statusLbl.setForeground(UiUtils.C_TEXT_MUTED);

        info.add(nameLbl);
        info.add(statusLbl);
        left.add(info);
        header.add(left, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        JButton search = new JButton(new AppIcons(AppIcons.Kind.SEARCH, 18, UiUtils.C_TEXT_MUTED));
        search.setPreferredSize(new Dimension(36, 36));
        search.setToolTipText("Tìm trong cuộc trò chuyện");
        search.setBorderPainted(false);
        search.setContentAreaFilled(false);
        search.setFocusPainted(false);

        // Nút gọi thoại P2P tới peer đang mở (mở CallPanel + kết nối âm thanh UDP).
        UiUtils.RoundedButton callBtn = new UiUtils.RoundedButton(
                "Gọi thoại", UiUtils.C_PRIMARY, UiUtils.C_TEXT_PRIMARY, 12);
        callBtn.setIcon(new AppIcons(AppIcons.Kind.HEADSET, 16, UiUtils.C_TEXT_PRIMARY));
        callBtn.setPreferredSize(new Dimension(136, 36));
        callBtn.setMinimumSize(new Dimension(136, 36));
        callBtn.setMaximumSize(new Dimension(136, 36));
        callBtn.addActionListener(e -> {
            if (callback != null) callback.onCallRequested(peer);
        });

        actions.add(search);
        actions.add(callBtn);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    // ── Trạng thái online ─────────────────────────────────────────
    /**
     * Đồng bộ trạng thái online của peer lên header: chấm tròn góc dưới avatar
     * (xanh C_ONLINE khi kết nối, xám khi ngắt) và dòng phụ đề dưới tên.
     */
    public void setConnected(boolean online) {
        connected = online;
        if (statusLbl != null) {
            statusLbl.setText((online ? "Đang hoạt động" : "Trạng thái chưa rõ") + "  •  @" + peerUsername);
            statusLbl.setForeground(online ? UiUtils.C_ONLINE : UiUtils.C_TEXT_MUTED);
        }
        if (avatar != null) avatar.setOnline(online);
        conversation.setInputEnabled(connected && !sending);
    }

    // ── API gửi/nhận (được ChatFrame gọi trên EDT) ────────────────

    /** Gửi một tin nhắn từ mạng vào bản tin (tự cuộn xuống đáy). */
    public void appendMessage(ChatMessage msg) {
        conversation.appendMessage(msg);
    }

    /** Tải lại toàn bộ lịch sử trò chuyện 1-1. */
    public void loadHistory(List<ChatMessage> history) {
        conversation.loadHistory(history);
    }

    /**
     * Tạm khóa/mở việc gửi khi đang chờ phản hồi mạng.
     */
    public void setSending(boolean sending) {
        this.sending = sending;
        conversation.setInputEnabled(connected && !sending);
    }

    /** Khôi phục bản nháp tin nhắn gửi thất bại vào ô soạn tin. */
    public void restoreFailedMessage(String text) {
        setSending(false);
        conversation.restoreDraft(text);
        if (connected) conversation.requestInputFocus();
    }
}
