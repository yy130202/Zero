package com.heypixel.heypixelmod.obsoverlay.modules.impl.render;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRenderSkia;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleManager;
import com.heypixel.heypixelmod.obsoverlay.utils.SmoothAnimationTimer;
import com.heypixel.heypixelmod.obsoverlay.utils.renderer.ColorUtil;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.Skia;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.font.Fonts;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.DragValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.ModeValue;
import io.github.humbleui.skija.Font;

import java.awt.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ModuleInfo(name = "ArrayList", cnName = "模块列表", description = "显示你打开的模块", category = Category.RENDER)
public class ArrayListModule extends Module {
    private final DragValue dragValue = ValueBuilder.create(this, "Position")
            .setDefaultX(800f)
            .setDefaultY(5f)
            .build()
            .getDragValue();

    // 固定在屏幕右上角，距离右边缘和上边缘的距离
    private static final float FIXED_RIGHT_MARGIN = 5f;
    private static final float FIXED_TOP_MARGIN = 5f;

    public ModeValue styleMode = ValueBuilder.create(this, "Style")
            .setDefaultModeIndex(0)
            .setModes("Default", "Compact", "Outlined", "Gradient Bar", "Minimal", "Frosted")
            .setOnUpdate(value -> Module.update = true)
            .build()
            .getModeValue();

    // Frosted 样式弹簧物理（液体弹出）
    private final Map<Module, float[]> frostedSpringX = new HashMap<>(); // [pos, vel]
    private final Map<Module, float[]> frostedSpringY = new HashMap<>(); // [pos, vel]
    private final SmoothAnimationTimer frostedPanelH = new SmoothAnimationTimer(0f, 0f, 0.18f);

    public BooleanValue prettyModuleName = ValueBuilder.create(this, "Pretty Module Name")
            .setOnUpdate(value -> Module.update = true)
            .setDefaultBooleanValue(false)
            .build()
            .getBooleanValue();
    public BooleanValue hideRenderModules = ValueBuilder.create(this, "Hide Render Modules")
            .setOnUpdate(value -> Module.update = true)
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();
    public BooleanValue rainbow = ValueBuilder.create(this, "Sync Color")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();
    public FloatValue rainbowSpeed = ValueBuilder.create(this, "Speed")
            .setMinFloatValue(2.0F)
            .setMaxFloatValue(30.0F)
            .setDefaultFloatValue(25.0F)
            .setFloatStep(1.0F)
            .setVisibility(() -> rainbow.getCurrentValue())
            .build()
            .getFloatValue();
    public FloatValue arrayListSize = ValueBuilder.create(this, "ArrayList Size")
            .setDefaultFloatValue(10.0F)
            .setFloatStep(1.0F)
            .setMinFloatValue(1F)
            .setMaxFloatValue(32F)
            .build()
            .getFloatValue();
    public FloatValue backgroundOpacity = ValueBuilder.create(this, "Background Opacity")
            .setDefaultFloatValue(100.0F)
            .setFloatStep(5.0F)
            .setMinFloatValue(0F)
            .setMaxFloatValue(255F)
            .build()
            .getFloatValue();

    List<Module> renderModules;
    private boolean lastTopHalf = true;
    private final Map<Module, SmoothAnimationTimer> xTimers = new HashMap<>();
    private final Map<Module, SmoothAnimationTimer> yTimers = new HashMap<>();
    private final SmoothAnimationTimer maxWidthTimer = new SmoothAnimationTimer(0.0F, 0.0F, 0.2F);


    @EventTarget
    public void onSkia(EventRenderSkia event) {
        Font miSans = Fonts.getMiSans(arrayListSize.getCurrentValue());
        Font icon = Fonts.getNavenIcon(arrayListSize.getCurrentValue());
        ModuleManager moduleManager = Naven.getInstance().getModuleManager();
        boolean topHalf = dragValue.getY() < mc.getWindow().getGuiScaledHeight() / 2.0f;

        if (Module.update || this.renderModules == null || this.renderModules.isEmpty() || topHalf != this.lastTopHalf) {
            this.lastTopHalf = topHalf;
            this.renderModules = new java.util.ArrayList<>(moduleManager.getModules());
            if (this.hideRenderModules.getCurrentValue()) {
                this.renderModules.removeIf(modulex -> modulex.getCategory() == Category.RENDER);
            }
            this.renderModules.sort((o1, o2) -> {
                float o1Width = Skia.getStringWidth(getModuleDisplayName(o1), miSans);
                float o2Width = Skia.getStringWidth(getModuleDisplayName(o2), miSans);
                return topHalf ? Float.compare(o2Width, o1Width) : Float.compare(o1Width, o2Width);
            });
            update = false;
        }

        if (this.renderModules == null || this.renderModules.isEmpty()) return;

        // 用 toString 和 equals 都试一下，兼容返回 String 或 int 的情况
        String style = String.valueOf(styleMode.getCurrentValue());
        switch (style) {
            case "Compact":
            case "1":
                renderCompact(miSans);
                break;
            case "Outlined":
            case "2":
                renderOutlined(miSans);
                break;
            case "Gradient Bar":
            case "3":
                renderGradientBar(miSans);
                break;
            case "Minimal":
            case "4":
                renderMinimal(miSans);
                break;
            case "Frosted":
            case "5":
                renderFrosted(miSans);
                break;
            case "Default":
            case "0":
            default:
                renderDefault(miSans, icon);
                break;
        }
    }


    // ==================== Style 1: Default (原始样式) ====================
    private void renderDefault(Font miSans, Font icon) {
        float height = arrayListSize.getCurrentValue() * 1.5f;
        float iconWidth = height;
        float margen = arrayListSize.getCurrentValue() / 4.0f;
        Color bgColor = new Color(0, 0, 0, clampAlpha((int) backgroundOpacity.getCurrentValue()));

        float targetMaxWidth = 0.0F;
        float realMaxWidth = 0.0F;
        for (Module m : renderModules) {
            if (m.getCategory() == Category.RENDER && hideRenderModules.getCurrentValue()) continue;
            if (!m.isEnabled()) continue;
            String text = getModuleDisplayName(m);
            String stableText = this.prettyModuleName.getCurrentValue() ? m.getPrettyName() : m.getName();
            float stringWidth = Skia.getStringWidth(text, miSans);
            float stableStringWidth = Skia.getStringWidth(stableText, miSans);
            float width = stringWidth + margen * 2;
            float stableWidth = stableStringWidth + margen * 2;
            float fullWidth = width + margen + iconWidth;
            float fullStableWidth = stableWidth + margen + iconWidth;
            if (fullStableWidth > targetMaxWidth) targetMaxWidth = fullStableWidth;
            if (fullWidth > realMaxWidth) realMaxWidth = fullWidth;
        }
        maxWidthTimer.target = targetMaxWidth;
        maxWidthTimer.update(true);
        float maxWidth = maxWidthTimer.value;

        // 固定在屏幕右上角
        float screenWidth = mc.getWindow().getGuiScaledWidth();
        float fixedX = screenWidth - maxWidth - FIXED_RIGHT_MARGIN;
        float fixedY = FIXED_TOP_MARGIN;

        float startY = fixedY;
        for (Module m : renderModules) {
            if (m.getCategory() == Category.RENDER && hideRenderModules.getCurrentValue()) continue;
            String text = getModuleDisplayName(m);
            float stringWidth = Skia.getStringWidth(text, miSans);
            float width = stringWidth + margen * 2;
            float fullWidth = width + margen + iconWidth;
            // 始终从右向左显示
            float targetX = fixedX + maxWidth - fullWidth;
            float offscreenX = fixedX + maxWidth + fullWidth;

            SmoothAnimationTimer xTimer = getOrCreateTimer(xTimers, m, offscreenX);
            SmoothAnimationTimer yTimer = getOrCreateTimer(yTimers, m, startY);

            xTimer.target = m.isEnabled() ? targetX : offscreenX;
            xTimer.update(true);
            if (m.isEnabled()) {
                yTimer.target = startY;
                yTimer.update(true);
                startY += height + margen;
            } else {
                yTimer.target = yTimer.value;
                yTimer.update(true);
            }
            if (!m.isEnabled() && xTimer.isAnimationDone(true)) continue;

            float startX = xTimer.value;
            float renderY = yTimer.value;
            float iconStartX = startX + width + margen;
            Color color = getModuleColor(renderY);

            Skia.drawShadow(startX, renderY, width, height, margen);
            Skia.drawRoundedBlur(startX, renderY, width, height, margen);
            Skia.drawRoundedRect(startX, renderY, width, height, margen, bgColor);
            Skia.drawText(text, startX + margen, renderY + margen, color, miSans);

            Skia.drawShadow(iconStartX, renderY, iconWidth, height, margen);
            Skia.drawRoundedBlur(iconStartX, renderY, iconWidth, height, margen);
            Skia.drawRoundedRect(iconStartX, renderY, iconWidth, height, margen, bgColor);
            Skia.drawText(m.getCategory().getIcon(), iconStartX + margen, renderY + margen, Color.WHITE, icon);
        }
        dragValue.setWidth(realMaxWidth);
        dragValue.setHeight(startY - dragValue.getY());
    }

    // ==================== Style 2: Compact (紧凑样式 - 无图标，无间距，侧边彩色竖线) ====================
    private void renderCompact(Font miSans) {
        float height = arrayListSize.getCurrentValue() * 1.4f;
        float margen = arrayListSize.getCurrentValue() / 5.0f;
        float barWidth = 2.0f;
        Color bgColor = new Color(0, 0, 0, clampAlpha((int) backgroundOpacity.getCurrentValue()));

        float targetMaxWidth = 0.0F;
        float realMaxWidth = 0.0F;
        for (Module m : renderModules) {
            if (m.getCategory() == Category.RENDER && hideRenderModules.getCurrentValue()) continue;
            if (!m.isEnabled()) continue;
            String text = getModuleDisplayName(m);
            String stableText = this.prettyModuleName.getCurrentValue() ? m.getPrettyName() : m.getName();
            float sw = Skia.getStringWidth(text, miSans) + margen * 2 + barWidth;
            float ssw = Skia.getStringWidth(stableText, miSans) + margen * 2 + barWidth;
            if (ssw > targetMaxWidth) targetMaxWidth = ssw;
            if (sw > realMaxWidth) realMaxWidth = sw;
        }
        maxWidthTimer.target = targetMaxWidth;
        maxWidthTimer.update(true);
        float maxWidth = maxWidthTimer.value;

        // 固定在屏幕右上角
        float screenWidth = mc.getWindow().getGuiScaledWidth();
        float fixedX = screenWidth - maxWidth - FIXED_RIGHT_MARGIN;
        float fixedY = FIXED_TOP_MARGIN;

        float startY = fixedY;
        for (Module m : renderModules) {
            if (m.getCategory() == Category.RENDER && hideRenderModules.getCurrentValue()) continue;
            String text = getModuleDisplayName(m);
            float stringWidth = Skia.getStringWidth(text, miSans);
            float width = stringWidth + margen * 2 + barWidth;
            // 始终从右向左显示
            float targetX = fixedX + maxWidth - width;
            float offscreenX = fixedX + maxWidth + width;

            SmoothAnimationTimer xTimer = getOrCreateTimer(xTimers, m, offscreenX);
            SmoothAnimationTimer yTimer = getOrCreateTimer(yTimers, m, startY);

            xTimer.target = m.isEnabled() ? targetX : offscreenX;
            xTimer.update(true);
            if (m.isEnabled()) {
                yTimer.target = startY;
                yTimer.update(true);
                startY += height;
            } else {
                yTimer.target = yTimer.value;
                yTimer.update(true);
            }
            if (!m.isEnabled() && xTimer.isAnimationDone(true)) continue;

            float startX = xTimer.value;
            float renderY = yTimer.value;
            Color color = getModuleColor(renderY);

            Skia.drawRoundedRect(startX, renderY, width, height, 0, bgColor);

            // 左侧彩色条
            Skia.drawRoundedRect(startX, renderY, barWidth, height, 0, color);
            Skia.drawText(text, startX + barWidth + margen, renderY + (height - arrayListSize.getCurrentValue()) / 2.0f, color, miSans);
        }
        dragValue.setWidth(realMaxWidth);
        dragValue.setHeight(startY - dragValue.getY());
    }

    // ==================== Style 3: Outlined (描边矩形样式) ====================
    private void renderOutlined(Font miSans) {
        float height = arrayListSize.getCurrentValue() * 1.5f;
        float margen = arrayListSize.getCurrentValue() / 4.0f;
        float outlineWidth = 1.0f;
        Color bgColor = new Color(0, 0, 0, clampAlpha((int) backgroundOpacity.getCurrentValue()));

        float targetMaxWidth = 0.0F;
        float realMaxWidth = 0.0F;
        for (Module m : renderModules) {
            if (m.getCategory() == Category.RENDER && hideRenderModules.getCurrentValue()) continue;
            if (!m.isEnabled()) continue;
            String text = getModuleDisplayName(m);
            String stableText = this.prettyModuleName.getCurrentValue() ? m.getPrettyName() : m.getName();
            float sw = Skia.getStringWidth(text, miSans) + margen * 2;
            float ssw = Skia.getStringWidth(stableText, miSans) + margen * 2;
            if (ssw > targetMaxWidth) targetMaxWidth = ssw;
            if (sw > realMaxWidth) realMaxWidth = sw;
        }
        maxWidthTimer.target = targetMaxWidth;
        maxWidthTimer.update(true);
        float maxWidth = maxWidthTimer.value;

        // 固定在屏幕右上角
        float screenWidth = mc.getWindow().getGuiScaledWidth();
        float fixedX = screenWidth - maxWidth - FIXED_RIGHT_MARGIN;
        float fixedY = FIXED_TOP_MARGIN;

        float startY = fixedY;
        int index = 0;
        float prevWidth = 0;
        boolean isFirst = true;
        for (Module m : renderModules) {
            if (m.getCategory() == Category.RENDER && hideRenderModules.getCurrentValue()) continue;
            String text = getModuleDisplayName(m);
            float stringWidth = Skia.getStringWidth(text, miSans);
            float width = stringWidth + margen * 2;
            float targetX = fixedX + maxWidth - width;
            float offscreenX = fixedX + maxWidth + width;

            SmoothAnimationTimer xTimer = getOrCreateTimer(xTimers, m, offscreenX);
            SmoothAnimationTimer yTimer = getOrCreateTimer(yTimers, m, startY);

            xTimer.target = m.isEnabled() ? targetX : offscreenX;
            xTimer.update(true);
            if (m.isEnabled()) {
                yTimer.target = startY;
                yTimer.update(true);
                startY += height;
            } else {
                yTimer.target = yTimer.value;
                yTimer.update(true);
            }
            if (!m.isEnabled() && xTimer.isAnimationDone(true)) continue;

            float startX = xTimer.value;
            float renderY = yTimer.value;
            Color color = getModuleColor(renderY);

            // 背景
            Skia.drawRoundedRect(startX, renderY, width, height, 0, bgColor);

            // 顶部线（仅第一个）
            if (isFirst) {
                Skia.drawRoundedRect(startX, renderY, width, outlineWidth, 0, color);
                isFirst = false;
            }
            // 底部线
            Skia.drawRoundedRect(startX, renderY + height - outlineWidth, width, outlineWidth, 0, color);

            // 右侧竖线
            Skia.drawRoundedRect(startX + width - outlineWidth, renderY, outlineWidth, height, 0, color);
            // 阶梯连接线
            if (index > 0 && prevWidth != width) {
                float diff = prevWidth - width;
                if (diff > 0) {
                    Skia.drawRoundedRect(startX - diff, renderY, diff + outlineWidth, outlineWidth, 0, color);
                }
            }

            Skia.drawText(text, startX + margen, renderY + (height - arrayListSize.getCurrentValue()) / 2.0f, color, miSans);

            prevWidth = width;
            index++;
        }
        dragValue.setWidth(realMaxWidth);
        dragValue.setHeight(startY - dragValue.getY());
    }

    // ==================== Style 4: Gradient Bar (渐变顶条样式) ====================
    private void renderGradientBar(Font miSans) {
        float height = arrayListSize.getCurrentValue() * 1.5f;
        float margen = arrayListSize.getCurrentValue() / 4.0f;
        float barHeight = 2.0f;
        Color bgColor = new Color(0, 0, 0, clampAlpha((int) backgroundOpacity.getCurrentValue()));

        float targetMaxWidth = 0.0F;
        float realMaxWidth = 0.0F;
        for (Module m : renderModules) {
            if (m.getCategory() == Category.RENDER && hideRenderModules.getCurrentValue()) continue;
            if (!m.isEnabled()) continue;
            String text = getModuleDisplayName(m);
            String stableText = this.prettyModuleName.getCurrentValue() ? m.getPrettyName() : m.getName();
            float sw = Skia.getStringWidth(text, miSans) + margen * 2;
            float ssw = Skia.getStringWidth(stableText, miSans) + margen * 2;
            if (ssw > targetMaxWidth) targetMaxWidth = ssw;
            if (sw > realMaxWidth) realMaxWidth = sw;
        }
        maxWidthTimer.target = targetMaxWidth;
        maxWidthTimer.update(true);
        float maxWidth = maxWidthTimer.value;

        // 固定在屏幕右上角
        float screenWidth = mc.getWindow().getGuiScaledWidth();
        float fixedX = screenWidth - maxWidth - FIXED_RIGHT_MARGIN;
        float fixedY = FIXED_TOP_MARGIN;

        float startY = fixedY;
        for (Module m : renderModules) {
            if (m.getCategory() == Category.RENDER && hideRenderModules.getCurrentValue()) continue;
            String text = getModuleDisplayName(m);
            float stringWidth = Skia.getStringWidth(text, miSans);
            float width = stringWidth + margen * 2;
            float targetX = fixedX + maxWidth - width;
            float offscreenX = fixedX + maxWidth + width;

            SmoothAnimationTimer xTimer = getOrCreateTimer(xTimers, m, offscreenX);
            SmoothAnimationTimer yTimer = getOrCreateTimer(yTimers, m, startY);

            xTimer.target = m.isEnabled() ? targetX : offscreenX;
            xTimer.update(true);
            if (m.isEnabled()) {
                yTimer.target = startY;
                yTimer.update(true);
                startY += height + barHeight + margen;
            } else {
                yTimer.target = yTimer.value;
                yTimer.update(true);
            }
            if (!m.isEnabled() && xTimer.isAnimationDone(true)) continue;

            float startX = xTimer.value;
            float renderY = yTimer.value;
            Color colorLeft = getModuleColor(renderY);
            Color colorRight = getModuleColor(renderY + width);

            // 圆角背景
            Skia.drawShadow(startX, renderY, width, height + barHeight, margen);
            Skia.drawRoundedBlur(startX, renderY, width, height + barHeight, margen);
            Skia.drawRoundedRect(startX, renderY + barHeight, width, height, margen, bgColor);

            // 顶部彩色条（两段模拟渐变）
            Color midColor = new Color(
                    clamp((colorLeft.getRed() + colorRight.getRed()) / 2),
                    clamp((colorLeft.getGreen() + colorRight.getGreen()) / 2),
                    clamp((colorLeft.getBlue() + colorRight.getBlue()) / 2)
            );
            Skia.drawRoundedRect(startX, renderY, width / 3, barHeight, 0, colorLeft);
            Skia.drawRoundedRect(startX + width / 3, renderY, width / 3, barHeight, 0, midColor);
            Skia.drawRoundedRect(startX + width * 2 / 3, renderY, width / 3, barHeight, 0, colorRight);

            Skia.drawText(text, startX + margen, renderY + barHeight + (height - arrayListSize.getCurrentValue()) / 2.0f, Color.WHITE, miSans);
        }
        dragValue.setWidth(realMaxWidth);
        dragValue.setHeight(startY - dragValue.getY());
    }

    // ==================== Style 5: Minimal (极简样式 - 纯文字+文字阴影) ====================
    private void renderMinimal(Font miSans) {
        float height = arrayListSize.getCurrentValue() * 1.3f;
        float margen = arrayListSize.getCurrentValue() / 5.0f;

        float targetMaxWidth = 0.0F;
        float realMaxWidth = 0.0F;
        for (Module m : renderModules) {
            if (m.getCategory() == Category.RENDER && hideRenderModules.getCurrentValue()) continue;
            if (!m.isEnabled()) continue;
            String text = getModuleDisplayName(m);
            String stableText = this.prettyModuleName.getCurrentValue() ? m.getPrettyName() : m.getName();
            float sw = Skia.getStringWidth(text, miSans);
            float ssw = Skia.getStringWidth(stableText, miSans);
            if (ssw > targetMaxWidth) targetMaxWidth = ssw;
            if (sw > realMaxWidth) realMaxWidth = sw;
        }
        maxWidthTimer.target = targetMaxWidth;
        maxWidthTimer.update(true);
        float maxWidth = maxWidthTimer.value;

        // 固定在屏幕右上角
        float screenWidth = mc.getWindow().getGuiScaledWidth();
        float fixedX = screenWidth - maxWidth - FIXED_RIGHT_MARGIN;
        float fixedY = FIXED_TOP_MARGIN;

        float startY = fixedY;
        for (Module m : renderModules) {
            if (m.getCategory() == Category.RENDER && hideRenderModules.getCurrentValue()) continue;
            String text = getModuleDisplayName(m);
            float stringWidth = Skia.getStringWidth(text, miSans);
            float targetX = fixedX + maxWidth - stringWidth;
            float offscreenX = fixedX + maxWidth + stringWidth;

            SmoothAnimationTimer xTimer = getOrCreateTimer(xTimers, m, offscreenX);
            SmoothAnimationTimer yTimer = getOrCreateTimer(yTimers, m, startY);

            xTimer.target = m.isEnabled() ? targetX : offscreenX;
            xTimer.update(true);
            if (m.isEnabled()) {
                yTimer.target = startY;
                yTimer.update(true);
                startY += height;
            } else {
                yTimer.target = yTimer.value;
                yTimer.update(true);
            }
            if (!m.isEnabled() && xTimer.isAnimationDone(true)) continue;

            float startX = xTimer.value;
            float renderY = yTimer.value;
            Color color = getModuleColor(renderY);

            // 文字阴影
            Skia.drawText(text, startX + 1, renderY + 1, new Color(0, 0, 0, 150), miSans);
            // 文字
            Skia.drawText(text, startX, renderY, color, miSans);

            // 半透明下划线
            float underlineY = renderY + arrayListSize.getCurrentValue() + margen * 0.5f;
            Skia.drawRoundedRect(startX, underlineY, stringWidth, 0.5f, 0,
                    new Color(color.getRed(), color.getGreen(), color.getBlue(), 80));
        }
        dragValue.setWidth(realMaxWidth);
        dragValue.setHeight(startY - dragValue.getY());
    }


    // ==================== 工具方法 ====================

    private Color getModuleColor(float renderY) {
        if (this.rainbow.getCurrentValue()) {
            return ColorUtil.interpolateColorsBackAndForth(
                    (int) this.rainbowSpeed.getCurrentValue(),
                    (int) -renderY,
                    HUD.getColor1(),
                    HUD.getColor2(),
                    false
            );
        }
        return Color.WHITE;
    }

    private SmoothAnimationTimer getOrCreateTimer(Map<Module, SmoothAnimationTimer> timers, Module m, float defaultValue) {
        SmoothAnimationTimer timer = timers.get(m);
        if (timer == null) {
            timer = new SmoothAnimationTimer(defaultValue, defaultValue, 0.2F);
            timers.put(m, timer);
        }
        return timer;
    }

    private static int clampAlpha(int alpha) {
        return Math.max(0, Math.min(255, alpha));
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    // ==================== Style 7: Frosted (毛玻璃 + 液体弹出 + 水滴) ====================
    private void renderFrosted(Font miSans) {
        float size      = arrayListSize.getCurrentValue();
        float height    = size * 1.6f;
        float margen    = size * 0.35f;
        float radius    = height * 0.42f;
        float glowSpread = height * 0.7f;
        float dropR     = height * 0.12f;  // 水滴半径

        float screenWidth = mc.getWindow().getGuiScaledWidth();
        float panelPad    = margen * 1.5f;
        float panelX      = screenWidth - 4f - panelPad;

        // 计算每行数据并驱动弹簧动画
        List<Module> active = new java.util.ArrayList<>();
        float maxTW = 0f;
        for (Module m : renderModules) {
            if (m.getCategory() == Category.RENDER && hideRenderModules.getCurrentValue()) continue;
            if (!m.isEnabled()) continue;
            active.add(m);
            float tw = Skia.getStringWidth(getModuleDisplayName(m), miSans) + margen * 2f;
            if (tw > maxTW) maxTW = tw;
        }

        float targetTotalH = active.size() * (height + 2f);
        frostedPanelH.target = targetTotalH;
        frostedPanelH.speed  = 0.18f;
        frostedPanelH.update(true);
        float panelH = frostedPanelH.value;

        float panelLeft = panelX - maxTW - panelPad;

        // 不绘制全局面板背景，每行独立毛玻璃

        // 每行渲染
        float curY = FIXED_TOP_MARGIN;
        for (Module m : renderModules) {
            if (m.getCategory() == Category.RENDER && hideRenderModules.getCurrentValue()) continue;

            String text = getModuleDisplayName(m);
            float tw    = Skia.getStringWidth(text, miSans);
            float rowW  = tw + margen * 2f;

            // 弹簧X（液体弹出：从右侧屏幕外弹入）
            float[] sx = frostedSpringX.computeIfAbsent(m, k -> new float[]{screenWidth + rowW, 0f});
            final float initY = curY;
            float[] sy = frostedSpringY.computeIfAbsent(m, k -> new float[]{initY, 0f});

            float targetX = m.isEnabled() ? panelX - rowW : screenWidth + rowW;
            float targetY = m.isEnabled() ? curY : sy[0];

            // 弹簧物理（弹性系数 k=0.18，阻尼 d=0.72，液体感）
            float kSpring = 0.18f, damp = 0.72f;
            sx[1] += (targetX - sx[0]) * kSpring;  sx[1] *= damp;  sx[0] += sx[1];
            sy[1] += (targetY - sy[0]) * kSpring;  sy[1] *= damp;  sy[0] += sy[1];

            float rx = sx[0];
            float ry = sy[0];

            if (!m.isEnabled() && Math.abs(rx - targetX) < 0.5f) continue;

            Color color = getModuleColor(ry);
            Color glowC = new Color(color.getRed(), color.getGreen(), color.getBlue(), 55);

            // 行发光（向外溢出到相邻行）
            Skia.drawGlowRect(rx, ry, rowW, height, radius, glowSpread, glowC);

            // 行毛玻璃背景
            Skia.save();
            Skia.clip(rx, ry, rowW, height, radius);
            Skia.drawRoundedBlur(rx, ry, rowW, height, radius);
            Skia.drawRoundedRect(rx, ry, rowW, height, radius, new Color(255, 255, 255, 118));
            // 顶部高光
            Skia.drawRect(rx, ry, rowW, 1f, new Color(255, 255, 255, 70));
            Skia.restore();

            // 行边框
            Skia.drawOutline(rx, ry, rowW, height, radius, 0.7f, new Color(255, 255, 255, 160));

            // 右侧彩色小竖条（圆角，替代圆点）
            float barW = dropR * 1.2f;
            float barH = height * 0.55f;
            float barX = rx + rowW - barW - margen * 0.5f;
            float barY = ry + (height - barH) * 0.5f;
            // 外层光晕
            Skia.drawGlowRect(barX, barY, barW, barH, barW * 0.5f, 4f,
                    new Color(color.getRed(), color.getGreen(), color.getBlue(), 80));
            // 实体竖条
            Skia.drawRoundedRect(barX, barY, barW, barH, barW * 0.5f, color);
            // 竖条高光
            Skia.drawRoundedRect(barX + barW * 0.2f, barY + barH * 0.1f,
                    barW * 0.35f, barH * 0.35f, barW * 0.2f, new Color(255, 255, 255, 130));

            // 文字（左对齐，距左边缘留一个 margen 再多偏 3px）
            Skia.drawText(text, rx + margen + 3f, ry + (height - size) * 0.5f, new Color(25, 25, 35, 220), miSans);

            if (m.isEnabled()) curY += height + 2f;
        }
    }

    public String getModuleDisplayName(Module module) {
        String name = this.prettyModuleName.getCurrentValue() ? module.getPrettyName() : module.getName();
        return name + (module.getSuffix() == null ? "" : " §7" + module.getSuffix());
    }
}
