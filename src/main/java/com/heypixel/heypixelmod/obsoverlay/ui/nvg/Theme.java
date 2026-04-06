package com.heypixel.heypixelmod.obsoverlay.ui.nvg;

public class Theme {

    public enum ThemeType { LIGHT, DARK, OCEAN }

    private static ThemeType current = ThemeType.LIGHT;

    public float[] panelBg, panelHeader, itemBg, itemHover;
    public float[] accent, accentLight;
    public float[] textPrimary, textSecondary, textDisabled;
    public float[] sliderBg, sliderFill;
    public float[] toggleOn, toggleOff;
    public float[] buttonPrimary, buttonPrimaryHover;
    public float[] inputBg, inputBorder;

    private static final Theme INSTANCE = new Theme();

    public static Theme get() { return INSTANCE; }
    public static ThemeType currentType() { return current; }

    public static void cycle() {
        ThemeType[] types = ThemeType.values();
        current = types[(current.ordinal() + 1) % types.length];
        INSTANCE.apply(current);
    }

    private Theme() { apply(current); }

    public void apply(ThemeType type) {
        switch (type) {
            case LIGHT:
                panelBg     = rgba(0xFF, 0xFF, 0xFF, 250);
                panelHeader = rgba(0xF5, 0xF5, 0xF5, 255);
                itemBg      = rgba(0xFA, 0xFA, 0xFA, 230);
                itemHover   = rgba(0xF0, 0xF0, 0xF0, 230);
                accent      = rgba(0xFF, 0xC1, 0x07, 255);  // Yellow accent
                accentLight = rgba(0xFF, 0xD5, 0x4F, 255);
                textPrimary   = rgba(0x33, 0x33, 0x33, 255);
                textSecondary = rgba(0x66, 0x66, 0x66, 255);
                textDisabled  = rgba(0x99, 0x99, 0x99, 255);
                sliderBg   = rgba(0xE0, 0xE0, 0xE0, 255);
                sliderFill = rgba(0xFF, 0xC1, 0x07, 255);
                toggleOn   = rgba(0xFF, 0xC1, 0x07, 255);
                toggleOff  = rgba(0xCC, 0xCC, 0xCC, 255);
                buttonPrimary = rgba(0xFF, 0xC1, 0x07, 255);  // Yellow button
                buttonPrimaryHover = rgba(0xFF, 0xD5, 0x4F, 255);
                inputBg = rgba(0xFF, 0xFF, 0xFF, 255);
                inputBorder = rgba(0xFF, 0xC1, 0x07, 255);
                break;
            case DARK:
                panelBg     = rgba(0x1A, 0x1A, 0x24, 240);
                panelHeader = rgba(0x22, 0x22, 0x2E, 245);
                itemBg      = rgba(0x19, 0x19, 0x20, 230);
                itemHover   = rgba(0x23, 0x23, 0x2D, 230);
                accent      = rgba(0xFF, 0xC1, 0x07, 255);
                accentLight = rgba(0xFF, 0xD5, 0x4F, 255);
                textPrimary   = rgba(0xDC, 0xDC, 0xDC, 255);
                textSecondary = rgba(0xA0, 0xA0, 0xA0, 255);
                textDisabled  = rgba(0x8C, 0x8C, 0x8C, 255);
                sliderBg   = rgba(0x32, 0x32, 0x3C, 255);
                sliderFill = rgba(0xFF, 0xC1, 0x07, 255);
                toggleOn   = rgba(0xFF, 0xC1, 0x07, 255);
                toggleOff  = rgba(0x50, 0x50, 0x5A, 255);
                buttonPrimary = rgba(0xFF, 0xC1, 0x07, 255);
                buttonPrimaryHover = rgba(0xFF, 0xD5, 0x4F, 255);
                inputBg = rgba(0x25, 0x25, 0x2F, 255);
                inputBorder = rgba(0xFF, 0xC1, 0x07, 255);
                break;
            case OCEAN:
                panelBg     = rgba(0x0D, 0x1B, 0x2A, 240);
                panelHeader = rgba(0x1B, 0x28, 0x38, 245);
                itemBg      = rgba(0x10, 0x1E, 0x2E, 230);
                itemHover   = rgba(0x1A, 0x2E, 0x42, 230);
                accent      = rgba(0x4A, 0x9E, 0xFF, 255);
                accentLight = rgba(0x6E, 0xB5, 0xFF, 255);
                textPrimary   = rgba(0xDC, 0xDC, 0xDC, 255);
                textSecondary = rgba(0xA0, 0xA0, 0xA0, 255);
                textDisabled  = rgba(0x8C, 0x8C, 0x8C, 255);
                sliderBg   = rgba(0x1A, 0x30, 0x48, 255);
                sliderFill = rgba(0x4A, 0x9E, 0xFF, 255);
                toggleOn   = rgba(0x4A, 0x9E, 0xFF, 255);
                toggleOff  = rgba(0x2A, 0x3A, 0x4E, 255);
                buttonPrimary = rgba(0x4A, 0x9E, 0xFF, 255);
                buttonPrimaryHover = rgba(0x6E, 0xB5, 0xFF, 255);
                inputBg = rgba(0x15, 0x25, 0x35, 255);
                inputBorder = rgba(0x4A, 0x9E, 0xFF, 255);
                break;
        }
    }

    private static float[] rgba(int r, int g, int b, int a) {
        return new float[]{ r / 255f, g / 255f, b / 255f, a / 255f };
    }
}
