package com.heypixel.heypixelmod.obsoverlay.ui.notification;

import com.heypixel.heypixelmod.obsoverlay.utils.SmoothAnimationTimer;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.Skia;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.font.Fonts;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.font.Icon;

import java.awt.*;

public class Notification {
    public static byte[] authTokens;
    private NotificationLevel level;
    private String message;
    private String title;
    private long maxAge;
    private long createTime = System.currentTimeMillis();
    private long keepTime;
    private SmoothAnimationTimer xTimer = new SmoothAnimationTimer(0.0F);
    private SmoothAnimationTimer yTimer = new SmoothAnimationTimer(0.0F);
    private boolean initialized = false;

    // 样式常量
    public static final float HEIGHT = 42.0F;
    private static final float MIN_WIDTH = 160.0F;
    private static final float EXTRA_WIDTH = 52.0F;
    private static final float ICON_SIZE = 12.0F;
    private static final float RADIUS = 8.0F;
    private static final float TITLE_FONT_SIZE = 9.0F;
    private static final float MESSAGE_FONT_SIZE = 8.0F;

    // 颜色常量
    private static final Color BG_COLOR = new Color(22, 22, 28, 245);
    private static final Color TEXT_COLOR = new Color(255, 255, 255, 255);
    private static final Color SUB_TEXT_COLOR = new Color(170, 178, 200, 255);
    private static final Color OUTLINE_COLOR = new Color(255, 255, 255, 18);
    private static final Color PROGRESS_TRACK_COLOR = new Color(38, 40, 52, 220);

    public Notification(NotificationLevel level, String message, String title, long age) {
        this.level = level;
        this.message = message;
        this.title = title;
        this.maxAge = age;
        this.keepTime = age;
    }

    // 向后兼容的构造函数（不提供title）
    public Notification(NotificationLevel level, String message, long age) {
        this(level, message, getTitleFromLevel(level), age);
    }

    // 从level推断标题
    private static String getTitleFromLevel(NotificationLevel level) {
        return switch (level) {
            case SUCCESS -> "open";
            case INFO -> "Info";
            case WARNING -> "Warning";
            case ERROR -> "close";
        };
    }

    private String getLevelIcon() {
        return switch (this.level) {
            case SUCCESS -> Icon.CHECK_CIRCLE;
            case INFO -> Icon.INFO;
            case WARNING -> Icon.WARNING;
            case ERROR -> Icon.CANCEL;
        };
    }

    public void render(float x, float y, float screenWidth) {
        render(x, y, screenWidth, "Default", "Builtin", "White");
    }

    public void render(float x, float y, float screenWidth, String style, String iconMode) {
        render(x, y, screenWidth, style, iconMode, "White");
    }

    public void render(float x, float y, float screenWidth, String style, String iconMode, String theme) {
        if ("Frosted".equalsIgnoreCase(style)) {
            renderFrosted(x, y, iconMode, theme);
            return;
        }
        renderDefault(x, y, iconMode);
    }

    private void renderDefault(float x, float y, String iconMode) {
        float width = Math.max(MIN_WIDTH, Skia.getStringWidth(message, Fonts.getMiSans(MESSAGE_FONT_SIZE)) + EXTRA_WIDTH);

        // 计算剩余时间百分比
        long remainingTime = maxAge - (System.currentTimeMillis() - createTime);
        double percent = Math.max(0, Math.min(1, (double) remainingTime / (double) keepTime));
        float progressWidth = (float) (width * percent);

        Color levelColor = this.level.getColor();

        // 投影
        Skia.drawShadow(x, y, width, HEIGHT, RADIUS, new Color(0, 0, 0, 90));

        // 主背景
        Skia.drawRoundedRect(x, y, width, HEIGHT, RADIUS, BG_COLOR);

        // 裁剪区域内绘制左侧 accent 条 + 底部进度条
        Skia.save();
        Skia.clip(x, y, width, HEIGHT, RADIUS);

        // 左侧彩色竖条 (3px)
        Skia.drawRect(x, y, 3.0F, HEIGHT, levelColor);

        // 底部进度条轨道
        Skia.drawRect(x, y + HEIGHT - 2.0F, width, 2.0F, PROGRESS_TRACK_COLOR);
        // 底部进度条填充
        if (progressWidth > 0) {
            Skia.drawRect(x, y + HEIGHT - 2.0F, progressWidth, 2.0F, levelColor);
        }

        Skia.restore();

        // 外边框（细微白色描边）
        Skia.drawOutline(x, y, width, HEIGHT, RADIUS, 0.5F, OUTLINE_COLOR);

        // 左侧图标（紧贴 accent 竖条，垂直居中）
        float iconCX = x + 8.0F + ICON_SIZE / 2.0F;
        float iconCY = y + HEIGHT / 2.0F;
        drawPrimitiveIcon(iconMode, iconCX, iconCY, levelColor, ICON_SIZE, x, y);

        // 标题（图标右侧）
        float textX = x + 8.0F + ICON_SIZE + 5.0F;
        Skia.drawText(title, textX, y + 7.0F, TEXT_COLOR, Fonts.getMiSans(TITLE_FONT_SIZE));

        // 消息（副文本颜色，偏灰蓝）
        Skia.drawText(message, textX, y + HEIGHT - MESSAGE_FONT_SIZE * 2.2F, SUB_TEXT_COLOR, Fonts.getMiSans(MESSAGE_FONT_SIZE));
    }

    /**
     * 用 Skia 基元绘制图标（不依赖字体），cx/cy 为图标中心坐标。
     * Pig 模式时改为绘制 pig.gif。
     */
    private void drawPrimitiveIcon(String iconMode, float cx, float cy, Color c, float size, float notifX, float notifY) {
        if ("Pig".equalsIgnoreCase(iconMode)) {
            Skia.drawGif("NotifEPS/pig.gif", notifX + 8.0F, notifY + (HEIGHT - size) / 2.0F - 1.0F, size, size);
            return;
        }
        float r = size / 2.0F;
        float sw = Math.max(1.2F, size * 0.12F); // 线宽
        switch (level) {
            case SUCCESS -> {
                // 圆形轮廓
                Skia.drawCircle(cx, cy, r, sw, c);
                // 对勾：左下 -> 中下 -> 右上
                float ox = cx - r * 0.5F, oy = cy + r * 0.1F;
                float mx = cx - r * 0.1F, my = cy + r * 0.45F;
                float ex = cx + r * 0.55F, ey = cy - r * 0.35F;
                drawLine(ox, oy, mx, my, sw, c);
                drawLine(mx, my, ex, ey, sw, c);
            }
            case INFO -> {
                // 圆形轮廓
                Skia.drawCircle(cx, cy, r, sw, c);
                // i 字：上圆点 + 竖线
                Skia.drawCircle(cx, cy - r * 0.38F, sw * 0.7F, c);
                drawLine(cx, cy - r * 0.15F, cx, cy + r * 0.42F, sw, c);
            }
            case WARNING -> {
                // 三角形（三条线）
                float tx = cx, ty = cy - r * 0.9F;
                float bl = cx - r * 0.85F, bt = cy + r * 0.65F;
                float br = cx + r * 0.85F, btr = cy + r * 0.65F;
                drawLine(tx, ty, bl, bt, sw, c);
                drawLine(bl, bt, br, btr, sw, c);
                drawLine(br, btr, tx, ty, sw, c);
                // 感叹号竖线
                drawLine(cx, cy - r * 0.35F, cx, cy + r * 0.2F, sw, c);
                // 感叹号点
                Skia.drawCircle(cx, cy + r * 0.45F, sw * 0.7F, c);
            }
            case ERROR -> {
                // 圆形轮廓
                Skia.drawCircle(cx, cy, r, sw, c);
                // X 叉
                float d = r * 0.42F;
                drawLine(cx - d, cy - d, cx + d, cy + d, sw, c);
                drawLine(cx + d, cy - d, cx - d, cy + d, sw, c);
            }
        }
    }

    /** 用 Skia Path 画一段线 */
    private void drawLine(float x1, float y1, float x2, float y2, float strokeWidth, Color color) {
        io.github.humbleui.skija.Canvas canvas = Skia.getCanvas();
        io.github.humbleui.skija.Paint p = new io.github.humbleui.skija.Paint();
        p.setColor(color.getRGB());
        p.setMode(io.github.humbleui.skija.PaintMode.STROKE);
        p.setStrokeWidth(strokeWidth);
        p.setStrokeCap(io.github.humbleui.skija.PaintStrokeCap.ROUND);
        canvas.drawLine(x1, y1, x2, y2, p);
        p.close();
    }

    private void renderFrosted(float x, float y, String iconMode, String theme) {
        boolean isBlack = "Black".equalsIgnoreCase(theme);
        float width = Math.max(MIN_WIDTH, Skia.getStringWidth(message, Fonts.getMiSans(MESSAGE_FONT_SIZE)) + EXTRA_WIDTH);
        float stripHeight = 6.0F;
        float mainHeight = HEIGHT - stripHeight - 2.0F; // 确保主体+间距+条恰好填满 HEIGHT
        float totalH = HEIGHT;
        float radius = 10.0F;
        float stripRadius = 4.0F;

        long remainingTime = maxAge - (System.currentTimeMillis() - createTime);
        double percent = Math.max(0, Math.min(1, (double) remainingTime / (double) keepTime));
        float progressWidth = (float) (width * percent);
        Color levelColor = this.level.getColor();

        // === 发光（向外溢出，会照亮相邻通知）===
        Color glowColor = new Color(
                levelColor.getRed(),
                levelColor.getGreen(),
                levelColor.getBlue(),
                60);
        Skia.drawGlowRect(x, y, width, mainHeight, radius, 22.0F, glowColor);

        // 主题颜色
        Color overlayColor  = isBlack ? new Color(20,  20,  28,  170) : new Color(255, 255, 255, 145);
        Color stripOverlay  = isBlack ? new Color(20,  20,  28,  100) : new Color(255, 255, 255, 70);
        Color borderColor   = isBlack ? new Color(255, 255, 255, 40)  : new Color(255, 255, 255, 210);
        Color stripBorder   = isBlack ? new Color(255, 255, 255, 25)  : new Color(255, 255, 255, 120);
        Color titleColor    = isBlack ? new Color(220, 225, 235, 230) : new Color(25,  25,  35,  230);
        Color msgColor      = isBlack ? new Color(160, 168, 185, 200) : new Color(60,  60,  80,  200);
        Color highlightLine = isBlack ? new Color(255, 255, 255, 15)  : new Color(255, 255, 255, 80);

        // === 主体毛玻璃区域 ===
        Skia.save();
        Skia.clip(x, y, width, mainHeight, radius);
        Skia.drawRoundedBlur(x, y, width, mainHeight, radius);
        Skia.drawRoundedRect(x, y, width, mainHeight, radius, overlayColor);
        // 左侧 accent 竖条
        Skia.drawRect(x, y, 3.0F, mainHeight, levelColor);
        // 顶部高光线
        Skia.drawRect(x + 3.0F, y, width - 3.0F, 1.0F, highlightLine);
        Skia.restore();

        // === 主体外边框 ===
        Skia.drawOutline(x, y, width, mainHeight, radius, 1.0F, borderColor);

        // === 图标（Skia 基元绘制，不依赖字体）===
        float iconCX = x + 8.0F + ICON_SIZE / 2.0F;
        float iconCY = y + mainHeight / 2.0F;
        drawPrimitiveIcon(iconMode, iconCX, iconCY, levelColor, ICON_SIZE, x, y);

        // === 标题 + 消息 ===
        float textX = x + 8.0F + ICON_SIZE + 5.0F;
        Skia.drawText(title, textX, y + 7.0F, titleColor, Fonts.getMiSans(TITLE_FONT_SIZE));
        Skia.drawText(message, textX, y + mainHeight - MESSAGE_FONT_SIZE * 2.2F, msgColor, Fonts.getMiSans(MESSAGE_FONT_SIZE));

        // === 底部条（弱化毛玻璃）===
        float stripY = y + mainHeight + 2.0F;
        Skia.save();
        Skia.clip(x + 3.0F, stripY, width - 3.0F, stripHeight, stripRadius);
        Skia.drawRoundedBlur(x + 3.0F, stripY, width - 3.0F, stripHeight, stripRadius);
        Skia.drawRoundedRect(x + 3.0F, stripY, width - 3.0F, stripHeight, stripRadius, stripOverlay);
        if (progressWidth > 3.0F) {
            Skia.drawRect(x + 3.0F, stripY, progressWidth - 3.0F, stripHeight,
                    new Color(levelColor.getRed(), levelColor.getGreen(), levelColor.getBlue(), 160));
        }
        Skia.restore();
        Skia.drawOutline(x + 3.0F, stripY, width - 3.0F, stripHeight, stripRadius, 0.6F, stripBorder);
    }

    public float getWidth() {
        return Math.max(MIN_WIDTH, Skia.getStringWidth(message, Fonts.getMiSans(MESSAGE_FONT_SIZE)) + EXTRA_WIDTH);
    }

    public float getHeight() {
        return HEIGHT;
    }

    public NotificationLevel getLevel() {
        return this.level;
    }

    public void setLevel(NotificationLevel level) {
        this.level = level;
    }

    public String getMessage() {
        return this.message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTitle() {
        return this.title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public long getMaxAge() {
        return this.maxAge;
    }

    public void setMaxAge(long maxAge) {
        this.maxAge = maxAge;
    }

    public long getCreateTime() {
        return this.createTime;
    }

    public void setCreateTime(long createTime) {
        this.createTime = createTime;
    }

    public long getKeepTime() {
        return this.keepTime;
    }

    public void setKeepTime(long keepTime) {
        this.keepTime = keepTime;
    }

    public SmoothAnimationTimer getXTimer() {
        return this.xTimer;
    }

    public void setXTimer(SmoothAnimationTimer xTimer) {
        this.xTimer = xTimer;
    }

    public SmoothAnimationTimer getYTimer() {
        return this.yTimer;
    }

    public void setYTimer(SmoothAnimationTimer yTimer) {
        this.yTimer = yTimer;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public void setInitialized(boolean initialized) {
        this.initialized = initialized;
    }
}
