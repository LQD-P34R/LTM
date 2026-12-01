package com.voicechat;

import com.voicechat.ui.LoginFrame;
import com.voicechat.ui.UiUtils;
import javax.swing.SwingUtilities;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        System.setProperty("sun.java2d.dpiaware", "true");
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        System.setProperty("flatlaf.useSubPixelTextAntialiasing", "false");
        UiUtils.installGlobalTypography();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
