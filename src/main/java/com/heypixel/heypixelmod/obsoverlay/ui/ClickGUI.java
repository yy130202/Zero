package com.heypixel.heypixelmod.obsoverlay.ui;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleManager;
import com.heypixel.heypixelmod.obsoverlay.values.Value;
import com.heypixel.heypixelmod.obsoverlay.values.ValueType;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.ModeValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.system.MemoryUtil;

import javax.annotation.ParametersAreNonnullByDefault;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.List;

@ParametersAreNonnullByDefault
public class ClickGUI extends Screen {

    private static final Logger LOGGER = LogManager.getLogger();
    private static final Minecraft mc = Minecraft.getInstance();

    public static float windowX = 0;
    public static float windowY = 0;
    public static float windowWidth = 500;
    public static float windowHeight = 340;

    public static float bgAlpha = 0.7f;
    public static int colorTheme = 0;
    public static final String[] COLOR_THEMES = {"Default", "High Contrast", "Dark Purple", "Ocean Blue"};

    private long vg = 0;
    private ByteBuffer fontBuffer;
    private boolean fontLoaded = false;
    private float animProgress = 0f;
    private int zeroIconImage = 0;

    private int selectedCategory = 0;
    private Module selectedModule = null;
    private float moduleScrollOffset = 0f;
    private float valueScrollOffset = 0f;
    private float viewTransition = 0f;
    private boolean inValueView = false;
    private float targetTransition = 0f;
    private int draggingSlider = -1;
    private boolean inSettingsView = false;
    private int draggingSettingSlider = -1;

    public ClickGUI() {
        super(Component.literal("Zero"));
    }

    private int getAccentColor() {
        return switch (colorTheme) {
            case 1 -> 0xFF00FF00;
            case 2 -> 0xFF9932CC;
            case 3 -> 0xFF00CED1;
            default -> 0xFF5E9CFF;
        };
    }

    private int getBgColor() {
        return switch (colorTheme) {
            case 2 -> 0xFF1A0A2E;
            case 3 -> 0xFF0A1A2E;
            default -> 0xFF000000;
        };
    }

    private int getPanelColor() {
        return switch (colorTheme) {
            case 2 -> 0xFF2A1A3E;
            case 3 -> 0xFF1A2A3E;
            default -> 0xFF1E1E1E;
        };
    }

    private int getButtonColor() {
        return switch (colorTheme) {
            case 2 -> 0xFF3A2A4E;
            case 3 -> 0xFF2A3A4E;
            default -> 0xFF1A1A1A;
        };
    }

    private int getSelectedCategoryColor() {
        return switch (colorTheme) {
            case 1 -> 0xFF00AA00;
            case 2 -> 0xFF7B2CBF;
            case 3 -> 0xFF0099AA;
            default -> 0xFF1E90FF;
        };
    }

    private ModuleManager getModuleManager() {
        return Naven.getInstance().getModuleManager();
    }

    private void initNVG() {
        if (vg == 0) {
            vg = NanoVGGL3.nvgCreate(NanoVGGL3.NVG_ANTIALIAS | NanoVGGL3.NVG_STENCIL_STROKES);
        }
    }

    private void loadFont() {
        if (fontLoaded) return;
        try (InputStream is = getClass().getResourceAsStream("/assets/heypixel/VcX6svVqmeT8/fonts/MiSans-Regular.ttf")) {
            if (is != null) {
                byte[] bytes = is.readAllBytes();
                fontBuffer = MemoryUtil.memAlloc(bytes.length);
                fontBuffer.put(bytes).flip();
                NanoVG.nvgCreateFontMem(vg, "font", fontBuffer, 0);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load font", e);
        }
        fontLoaded = true;
    }

    private void loadZeroIcon() {
        if (zeroIconImage != 0) return;
        try (InputStream is = getClass().getResourceAsStream("/assets/heypixel/VcX6svVqmeT8/icon/ZeroIC.png")) {
            if (is != null) {
                byte[] bytes = is.readAllBytes();
                ByteBuffer imgBuffer = MemoryUtil.memAlloc(bytes.length);
                imgBuffer.put(bytes).flip();
                zeroIconImage = NanoVG.nvgCreateImageMem(vg, 0, imgBuffer);
                MemoryUtil.memFree(imgBuffer);
                if (zeroIconImage == 0) {
                    LOGGER.error("Failed to load Zero icon image");
                }
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load Zero icon", e);
        }
    }

    private NVGColor rgba(int color, NVGColor c) {
        int a = (color >> 24) & 0xFF;
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        return NanoVG.nvgRGBA((byte) r, (byte) g, (byte) b, (byte) a, c);
    }

    private int withAlpha(int color, int a) {
        return (color & 0x00FFFFFF) | (a << 24);
    }

    private float easeOutBack(float t) {
        float c1 = 1.70158f;
        float c3 = c1 + 1;
        return 1 + c3 * (float) Math.pow(t - 1, 3) + c1 * (float) Math.pow(t - 1, 2);
    }

    private float lerp(float a, float b) {
        return a + (b - a) * 0.15f;
    }

    private void drawRoundRect(float x, float y, float w, float h, float r, int color) {
        NVGColor c = NVGColor.create();
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, x, y, w, h, r);
        NanoVG.nvgFillColor(vg, rgba(color, c));
        NanoVG.nvgFill(vg);
    }

    private void drawRoundRectStroke(float x, float y, float w, float h) {
        NVGColor c = NVGColor.create();
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, x, y, w, h, 6);
        NanoVG.nvgStrokeColor(vg, rgba(0x20FFFFFF, c));
        NanoVG.nvgStrokeWidth(vg, 1);
        NanoVG.nvgStroke(vg);
    }

    private void drawCircle(float cx, float cy, float radius, int color) {
        NVGColor c = NVGColor.create();
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, cx, cy, radius);
        NanoVG.nvgFillColor(vg, rgba(color, c));
        NanoVG.nvgFill(vg);
    }

    private void drawToggle(float x, float y, boolean enabled) {
        float w = 32, h = 16, r = h / 2f;
        int accent = getAccentColor();
        int bgColor = enabled ? accent : 0xFF3A3A40;
        drawRoundRect(x, y, w, h, r, bgColor);
        float knobR = 5.5f;
        float t = enabled ? 1f : 0f;
        float knobX = x + 2.5f + knobR + t * (w - knobR * 2 - 5);
        drawCircle(knobX, y + h / 2f, knobR, 0xFFF2F2F2);
    }

    private void drawSlider(float x, float y, float w, float progress) {
        int accent = getAccentColor();
        float h = 3, r = 1.5f;
        drawRoundRect(x, y - h / 2f, w, h, r, 0x40FFFFFF);
        float fillW = w * progress;
        drawRoundRect(x, y - h / 2f, fillW, h, r, withAlpha(accent, 200));
        float knobX = x + fillW;
        drawCircle(knobX, y, 5, 0xFFF0F0F0);
    }

    // Draw SVG icons for categories using NanoVG paths
    private void drawCategoryIcon(Category category, float x, float y, float size, int color) {
        NanoVG.nvgSave(vg);
        NanoVG.nvgTranslate(vg, x, y);
        NanoVG.nvgScale(vg, size / 24f, size / 24f);

        NVGColor iconColor = NVGColor.create();
        NanoVG.nvgStrokeColor(vg, rgba(color, iconColor));
        NanoVG.nvgFillColor(vg, rgba(color, iconColor));
        NanoVG.nvgStrokeWidth(vg, 1.8f);
        NanoVG.nvgLineCap(vg, NanoVG.NVG_ROUND);
        NanoVG.nvgLineJoin(vg, NanoVG.NVG_ROUND);

        switch (category) {
            case COMBAT -> drawSwordIcon();
            case MOVEMENT -> drawRunningIcon();
            case RENDER -> drawEyeIcon();
            case MISC -> drawMiscIcon();
        }

        NanoVG.nvgRestore(vg);
    }

    // COMBAT - Sword icon
    private void drawSwordIcon() {
        // Blade
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, 3, 21);
        NanoVG.nvgLineTo(vg, 21, 3);
        NanoVG.nvgStroke(vg);
        
        // Handle guard
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, 15, 5);
        NanoVG.nvgLineTo(vg, 19, 9);
        NanoVG.nvgStroke(vg);
        
        // Handle
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, 17, 7);
        NanoVG.nvgLineTo(vg, 21, 3);
        NanoVG.nvgStroke(vg);
        
        // Handle grip
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, 5, 19);
        NanoVG.nvgLineTo(vg, 3, 21);
        NanoVG.nvgStroke(vg);
        
        // Guard cross
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, 8, 16);
        NanoVG.nvgLineTo(vg, 16, 8);
        NanoVG.nvgStroke(vg);
    }

    // MOVEMENT - Running figure icon
    private void drawRunningIcon() {
        // Head
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, 12, 5, 2.5f);
        NanoVG.nvgFill(vg);
        
        // Body
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, 12, 7);
        NanoVG.nvgLineTo(vg, 12, 14);
        NanoVG.nvgStroke(vg);
        
        // Arms
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, 8, 10);
        NanoVG.nvgLineTo(vg, 16, 10);
        NanoVG.nvgStroke(vg);
        
        // Left leg
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, 12, 14);
        NanoVG.nvgLineTo(vg, 8, 20);
        NanoVG.nvgStroke(vg);
        
        // Right leg
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, 12, 14);
        NanoVG.nvgLineTo(vg, 16, 20);
        NanoVG.nvgStroke(vg);
    }

    // RENDER - Eye icon
    private void drawEyeIcon() {
        // Eye outline
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, 2, 12);
        NanoVG.nvgBezierTo(vg, 2, 12, 6, 5, 12, 5);
        NanoVG.nvgBezierTo(vg, 18, 5, 22, 12, 22, 12);
        NanoVG.nvgBezierTo(vg, 22, 12, 18, 19, 12, 19);
        NanoVG.nvgBezierTo(vg, 6, 19, 2, 12, 2, 12);
        NanoVG.nvgStroke(vg);
        
        // Pupil
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, 12, 12, 3);
        NanoVG.nvgFill(vg);
    }

    // MISC - Grid icon
    private void drawMiscIcon() {
        float[][] rects = {
            {4, 4, 6, 6},
            {14, 4, 6, 6},
            {4, 14, 6, 6},
            {14, 14, 6, 6}
        };
        
        for (float[] r : rects) {
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRoundedRect(vg, r[0], r[1], r[2], r[3], 1);
            NanoVG.nvgStroke(vg);
        }
    }

    private void drawSettingsIcon(float x, float y, float size, int color) {
        NanoVG.nvgSave(vg);
        NanoVG.nvgTranslate(vg, x, y);
        NanoVG.nvgScale(vg, size / 24f, size / 24f);

        NVGColor iconColor = NVGColor.create();
        NanoVG.nvgStrokeColor(vg, rgba(color, iconColor));
        NanoVG.nvgStrokeWidth(vg, 1.8f);
        NanoVG.nvgLineCap(vg, NanoVG.NVG_ROUND);
        NanoVG.nvgLineJoin(vg, NanoVG.NVG_ROUND);

        // Gear center circle
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, 12, 12, 3);
        NanoVG.nvgStroke(vg);

        // Gear teeth - 8 spokes
        float cx = 12, cy = 12;
        for (int i = 0; i < 8; i++) {
            float angle = (float) (i * Math.PI / 4);
            float x1 = cx + (float) Math.cos(angle) * 5f;
            float y1 = cy + (float) Math.sin(angle) * 5f;
            float x2 = cx + (float) Math.cos(angle) * 8f;
            float y2 = cy + (float) Math.sin(angle) * 8f;
            
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgMoveTo(vg, x1, y1);
            NanoVG.nvgLineTo(vg, x2, y2);
            NanoVG.nvgStroke(vg);
        }

        // Outer ring
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, 12, 12, 8);
        NanoVG.nvgStroke(vg);

        NanoVG.nvgRestore(vg);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        if (animProgress < 1f) {
            animProgress += 0.04f;
            if (animProgress > 1f) animProgress = 1f;
        }

        targetTransition = inValueView ? 1f : 0f;
        viewTransition = lerp(viewTransition, targetTransition);

        int bgFadeAlpha = (int) (Math.min(1f, animProgress) * 100);
        g.fill(0, 0, this.width, this.height, bgFadeAlpha << 24);

        initNVG();
        loadFont();
        loadZeroIcon();

        int fbW = mc.getWindow().getWidth();
        int fbH = mc.getWindow().getHeight();
        double scale = mc.getWindow().getGuiScale();

        NanoVG.nvgBeginFrame(vg, fbW, fbH, (float) scale);
        NanoVG.nvgScale(vg, (float) scale, (float) scale);

        int glowAlpha = (int) (bgAlpha * 255);
        int accent = getAccentColor();
        int bgColor = getBgColor();
        int panelColor = getPanelColor();
        int buttonColor = getButtonColor();
        int selectedColor = getSelectedCategoryColor();

        int MainGUIW = 1000;
        int MainGUIH = 600;
        int MainGUIX = this.width / 2 - MainGUIW / 2;
        int MainGUIY = this.height / 2 - MainGUIH / 2;
        int MainGlowADD = 10;
        int MainCategoryADD = 5;

        float centerX = this.width / 2f;
        float centerY = this.height / 2f;
        float s = easeOutBack(animProgress);

        NanoVG.nvgSave(vg);
        NanoVG.nvgTranslate(vg, centerX, centerY);
        NanoVG.nvgScale(vg, s, s);
        NanoVG.nvgTranslate(vg, -centerX, -centerY);

        NVGColor c = NVGColor.create();
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, MainGUIX - MainGlowADD / 2f, MainGUIY - MainGlowADD / 2f, MainGUIW + MainGlowADD, MainGUIH + MainGlowADD, 10);
        NanoVG.nvgRGBA((byte) 30, (byte) 30, (byte) 30, (byte) (glowAlpha - 67), c);
        NanoVG.nvgFillColor(vg, c);
        NanoVG.nvgFill(vg);

        NVGColor mainColor = NVGColor.create();
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, MainGUIX, MainGUIY, MainGUIW, MainGUIH, 10);
        NanoVG.nvgFillColor(vg, rgba(withAlpha(bgColor, glowAlpha), mainColor));
        NanoVG.nvgFill(vg);

        int MainNcX = MainGUIX + (int)(MainCategoryADD * 2 + MainGUIW / 5f) + 2;
        int MainNcY = MainGUIY + MainCategoryADD;
        int MainNcW = (int)((MainGUIW - MainGUIW / 5f) - 18);
        int MainNcH = MainGUIH - MainCategoryADD * 2;

        NVGColor contentColor = NVGColor.create();
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, MainNcX, MainNcY, MainNcW, MainNcH, 10);
        NanoVG.nvgFillColor(vg, rgba(withAlpha(panelColor, glowAlpha - 5), contentColor));
        NanoVG.nvgFill(vg);

        NVGColor categoryMainColor = NVGColor.create();
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, MainGUIX + MainCategoryADD, MainGUIY + MainCategoryADD, MainGUIW / 5f, MainGUIH - MainCategoryADD * 2, 10);
        NanoVG.nvgFillColor(vg, rgba(withAlpha(panelColor, glowAlpha - 10), categoryMainColor));
        NanoVG.nvgFill(vg);

        int categoryStartY = MainGUIY + MainCategoryADD + 60;
        int categoryBtnH = 40;
        int categoryBtnGap = 4;
        int categoryBtnX = MainGUIX + MainCategoryADD + 4;
        int categoryBtnW = (int)(MainGUIW / 5f - 8);

        Category[] categories = Category.values();
        for (int i = 0; i < categories.length; i++) {
            int btnY = categoryStartY + i * (categoryBtnH + categoryBtnGap);
            int btnColor = (i == selectedCategory && !inSettingsView) ? selectedColor : buttonColor;
            drawRoundRect(categoryBtnX, btnY, categoryBtnW, categoryBtnH, 8, btnColor);
            
            // Draw category icon
            int iconColor = (i == selectedCategory && !inSettingsView) ? 0xFFFFFFFF : accent;
            drawCategoryIcon(categories[i], categoryBtnX + 15, btnY + (categoryBtnH - 18) / 2f, 18, iconColor);
            
            NVGColor textCol = NVGColor.create();
            NanoVG.nvgFontSize(vg, 16f);
            NanoVG.nvgFontFace(vg, "font");
            NanoVG.nvgFillColor(vg, rgba(0xFFFFFFFF, textCol));
            NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
            NanoVG.nvgText(vg, categoryBtnX + 40, btnY + categoryBtnH / 2f, categories[i].getDisplayName());
        }

        int settingsBtnY = (int)(MainGUIY + MainCategoryADD + (MainGUIH - MainCategoryADD * 2f) - categoryBtnH - 4);
        int settBgColor = inSettingsView ? selectedColor : buttonColor;
        drawRoundRect(categoryBtnX, settingsBtnY, categoryBtnW, categoryBtnH, 8, settBgColor);
        
        // Draw settings gear icon
        int settIconColor = inSettingsView ? 0xFFFFFFFF : accent;
        drawSettingsIcon(categoryBtnX + 15, settingsBtnY + (categoryBtnH - 18) / 2f, 18, settIconColor);

        NVGColor SettCol = NVGColor.create();
        NanoVG.nvgFontSize(vg, 16f);
        NanoVG.nvgFontFace(vg, "font");
        NanoVG.nvgFillColor(vg, rgba(0xFFFFFFFF, SettCol));
        NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
        NanoVG.nvgText(vg, categoryBtnX + 40, MainGUIY + MainCategoryADD + (MainGUIH - MainCategoryADD * 2) - categoryBtnH / 2f - 2, "Settings");

        // Draw Zero icon
        if (zeroIconImage != 0) {
            float iconSize = 36f;
            float iconX = categoryBtnX + 10;
            float iconY = MainGUIY + MainCategoryADD + 12;
            NVGPaint imgPaint = NanoVG.nvgImagePattern(vg, iconX, iconY, iconSize, iconSize, 0, zeroIconImage, 1.0f, NVGPaint.create());
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRoundedRect(vg, iconX, iconY, iconSize, iconSize, 4);
            NanoVG.nvgFillPaint(vg, imgPaint);
            NanoVG.nvgFill(vg);
        }

        NVGColor titleCol = NVGColor.create();
        NanoVG.nvgFillColor(vg, rgba(accent, titleCol));
        NanoVG.nvgFontSize(vg, 42f);
        NanoVG.nvgFontFace(vg, "font");
        NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
        NanoVG.nvgText(vg, categoryBtnX + 52, MainGUIY + MainCategoryADD + 30, "Zero");

        NanoVG.nvgSave(vg);
        NanoVG.nvgScissor(vg, MainNcX, MainNcY, MainNcW, MainNcH);

        float moduleOffset = viewTransition * MainNcW;
        float valueOffset = (viewTransition - 1) * MainNcW;

        if (inSettingsView) {
            drawSettingsView(MainNcX, MainNcY, MainNcW);
        } else {
            drawModuleList(MainNcX, MainNcY, MainNcW, MainNcH, moduleOffset);
            drawValueView(MainNcX, MainNcY, MainNcW, MainNcH, valueOffset);
        }

        NanoVG.nvgRestore(vg);
        NanoVG.nvgRestore(vg);
        NanoVG.nvgEndFrame(vg);
    }

    private void drawModuleList(float areaX, float areaY, float areaW, float areaH, float offsetX) {
        Category[] categories = Category.values();
        if (selectedCategory >= categories.length) return;
        
        int accent = getAccentColor();
        int buttonColor = getButtonColor();
        int selectedColor = getSelectedCategoryColor();
        
        List<Module> modules = getModuleManager().getModulesByCategory(categories[selectedCategory]);
        float moduleW = 140;
        float moduleH = 35;
        float gap = 8;
        float startX = areaX + 15 + offsetX;
        float startY = areaY + 15 - moduleScrollOffset;
        int cols = (int) ((areaW - 30) / (moduleW + gap));

        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            int col = i % cols;
            int row = i / cols;
            float x = startX + col * (moduleW + gap);
            float y = startY + row * (moduleH + gap);

            if (y + moduleH < areaY || y > areaY + areaH) continue;

            int bgColor = module == selectedModule ? selectedColor : (module.isEnabled() ? withAlpha(accent, 180) : buttonColor);
            drawRoundRect(x, y, moduleW, moduleH, 6, bgColor);
            drawRoundRectStroke(x, y, moduleW, moduleH);

            if (module.isEnabled()) {
                drawCircle(x + 15, y + moduleH / 2, 4, accent);
            }

            NVGColor tc = NVGColor.create();
            NanoVG.nvgFontSize(vg, 14f);
            NanoVG.nvgFontFace(vg, "font");
            NanoVG.nvgFillColor(vg, rgba(0xFFFFFFFF, tc));
            NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
            NanoVG.nvgText(vg, x + 25, y + moduleH / 2, module.getName());
        }
    }

    private void drawSettingsView(float areaX, float areaY, float areaW) {
        int accent = getAccentColor();
        int buttonColor = getButtonColor();
        
        NVGColor titleCol = NVGColor.create();
        NanoVG.nvgFontSize(vg, 20f);
        NanoVG.nvgFontFace(vg, "font");
        NanoVG.nvgFillColor(vg, rgba(0xFFFFFFFF, titleCol));
        NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
        NanoVG.nvgText(vg, areaX + 20, areaY + 20, "ClickGUI Settings");

        float startY = areaY + 50;
        float valW = areaW - 40;
        float valH = 40;
        float gap = 8;

        drawRoundRect(areaX + 20, startY, valW, valH, 6, buttonColor);
        NVGColor nameCol = NVGColor.create();
        NanoVG.nvgFontSize(vg, 14f);
        NanoVG.nvgFontFace(vg, "font");
        NanoVG.nvgFillColor(vg, rgba(0xFFFFFFFF, nameCol));
        NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
        NanoVG.nvgText(vg, areaX + 30, startY + valH / 2, "Background Alpha");
        float sliderW = 120;
        float sliderX = areaX + valW - 150;
        drawSlider(sliderX, startY + valH / 2, sliderW, bgAlpha);
        NVGColor valCol = NVGColor.create();
        NanoVG.nvgFontSize(vg, 12f);
        NanoVG.nvgFillColor(vg, rgba(0xFFAAAAAA, valCol));
        NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_RIGHT | NanoVG.NVG_ALIGN_MIDDLE);
        NanoVG.nvgText(vg, areaX + valW - 10, startY + valH / 2, String.format("%.0f%%", bgAlpha * 100));

        startY += valH + gap;
        drawRoundRect(areaX + 20, startY, valW, valH, 6, buttonColor);
        NanoVG.nvgFontSize(vg, 14f);
        NanoVG.nvgFontFace(vg, "font");
        NanoVG.nvgFillColor(vg, rgba(0xFFFFFFFF, nameCol));
        NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
        NanoVG.nvgText(vg, areaX + 30, startY + valH / 2, "Color Theme");
        NVGColor themeCol = NVGColor.create();
        NanoVG.nvgFontSize(vg, 12f);
        NanoVG.nvgFillColor(vg, rgba(accent, themeCol));
        NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_RIGHT | NanoVG.NVG_ALIGN_MIDDLE);
        NanoVG.nvgText(vg, areaX + valW - 10, startY + valH / 2, COLOR_THEMES[colorTheme]);
    }

    private void drawValueView(float areaX, float areaY, float areaW, float areaH, float offsetX) {
        if (selectedModule == null) return;

        float backBtnW = 80;
        float backBtnH = 28;
        float backX = areaX + 15 + offsetX;
        float backY = areaY + 10;
        drawRoundRect(backX, backY, backBtnW, backBtnH, 6, 0xFF2A2A2A);

        NVGColor backCol = NVGColor.create();
        NanoVG.nvgFontSize(vg, 12f);
        NanoVG.nvgFontFace(vg, "font");
        NanoVG.nvgFillColor(vg, rgba(0xFFAAAAAA, backCol));
        NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_CENTER | NanoVG.NVG_ALIGN_MIDDLE);
        NanoVG.nvgText(vg, backX + backBtnW / 2, backY + backBtnH / 2, "< Back");

        NVGColor titleCol = NVGColor.create();
        NanoVG.nvgFontSize(vg, 20f);
        NanoVG.nvgFontFace(vg, "font");
        NanoVG.nvgFillColor(vg, rgba(0xFFFFFFFF, titleCol));
        NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
        NanoVG.nvgText(vg, backX + backBtnW + 15, backY + backBtnH / 2, selectedModule.getName());

        List<Value> values = Naven.getInstance().getValueManager().getValuesByHasValue(selectedModule);
        float valStartY = areaY + 50 - valueScrollOffset;
        float valW = areaW - 30;
        float valH = 32;
        float valGap = 4;
        int visibleIndex = 0;

        for (Value v : values) {
            if (!v.isVisible()) continue;
            
            float y = valStartY + visibleIndex * (valH + valGap) + offsetX;
            visibleIndex++;

            if (y + valH < areaY || y > areaY + areaH) continue;

            drawRoundRect(areaX + 15, y, valW, valH, 6, 0xFF1A1A1A);

            ValueType type = v.getValueType();
            if (type == ValueType.BOOLEAN) {
                BooleanValue bv = v.getBooleanValue();
                NVGColor nameCol = NVGColor.create();
                NanoVG.nvgFontSize(vg, 13f);
                NanoVG.nvgFontFace(vg, "font");
                NanoVG.nvgFillColor(vg, rgba(0xFFFFFFFF, nameCol));
                NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
                NanoVG.nvgText(vg, areaX + 25, y + valH / 2, v.getName());
                float toggleX = areaX + valW - 45;
                drawToggle(toggleX, y + valH / 2 - 8, bv.getCurrentValue());
            } else if (type == ValueType.FLOAT) {
                FloatValue fv = v.getFloatValue();
                NVGColor nameCol = NVGColor.create();
                NanoVG.nvgFontSize(vg, 13f);
                NanoVG.nvgFontFace(vg, "font");
                NanoVG.nvgFillColor(vg, rgba(0xFFFFFFFF, nameCol));
                NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
                NanoVG.nvgText(vg, areaX + 25, y + 10, v.getName());
                float progress = (fv.getCurrentValue() - fv.getMinValue()) / (fv.getMaxValue() - fv.getMinValue());
                float sliderW = 120;
                float sliderX = areaX + 25;
                drawSlider(sliderX, y + valH - 10, sliderW, progress);
                NVGColor valCol = NVGColor.create();
                NanoVG.nvgFontSize(vg, 11f);
                NanoVG.nvgFillColor(vg, rgba(0xFFAAAAAA, valCol));
                NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_RIGHT | NanoVG.NVG_ALIGN_MIDDLE);
                NanoVG.nvgText(vg, areaX + valW - 15, y + valH - 10, String.format("%.1f", fv.getCurrentValue()));
            } else if (type == ValueType.MODE) {
                ModeValue mv = v.getModeValue();
                NVGColor nameCol = NVGColor.create();
                NanoVG.nvgFontSize(vg, 13f);
                NanoVG.nvgFontFace(vg, "font");
                NanoVG.nvgFillColor(vg, rgba(0xFFFFFFFF, nameCol));
                NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
                NanoVG.nvgText(vg, areaX + 25, y + valH / 2, v.getName());
                NVGColor modeCol = NVGColor.create();
                NanoVG.nvgFontSize(vg, 12f);
                NanoVG.nvgFillColor(vg, rgba(0xFF5E9CFF, modeCol));
                NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_RIGHT | NanoVG.NVG_ALIGN_MIDDLE);
                NanoVG.nvgText(vg, areaX + valW - 15, y + valH / 2, mv.getCurrentMode());
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        int MainGUIW = 1000;
        int MainGUIH = 600;
        int MainGUIX = this.width / 2 - MainGUIW / 2;
        int MainGUIY = this.height / 2 - MainGUIH / 2;
        int MainCategoryADD = 5;
        int categoryStartY = MainGUIY + MainCategoryADD + 60;
        int categoryBtnH = 40;
        int categoryBtnGap = 4;
        int categoryBtnX = MainGUIX + MainCategoryADD + 4;
        int categoryBtnW = MainGUIW / 5 - 8;

        int settingsBtnY = (int)(MainGUIY + MainCategoryADD + (MainGUIH - MainCategoryADD * 2f) - categoryBtnH - 4);
        if (mx >= categoryBtnX && mx <= categoryBtnX + categoryBtnW && my >= settingsBtnY && my <= settingsBtnY + categoryBtnH) {
            inSettingsView = !inSettingsView;
            inValueView = false;
            selectedModule = null;
            return true;
        }

        Category[] categories = Category.values();
        for (int i = 0; i < categories.length; i++) {
            int btnY = categoryStartY + i * (categoryBtnH + categoryBtnGap);
            if (mx >= categoryBtnX && mx <= categoryBtnX + categoryBtnW && my >= btnY && my <= btnY + categoryBtnH) {
                selectedCategory = i;
                selectedModule = null;
                inValueView = false;
                inSettingsView = false;
                moduleScrollOffset = 0;
                return true;
            }
        }

        int MainNcX = MainGUIX + (MainCategoryADD * 2) + MainGUIW / 5 + 2;
        int MainNcY = MainGUIY + MainCategoryADD;
        int MainNcW = (MainGUIW - MainGUIW / 5) - 18;
        int MainNcH = MainGUIH - MainCategoryADD * 2;

        if (inSettingsView) {
            float startY = MainNcY + 50;
            float valW = MainNcW - 40;
            float valH = 40;
            float gap = 8;
            float sliderW = 120;
            float sliderX = MainNcX + valW - 150 + 20;

            if (mx >= MainNcX + 20 && mx <= MainNcX + 20 + valW && my >= startY && my <= startY + valH) {
                draggingSettingSlider = 0;
                bgAlpha = (float) Math.max(0, Math.min(1, (mx - sliderX) / sliderW));
                return true;
            }

            startY += valH + gap;
            if (mx >= MainNcX + 20 && mx <= MainNcX + 20 + valW && my >= startY && my <= startY + valH) {
                colorTheme = (colorTheme + 1) % COLOR_THEMES.length;
                return true;
            }
            return true;
        }

        if (inValueView) {
            float backBtnW = 80;
            float backBtnH = 28;
            float backX = MainNcX + 15;
            float backY = MainNcY + 10;
            if (mx >= backX && mx <= backX + backBtnW && my >= backY && my <= backY + backBtnH) {
                inValueView = false;
                selectedModule = null;
                valueScrollOffset = 0;
                return true;
            }

            if (selectedModule != null) {
                List<Value> values = Naven.getInstance().getValueManager().getValuesByHasValue(selectedModule);
                float valStartY = MainNcY + 50 - valueScrollOffset;
                float valW = MainNcW - 30;
                float valH = 32;
                float valGap = 4;
                int visibleIndex = 0;

                for (int i = 0; i < values.size(); i++) {
                    Value v = values.get(i);
                    if (!v.isVisible()) continue;
                    float y = valStartY + visibleIndex * (valH + valGap);
                    visibleIndex++;
                    if (y + valH < MainNcY || y > MainNcY + MainNcH) continue;
                    if (mx >= MainNcX + 15 && mx <= MainNcX + 15 + valW && my >= y && my <= y + valH) {
                        ValueType type = v.getValueType();
                        if (type == ValueType.BOOLEAN) {
                            BooleanValue bv = v.getBooleanValue();
                            bv.setCurrentValue(!bv.getCurrentValue());
                        } else if (type == ValueType.FLOAT) {
                            draggingSlider = i;
                        } else if (type == ValueType.MODE) {
                            ModeValue mv = v.getModeValue();
                            mv.setCurrentValue((mv.getCurrentValue() + 1) % mv.getValues().length);
                        }
                        return true;
                    }
                }
            }
        } else {
            if (selectedCategory >= categories.length) return super.mouseClicked(mx, my, btn);
            List<Module> modules = getModuleManager().getModulesByCategory(categories[selectedCategory]);
            float moduleW = 140;
            float moduleH = 35;
            float gap = 8;
            float startX = MainNcX + 15;
            float startY = MainNcY + 15 - moduleScrollOffset;
            int cols = (int) ((MainNcW - 30) / (moduleW + gap));

            for (int i = 0; i < modules.size(); i++) {
                Module module = modules.get(i);
                int col = i % cols;
                int row = i / cols;
                float x = startX + col * (moduleW + gap);
                float y = startY + row * (moduleH + gap);
                if (mx >= x && mx <= x + moduleW && my >= y && my <= y + moduleH) {
                    if (btn == 0) {
                        module.toggle();
                    } else if (btn == 1) {
                        selectedModule = module;
                        inValueView = true;
                        valueScrollOffset = 0;
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        draggingSlider = -1;
        draggingSettingSlider = -1;
        return super.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (inSettingsView && draggingSettingSlider == 0) {
            int MainGUIW = 1000;
            int MainGUIX = this.width / 2 - MainGUIW / 2;
            int MainCategoryADD = 5;
            int MainNcX = MainGUIX + (MainCategoryADD * 2) + MainGUIW / 5 + 2;
            int MainNcW = (MainGUIW - MainGUIW / 5) - 18;

            float sliderW = 120;
            float sliderX = MainNcX + MainNcW - 150 + 20;
            bgAlpha = (float) Math.max(0, Math.min(1, (mx - sliderX) / sliderW));
            return true;
        }
        
        if (inValueView && selectedModule != null && draggingSlider >= 0) {
            List<Value> values = Naven.getInstance().getValueManager().getValuesByHasValue(selectedModule);
            if (draggingSlider < values.size()) {
                Value v = values.get(draggingSlider);
                if (v.getValueType() == ValueType.FLOAT) {
                    FloatValue fv = v.getFloatValue();
                    int MainGUIW = 1000;
                    int MainGUIX = this.width / 2 - MainGUIW / 2;
                    int MainCategoryADD = 5;
                    int MainNcX = MainGUIX + (MainCategoryADD * 2) + MainGUIW / 5 + 2;
                    
                    float sliderW = 120;
                    float sliderX = MainNcX + 25;
                    float progress = (float) Math.max(0, Math.min(1, (mx - sliderX) / sliderW));
                    fv.setCurrentValue(fv.getMinValue() + progress * (fv.getMaxValue() - fv.getMinValue()));
                    return true;
                }
            }
        }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        int MainGUIW = 1000;
        int MainGUIH = 600;
        int MainGUIX = this.width / 2 - MainGUIW / 2;
        int MainGUIY = this.height / 2 - MainGUIH / 2;
        int MainCategoryADD = 5;
        int MainNcX = MainGUIX + (MainCategoryADD * 2) + MainGUIW / 5 + 2;
        int MainNcY = MainGUIY + MainCategoryADD;
        int MainNcW = (MainGUIW - MainGUIW / 5) - 18;
        int MainNcH = MainGUIH - MainCategoryADD * 2;

        if (mx >= MainNcX && mx <= MainNcX + MainNcW && my >= MainNcY && my <= MainNcY + MainNcH) {
            if (inValueView && selectedModule != null) {
                List<Value> values = Naven.getInstance().getValueManager().getValuesByHasValue(selectedModule);
                int visibleCount = 0;
                for (Value v : values) if (v.isVisible()) visibleCount++;
                float maxScroll = Math.max(0, visibleCount * 36 - MainNcH + 60);
                valueScrollOffset = Math.max(0, Math.min(maxScroll, valueScrollOffset - (float) amount * 20));
            } else {
                Category[] categories = Category.values();
                if (selectedCategory < categories.length) {
                    List<Module> modules = getModuleManager().getModulesByCategory(categories[selectedCategory]);
                    int cols = (MainNcW - 30) / 148;
                    int rows = (int) Math.ceil(modules.size() / (float) cols);
                    float maxScroll = Math.max(0, rows * 43 - MainNcH + 30);
                    moduleScrollOffset = Math.max(0, Math.min(maxScroll, moduleScrollOffset - (float) amount * 20));
                }
            }
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (fontBuffer != null) {
            MemoryUtil.memFree(fontBuffer);
            fontBuffer = null;
        }
        if (zeroIconImage != 0) {
            NanoVG.nvgDeleteImage(vg, zeroIconImage);
            zeroIconImage = 0;
        }
        if (vg != 0) {
            NanoVGGL3.nvgDelete(vg);
            vg = 0;
        }
        fontLoaded = false;
        animProgress = 0f;
        selectedModule = null;
        inValueView = false;
        inSettingsView = false;
        moduleScrollOffset = 0;
        valueScrollOffset = 0;
        viewTransition = 0f;
        super.onClose();
    }
}