package com.voicechat.integration;

import com.voicechat.common.model.RoomInfo;
import com.voicechat.group.GroupClient;
import com.voicechat.group.GroupProtocol.View;
import com.voicechat.ui.ChatFrame;

import javax.swing.SwingUtilities;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.Consumer;

/** Opens the server-backed group chat without starting a direct P2P session. */
public final class GroupDesktopSession {
    private GroupDesktopSession() { }

    public static void open(String username, String host, int port,
            Runnable onReady, Consumer<Exception> onFailure) {
        Thread.ofVirtual().start(() -> {
            GroupClient client = null;
            try {
                client = GroupClient.connect(username, host, port);
                client.request("login", null, username, 0);
                GroupClient connectedClient = client;
                SwingUtilities.invokeLater(() -> show(username, connectedClient, onReady));
            } catch (Exception error) {
                if (client != null) client.close();
                SwingUtilities.invokeLater(() -> onFailure.accept(error));
            }
        });
    }

    private static void show(String username, GroupClient client, Runnable onReady) {
        ChatFrame frame = new ChatFrame(username, client.localId());
        GroupChatCoordinator coordinator = new GroupChatCoordinator(client,
                new GroupChatCoordinator.Listener() {
                    @Override public void onView(View data, int page) {
                        frame.onGroupView(data);
                    }
                    @Override public void onRoomCreated(RoomInfo room) {
                        frame.onGroupRoomCreated(room);
                    }
                    @Override public void onSendFailed(String roomId, String text) {
                        // onError below presents the single actionable send failure message.
                    }
                    @Override public void onError(String message, boolean showDialog) {
                        if (showDialog) frame.onGroupError(message);
                    }
                });
        frame.bindGroupChat(coordinator);
        frame.setDefaultCloseOperation(ChatFrame.DISPOSE_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent event) { coordinator.close(); }
        });
        frame.setVisible(true);
        coordinator.start();
        onReady.run();
    }
}
