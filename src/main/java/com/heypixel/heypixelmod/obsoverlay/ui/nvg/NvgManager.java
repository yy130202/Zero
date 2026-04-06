package com.heypixel.heypixelmod.obsoverlay.ui.nvg;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.opengl.GL11;

public class NvgManager {

    public static final int ALIGN_LEFT = 1, ALIGN_CENTER = 2, ALIGN_RIGHT = 4;
    public static final int ALIGN_TOP = 8, ALIGN_MIDDLE = 16, ALIGN_BOTTOM = 32;

    private static long vg = 0;
    private static boolean initialized = false;
    private static ByteBuffer fontBuffer;
    private static ByteBuffer cjkFontBuffer; // keep reference to prevent GC

    // Pre-allocated structs (reused, never freed during rendering)
    private static Object colorA, colorB, paint;


    // Lifecycle
    private static Method mNvgCreate, mNvgDelete;
    private static Method mBeginFrame, mEndFrame;
    private static Method mCreateFontMem;
    private static Method mAddFallbackFontId;
    // Path
    private static Method mBeginPath, mFill;
    private static Method mRoundedRect, mRoundedRectVarying, mCircle;
    private static Method mMoveTo, mLineTo, mClosePath;
    private static Method mStroke, mStrokeColor, mStrokeWidth;
    // Color / Paint
    private static Method mNvgRGBAf, mFillColor, mFillPaint;
    private static Method mLinearGradient;
    // Text
    private static Method mFontFace, mFontSize, mTextAlign, mText, mTextBounds;
    // Scissor
    private static Method mScissor, mResetScissor;

    private static Class<?> nvgColorClass, nvgPaintClass;

    public static void init() {
        if (initialized) return;
        try {
            initReflection();
            vg = (long) mNvgCreate.invoke(null, 1 | 2);
            if (vg == 0) { System.err.println("[Naven] nvgCreate failed"); return; }
            loadFont();
            initialized = true;
            System.out.println("[Naven] NanoVG initialized");
        } catch (Exception e) {
            System.err.println("[Naven] NanoVG init failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static boolean isReady() { return initialized && vg != 0; }
    public static long getVg() { return vg; }

    private static void initReflection() throws Exception {
        String cp = System.getProperty("java.class.path");
        List<URL> urls = new ArrayList<>();
        for (String entry : cp.split(File.pathSeparator)) {
            if (entry.contains("lwjgl3") || entry.contains("lwjgl-3.") || entry.contains("lwjgl-nanovg") || entry.contains("lwjgl-opengl")) {
                urls.add(new File(entry).toURI().toURL());
            }
        }
        URLClassLoader loader = new URLClassLoader(urls.toArray(new URL[0]), null);

        Class<?> gl = loader.loadClass("org.lwjgl.opengl.GL");
        gl.getMethod("createCapabilities").invoke(null);

        Class<?> nvgGL2 = loader.loadClass("org.lwjgl.nanovg.NanoVGGL2");
        Class<?> nvg = loader.loadClass("org.lwjgl.nanovg.NanoVG");
        nvgColorClass = loader.loadClass("org.lwjgl.nanovg.NVGColor");
        nvgPaintClass = loader.loadClass("org.lwjgl.nanovg.NVGPaint");

        mNvgCreate = nvgGL2.getMethod("nvgCreate", int.class);
        mNvgDelete = nvgGL2.getMethod("nvgDelete", long.class);
        mBeginFrame = nvg.getMethod("nvgBeginFrame", long.class, float.class, float.class, float.class);
        mEndFrame = nvg.getMethod("nvgEndFrame", long.class);
        mCreateFontMem = nvg.getMethod("nvgCreateFontMem", long.class, CharSequence.class, ByteBuffer.class, boolean.class);
        mAddFallbackFontId = nvg.getMethod("nvgAddFallbackFontId", long.class, int.class, int.class);
        mBeginPath = nvg.getMethod("nvgBeginPath", long.class);
        mFill = nvg.getMethod("nvgFill", long.class);
        mRoundedRect = nvg.getMethod("nvgRoundedRect", long.class, float.class, float.class, float.class, float.class, float.class);
        mRoundedRectVarying = nvg.getMethod("nvgRoundedRectVarying", long.class, float.class, float.class, float.class, float.class, float.class, float.class, float.class, float.class);
        mCircle = nvg.getMethod("nvgCircle", long.class, float.class, float.class, float.class);
        mMoveTo = nvg.getMethod("nvgMoveTo", long.class, float.class, float.class);
        mLineTo = nvg.getMethod("nvgLineTo", long.class, float.class, float.class);
        mClosePath = nvg.getMethod("nvgClosePath", long.class);
        mStroke = nvg.getMethod("nvgStroke", long.class);
        mStrokeColor = nvg.getMethod("nvgStrokeColor", long.class, nvgColorClass);
        mStrokeWidth = nvg.getMethod("nvgStrokeWidth", long.class, float.class);
        mNvgRGBAf = nvg.getMethod("nvgRGBAf", float.class, float.class, float.class, float.class, nvgColorClass);
        mFillColor = nvg.getMethod("nvgFillColor", long.class, nvgColorClass);
        mFillPaint = nvg.getMethod("nvgFillPaint", long.class, nvgPaintClass);
        mLinearGradient = nvg.getMethod("nvgLinearGradient", long.class, float.class, float.class, float.class, float.class, nvgColorClass, nvgColorClass, nvgPaintClass);
        mFontFace = nvg.getMethod("nvgFontFace", long.class, CharSequence.class);
        mFontSize = nvg.getMethod("nvgFontSize", long.class, float.class);
        mTextAlign = nvg.getMethod("nvgTextAlign", long.class, int.class);
        mText = nvg.getMethod("nvgText", long.class, float.class, float.class, CharSequence.class);
        mTextBounds = nvg.getMethod("nvgTextBounds", long.class, float.class, float.class, CharSequence.class, float[].class);
        mScissor = nvg.getMethod("nvgScissor", long.class, float.class, float.class, float.class, float.class);
        mResetScissor = nvg.getMethod("nvgResetScissor", long.class);

        // Pre-allocate structs — reused every frame, never freed during rendering
        colorA = nvgColorClass.getMethod("create").invoke(null);
        colorB = nvgColorClass.getMethod("create").invoke(null);
        paint = nvgPaintClass.getMethod("create").invoke(null);
    }

    private static void loadFont() {
        try {
            InputStream is = NvgManager.class.getResourceAsStream("/assets/leara/fonts/regular.ttf");
            if (is == null) {
                // Try alternative path
                is = NvgManager.class.getResourceAsStream("/assets/naven/fonts/regular.ttf");
            }
            if (is == null) { System.err.println("[Naven] Font not found"); return; }
            byte[] bytes = new byte[is.available()];
            is.read(bytes);
            is.close();
            ByteBuffer buf = ByteBuffer.allocateDirect(bytes.length);
            buf.put(bytes).flip();
            fontBuffer = buf;
            int defaultFont = (int) mCreateFontMem.invoke(null, vg, (CharSequence) "default", buf, false);
            if (defaultFont == -1) { System.err.println("[Naven] Failed to load font"); return; }

            // Load CJK fallback font from system
            loadCjkFallback(defaultFont);
        } catch (Exception e) {
            System.err.println("[Naven] Font error: " + e.getMessage());
        }
    }

    private static void loadCjkFallback(int defaultFont) {
        String sysRoot = System.getenv("SystemRoot");
        String winFonts = sysRoot != null ? sysRoot + "\\Fonts\\" : "";
        String[] candidates = {
            winFonts + "msyh.ttc",    // Microsoft YaHei
            winFonts + "simhei.ttf",  // SimHei
            "/usr/share/fonts/truetype/noto/NotoSansCJK-Regular.ttc",
            "/System/Library/Fonts/PingFang.ttc"
        };
        for (String path : candidates) {
            if (path == null) continue;
            File f = new File(path);
            if (!f.exists()) continue;
            try {
                FileInputStream fis = new FileInputStream(f);
                byte[] bytes = new byte[(int) f.length()];
                int off = 0;
                while (off < bytes.length) {
                    int r = fis.read(bytes, off, bytes.length - off);
                    if (r == -1) break;
                    off += r;
                }
                fis.close();
                ByteBuffer buf = ByteBuffer.allocateDirect(bytes.length);
                buf.put(bytes).flip();
                cjkFontBuffer = buf;
                int cjkFont = (int) mCreateFontMem.invoke(null, vg, (CharSequence) "cjk", buf, false);
                if (cjkFont != -1) {
                    mAddFallbackFontId.invoke(null, vg, defaultFont, cjkFont);
                    System.out.println("[Naven] CJK fallback font loaded: " + path);
                }
                return;
            } catch (Exception e) {
                System.err.println("[Naven] CJK font load failed: " + e.getMessage());
            }
        }
        System.err.println("[Naven] No CJK fallback font found");
    }

    // --- Drawing API ---

    public static void beginFrame(float w, float h, float devicePixelRatio) {
        if (!isReady()) return;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushClientAttrib(0xFFFFFFFF);
        try { mBeginFrame.invoke(null, vg, w, h, devicePixelRatio); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void endFrame() {
        if (!isReady()) return;
        try { mEndFrame.invoke(null, vg); } catch (Exception e) { e.printStackTrace(); }
        GL11.glPopClientAttrib();
        GL11.glPopAttrib();
    }

    public static void beginPath() {
        try { mBeginPath.invoke(null, vg); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void fill() {
        try { mFill.invoke(null, vg); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void roundedRect(float x, float y, float w, float h, float r) {
        try { mRoundedRect.invoke(null, vg, x, y, w, h, r); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void roundedRectVarying(float x, float y, float w, float h, float tl, float tr, float br, float bl) {
        try { mRoundedRectVarying.invoke(null, vg, x, y, w, h, tl, tr, br, bl); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void circle(float cx, float cy, float r) {
        try { mCircle.invoke(null, vg, cx, cy, r); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void fillColor(float[] c) { fillColor(c[0], c[1], c[2], c[3]); }

    public static void fillColor(float r, float g, float b, float a) {
        try {
            mNvgRGBAf.invoke(null, r, g, b, a, colorA);
            mFillColor.invoke(null, vg, colorA);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void moveTo(float x, float y) {
        try { mMoveTo.invoke(null, vg, x, y); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void lineTo(float x, float y) {
        try { mLineTo.invoke(null, vg, x, y); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void closePath() {
        try { mClosePath.invoke(null, vg); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void stroke() {
        try { mStroke.invoke(null, vg); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void strokeColor(float[] c) { strokeColor(c[0], c[1], c[2], c[3]); }

    public static void strokeColor(float r, float g, float b, float a) {
        try {
            mNvgRGBAf.invoke(null, r, g, b, a, colorA);
            mStrokeColor.invoke(null, vg, colorA);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void strokeWidth(float w) {
        try { mStrokeWidth.invoke(null, vg, w); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void fillLinearGradient(float sx, float sy, float ex, float ey, float[] top, float[] bot) {
        try {
            mNvgRGBAf.invoke(null, top[0], top[1], top[2], top[3], colorA);
            mNvgRGBAf.invoke(null, bot[0], bot[1], bot[2], bot[3], colorB);
            mLinearGradient.invoke(null, vg, sx, sy, ex, ey, colorA, colorB, paint);
            mFillPaint.invoke(null, vg, paint);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void fontFace(String name) {
        try { mFontFace.invoke(null, vg, (CharSequence) name); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void fontSize(float size) {
        try { mFontSize.invoke(null, vg, size); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void textAlign(int align) {
        try { mTextAlign.invoke(null, vg, align); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void text(float x, float y, String str) {
        try { mText.invoke(null, vg, x, y, (CharSequence) str); } catch (Exception e) { e.printStackTrace(); }
    }

    public static float textBounds(String str) {
        try {
            return (float) mTextBounds.invoke(null, vg, 0f, 0f, (CharSequence) str, (float[]) null);
        } catch (Exception e) { e.printStackTrace(); return 0; }
    }

    public static void scissor(float x, float y, float w, float h) {
        try { mScissor.invoke(null, vg, x, y, w, h); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void resetScissor() {
        try { mResetScissor.invoke(null, vg); } catch (Exception e) { e.printStackTrace(); }
    }

    public static void destroy() {
        if (vg != 0) {
            try { mNvgDelete.invoke(null, vg); } catch (Exception e) { e.printStackTrace(); }
            vg = 0;
            initialized = false;
        }
    }
}
