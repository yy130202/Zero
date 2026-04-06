package com.heypixel.heypixelmod.obsoverlay.ui;

/**
 * NanoVG Manager (stub for compatibility)
 * Note: Actual NanoVG operations are handled directly in ClickGUI
 */
public class NVGManager {
    private static long vg = 0;
    private static boolean initialized = false;

    public static void init() {
        initialized = true;
    }

    public static long get() {
        return vg;
    }

    public static void setContext(long context) {
        vg = context;
        initialized = true;
    }

    public static void destroy() {
        initialized = false;
        vg = 0;
    }
}
