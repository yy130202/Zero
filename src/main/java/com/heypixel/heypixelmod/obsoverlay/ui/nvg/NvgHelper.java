package com.heypixel.heypixelmod.obsoverlay.ui.nvg;

public class NvgHelper {

    public static void drawRoundedRect(float x, float y, float w, float h, float radius, float[] color) {
        NvgManager.beginPath();
        NvgManager.roundedRect(x, y, w, h, radius);
        NvgManager.fillColor(color);
        NvgManager.fill();
    }

    public static void drawRoundedRectVaryingRadius(float x, float y, float w, float h,
                                                     float tl, float tr, float br, float bl, float[] color) {
        NvgManager.beginPath();
        NvgManager.roundedRectVarying(x, y, w, h, tl, tr, br, bl);
        NvgManager.fillColor(color);
        NvgManager.fill();
    }

    public static void drawRoundedRectGradient(float x, float y, float w, float h,
                                                float radius, float[] topColor, float[] bottomColor) {
        NvgManager.beginPath();
        NvgManager.roundedRect(x, y, w, h, radius);
        NvgManager.fillLinearGradient(x, y, x, y + h, topColor, bottomColor);
        NvgManager.fill();
    }

    public static float drawText(String text, float x, float y, float size, float[] color) {
        NvgManager.fontFace("default");
        NvgManager.fontSize(size);
        NvgManager.fillColor(color);
        NvgManager.textAlign(NvgManager.ALIGN_LEFT | NvgManager.ALIGN_TOP);
        NvgManager.text(x, y, text);
        return textWidth(text, size);
    }

    public static float drawTextRight(String text, float x, float y, float size, float[] color) {
        NvgManager.fontFace("default");
        NvgManager.fontSize(size);
        NvgManager.fillColor(color);
        NvgManager.textAlign(NvgManager.ALIGN_RIGHT | NvgManager.ALIGN_TOP);
        NvgManager.text(x, y, text);
        return textWidth(text, size);
    }

    public static float drawTextCenter(String text, float x, float y, float size, float[] color) {
        NvgManager.fontFace("default");
        NvgManager.fontSize(size);
        NvgManager.fillColor(color);
        NvgManager.textAlign(NvgManager.ALIGN_CENTER | NvgManager.ALIGN_TOP);
        NvgManager.text(x, y, text);
        return textWidth(text, size);
    }

    public static float textWidth(String text, float size) {
        NvgManager.fontFace("default");
        NvgManager.fontSize(size);
        return NvgManager.textBounds(text);
    }

    public static void drawCircle(float cx, float cy, float r, float[] color) {
        NvgManager.beginPath();
        NvgManager.circle(cx, cy, r);
        NvgManager.fillColor(color);
        NvgManager.fill();
    }

    public static void scissor(float x, float y, float w, float h) {
        NvgManager.scissor(x, y, w, h);
    }

    public static void resetScissor() {
        NvgManager.resetScissor();
    }

    /** Filled triangle (play icon) pointing right, centered at (cx, cy) */
    public static void drawTriangleRight(float cx, float cy, float size, float[] color) {
        float half = size / 2f;
        NvgManager.beginPath();
        NvgManager.moveTo(cx - half * 0.6f, cy - half);
        NvgManager.lineTo(cx + half * 0.8f, cy);
        NvgManager.lineTo(cx - half * 0.6f, cy + half);
        NvgManager.closePath();
        NvgManager.fillColor(color);
        NvgManager.fill();
    }

    /** Two vertical bars (pause icon) centered at (cx, cy) */
    public static void drawPauseBars(float cx, float cy, float size, float[] color) {
        float barW = size * 0.22f;
        float barH = size * 0.7f;
        float gap = size * 0.15f;
        drawRoundedRect(cx - gap - barW, cy - barH / 2f, barW, barH, 1f, color);
        drawRoundedRect(cx + gap, cy - barH / 2f, barW, barH, 1f, color);
    }

    /** Skip-next icon: small triangle + vertical bar */
    public static void drawSkipNext(float cx, float cy, float size, float[] color) {
        float half = size / 2f;
        float barW = size * 0.14f;
        // triangle
        NvgManager.beginPath();
        NvgManager.moveTo(cx - half * 0.7f, cy - half * 0.7f);
        NvgManager.lineTo(cx + half * 0.3f, cy);
        NvgManager.lineTo(cx - half * 0.7f, cy + half * 0.7f);
        NvgManager.closePath();
        NvgManager.fillColor(color);
        NvgManager.fill();
        // bar
        drawRoundedRect(cx + half * 0.4f, cy - half * 0.6f, barW, half * 1.2f, 0.5f, color);
    }

    /** Skip-prev icon: vertical bar + small triangle pointing left */
    public static void drawSkipPrev(float cx, float cy, float size, float[] color) {
        float half = size / 2f;
        float barW = size * 0.14f;
        // bar
        drawRoundedRect(cx - half * 0.4f - barW, cy - half * 0.6f, barW, half * 1.2f, 0.5f, color);
        // triangle pointing left
        NvgManager.beginPath();
        NvgManager.moveTo(cx + half * 0.7f, cy - half * 0.7f);
        NvgManager.lineTo(cx - half * 0.3f, cy);
        NvgManager.lineTo(cx + half * 0.7f, cy + half * 0.7f);
        NvgManager.closePath();
        NvgManager.fillColor(color);
        NvgManager.fill();
    }

    /** Magnifying glass icon */
    public static void drawSearchIcon(float cx, float cy, float size, float[] color) {
        float r = size * 0.32f;
        // circle outline
        NvgManager.beginPath();
        NvgManager.circle(cx - size * 0.08f, cy - size * 0.08f, r);
        NvgManager.strokeColor(color);
        NvgManager.strokeWidth(1.4f);
        NvgManager.stroke();
        // handle line
        NvgManager.beginPath();
        float offset = r * 0.7f;
        NvgManager.moveTo(cx - size * 0.08f + offset, cy - size * 0.08f + offset);
        NvgManager.lineTo(cx + size * 0.35f, cy + size * 0.35f);
        NvgManager.strokeColor(color);
        NvgManager.strokeWidth(1.6f);
        NvgManager.stroke();
    }

    /** Close X icon */
    public static void drawCloseIcon(float cx, float cy, float size, float[] color) {
        float half = size / 2f;
        NvgManager.beginPath();
        NvgManager.moveTo(cx - half, cy - half);
        NvgManager.lineTo(cx + half, cy + half);
        NvgManager.moveTo(cx + half, cy - half);
        NvgManager.lineTo(cx - half, cy + half);
        NvgManager.strokeColor(color);
        NvgManager.strokeWidth(2f);
        NvgManager.stroke();
    }

    /** Draw a button with hover effect */
    public static boolean drawButton(float x, float y, float w, float h, String text, float[] bgColor, float[] hoverColor, float[] textColor, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        
        drawRoundedRect(x, y, w, h, 6f, hover ? hoverColor : bgColor);
        
        float fontSize = 14f;
        float tw = textWidth(text, fontSize);
        drawText(text, x + (w - tw) / 2, y + (h - fontSize) / 2, fontSize, textColor);
        
        return hover;
    }

    /** Draw an input field */
    public static void drawInputField(float x, float y, float w, float h, String placeholder, String value, boolean focused, float[] bgColor, float[] borderColor, float[] textColor, float[] placeholderColor) {
        // Background
        drawRoundedRect(x, y, w, h, 4f, bgColor);
        
        // Border (highlighted if focused)
        NvgManager.beginPath();
        NvgManager.roundedRect(x, y, w, h, 4f);
        NvgManager.strokeColor(focused ? borderColor : new float[]{0.7f, 0.7f, 0.7f, 0.5f});
        NvgManager.strokeWidth(focused ? 2f : 1f);
        NvgManager.stroke();
        
        // Text
        float textX = x + 10;
        float textY = y + (h - 14f) / 2;
        float fontSize = 14f;
        
        if (value.isEmpty()) {
            drawText(placeholder, textX, textY, fontSize, placeholderColor);
        } else {
            drawText(value, textX, textY, fontSize, textColor);
        }
    }
}
