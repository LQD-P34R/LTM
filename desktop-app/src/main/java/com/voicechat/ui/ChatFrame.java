package com.voicechat.ui;

import com.voicechat.common.model.ChatMessage;
import com.voicechat.common.model.PeerInfo;
import com.voicechat.common.model.RoomInfo;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.Instant;
import java.util.*;
import java.util.List;

/**
 * VoiceLink ChatFrame: Cửa sổ làm việc chính của ứng dụng.
 */
public final class ChatFrame extends JFrame implements SidebarPanel.SelectionListener, com.voicechat.integration.AppCoordinator.View {

    static {
        UiUtils.installGlobalTypography();
        UIManager.put("Button.arc", 999);
        UIManager.put("Component.arc", 12);
        UIManager.put("TextComponent.arc", 18);
    }

    private static final String CARD_WELCOME = "WELCOME";
    private static final String CARD_HISTORY = "HISTORY";
    private static final String CARD_CALL    = "CALL";
    private static final String CARD_CHAT    = "CHAT";

    private final CardLayout cardLayout      = new CardLayout();
    private final JPanel     contentPanel    = new JPanel(cardLayout);
    private final CardLayout workspaceLayout = new CardLayout();
    private final JPanel     workspacePanel  = new JPanel(workspaceLayout);

    /** Các cột/thành phần chính của cửa sổ — gán một lần trong initUi(). */
    private SidebarPanel   sidebarPanel;
    private final HistoryPanel   historyPanel = new HistoryPanel();
    private CallPanel      callPanel;
    private ChatInfoPanel  infoPanel;
    private NavigationRail navigationRail;

    private final Map<String, DirectChatPanel> directChats = new LinkedHashMap<>();
    private final Map<String, GroupChatPanel>  groupChats  = new LinkedHashMap<>();

    private final String            localUsername;
    private final String            localUserId;
    private final List<ChatMessage> chatHistory     = new ArrayList<>();
    private final List<RoomInfo>    demoRooms       = new ArrayList<>();
    /** Các peer đang có kết nối P2P thật trong phiên (cập nhật qua setPeers). */
    private java.util.Set<String>   connectedPeerIds = java.util.Collections.emptySet();
    /** Danh sách peer đang kết nối — nguồn số thành viên cho header nhóm (khớp ChatInfoPanel). */
    private List<PeerInfo>          connectedPeers = List.of();
    /** Khung chat đang mở trước khi vào màn hình gọi — dùng để quay lại đúng chỗ. */
    private String                  activeChatCard = CARD_WELCOME;
    /** Chỉ đúng khi màn hình gọi đang được hiển thị (tránh bị "giật" quay lại màn hình gọi). */
    private boolean                 callScreenVisible = false;

    public ChatFrame(String localUsername) {
        this(localUsername, localUsername);
    }

    public ChatFrame(String localUsername, String localUserId) {
        super("VoiceChat P2P — " + localUsername);
        this.localUsername = localUsername;
        this.localUserId = localUserId;
        initUi();
    }

    /** Dựng toàn bộ cửa sổ: khung cửa sổ, các cột làm việc và dữ liệu mẫu. */
    private void initUi() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new Dimension(1080, 660));
        setLocationRelativeTo(null);

        callPanel = new CallPanel(buildCallListener());
        sidebarPanel = new SidebarPanel(this);
        infoPanel = new ChatInfoPanel(buildInfoActions());
        navigationRail = new NavigationRail(localUsername, this::navigate);

        setContentPane(buildBody());
        bindEvents();
        loadDemoData();
    }

    /** Cấu trúc cửa sổ: NavigationRail bên trái + vùng workspace (chat/lịch sử/cuộc gọi). */
    private JPanel buildBody() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiUtils.C_CARD_BG);
        root.add(navigationRail, BorderLayout.WEST);
        root.add(buildWorkspaces(), BorderLayout.CENTER);
        return root;
    }

    /** Gắn các sự kiện điều phối cho component con (ngoài listener truyền sẵn khi dựng). */
    private void bindEvents() {
        historyPanel.setConversationListener(this::openConversationFromHistory);
    }

    private com.voicechat.integration.AppCoordinator app;
    private com.voicechat.integration.CallCoordinator calls;
    private com.voicechat.integration.GroupChatCoordinator groupChat;
    private boolean serverGroupMode;
    private IncomingCallDialog incomingDialog;

    public void bindApp(com.voicechat.integration.AppCoordinator app) {
        this.app = java.util.Objects.requireNonNull(app);
        this.calls = app.calls();
        sidebarPanel.setPeers(java.util.List.of());
        demoRooms.clear();
        sidebarPanel.setRooms(java.util.List.of());
    }

    public void bindGroupChat(com.voicechat.integration.GroupChatCoordinator groupChat) {
        this.groupChat = java.util.Objects.requireNonNull(groupChat);
        this.serverGroupMode = true;
        this.calls = null;
        this.app = null;
        demoRooms.clear();
        sidebarPanel.setPeers(List.of());
        sidebarPanel.setRooms(List.of());
    }

    private JPanel buildWorkspaces() {
        contentPanel.setBackground(UiUtils.C_CARD_BG);
        contentPanel.setOpaque(true);
        contentPanel.add(buildWelcomePanel(), CARD_WELCOME);
        cardLayout.show(contentPanel, CARD_WELCOME);

        JPanel chatWorkspace = new JPanel(new BorderLayout());
        chatWorkspace.setBackground(UiUtils.C_CARD_BG);
        chatWorkspace.setOpaque(true);
        chatWorkspace.add(sidebarPanel, BorderLayout.WEST);
        chatWorkspace.add(contentPanel, BorderLayout.CENTER);
        chatWorkspace.add(infoPanel, BorderLayout.EAST);

        workspacePanel.add(chatWorkspace, CARD_CHAT);
        workspacePanel.add(historyPanel, CARD_HISTORY);
        workspacePanel.add(callPanel, CARD_CALL);
        workspaceLayout.show(workspacePanel, CARD_CHAT);
        return workspacePanel;
    }

    private void navigate(NavigationRail.Destination destination) {
        switch (destination) {
            case CHAT -> {
                navigationRail.setVisible(true);
                workspaceLayout.show(workspacePanel, CARD_CHAT);
            }
            case GROUPS -> {
                navigationRail.setVisible(true);
                workspaceLayout.show(workspacePanel, CARD_CHAT);
                sidebarPanel.showGroups();
            }
            case HISTORY -> onHistoryRequested();
        }
    }

    private void showCallWorkspace() {
        callScreenVisible = true;
        navigationRail.setVisible(false);
        workspaceLayout.show(workspacePanel, CARD_CALL);
    }

    /** Quay về đúng khung chat (Direct/Group) đang mở trước khi vào màn hình gọi. */
    private void returnToChat() {
        callScreenVisible = false;
        cardLayout.show(contentPanel, activeChatCard);
        navigationRail.select(NavigationRail.Destination.CHAT);
        navigationRail.setVisible(true);
        workspaceLayout.show(workspacePanel, CARD_CHAT);
    }

    /** Thông báo khi chức năng chưa khả dụng thay vì mở màn hình gọi mẫu. */
    private void showUnavailable(String message) {
        JOptionPane.showMessageDialog(this, message, "VoiceLink", JOptionPane.INFORMATION_MESSAGE);
    }

    private JPanel buildWelcomePanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UiUtils.C_APP_BG);

        UiUtils.RoundedPanel card = new UiUtils.RoundedPanel(
                UiUtils.ARC_LG, UiUtils.C_CARD_BG, UiUtils.C_BORDER, true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(40, 50, 40, 50));
        card.setPreferredSize(new Dimension(460, 320));

        JPanel iconPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                UiUtils.enableAntiAliasing(g2);
                g2.setColor(UiUtils.C_PRIMARY_LIGHT);
                g2.fillOval((getWidth() - 64) / 2, 0, 64, 64);
                g2.dispose();
            }
        };
        iconPanel.setLayout(new GridBagLayout());
        iconPanel.setOpaque(false);
        iconPanel.setPreferredSize(new Dimension(460, 66));
        iconPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel iconLbl = new JLabel(new AppIcons(AppIcons.Kind.LOGO, 36, UiUtils.C_PRIMARY_TEXT));
        iconLbl.setForeground(UiUtils.C_PRIMARY_TEXT);
        iconPanel.add(iconLbl);
        card.add(iconPanel);
        card.add(Box.createVerticalStrut(16));

        JLabel welcomeLbl = new JLabel("Chào mừng, " + localUsername + "!", SwingConstants.CENTER);
        welcomeLbl.setFont(UiUtils.F_TITLE_LG);
        welcomeLbl.setForeground(UiUtils.C_TEXT_PRIMARY);
        welcomeLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(welcomeLbl);
        card.add(Box.createVerticalStrut(8));

        JLabel hintLbl = new JLabel(
                "<html><div style='text-align:center;width:310px'>Chọn một liên hệ từ danh sách bên trái<br>để bắt đầu nhắn tin hoặc gọi thoại.</div></html>",
                SwingConstants.CENTER);
        hintLbl.setFont(UiUtils.F_BODY);
        hintLbl.setForeground(UiUtils.C_TEXT_MUTED);
        hintLbl.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        hintLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(hintLbl);

        panel.add(card);
        return panel;
    }

    // ── SidebarPanel.SelectionListener ───────────────────────────
    @Override
    public void onPeerSelected(PeerInfo peer) {
        navigationRail.select(NavigationRail.Destination.CHAT);
        workspaceLayout.show(workspacePanel, CARD_CHAT);
        infoPanel.showPeer(peer);
        String cardKey = "dm_" + peer.id();
        if (!directChats.containsKey(peer.id())) {
            DirectChatPanel panel = new DirectChatPanel(peer, localUserId, buildDmCallback());
            panel.loadHistory(chatHistory.stream()
                    .filter(msg -> cardKey.equals(msg.roomId()))
                    .toList());
            directChats.put(peer.id(), panel);
            contentPanel.add(panel, cardKey);
        }
        // Trạng thái online của peer: "Đang hoạt động" + chấm xanh nếu đang kết nối TCP/P2P.
        directChats.get(peer.id()).setConnected(connectedPeerIds.contains(peer.id()));
        activeChatCard = cardKey;
        cardLayout.show(contentPanel, cardKey);
    }

    @Override
    public void onRoomSelected(RoomInfo room) {
        navigationRail.select(NavigationRail.Destination.CHAT);
        workspaceLayout.show(workspacePanel, CARD_CHAT);
        infoPanel.showRoom(room);
        String cardKey = "room_" + room.id();
        if (!groupChats.containsKey(room.id())) {
            GroupChatPanel panel = new GroupChatPanel(room, localUserId, buildGroupCallback());
            panel.loadHistory(chatHistory.stream()
                    .filter(msg -> room.id().equals(msg.roomId()))
                    .toList());
            groupChats.put(room.id(), panel);
            contentPanel.add(panel, cardKey);
        }
        // Số thành viên trên header nhóm = cùng nguồn với ChatInfoPanel (tối thiểu 1 — có mình).
        groupChats.get(room.id()).setMembers(connectedPeers);
        activeChatCard = cardKey;
        cardLayout.show(contentPanel, cardKey);
        if (serverGroupMode && groupChat != null) groupChat.selectRoom(room);
    }

    @Override
    public void onHistoryRequested() {
        historyPanel.loadHistory(chatHistory);
        navigationRail.select(NavigationRail.Destination.HISTORY);
        workspaceLayout.show(workspacePanel, CARD_HISTORY);
    }

    private void openConversationFromHistory(String roomId) {
        if (roomId.startsWith("dm_")) {
            String peerId = roomId.substring(3);
            PeerInfo peer = sidebarPanel.findPeer(peerId);
            if (peer != null) onPeerSelected(peer);
        } else {
            for (RoomInfo room : demoRooms) {
                if (room.id().equals(roomId)) {
                    onRoomSelected(room);
                    return;
                }
            }
        }
    }

    private ChatInfoPanel.Actions buildInfoActions() {
        return new ChatInfoPanel.Actions() {
            @Override public void onCallPeer(PeerInfo peer) { startPeerCall(peer); }
            @Override public void onCallGroup(RoomInfo room) {
                // Backend chưa hỗ trợ gọi nhóm: chỉ thông báo, không mở màn hình gọi mẫu.
                showUnavailable("Nhóm \"" + room.name() + "\" chưa hỗ trợ gọi nhóm trên backend hiện tại.\n"
                        + "Bạn có thể gọi thoại 1-1 với từng thành viên.");
            }
            @Override public void onShowHistory(PeerInfo peer) { ChatFrame.this.onHistoryRequested(); }
            @Override public void onLeaveGroup(RoomInfo room) { showLeaveGroupDialog(room); }
        };
    }

    private void showLeaveGroupDialog(RoomInfo room) {
        JDialog dialog = createUiDialog("Rời khỏi nhóm", 400, 185);
        JPanel card = dialogCard(16);
        card.setLayout(new BorderLayout(0, 12));
        JLabel title = new JLabel("Rời khỏi nhóm");
        title.setFont(UiTheme.SEMIBOLD_FONT.deriveFont(15f));
        title.setForeground(UiUtils.C_TEXT_PRIMARY);
        card.add(title, BorderLayout.NORTH);

        JTextArea message = new JTextArea("Bạn có chắc chắn muốn rời khỏi nhóm này không?");
        message.setFont(UiTheme.REGULAR_FONT.deriveFont(13f));
        message.setForeground(UiUtils.C_TEXT_MUTED);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setEditable(false);
        message.setOpaque(false);
        message.setFocusable(false);
        message.setBorder(BorderFactory.createEmptyBorder());
        card.add(message, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        UiUtils.RoundedButton no = new UiUtils.RoundedButton("No", UiUtils.C_SIDEBAR_LIGHT, UiUtils.C_TEXT_PRIMARY, 12);
        no.addActionListener(e -> dialog.dispose());
        UiUtils.RoundedButton yes = new UiUtils.RoundedButton("Yes", UiUtils.C_DANGER, Color.WHITE, 12);
        yes.addActionListener(e -> {
            dialog.dispose();
            if (serverGroupMode && groupChat != null) groupChat.changeMembership(false);
        });
        buttons.add(no);
        buttons.add(yes);
        card.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(card);
        dialog.setVisible(true);
    }

    private JDialog createUiDialog(String title, int width, int height) {
        JDialog dialog = new JDialog(this, title, true);
        dialog.setUndecorated(true);
        dialog.setSize(width, height);
        dialog.setLocationRelativeTo(this);
        return dialog;
    }

    private UiUtils.RoundedPanel dialogCard(int padding) {
        UiUtils.RoundedPanel card = new UiUtils.RoundedPanel(16, UiUtils.C_CARD_BG, UiUtils.C_BORDER, true);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(padding, padding, padding, padding));
        return card;
    }

    /**
     * Chỉ mở màn hình gọi khi thực sự có kết nối P2P tới peer.
     * Nếu chưa kết nối: hiển thị thông báo, không mở màn hình gọi và không chạy đồng hồ đếm ảo.
     */
    private void startPeerCall(PeerInfo peer) {
        if (calls == null || !connectedPeerIds.contains(peer.id())) {
            showUnavailable("Chưa có kết nối P2P tới " + peer.username() + ".\n"
                    + "Hãy kết nối tới server/peer trước khi gọi thoại.");
            return;
        }
        // CallCoordinator kiểm tra lại kết nối và chỉ mở màn hình gọi khi CALL_REQUEST được gửi đi.
        calls.requestCall(peer);
    }

    @Override
    public void onCreateGroupRequested() {
        JDialog dialog = new JDialog(this, "Tạo nhóm mới", true);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));
        dialog.setSize(380, 220);
        dialog.setLocationRelativeTo(this);

        UiUtils.RoundedPanel card = new UiUtils.RoundedPanel(
                UiUtils.ARC_LG, UiUtils.C_CARD_BG, UiUtils.C_BORDER, true);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(24, 28, 20, 28));

        JLabel titleLbl = new JLabel("Tạo nhóm trò chuyện mới");
        titleLbl.setFont(UiUtils.F_HEADING);
        titleLbl.setForeground(UiUtils.C_TEXT_PRIMARY);
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(titleLbl);
        card.add(Box.createVerticalStrut(14));

        UiUtils.RoundedTextField nameField = new UiUtils.RoundedTextField("Nhập tên nhóm...");
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        nameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(nameField);
        card.add(Box.createVerticalStrut(20));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        UiUtils.RoundedButton cancelBtn = new UiUtils.RoundedButton(
                "Huỷ", UiUtils.C_SIDEBAR_LIGHT, UiUtils.C_TEXT_PRIMARY, UiUtils.ARC_SM);
        cancelBtn.addActionListener(e -> dialog.dispose());

        UiUtils.RoundedButton okBtn = new UiUtils.RoundedButton(
                "Tạo nhóm", UiUtils.C_PRIMARY, UiUtils.C_TEXT_PRIMARY, UiUtils.ARC_SM);
        okBtn.addActionListener(e -> {
            String roomName = nameField.getText().trim();
            if (!roomName.isEmpty()) {
                dialog.dispose();
                if (serverGroupMode && groupChat != null) {
                    groupChat.createRoom(roomName);
                } else {
                    RoomInfo newRoom = new RoomInfo(
                            "room_" + System.currentTimeMillis(), roomName, localUserId);
                    demoRooms.add(newRoom);
                    sidebarPanel.setRooms(new ArrayList<>(demoRooms));
                    onRoomSelected(newRoom);
                }
            }
        });

        nameField.addActionListener(e -> okBtn.doClick());

        btnRow.add(cancelBtn);
        btnRow.add(okBtn);
        card.add(btnRow);

        dialog.setContentPane(card);
        dialog.setVisible(true);
    }

    // ── Callbacks ─────────────────────────────────────────────────
    private DirectChatPanel.ActionCallback buildDmCallback() {
        return new DirectChatPanel.ActionCallback() {
            @Override
            public void onSendMessage(PeerInfo peer, String text) {
                if (app != null) { app.sendText(peer.id(), text); return; }
                ChatMessage msg = new ChatMessage(
                        UUID.randomUUID().toString(),
                        "dm_" + peer.id(),
                        localUserId,
                        text,
                        Instant.now());
                chatHistory.add(msg);
                DirectChatPanel panel = directChats.get(peer.id());
                if (panel != null) {
                    SwingUtilities.invokeLater(() -> panel.appendMessage(msg));
                }
            }

            @Override
            public void onCallRequested(PeerInfo peer) {
                startPeerCall(peer);
            }
        };
    }

    private GroupChatPanel.ActionCallback buildGroupCallback() {
        return (room, text) -> {
            if (serverGroupMode && groupChat != null) {
                groupChat.sendText(room.id(), text);
                return;
            }
            ChatMessage msg = new ChatMessage(
                    UUID.randomUUID().toString(),
                    room.id(),
                    localUserId,
                    text,
                    Instant.now());
            chatHistory.add(msg);
            GroupChatPanel panel = groupChats.get(room.id());
            if (panel != null) {
                SwingUtilities.invokeLater(() -> panel.appendMessage(msg));
            }
        };
    }

    private CallPanel.CallListener buildCallListener() {
        return new CallPanel.CallListener() {
            @Override
            public void onCallCancelled() {
                if (calls != null) { calls.endCall(); }
                returnToChat();
            }

            @Override
            public void onCallEnded() {
                if (calls != null) { calls.endCall(); }
                ChatFrame.this.onCallEnded();
            }

            @Override
            public void onMuteToggled(boolean muted) {
                if (calls != null) { calls.setMuted(muted); }
            }

            @Override
            public void onReturnToChat() {
                returnToChat();
            }
        };
    }

    // ── Public API (dùng cho tích hợp mạng sau này) ──────────────
    public void onMessageReceived(ChatMessage msg) {
        chatHistory.add(msg);
        String roomId = msg.roomId();
        if (roomId.startsWith("dm_")) {
            String peerId = roomId.substring(3);
            DirectChatPanel panel = directChats.get(peerId);
            if (panel != null) {
                // Nhận/gửi được tin nhắn 1-1 → peer đang kết nối: bật "Đang hoạt động" + chấm xanh.
                panel.setConnected(true);
                panel.appendMessage(msg);
            }
        } else {
            GroupChatPanel panel = groupChats.get(roomId);
            if (panel != null)
                panel.appendMessage(msg);
        }
    }

    @Override public void setPeers(List<PeerInfo> peers) {
        SwingUtilities.invokeLater(() -> {
            connectedPeerIds = new java.util.HashSet<>();
            for (PeerInfo p : peers) connectedPeerIds.add(p.id());
            connectedPeers = peers;
            // Đồng bộ trạng thái online: chấm xanh sidebar + phụ đề/chấm ở mọi tab chat 1-1.
            sidebarPanel.setOnlineIds(connectedPeerIds);
            sidebarPanel.setPeers(peers);
            for (Map.Entry<String, DirectChatPanel> e : directChats.entrySet()) {
                e.getValue().setConnected(connectedPeerIds.contains(e.getKey()));
            }
            infoPanel.setConnectedPeers(peers);
            // Đồng bộ số thành viên trên header mọi tab nhóm khi có peer vào/ra (cùng nguồn với ChatInfoPanel).
            for (GroupChatPanel panel : groupChats.values()) panel.setMembers(peers);
            if (!peers.isEmpty() && directChats.isEmpty()) onPeerSelected(peers.get(0));
        });
    }
    @Override public void onMessageSent(ChatMessage m) { onMessageReceived(m); }
    @Override public void onMessageSendFailed(String p, String t, String r) { JOptionPane.showMessageDialog(this, r); }
    @Override public void onChatHistory(String p, List<ChatMessage> ms) { if (directChats.containsKey(p)) directChats.get(p).loadHistory(ms); }
    @Override public void outgoing(PeerInfo p) { historyPanel.addCallRecord(p.username(), AppIcons.Kind.ARROW_OUT, "Cuộc gọi đi", "Đang kết nối"); callPanel.setState(CallPanel.CallState.RINGING, p.username()); showCallWorkspace(); }
    @Override public void incoming(PeerInfo p, String id) { incomingDialog = new IncomingCallDialog(this, p.username(), new IncomingCallDialog.ResponseListener() { @Override public void onAccepted() { if (calls != null) calls.accept(id); } @Override public void onRejected() { if (calls != null) calls.reject(id); } }); incomingDialog.setVisible(true); }
    @Override public void connected(PeerInfo p) { if (incomingDialog == null) historyPanel.addCallRecord(p.username(), AppIcons.Kind.ARROW_IN, "Cuộc gọi đến", "Đã kết nối"); if (incomingDialog != null) { incomingDialog.dispose(); incomingDialog = null; } callPanel.setState(CallPanel.CallState.IN_CALL, p.username()); showCallWorkspace(); }
    @Override public void idle(String m) { if (incomingDialog != null) { incomingDialog.dispose(); incomingDialog = null; } onCallEnded(); }
    @Override public void muted(boolean m) { callPanel.setMuteState(m); }
    @Override public void error(String m) { JOptionPane.showMessageDialog(this, m); }

    public void setRooms(List<RoomInfo> rooms) {
        SwingUtilities.invokeLater(() -> sidebarPanel.setRooms(rooms));
    }

    public void onGroupView(com.voicechat.group.GroupProtocol.View data) {
        if (!serverGroupMode || data == null) return;
        SwingUtilities.invokeLater(() -> {
            demoRooms.clear();
            if (data.rooms() != null) demoRooms.addAll(data.rooms());
            sidebarPanel.setRooms(new ArrayList<>(demoRooms));
            if (data.room() == null) return;
            RoomInfo room = demoRooms.stream().filter(r -> r.id().equals(data.room()))
                    .findFirst().orElse(null);
            if (room == null) return;
            GroupChatPanel panel = groupChats.get(room.id());
            if (panel == null) {
                onRoomSelected(room);
                panel = groupChats.get(room.id());
            }
            List<PeerInfo> members = data.members() == null ? List.of() : data.members();
            connectedPeers = members;
            panel.setMembers(members);
            infoPanel.setConnectedPeers(members);
            infoPanel.showRoom(room);
            List<ChatMessage> messages = data.history() == null ? List.of() : data.history().stream()
                    .map(line -> new ChatMessage(line.id(), room.id(), line.senderId(), line.text(),
                            Instant.parse(line.at())))
                    .toList();
            panel.loadHistory(messages);
        });
    }

    public void onGroupRoomCreated(RoomInfo room) {
        if (!serverGroupMode || room == null) return;
        SwingUtilities.invokeLater(() -> {
            if (demoRooms.stream().noneMatch(existing -> existing.id().equals(room.id()))) demoRooms.add(room);
            sidebarPanel.setRooms(new ArrayList<>(demoRooms));
            onRoomSelected(room);
        });
    }

    public void onGroupError(String message) { error(message); }

    public void onGroupSendFailed(String roomId, String text) {
        error("Không gửi được tin nhắn. Hãy kiểm tra kết nối và trạng thái tham gia phòng.");
    }

    public void onCallEnded() {
        if (calls != null) { calls.endCall(); }
        callPanel.setState(CallPanel.CallState.ENDED, callPanel.getCurrentPeerName());
        // Chỉ giữ màn hình gọi nếu người dùng vẫn đang ở đó; không "giật" quay lại màn hình gọi.
        if (callScreenVisible) showCallWorkspace();
    }

    private void loadDemoData() {
        List<PeerInfo> peers = List.of(
                new PeerInfo("peer_B", "User_B", "192.168.1.2", 5000, 5001),
                new PeerInfo("peer_C", "User_C", "192.168.1.3", 5000, 5001),
                new PeerInfo("peer_D", "User_D", "192.168.1.4", 5000, 5001));
        demoRooms.addAll(List.of(
                new RoomInfo("room_1", "Nhóm học nhóm", localUserId),
                new RoomInfo("room_2", "Project Alpha", localUserId)));
        sidebarPanel.setPeers(peers);
        sidebarPanel.setRooms(new ArrayList<>(demoRooms));
    }

    public static void main(String[] args) {
        System.setProperty("sun.java2d.dpiaware", "true");
        // HiDPI Windows: AA LCD sub-pixel + chữ Swing — đồng bộ với Main.main.
        System.setProperty("awt.useSystemAAFontSettings", "lcd");
        System.setProperty("swing.aatext", "true");
        System.setProperty("flatlaf.useSubPixelTextAntialiasing", "true");
        UiUtils.installGlobalTypography();
        SwingUtilities.invokeLater(() -> {
            ChatFrame frame = new ChatFrame("User_A");
            frame.setVisible(true);
        });
    }
}
