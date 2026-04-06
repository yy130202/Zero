package com.heypixel.heypixelmod.obsoverlay.utils.skia.image;

import com.heypixel.heypixelmod.obsoverlay.utils.skia.utils.SkiaUtils;
import io.github.humbleui.skija.*;
import io.github.humbleui.types.Rect;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * GIF 多帧动画播放器：使用 Skija Codec 解码所有帧，按系统时间自动切换当前帧。
 */
public class GifPlayer {

    private static final GifPlayer INSTANCE = new GifPlayer();
    public static GifPlayer getInstance() { return INSTANCE; }

    /** 单个 GIF 的帧数据 */
    private static class GifData {
        Image[] frames;
        int[]   durations; // ms per frame
        int     totalMs;

        GifData(Image[] frames, int[] durations) {
            this.frames    = frames;
            this.durations = durations;
            int sum = 0;
            for (int d : durations) sum += (d <= 0 ? 100 : d);
            this.totalMs = Math.max(sum, 1);
        }

        Image currentFrame() {
            if (frames == null || frames.length == 0) return null;
            if (frames.length == 1) return frames[0];
            long t = System.currentTimeMillis() % totalMs;
            int acc = 0;
            for (int i = 0; i < frames.length; i++) {
                acc += (durations[i] <= 0 ? 100 : durations[i]);
                if (t < acc) return frames[i];
            }
            return frames[frames.length - 1];
        }
    }

    private final Map<String, GifData> cache = new HashMap<>();

    private GifPlayer() {}

    /**
     * 加载并缓存 GIF（路径格式："NotifEPS/pig.gif"，自动加 /assets/heypixel/VcX6svVqmeT8/ 前缀）
     */
    private GifData load(String relativePath) {
        if (cache.containsKey(relativePath)) return cache.get(relativePath);

        String fullPath = "/assets/heypixel/VcX6svVqmeT8/" + relativePath;
        Optional<byte[]> bytesOpt = SkiaUtils.convertToBytes(fullPath);
        if (!bytesOpt.isPresent()) return null;

        byte[] bytes = bytesOpt.get();
        try {
            Data skData = Data.makeFromBytes(bytes);
            Codec codec = Codec.makeFromData(skData);

            int frameCount = codec.getFrameCount();
            if (frameCount <= 0) {
                // 单帧静态图
                Image img = Image.makeDeferredFromEncodedBytes(bytes);
                GifData gd = new GifData(new Image[]{img}, new int[]{100});
                cache.put(relativePath, gd);
                return gd;
            }

            AnimationFrameInfo[] infos = codec.getFramesInfo();
            ImageInfo imageInfo = codec.getImageInfo();
            Image[] frames = new Image[frameCount];
            int[] durations = new int[frameCount];

            for (int i = 0; i < frameCount; i++) {
                Bitmap bmp = new Bitmap();
                bmp.allocPixels(imageInfo);
                codec.readPixels(bmp, i);
                frames[i] = Image.makeFromBitmap(bmp);
                durations[i] = (infos != null && i < infos.length) ? infos[i].getDuration() : 100;
                bmp.close();
            }

            codec.close();
            skData.close();

            GifData gd = new GifData(frames, durations);
            cache.put(relativePath, gd);
            return gd;
        } catch (Exception e) {
            System.err.println("[GifPlayer] Failed to load GIF: " + relativePath + " - " + e.getMessage());
            return null;
        }
    }

    /**
     * 绘制当前帧到 canvas
     */
    public void draw(Canvas canvas, String relativePath, float x, float y, float width, float height) {
        GifData data = load(relativePath);
        if (data == null) return;
        Image frame = data.currentFrame();
        if (frame == null) return;
        canvas.drawImageRect(frame, Rect.makeXYWH(x, y, width, height));
    }
}
