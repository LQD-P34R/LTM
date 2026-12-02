package com.voicechat.ui;

import com.voicechat.common.model.PeerInfo;
import com.voicechat.common.model.RoomInfo;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.util.List;

/** Persistent fourth column for peer profile and group members. */
public final class ChatInfoPanel extends JPanel {
    public interface Actions {
        void onCallPeer(PeerInfo peer);
        void onCallGroup(RoomInfo room);
        void onShowHistory(PeerInfo peer);
        default void onLeaveGroup(RoomInfo room) { }
    }
    private final Actions actions;
    /** Thành viên hiển thị trong phòng: chỉ các peer thực tế đang kết nối trong phiên TCP/Server. */
    private List<PeerInfo> connectedPeers = List.of();
    private RoomInfo currentRoom;
    /** Peer đang xem ở cột info — dùng để render lại khi trạng thái online đổi. */
    private PeerInfo currentUser;
    public ChatInfoPanel(Actions actions) {
        this.actions = actions;
        initUi();
    }

    /** Dựng cột info: kích thước cố định 280px, viền trái 1px, mặc định trạng thái rỗng. */
    private void initUi() {
        setPreferredSize(new Dimension(280, 0));
        setMinimumSize(new Dimension(280, 0));
        setBackground(UiUtils.C_CARD_BG);
        setOpaque(true);
        setBorder(new MatteBorder(0, 1, 0, 0, UiUtils.C_BORDER));
        showEmpty();
    }
    public void setConnectedPeers(List<PeerInfo> peers) {
        this.connectedPeers = peers == null ? List.of() : peers;
        // Render lại view đang hiển thị để chấm trạng thái online cập nhật ngay.
        if (currentRoom != null) showRoom(currentRoom);
        else if (currentUser != null) showPeer(currentUser);
    }
    public void showEmpty() {
        currentRoom = null;
        currentUser = null;
        removeAll(); setLayout(new GridBagLayout()); setBackground(UiUtils.C_CARD_BG);
        JLabel hint=new JLabel("Chọn một cuộc trò chuyện",SwingConstants.CENTER);
        hint.setFont(UiUtils.F_SMALL); hint.setForeground(UiUtils.C_TEXT_MUTED); add(hint);
        revalidate(); repaint();
    }
    public void showPeer(PeerInfo peer) {
        currentRoom = null;
        currentUser = peer;
        removeAll(); setLayout(new BorderLayout()); setBackground(UiUtils.C_CARD_BG);
        JPanel body=new JPanel(); body.setOpaque(false); body.setBorder(new EmptyBorder(28,14,14,14));
        body.setLayout(new BoxLayout(body,BoxLayout.Y_AXIS));
        // Chấm trạng thái góc avatar: xanh khi peer đang kết nối TCP/P2P (cùng nguồn với DirectChatPanel/Sidebar).
        boolean online=connectedPeers.stream().anyMatch(p->p.id().equals(peer.id()));
        UiUtils.AvatarBadge avatar=new UiUtils.AvatarBadge(peer.username(),72,false,online,true);
        avatar.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel name=label(peer.username(),UiTheme.SEMIBOLD_FONT.deriveFont(16f),UiUtils.C_TEXT_PRIMARY);
        JLabel handle=label("@"+peer.username(),UiTheme.REGULAR_FONT.deriveFont(12.5f),UiUtils.C_TEXT_MUTED);
        name.setAlignmentX(Component.CENTER_ALIGNMENT); handle.setAlignmentX(Component.CENTER_ALIGNMENT);
        body.add(avatar); body.add(Box.createVerticalStrut(10)); body.add(name); body.add(Box.createVerticalStrut(3)); body.add(handle);
        body.add(Box.createVerticalStrut(28));
        JLabel recent=label("Gần đây với "+peer.username(),UiUtils.F_BODY_BOLD,UiUtils.C_TEXT_PRIMARY);
        recent.setAlignmentX(Component.CENTER_ALIGNMENT); recent.setHorizontalAlignment(SwingConstants.CENTER); body.add(recent); body.add(Box.createVerticalStrut(10));
        body.add(recentItem("Cuộc gọi đi", "Hôm nay, 09:32", AppIcons.Kind.ARROW_OUT,UiUtils.C_PRIMARY));
        body.add(recentItem("Cuộc gọi nhỡ", "Hôm qua, 20:15", AppIcons.Kind.ARROW_MISSED,UiUtils.C_DANGER));
        JPanel lower=new JPanel(); lower.setOpaque(false); lower.setLayout(new BoxLayout(lower,BoxLayout.Y_AXIS));
        lower.setBorder(new EmptyBorder(10,14,14,14));
        UiUtils.RoundedButton history=new UiUtils.RoundedButton("Xem toàn bộ lịch sử",Color.WHITE,UiUtils.C_TEXT_PRIMARY,12);
        history.setPreferredSize(new Dimension(240,36)); history.setMinimumSize(new Dimension(240,36)); history.setMaximumSize(new Dimension(240,36));
        history.setBorderColor(UiUtils.C_BORDER); history.addActionListener(e->{if(actions!=null)actions.onShowHistory(peer);});
        history.setAlignmentX(Component.CENTER_ALIGNMENT); lower.add(history);
        JScrollPane scroll=new JScrollPane(body);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null); scroll.setBackground(UiUtils.C_CARD_BG); scroll.setOpaque(true);
        scroll.getViewport().setBackground(UiUtils.C_CARD_BG); scroll.getViewport().setOpaque(true);
        add(scroll,BorderLayout.CENTER); add(lower,BorderLayout.SOUTH);
        revalidate(); repaint();
    }
    public void showRoom(RoomInfo room) {
        currentRoom = room;
        currentUser = null;
        removeAll(); setLayout(new BorderLayout()); setBackground(UiUtils.C_CARD_BG);
        JPanel top=new JPanel(); top.setOpaque(false); top.setBorder(new EmptyBorder(24,16,16,16)); top.setLayout(new BoxLayout(top,BoxLayout.Y_AXIS));
        JPanel groupAvatar=new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics g) { Graphics2D g2=(Graphics2D)g.create(); UiUtils.enableAntiAliasing(g2); g2.setColor(UiUtils.C_PRIMARY_LIGHT); g2.fillRoundRect(0,0,64,64,18,18); g2.dispose(); super.paintComponent(g); }
        };
        groupAvatar.setOpaque(false); groupAvatar.setPreferredSize(new Dimension(64,64)); groupAvatar.setMaximumSize(new Dimension(64,64)); groupAvatar.setAlignmentX(Component.CENTER_ALIGNMENT);
        String initials=UiUtils.getInitials(room.name()); JLabel initialsLabel=label(initials,UiTheme.SEMIBOLD_FONT.deriveFont(20f),UiUtils.C_TEXT_PRIMARY); groupAvatar.add(initialsLabel); top.add(groupAvatar); top.add(Box.createVerticalStrut(12));
        JLabel groupName=label(room.name(),UiTheme.SEMIBOLD_FONT.deriveFont(16f),UiUtils.C_TEXT_PRIMARY); groupName.setAlignmentX(Component.CENTER_ALIGNMENT); top.add(groupName); top.add(Box.createVerticalStrut(4));
        // Tối thiểu "1 thành viên" (tính cả người dùng hiện tại) — khớp với header GroupChatPanel.
        JLabel count=label(Math.max(1,connectedPeers.size())+" thành viên",UiTheme.REGULAR_FONT.deriveFont(12.5f),UiUtils.C_TEXT_MUTED); count.setAlignmentX(Component.CENTER_ALIGNMENT); top.add(count); top.add(Box.createVerticalStrut(16));
        UiUtils.RoundedButton call=new UiUtils.RoundedButton("Gọi nhóm",UiUtils.C_BEIGE_FIELD,UiUtils.C_TEXT_PRIMARY,12); call.setIcon(new AppIcons(AppIcons.Kind.PHONE,15,UiUtils.C_TEXT_PRIMARY)); call.setPreferredSize(new Dimension(248,38)); call.setMaximumSize(new Dimension(248,38)); call.setAlignmentX(Component.CENTER_ALIGNMENT); call.addActionListener(e->{if(actions!=null)actions.onCallGroup(room);}); top.add(call); top.add(Box.createVerticalStrut(8));
        JLabel note=label("Chưa khả dụng: backend chưa hỗ trợ gọi nhóm.",UiUtils.F_SMALL,UiUtils.C_TEXT_MUTED); note.setAlignmentX(Component.CENTER_ALIGNMENT); note.setHorizontalAlignment(SwingConstants.CENTER); top.add(note); add(top,BorderLayout.NORTH);
        JPanel body=new JPanel(); body.setOpaque(false); body.setBorder(new EmptyBorder(8,16,8,16)); body.setLayout(new BoxLayout(body,BoxLayout.Y_AXIS));
        JPanel headingWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        headingWrap.setOpaque(false);
        headingWrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        headingWrap.add(label("THÀNH VIÊN", UiUtils.F_SMALL_BOLD, UiUtils.C_TEXT_MUTED));
        body.add(headingWrap);
        body.add(Box.createVerticalStrut(10));
        if (connectedPeers.isEmpty()) {
            JLabel noPeers=label("Chưa có thành viên nào kết nối trong phiên TCP/Server.",UiUtils.F_SMALL,UiUtils.C_TEXT_MUTED);
            noPeers.setAlignmentX(Component.LEFT_ALIGNMENT); body.add(noPeers);
        } else {
            for (PeerInfo peer : connectedPeers) addMember(body,peer.username(),"Online",true);
        }
        JPanel lower=new JPanel(); lower.setOpaque(false); lower.setLayout(new BoxLayout(lower,BoxLayout.Y_AXIS));
        lower.setBorder(new EmptyBorder(12,16,20,16));
        // Nút "Rời nhóm" đồng bộ style secondary với nút "Xem toàn bộ lịch sử":
        // nền trắng, bo góc 12, viền mảnh C_BORDER, giữ chữ đỏ cảnh báo + sự kiện rời nhóm.
        UiUtils.RoundedButton leave=new UiUtils.RoundedButton("Rời nhóm",Color.WHITE,UiUtils.C_DANGER,12);
        leave.setPreferredSize(new Dimension(240,36)); leave.setMinimumSize(new Dimension(240,36)); leave.setMaximumSize(new Dimension(240,36));
        leave.setBorderColor(UiUtils.C_BORDER); leave.addActionListener(e->{if(actions!=null)actions.onLeaveGroup(room);});
        leave.setAlignmentX(Component.CENTER_ALIGNMENT); lower.add(leave);
        JScrollPane scroll=new JScrollPane(body);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null); scroll.setBackground(UiUtils.C_CARD_BG); scroll.setOpaque(true);
        scroll.getViewport().setBackground(UiUtils.C_CARD_BG); scroll.getViewport().setOpaque(true);
        add(scroll,BorderLayout.CENTER); add(lower,BorderLayout.SOUTH);
        revalidate(); repaint();
    }
    private JPanel recentItem(String title,String detail,AppIcons.Kind icon,Color color) {
        JPanel row=new JPanel(new BorderLayout(10,0)); row.setOpaque(false); row.setBorder(new EmptyBorder(6,0,6,0));
        row.setPreferredSize(new Dimension(248,44)); row.setMinimumSize(new Dimension(0,44)); row.setMaximumSize(new Dimension(Integer.MAX_VALUE,44));
        UiUtils.RoundedPanel iconBox=new UiUtils.RoundedPanel(8,color.equals(UiUtils.C_DANGER)?new Color(0xF3,0xE2,0xE3):UiUtils.C_PRIMARY_LIGHT,null,false);
        iconBox.setPreferredSize(new Dimension(32,32)); iconBox.setMinimumSize(new Dimension(32,32)); iconBox.setMaximumSize(new Dimension(32,32)); iconBox.setLayout(new GridBagLayout()); iconBox.add(new JLabel(new AppIcons(icon,16,color))); row.add(iconBox,BorderLayout.WEST);
        JPanel text=new JPanel(); text.setOpaque(false); text.setLayout(new BoxLayout(text,BoxLayout.Y_AXIS));
        JLabel heading=label(title,UiTheme.SEMIBOLD_FONT.deriveFont(13f),UiUtils.C_TEXT_PRIMARY); JLabel when=label(detail,UiUtils.F_SMALL,UiUtils.C_TEXT_MUTED);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT); when.setAlignmentX(Component.LEFT_ALIGNMENT); text.add(heading); text.add(when); row.add(text,BorderLayout.CENTER); return row;
    }
    private void addMember(JPanel list,String name,String state,boolean online) {
        JPanel row=new JPanel(new BorderLayout(9,0)); row.setOpaque(false); row.setBorder(new EmptyBorder(6,0,6,0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE,46));
        row.add(new UiUtils.AvatarBadge(name,32,false,online,true),BorderLayout.WEST);
        JPanel text=new JPanel(); text.setOpaque(false); text.setLayout(new BoxLayout(text,BoxLayout.Y_AXIS));
        JLabel who=label(name,UiUtils.F_SMALL_BOLD,UiUtils.C_TEXT_PRIMARY); JLabel status=label(state,UiUtils.F_SMALL,online?UiUtils.C_ONLINE:UiUtils.C_TEXT_MUTED);
        text.add(who); text.add(status); row.add(text,BorderLayout.CENTER); list.add(row);
    }
    private JLabel label(String text,Font font,Color color) { JLabel l=new JLabel(text); l.setFont(font); l.setForeground(color); return l; }
}
