package com.voicechat.ui;

import com.voicechat.common.model.ChatMessage;
import com.voicechat.common.model.PeerInfo;
import com.voicechat.common.model.RoomInfo;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.util.List;

/**
 * VoiceLink GroupChatPanel: khung trò chuyện nhóm phong cách VoiceLink.
 * <p>Bố cục: header phẳng với avatar nhóm và số thành viên dưới tên,
 * {@link ChatConversationView} dùng chung (bản tin cuộn + ô soạn tin) ở giữa.
 * Nút gọi nhóm không còn trên header — backend chưa hỗ trợ.</p>
 * <p>Lớp chỉ dựng giao diện và chuyển sự kiện qua {@link ActionCallback} — không gửi mạng.</p>
 */
public final class GroupChatPanel extends JPanel {

    /** Callback giao tiếp với ChatFrame: gửi tin vào phòng. */
    public interface ActionCallback {
        void onSendMessage(RoomInfo room, String text);
    }

    private JLabel memberCountLbl;
    private ChatConversationView conversation;

    public GroupChatPanel(RoomInfo room, String localUserId, ActionCallback callback) {
        initUi(room, localUserId, callback);
    }

    /** Dựng giao diện: header ở trên, vùng trò chuyện ở giữa. */
    private void initUi(RoomInfo room, String localUserId, ActionCallback callback) {
        setLayout(new BorderLayout());
        setBackground(UiUtils.C_CARD_BG);
        setOpaque(true);

        add(buildHeader(room), BorderLayout.NORTH);

        conversation = new ChatConversationView(localUserId, text -> {
            if (callback != null) callback.onSendMessage(room, text);
        });
        add(conversation, BorderLayout.CENTER);
    }

    // ── Header ────────────────────────────────────────────────────
    private JPanel buildHeader(RoomInfo room) {
        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setBackground(UiUtils.C_CARD_BG);
        header.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, UiUtils.C_BORDER),
                new EmptyBorder(11, 20, 11, 20)
        ));

        // Trái: Avatar nhóm + Tên + Số thành viên
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);

        UiUtils.AvatarBadge avatar = new UiUtils.AvatarBadge(room.name(), 42, true, false, false);
        left.add(avatar);

        JPanel info = new JPanel(new GridLayout(2, 1, 0, 2));
        info.setOpaque(false);

        JLabel nameLbl = new JLabel(room.name());
        nameLbl.setFont(UiUtils.F_HEADING);
        nameLbl.setForeground(UiUtils.C_TEXT_PRIMARY);

        memberCountLbl = new JLabel("1 thành viên");
        memberCountLbl.setFont(UiTheme.REGULAR_FONT.deriveFont(12.5f));
        memberCountLbl.setForeground(UiUtils.C_TEXT_MUTED);

        info.add(nameLbl);
        info.add(memberCountLbl);
        left.add(info);
        header.add(left, BorderLayout.WEST);

        // Phải: chỉ còn nút tìm kiếm (đã bỏ nút gọi nhóm).
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        JButton search = new JButton(new AppIcons(AppIcons.Kind.SEARCH, 18, UiUtils.C_TEXT_MUTED));
        search.setPreferredSize(new Dimension(36, 36));
        search.setToolTipText("Tìm trong cuộc trò chuyện");
        search.setBorderPainted(false);
        search.setContentAreaFilled(false);
        search.setFocusPainted(false);
        right.add(search);
        header.add(right, BorderLayout.EAST);

        return header;
    }

    // ── Số thành viên ─────────────────────────────────────────────

    /** Cập nhật số thành viên trên header (tối thiểu "1 thành viên" — có mình). */
    public void setMembers(List<PeerInfo> members) {
        int count = Math.max(1, members == null ? 0 : members.size());
        memberCountLbl.setText(count + " thành viên");
    }

    // ── API gửi/nhận (được ChatFrame gọi trên EDT) ────────────────

    /** Gửi một tin nhắn từ mạng vào bản tin (tự cuộn xuống đáy). */
    public void appendMessage(ChatMessage msg) {
        conversation.appendMessage(msg);
    }

    /** Tải lại toàn bộ lịch sử trò chuyện nhóm. */
    public void loadHistory(List<ChatMessage> history) {
        conversation.loadHistory(history);
    }
}
