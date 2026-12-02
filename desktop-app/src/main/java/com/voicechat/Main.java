package com.voicechat;

import com.voicechat.ui.LoginFrame;
import com.voicechat.ui.UiUtils;
import javax.swing.SwingUtilities;

/**
 * VoiceLink Main: điểm vào ứng dụng desktop.
 * <p>Đặt hệ thống HiDPI/AA (LCD sub-pixel) và nạp typography toàn cục
 * <b>trước</b> khi FlatLaf/LoginFrame khởi tạo, để mọi Graphics2D kế thừa đúng mặc định.</p>
 */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        System.setProperty("sun.java2d.dpiaware", "true");
        // HiDPI Windows: anti-aliasing theo chuẩn LCD (sub-pixel) + bật AA cho chữ Swing
        // — phải đặt TRƯỚC khi khởi tạo FlatLaf/AWT để mọi Graphics2D kế thừa đúng mặc định.
        System.setProperty("awt.useSystemAAFontSettings", "lcd");
        System.setProperty("swing.aatext", "true");
        // Đồng bộ FlatLaf với LCD sub-pixel (khớp awt.useSystemAAFontSettings=lcd).
        System.setProperty("flatlaf.useSubPixelTextAntialiasing", "true");
        UiUtils.installGlobalTypography();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
