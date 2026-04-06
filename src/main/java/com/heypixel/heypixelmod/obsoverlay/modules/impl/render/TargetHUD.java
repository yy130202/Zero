package com.heypixel.heypixelmod.obsoverlay.modules.impl.render;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRender;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRenderSkia;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRunTicks;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.combat.KillAura;
import com.heypixel.heypixelmod.obsoverlay.ui.HUDEditor;
import com.heypixel.heypixelmod.obsoverlay.utils.MathUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.ProjectionUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.SmoothAnimationTimer;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.Skia;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.font.Fonts;
import com.heypixel.heypixelmod.obsoverlay.utils.vector.Vector2f;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.DragValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.ModeValue;
import io.github.humbleui.skija.ClipMode;
import io.github.humbleui.skija.Font;
import io.github.humbleui.skija.Image;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.Path;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.EntityHitResult;

import java.awt.*;

@ModuleInfo(name = "TargetHUD", cnName = "目标状态显示", description = "Display target info.", category = Category.RENDER)
public class TargetHUD extends Module {
    private final SmoothAnimationTimer heal = new SmoothAnimationTimer(20.0F);
    private final SmoothAnimationTimer alpha = new SmoothAnimationTimer(255.0F);
    private final SmoothAnimationTimer hurtAlpha = new SmoothAnimationTimer(0.0F);
    private final DragValue dragValue = ValueBuilder.create(this, "Position")
            .setDefaultX(500f)
            .setDefaultY(200f)
            .build()
            .getDragValue();
    private final ModeValue mode = ValueBuilder.create(this, "Style")
            .setDefaultModeIndex(0)
            .setModes("Naven", "Astolfo", "Exhibition", "Southside")
            .build()
            .getModeValue();
    private final ModeValue positionMode = ValueBuilder.create(this, "Position Mode")
            .setDefaultModeIndex(0)
            .setModes("Fixed", "Follow")
            .build()
            .getModeValue();
    private final FloatValue followHeight = ValueBuilder.create(this, "Follow Height")
            .setDefaultFloatValue(0.0f)
            .setFloatStep(0.1f)
            .setMinFloatValue(-1.5f)
            .setMaxFloatValue(1.5f)
            .setVisibility(() -> positionMode.isCurrentMode("Follow"))
            .build()
            .getFloatValue();
    private final BooleanValue hurt = ValueBuilder.create(this, "Hurt")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();
    private AbstractClientPlayer target;
    private Image customImage;
    // 3D 跟随模式下的屏幕位置
    private Vector2f entityScreenPos = new Vector2f(Float.MAX_VALUE, Float.MAX_VALUE);
    private float lastPartialTicks = 0.0f;

    /**
     * 用多段纯色矩形模拟水平渐变（与 ArrayListModule 中 renderGradientBar 同理）
     */
    private void drawFakeGradient(float x, float y, float w, float h, Color left, Color right, int segments) {
        float segW = w / segments;
        for (int i = 0; i < segments; i++) {
            float ratio = (float) i / (segments - 1);
            Color c = new Color(
                    clamp((int) (left.getRed() + (right.getRed() - left.getRed()) * ratio)),
                    clamp((int) (left.getGreen() + (right.getGreen() - left.getGreen()) * ratio)),
                    clamp((int) (left.getBlue() + (right.getBlue() - left.getBlue()) * ratio)),
                    clamp((int) (left.getAlpha() + (right.getAlpha() - left.getAlpha()) * ratio))
            );
            Skia.drawRect(x + segW * i, y, segW + 0.5f, h, c);
        }
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    /**
     * 计算目标实体的屏幕位置（用于 Follow 模式）
     */
    @EventTarget
    public void onRender(EventRender event) {
        if (!positionMode.isCurrentMode("Follow")) return;
        if (target == null || mc.player == null) {
            entityScreenPos = new Vector2f(Float.MAX_VALUE, Float.MAX_VALUE);
            return;
        }
        
        lastPartialTicks = event.getRenderPartialTicks();
        
        // 计算实体的 3D 位置（胸前位置）
        double x = MathUtils.interpolate(target.xo, target.getX(), lastPartialTicks);
        // 胸前位置：实体高度的中上部（约 0.6 倍高度）+ 用户偏移
        double y = MathUtils.interpolate(target.yo, target.getY(), lastPartialTicks) 
                   + target.getBbHeight() * 0.6 + followHeight.getCurrentValue();
        double z = MathUtils.interpolate(target.zo, target.getZ(), lastPartialTicks);
        
        // 投影到屏幕坐标
        entityScreenPos = ProjectionUtils.project(x, y, z, lastPartialTicks);
    }

    @EventTarget
    public void onRenderSkia(EventRenderSkia event) {
        if (mc.screen instanceof HUDEditor) {
            target = mc.player;
            alpha.value = 255.0f;
        }
        alpha.update(true);
        if (target == null) return;
        if (alpha.value < 1.0f) return;
        heal.update(true);
        hurtAlpha.update(true);

        // 根据位置模式选择渲染位置
        float x, y;
        if (positionMode.isCurrentMode("Follow")) {
            // Follow 模式：检查实体是否在屏幕内
            if (entityScreenPos.x == Float.MAX_VALUE || entityScreenPos.y == Float.MAX_VALUE) {
                return; // 实体不在视野内，不渲染
            }
            // 计算 HUD 尺寸以居中显示
            float hudWidth = calculateHUDWidth();
            float hudHeight = calculateHUDHeight();
            x = entityScreenPos.x - hudWidth / 2.0f;
            y = entityScreenPos.y - hudHeight / 2.0f;
        } else {
            // Fixed 模式：使用拖拽位置
            x = dragValue.getX();
            y = dragValue.getY();
        }

        String style = String.valueOf(mode.getCurrentValue());
        switch (style) {
            case "Astolfo", "1" -> renderAstolfo(x, y);
            case "Exhibition", "2" -> renderExhibition(x, y);
            case "Southside", "3" -> renderSouthside(x, y);
            default -> renderNaven(x, y);
        }
    }
    
    /**
     * 计算当前风格的 HUD 宽度
     */
    private float calculateHUDWidth() {
        String style = String.valueOf(mode.getCurrentValue());
        return switch (style) {
            case "Astolfo", "1" -> 150.0f;
            case "Exhibition", "2" -> 140.0f;
            case "Southside", "3" -> 150.0f;
            default -> 125.0f;
        };
    }
    
    /**
     * 计算当前风格的 HUD 高度
     */
    private float calculateHUDHeight() {
        String style = String.valueOf(mode.getCurrentValue());
        return switch (style) {
            case "Astolfo", "1" -> 50.0f;
            case "Exhibition", "2" -> 42.0f;
            case "Southside", "3" -> 36.0f;
            default -> 40.0f;
        };
    }

    // ======================== 样式1: Naven (原版) ========================
    private void renderNaven(float x, float y) {
        float width = 125.0f;
        float height = 40.0f;
        Font miSans = Fonts.getMiSans(10.0f);
        Font iconFill = Fonts.getIconFill(10.0f);
        float heartIconWidth = iconFill.measureTextWidth("\ue87d");
        String name = target.getName().getString();
        float nameWidth = Skia.getStringWidth(name, miSans);
        float healBarWidth = (nameWidth + 45.0f > width) ? nameWidth : 78.0f;
        if (nameWidth + 45.0f > width) width = nameWidth + 45.0f;

        try (Paint layerPaint = new Paint()) {
            layerPaint.setAlpha((int) alpha.value);
            Skia.getCanvas().saveLayer(Rect.makeXYWH(x - 10, y - 10, width + 20, height + 20), layerPaint);
            Skia.drawShadow(x, y, width, height, 6.0f);
            Skia.drawRoundedBlur(x, y, width, height, 6.0f);
            Skia.drawRoundedRect(x, y, width, height, 6.0f, new Color(0, 0, 0, 100));
            Skia.drawPlayerHead(target, x + 5.0f, y + 5.0f, 30.0f, 30.0f, 4.0f);

            Path path = new Path();
            path.addRRect(RRect.makeXYWH(x + 40.0f, y + 30.5f, healBarWidth, 5.0f, 3.0f));Skia.save();
            Skia.getCanvas().clipPath(path, ClipMode.INTERSECT, true);
            Skia.drawRect(x + 40.0f, y + 30.5f, healBarWidth, 5.0f, new Color(0, 0, 0, 50));
            float healthWidth = (healBarWidth / 20.0f) * heal.value;
            Skia.drawRect(x + 40.0f, y + 30.5f, healthWidth, 5.0f, new Color(200, 200, 200));
            Skia.restore();

            Skia.drawText(name, x + 40.0f, y + 4.5f, new Color(255, 255, 255), miSans);
            Skia.drawText("\ue87d", x + 40.0f, y + 18f, new Color(200, 200, 200), iconFill);
            Skia.drawText(String.format("%.2f", heal.value), x + 40.0f + heartIconWidth, y + 17.5f, new Color(200, 200, 200), miSans);
            path.close();
            Skia.restore();
        }
        dragValue.setWidth(width);
        dragValue.setHeight(height);
    }

    // ======================== 样式2: Astolfo ========================
    // 顶部彩虹渐变条，大头像，血量百分比，彩虹血条
    private void renderAstolfo(float x, float y) {
        float width = 150.0f;
        float height = 50.0f;
        Font nameFont = Fonts.getMiSans(12.0f);
        Font hpFont = Fonts.getMiSans(10.0f);
        String name = target.getName().getString();
        float nameWidth = Skia.getStringWidth(name, nameFont);
        if (nameWidth + 55.0f > width) width = nameWidth + 55.0f;

        float healthPercent = Math.min(heal.value / 20.0f, 1.0f);
        float barWidth = width - 52.0f;

        long time = System.currentTimeMillis();
        Color rainbow1 = Color.getHSBColor((time % 3000) / 3000.0f, 0.5f, 1.0f);
        Color rainbow2 = Color.getHSBColor(((time + 500) % 3000) / 3000.0f, 0.5f, 1.0f);

        try (Paint layerPaint = new Paint()) {
            layerPaint.setAlpha((int) alpha.value);
            Skia.getCanvas().saveLayer(Rect.makeXYWH(x - 10, y - 10, width + 20, height + 20), layerPaint);
            Skia.drawShadow(x, y, width, height, 8.0f);
            Skia.drawRoundedBlur(x, y, width, height, 8.0f);
            Skia.drawRoundedRect(x, y, width, height, 8.0f, new Color(30, 30, 30, 200));

            // 顶部彩虹条（多段模拟渐变）
            drawFakeGradient(x, y, width, 3.0f, rainbow1, rainbow2, 10);

            // 头像
            Skia.drawPlayerHead(target, x + 5.0f, y + 8.0f, 36.0f, 36.0f, 5.0f);
            if (hurtAlpha.value > 1.0f) {
                Skia.drawRoundedRect(x + 5.0f, y + 8.0f, 36.0f, 36.0f, 5.0f, new Color(255, 50, 50, (int) hurtAlpha.value));
            }

            // 名字 + 百分比
            Skia.drawText(name, x + 47.0f, y + 8.0f, new Color(255, 255, 255), nameFont);
            Skia.drawText(String.format("%.0f%%", healthPercent * 100), x + 47.0f, y + 24.0f, new Color(180, 180, 180), hpFont);

            // 血条
            Path barPath = new Path();
            barPath.addRRect(RRect.makeXYWH(x + 47.0f, y + 39.0f, barWidth, 5.0f, 2.5f));
            Skia.save();
            Skia.getCanvas().clipPath(barPath, ClipMode.INTERSECT, true);
            Skia.drawRect(x + 47.0f, y + 39.0f, barWidth, 5.0f, new Color(0, 0, 0, 80));
            drawFakeGradient(x + 47.0f, y + 39.0f, barWidth * healthPercent, 5.0f, rainbow1, rainbow2, 8);
            Skia.restore();
            barPath.close();

            Skia.restore();
        }
        dragValue.setWidth(width);
        dragValue.setHeight(height);
    }

    // ======================== 样式3: Exhibition ========================
    // 扁平风格，红→黄→绿血条颜色随血量变化
    private void renderExhibition(float x, float y) {
        float width = 140.0f;
        float height = 42.0f;
        Font nameFont = Fonts.getMiSans(11.0f);
        Font hpFont = Fonts.getMiSans(9.0f);
        String name = target.getName().getString();
        float nameWidth = Skia.getStringWidth(name, nameFont);
        if (nameWidth + 50.0f > width) width = nameWidth + 50.0f;

        float healthPercent = Math.min(heal.value / 20.0f, 1.0f);
        float barFullWidth = width - 6.0f;

        Color barColor = new Color(
                clamp((int) (255 * Math.min(1.0f, 2.0f * (1.0f - healthPercent)))),
                clamp((int) (255 * Math.min(1.0f, 2.0f * healthPercent))),
                0
        );

        try (Paint layerPaint = new Paint()) {
            layerPaint.setAlpha((int) alpha.value);
            Skia.getCanvas().saveLayer(Rect.makeXYWH(x - 10, y - 10, width + 20, height + 20), layerPaint);
            Skia.drawShadow(x, y, width, height, 4.0f);
            Skia.drawRoundedRect(x, y, width, height, 3.0f, new Color(20, 20, 20, 220));

            Skia.drawPlayerHead(target, x + 3.0f, y + 3.0f, 28.0f, 28.0f, 2.0f);
            if (hurtAlpha.value > 1.0f) {
                Skia.drawRoundedRect(x + 3.0f, y + 3.0f, 28.0f, 28.0f, 2.0f, new Color(255, 0, 0, (int) hurtAlpha.value));
            }

            Skia.drawText(name, x + 35.0f, y + 4.0f, new Color(255, 255, 255), nameFont);
            Skia.drawText(String.format("%.1f HP", heal.value), x + 35.0f, y + 18.0f, barColor, hpFont);

            // 底部血条
            Path barPath = new Path();
            barPath.addRRect(RRect.makeXYWH(x + 3.0f, y + 34.0f, barFullWidth, 5.0f, 2.0f));
            Skia.save();
            Skia.getCanvas().clipPath(barPath, ClipMode.INTERSECT, true);
            Skia.drawRect(x + 3.0f, y + 34.0f, barFullWidth, 5.0f, new Color(50, 50, 50, 150));
            Skia.drawRect(x + 3.0f, y + 34.0f, barFullWidth * healthPercent, 5.0f, barColor);
            Skia.restore();
            barPath.close();

            Skia.restore();
        }
        dragValue.setWidth(width);
        dragValue.setHeight(height);
    }

    // ======================== 样式4: Southside ========================
    private void renderSouthside(float x, float y) {
        Font nameFont = Fonts.getMiSans(11.0f);
        Font infoFont = Fonts.getMiSans(8.0f);
        String name = target.getName().getString();

        // 计算block rate（基于hurtAlpha值）
        float blockRate = hurtAlpha.value > 0 ? 100.0f : 0.0f;
        String extraMessage = String.format("Health: %.1f | Block Rate: %.1f%%", heal.value, blockRate);

        // 计算名字和信息的宽度
        float nameWidth = Skia.getStringWidth(name, nameFont);
        float infoWidth = Skia.getStringWidth(extraMessage, infoFont);

        // 根据较宽的文本设置宽度，加上padding
        float textWidth = Math.max(nameWidth, infoWidth);
        float width = Math.max(150.0f, textWidth + 45.0f);
        float height = 36.0f;

        float healthPercent = Math.min(heal.value / 20.0f, 1.0f);

        try (Paint layerPaint = new Paint()) {
            layerPaint.setAlpha((int) alpha.value);
            Skia.getCanvas().saveLayer(Rect.makeXYWH(x - 10, y - 10, width + 20, height + 20), layerPaint);

            // 半透明黑色背景
            Skia.drawShadow(x, y, width, height, 6.0f);
            Skia.drawRoundedRect(x, y, width, height, 5.0f, new Color(0, 0, 0, 120));

            // 左侧白色竖线（如果是当前目标则亮白色+阴影，否则渐变透明）
            float lineX = x;
            float lineY = y + 3.0f;
            float lineWidth = 1.0f;
            float lineHeight = 30.0f;

            if (hurtAlpha.value > 0) {
                // 当前目标，亮白色
                Skia.drawRoundedRect(lineX, lineY, lineWidth, lineHeight, lineWidth / 2, Color.WHITE);
                Skia.drawShadow(lineX, lineY, lineWidth, lineHeight, 8.0f);
            } else {
                // 非当前目标，渐变透明
                int lineAlpha = (int) (120 + 135 * alpha.value / 255.0f);
                Skia.drawRoundedRect(lineX, lineY, lineWidth, lineHeight, lineWidth / 2, new Color(255, 255, 255, lineAlpha));
                Skia.drawShadow(lineX, lineY, lineWidth, lineHeight, 8.0f);
            }

            // 头像
            Skia.drawPlayerHead(target, x + 6.0f, y + 3.0f, 30.0f, 30.0f, 4.0f);

            // 名字
            Skia.drawText(name, x + 38.0f, y + 12.0f, Color.WHITE, nameFont);

            // 额外信息（血量和block rate）
            Skia.drawText(extraMessage, x + 38.5f, y + 26.0f, new Color(255, 255, 255, 200), infoFont);

            // 健康进度条（白色半透明）
            Skia.drawRect(x, y, width * healthPercent, height, new Color(255, 255, 255, 30));

            Skia.restore();
        }
        dragValue.setWidth(width);
        dragValue.setHeight(height);
    }

    @EventTarget
    public void onPreTick(EventRunTicks event) {
        if (mc.player == null || event.type() != EventType.PRE) return;
        KillAura module = Naven.getInstance().getModuleManager().getModule(KillAura.class);
        if (mc.hitResult instanceof EntityHitResult entityHitResult && entityHitResult.getEntity() instanceof AbstractClientPlayer player) {
            alpha.target = 255.0f;
            target = player;
            heal.target = player.getHealth();
            hurtAlpha.target = hurt.getCurrentValue() && player.hurtTime > 0 ? 120.0f : 0.0f;
        } else if (module.isEnabled() && module.target instanceof AbstractClientPlayer player) {
            alpha.target = 255.0f;
            target = player;
            heal.target = player.getHealth();
            hurtAlpha.target = hurt.getCurrentValue() && player.hurtTime > 0 ? 120.0f : 0.0f;
        } else {
            alpha.target = 0.0f;
            hurtAlpha.target = 0.0f;
            target = null;
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (customImage != null) {
            customImage.close();
            customImage = null;
        }
    }
}
