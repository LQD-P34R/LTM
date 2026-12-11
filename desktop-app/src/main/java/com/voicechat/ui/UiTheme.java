package com.voicechat.ui;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.font.TextAttribute;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * VoiceLink UiTheme: nạp phông BeVietnamPro và giữ các token thiết kế dùng chung.
 * <p>Bộ chữ được nạp từ resource qua {@code getResourceAsStream} rồi đăng ký vào
 * {@link GraphicsEnvironment}; nếu thiếu file (hoặc file hỏng) thì tự động fallback
 * sang {@code Segoe UI} trên Windows hay {@code SansSerif} trên các hệ điều hành khác —
 * hai phông đều hiển thị đầy đủ tiếng Việt có dấu, không bao giờ rơi về phông mặc định vỡ.</p>
 * <p>Mỗi phông mang thuộc tính TextAttribute: KERNING + LIGATURES + TRACKING 1%
 * để khoảng cách ký tự đều, chữ Việt có dấu tách bạch trên màn hình HiDPI;
 * các thuộc tính này được kế thừa qua mọi {@code deriveFont(size)}.</p>
 */
public final class UiTheme {

    private UiTheme() { /* hằng số tĩnh, không khởi tạo */ }

    /** Phông thường (Regular) — dùng cho chữ nội dung. */
    public static final Font REGULAR_FONT = loadFont("/fonts/BeVietnamPro-Regular.ttf", Font.PLAIN);

    /** Phông trung bình (Medium) — nạp và đăng ký cùng bộ, sẵn sàng cho tiêu đề phụ. */
    public static final Font MEDIUM_FONT = loadFont("/fonts/BeVietnamPro-Medium.ttf", Font.PLAIN);

    /** Phông bán đậm (SemiBold) — dùng cho tiêu đề, tên, nhãn mạnh. */
    public static final Font SEMIBOLD_FONT = loadFont("/fonts/BeVietnamPro-SemiBold.ttf", Font.PLAIN);

    /** Phông đậm (Bold) — dùng cho nội dung cần nhấn mạnh. */
    public static final Font BOLD_FONT = loadFont("/fonts/BeVietnamPro-Bold.ttf", Font.BOLD);

    /**
     * Nạp một biến thể phông từ resource; thiếu/broken thì fallback Segoe UI (Windows)
     * hoặc SansSerif. Luôn trả về font 13pt đã bật kerning + ligatures + tracking.
     */
    private static Font loadFont(String resource, int style) {
        try (InputStream in = UiTheme.class.getResourceAsStream(resource)) {
            if (in != null) {
                Font font = Font.createFont(Font.TRUETYPE_FONT, in);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
                return withVietnameseTracking(font.deriveFont(style, 13f));
            }
            System.err.println("[UiTheme] Font resource not found: " + resource + " - falling back to system font.");
        } catch (Exception ex) {
            System.err.println("[UiTheme] Failed to load font " + resource + ": " + ex.getMessage());
        }
        return withVietnameseTracking(fallbackFont(style));
    }

    /** Font hệ thống an toàn cho tiếng Việt: Segoe UI trên Windows, SansSerif ở nơi khác. */
    private static Font fallbackFont(int style) {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String family = os.contains("win") ? "Segoe UI" : Font.SANS_SERIF;
        return new Font(family, style, 13);
    }

    /**
     * KERNING + LIGATURES + TRACKING 1%: khoảng cách ký tự đều tăm tắp, chữ Việt có dấu
     * tách bạch và thoáng trên màn hình HiDPI (kế thừa qua mọi deriveFont(size/style)).
     */
    private static Font withVietnameseTracking(Font font) {
        Map<TextAttribute, Object> attrs = new HashMap<>();
        attrs.put(TextAttribute.KERNING, TextAttribute.KERNING_ON);
        attrs.put(TextAttribute.LIGATURES, TextAttribute.LIGATURES_ON);
        attrs.put(TextAttribute.TRACKING, 0.01f);
        return font.deriveFont(attrs);
    }
}
