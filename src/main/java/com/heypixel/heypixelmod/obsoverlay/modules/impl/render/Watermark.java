package com.heypixel.heypixelmod.obsoverlay.modules.impl.render;

import com.heypixel.heypixelmod.obsoverlay.Version;
import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRenderSkia;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.utils.renderer.ColorUtil;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.Skia;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.font.Fonts;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.DragValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.ModeValue;
import io.github.humbleui.skija.FilterTileMode;
import io.github.humbleui.skija.Font;
import io.github.humbleui.skija.ImageFilter;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.Shader;
import io.github.humbleui.types.Point;
import io.github.humbleui.types.Rect;
import net.minecraft.client.Minecraft;

import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@ModuleInfo(name = "Watermark", cnName = "客户端水印", description = "", category = Category.RENDER)
public class Watermark extends Module {

    public ModeValue styleMode = ValueBuilder.create(this, "Style")
            .setDefaultModeIndex(0)
            .setModes("Default", "Simple", "Boxed", "Full Info", "Glow", "Southside")
            .build()
            .getModeValue();

    public BooleanValue rainbow = ValueBuilder.create(this, "Sync Color")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();
    public FloatValue rainbowSpeed = ValueBuilder.create(this, "Speed")
            .setMinFloatValue(2.0F)
            .setMaxFloatValue(30.0F)
            .setDefaultFloatValue(10.0F)
            .setFloatStep(1.0F)
            .setVisibility(() -> rainbow.getCurrentValue())
            .build()
            .getFloatValue();

    private final DragValue dragValue = ValueBuilder.create(this, "Position")
            .setDefaultX(10f)
            .setDefaultY(10f)
            .build()
            .getDragValue();

    @EventTarget
    public void onRenderSkia(EventRenderSkia event) {
        String style = String.valueOf(styleMode.getCurrentValue());
        switch (style) {
            case "Simple":
            case "1":
                renderSimple();
                break;
            case "Boxed":
            case "2":
                renderBoxed();
                break;
            case "Full Info":
            case "3":
                renderFullInfo();
                break;
            case "Glow":
            case "4":
                renderGlow();
                break;
            case "Southside":
            case "5":
                renderSouthside();
                break;
            case "Default":
            case "0":
            default:
                renderDefault();
                break;
        }
    }

    // 获取动画进度（0.0 - 1.0）
    // ==================== Default (原始样式) ====================
    private void renderDefault() {
        Font navenFont = Fonts.getUrbanistVariable(20.0f);
        Font alphaFont = Fonts.getUrbanistVariable(13.5f);
        float navenWidth = navenFont.measureTextWidth("Zero");
        float alphaWidth = alphaFont.measureTextWidth("Client");
        float x = dragValue.getX();
        float y = dragValue.getY();
        float totalWidth = navenWidth + 0.5f + alphaWidth;

        if (rainbow.getCurrentValue()) {
            Color c1 = getRainbowColor(x);
            Color c2 = getRainbowColor(x + totalWidth);
            try (Shader gradient = makeGradient(x, y, x + totalWidth, y, c1, c2)) {
                drawGradientText("Zero", x, y, navenFont, gradient);
                drawGradientText("Client", x + navenWidth + 0.5f, y + 3.25f, alphaFont, gradient);
            }
        } else {
            Color white = new Color(255, 255, 255, 125);
            Skia.drawText("Zero", x, y, white, navenFont);
            Skia.drawText("Client", x + navenWidth + 0.5f, y + 3.25f, white, alphaFont);
        }

        dragValue.setHeight(20.0f);
        dragValue.setWidth(totalWidth);
    }

    // ==================== Simple (纯文字，大号加粗风格) ====================
    private void renderSimple() {
        Font font = Fonts.getUrbanistVariable(24.0f);
        String text = "Zero";
        float x = dragValue.getX();
        float y = dragValue.getY();
        float width = font.measureTextWidth(text);
        Color color = rainbow.getCurrentValue() ? getRainbowColor(x) : Color.WHITE;

        // 文字阴影
        Skia.drawText(text, x + 1.5f, y + 1.5f, new Color(0, 0, 0, 120), font);
        
        // 主文字
        Skia.drawText(text, x, y, color, font);

        dragValue.setHeight(24.0f);
        dragValue.setWidth(width);
    }

    // ==================== Boxed (带背景框 + 分隔线) ====================
    private void renderBoxed() {
        Font titleFont = Fonts.getUrbanistVariable(16.0f);
        Font subFont = Fonts.getUrbanistVariable(11.0f);
        String title = "Zero";
        String version = Version.getVersion();
        String fps = mc.getFps() + " FPS";
        String server = mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "Singleplayer";
        float x = dragValue.getX();
        float y = dragValue.getY();
        float titleWidth = titleFont.measureTextWidth(title);
        float versionWidth = subFont.measureTextWidth(version);
        float fpsWidth = subFont.measureTextWidth(fps);
        float serverWidth = subFont.measureTextWidth(server);
        float padding = 6.0f;
        float sepWidth = 1.0f;
        float totalWidth = padding + titleWidth + padding + sepWidth + padding + versionWidth + padding + sepWidth + padding + fpsWidth + padding + sepWidth + padding + serverWidth + padding;
        float height = 22.0f;
        float radius = 4.0f;

        Color baseColor = rainbow.getCurrentValue() ? getRainbowColor(x) : new Color(100, 180, 255);
        Color bgColor = new Color(0, 0, 0, 140);

        Skia.drawShadow(x, y, totalWidth, height, radius);
        Skia.drawRoundedBlur(x, y, totalWidth, height, radius);
        Skia.drawRoundedRect(x, y, totalWidth, height, radius, bgColor);

        // 顶部彩色线
        Skia.drawRoundedRect(x, y, totalWidth, 2.0f, 0, baseColor);

        // 横向排列：标题 | 版本 | FPS | Server
        float textY = y + (height - 16.0f) / 2.0f + 2.0f;
        
        // 标题
        float currentX = x + padding;
        Skia.drawText(title, currentX, textY, Color.WHITE, titleFont);
        
        // 分隔线1
        currentX += titleWidth + padding;
        Skia.drawRoundedRect(currentX, y + 4.0f, sepWidth, height - 8.0f, 0, new Color(255, 255, 255, 60));
        
        // 版本
        currentX += sepWidth + padding;
        Color versionColor = new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), 200);
        Skia.drawText(version, currentX, textY + 1.5f, versionColor, subFont);
        
        // 分隔线2
        currentX += versionWidth + padding;
        Skia.drawRoundedRect(currentX, y + 4.0f, sepWidth, height - 8.0f, 0, new Color(255, 255, 255, 60));
        
        // FPS
        currentX += sepWidth + padding;
        Color infoColor = new Color(200, 200, 200, 180);
        Skia.drawText(fps, currentX, textY + 1.5f, infoColor, subFont);
        
        // 分隔线3
        currentX += fpsWidth + padding;
        Skia.drawRoundedRect(currentX, y + 4.0f, sepWidth, height - 8.0f, 0, new Color(255, 255, 255, 60));
        
        // Server
        currentX += sepWidth + padding;
        Skia.drawText(server, currentX, textY + 1.5f, infoColor, subFont);

        dragValue.setHeight(height);
        dragValue.setWidth(totalWidth);
    }

    // ==================== Full Info (带时间/FPS信息的面板) ====================
    private void renderFullInfo() {
        Font titleFont = Fonts.getUrbanistVariable(15.0f);
        Font infoFont = Fonts.getUrbanistVariable(10.0f);
        float x = dragValue.getX();
        float y = dragValue.getY();
        float padding = 6.0f;

        String title = "Wtf.Zero";
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        String fps = mc.getFps() + " FPS";
        String server = mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "Singleplayer";
        String info = fps + " | " + time + " | " + server;

        float titleWidth = titleFont.measureTextWidth(title);
        float infoWidth = infoFont.measureTextWidth(info);
        float totalWidth = Math.max(titleWidth, infoWidth) + padding * 2;
        float height = 32.0f;
        float radius = 4.0f;

        Color baseColor = rainbow.getCurrentValue() ? getRainbowColor(x) : new Color(100, 180, 255);
        Color bgColor = new Color(0, 0, 0, 150);

        Skia.drawShadow(x, y, totalWidth, height, radius);
        Skia.drawRoundedBlur(x, y, totalWidth, height, radius);
        Skia.drawRoundedRect(x, y, totalWidth, height, radius, bgColor);

        // 左侧彩色条
        Skia.drawRoundedRect(x, y, 2.5f, height, 0, baseColor);

        // 标题
        Skia.drawText(title, x + padding + 2.0f, y + 3.0f, Color.WHITE, titleFont);

        // 信息行
        Color infoColor = new Color(200, 200, 200, 180);
        Skia.drawText(info, x + padding + 2.0f, y + 18.0f, infoColor, infoFont);

        dragValue.setHeight(height);
        dragValue.setWidth(totalWidth);
    }

    // ==================== Glow (发光渐变文字，双层光晕) ====================
    private void renderGlow() {
        Font navenFont = Fonts.getUrbanistVariable(22.0f);
        Font alphaFont = Fonts.getUrbanistVariable(14.0f);
        float navenWidth = navenFont.measureTextWidth("Zero");
        float alphaWidth = alphaFont.measureTextWidth("Client");
        float x = dragValue.getX();
        float y = dragValue.getY();
        float totalWidth = navenWidth + 0.5f + alphaWidth;

        Color c1 = rainbow.getCurrentValue() ? getRainbowColor(x) : new Color(100, 180, 255);
        Color c2 = rainbow.getCurrentValue() ? getRainbowColor(x + totalWidth) : new Color(180, 100, 255);

        try (Shader gradient = makeGradient(x, y, x + totalWidth, y, c1, c2)) {
            // 外层大光晕
            drawGlowText("Zero", x, y, navenFont, gradient, 6.0f);
            drawGlowText("Client", x + navenWidth + 0.5f, y + 4.0f, alphaFont, gradient, 6.0f);

            // 内层小光晕
            drawGlowText("Zero", x, y, navenFont, gradient, 2.5f);
            drawGlowText("Client", x + navenWidth + 0.5f, y + 4.0f, alphaFont, gradient, 2.5f);

            // 实体文字
            drawGradientText("Zero", x, y, navenFont, gradient);
            drawGradientText("Client", x + navenWidth + 0.5f, y + 4.0f, alphaFont, gradient);
        }

        dragValue.setHeight(22.0f);
        dragValue.setWidth(totalWidth);
    }

    // ==================== 工具方法 ====================

    private Color getRainbowColor(float offset) {
        return ColorUtil.interpolateColorsBackAndForth(
                (int) this.rainbowSpeed.getCurrentValue(),
                (int) -offset,
                HUD.getColor1(),
                HUD.getColor2(),
                false
        );
    }

    private Shader makeGradient(float x1, float y1, float x2, float y2, Color c1, Color c2) {
        return Shader.makeLinearGradient(
                new Point(x1, y1),
                new Point(x2, y2),
                new int[]{
                        io.github.humbleui.skija.Color.makeARGB(c1.getAlpha(), c1.getRed(), c1.getGreen(), c1.getBlue()),
                        io.github.humbleui.skija.Color.makeARGB(c2.getAlpha(), c2.getRed(), c2.getGreen(), c2.getBlue())
                },
                new float[]{0, 1}
        );
    }

    private void drawGradientText(String text, float x, float y, Font font, Shader shader) {
        try (Paint paint = new Paint().setShader(shader);
             Paint blurPaint = paint.makeClone().setImageFilter(ImageFilter.makeBlur(2.5f, 2.5f, FilterTileMode.DECAL))) {
            Rect bounds = font.measureText(text);
            float bx = x - bounds.getLeft();
            float by = y - bounds.getTop();
            Skia.getCanvas().drawString(text, bx, by, font, blurPaint);
            Skia.getCanvas().drawString(text, bx, by, font, paint);
        }
    }

    private void drawGlowText(String text, float x, float y, Font font, Shader shader, float blurRadius) {
        try (Paint paint = new Paint().setShader(shader).setImageFilter(ImageFilter.makeBlur(blurRadius, blurRadius, FilterTileMode.DECAL))) {
            Rect bounds = font.measureText(text);
            float bx = x - bounds.getLeft();
            float by = y - bounds.getTop();
            Skia.getCanvas().drawString(text, bx, by, font, paint);
        }
    }

    // ==================== Southside (仿Southside样式) ====================
    private void renderSouthside() {
        Font font = Fonts.getUrbanistVariable(10.0f);
        String text = "Zero Client";
        float x = dragValue.getX();
        float y = dragValue.getY();

        float textWidth = font.measureTextWidth(text);
        float textHeight = 10.0f;
        float padding = 3.0f;
        float width = textWidth + padding * 2 + 6.0f;
        float height = textHeight + padding * 2;
        float radius = 5.0f;

        // 背景色和线条颜色
        Color bgColor = new Color(0, 0, 0, 100);
        Color lineColor = Color.WHITE;

        // 绘制drop shadow
        Skia.drawShadow(x, y, width, height, 10.0f);

        // 绘制圆角矩形背景
        Skia.drawRoundedRect(x, y, width, height, radius, bgColor);

        // 绘制左侧白色竖线
        float lineWidth = 1.0f;
        float lineHeight = height - 5.0f;
        float lineX = x + 3.0f;
        float lineY = y + 2.5f;
        Skia.drawRoundedRect(lineX, lineY, lineWidth, lineHeight, lineWidth / 2, lineColor);

        // 为竖线添加轻微阴影
        Skia.drawShadow(lineX, lineY, lineWidth, lineHeight, 3.0f);

        // 绘制文字（居中）
        float textX = x + (width - textWidth) / 2.0f;
        float textY = y + (height - textHeight) / 2.0f + 1.0f;

        // 文字阴影
        Skia.drawText(text, textX + 0.5f, textY + 0.5f, new Color(0, 0, 0, 100), font);

        // 主文字
        Color textColor = rainbow.getCurrentValue() ? getRainbowColor(x) : Color.WHITE;
        Skia.drawText(text, textX, textY, textColor, font);

        dragValue.setHeight(height);
        dragValue.setWidth(width);
    }

    }
