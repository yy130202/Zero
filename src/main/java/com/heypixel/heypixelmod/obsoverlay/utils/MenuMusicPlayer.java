package com.heypixel.heypixelmod.obsoverlay.utils;

import javazoom.jl.player.advanced.AdvancedPlayer;
import javazoom.jl.player.advanced.PlaybackEvent;
import javazoom.jl.player.advanced.PlaybackListener;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 菜单音乐播放器 - 使用 JLayer 播放 MP3
 * 优化版本：完全非阻塞，避免阻塞游戏主线程
 */
public class MenuMusicPlayer {

    private static final MenuMusicPlayer INSTANCE = new MenuMusicPlayer();
    public static MenuMusicPlayer getInstance() { return INSTANCE; }

    private volatile AdvancedPlayer currentPlayer;
    private final AtomicBoolean playing = new AtomicBoolean(false);
    private volatile Thread playThread;
    private volatile boolean looping = false;
    private volatile String currentResourcePath = null;

    private MenuMusicPlayer() {
        System.out.println("[MenuMusicPlayer] Initialized");
    }

    /**
     * 播放 MP3 资源
     */
    public void play(String resourcePath, float volume, boolean loop) {
        System.out.println("[MenuMusicPlayer] play() called: " + resourcePath);

        // 先停止当前播放（非阻塞）
        stopInternal();

        currentResourcePath = resourcePath;
        looping = loop;
        playing.set(true);

        playThread = new Thread(() -> {
            System.out.println("[MenuMusicPlayer] Playback thread started");

            while (playing.get() && !Thread.currentThread().isInterrupted()) {
                try {
                    InputStream is = getClass().getResourceAsStream(currentResourcePath);
                    if (is == null) {
                        System.err.println("[MenuMusicPlayer] Resource NOT found: " + currentResourcePath);
                        break;
                    }

                    System.out.println("[MenuMusicPlayer] Resource found, creating player...");

                    BufferedInputStream bis = new BufferedInputStream(is);
                    AdvancedPlayer player = new AdvancedPlayer(bis);

                    // 检查是否在创建过程中被停止
                    if (!playing.get()) {
                        player.close();
                        bis.close();
                        is.close();
                        break;
                    }
                    currentPlayer = player;

                    currentPlayer.setPlayBackListener(new PlaybackListener() {
                        @Override
                        public void playbackFinished(PlaybackEvent evt) {
                            System.out.println("[MenuMusicPlayer] playbackFinished(), frame: " + evt.getFrame());
                        }
                    });

                    System.out.println("[MenuMusicPlayer] Starting playback (loop=" + looping + ")...");
                    currentPlayer.play();

                    // 播放完成后清理
                    if (currentPlayer != null) {
                        currentPlayer.close();
                        currentPlayer = null;
                    }
                    bis.close();
                    is.close();

                    // 检查是否需要循环
                    if (!looping || !playing.get()) {
                        System.out.println("[MenuMusicPlayer] Playback ended (loop=" + looping + ", playing=" + playing.get() + ")");
                        break;
                    }

                    System.out.println("[MenuMusicPlayer] Looping playback...");
                    Thread.sleep(100); // 短暂延迟避免快速循环

                } catch (Exception e) {
                    if (playing.get()) {
                        System.err.println("[MenuMusicPlayer] Error: " + e.getMessage());
                    }
                    break;
                }
            }

            playing.set(false);
            System.out.println("[MenuMusicPlayer] Playback thread ended");
        }, "MenuMusicPlayer");

        playThread.setDaemon(true);
        playThread.start();
    }

    /**
     * 停止播放（公开方法）- 非阻塞
     */
    public void stop() {
        stopInternal();
    }

    /**
     * 内部停止方法 - 完全非阻塞
     */
    private void stopInternal() {
        System.out.println("[MenuMusicPlayer] stop() called");

        playing.set(false);
        looping = false;

        // 先中断播放线程，不等待
        Thread thread = playThread;
        playThread = null;
        if (thread != null && thread.isAlive()) {
            thread.interrupt();
        }

        // 直接 close：JLayer close() 只设 flag，不会阻塞主线程
        AdvancedPlayer player = currentPlayer;
        currentPlayer = null;
        if (player != null) {
            try {
                player.close();
            } catch (Exception ignored) {
            }
        }

        System.out.println("[MenuMusicPlayer] Stopped");
    }

    public boolean isPlaying() {
        return playing.get();
    }

    public void fadeOut(long durationMs, Runnable onComplete) {
        if (!playing.get()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        Thread fadeThread = new Thread(() -> {
            try {
                Thread.sleep(durationMs);
                stopInternal();
                if (onComplete != null) {
                    onComplete.run();
                }
            } catch (InterruptedException ignored) {
            }
        }, "MenuMusicFadeOut");

        fadeThread.setDaemon(true);
        fadeThread.start();
    }

    /**
     * 淡入淡出切换音乐
     * @param newPath 新音乐资源路径
     * @param volume 音量（暂未实现）
     * @param durationMs 淡出时间（毫秒）
     * @param loop 是否循环播放
     */
    public void crossFade(String newPath, float volume, long durationMs, boolean loop) {
        System.out.println("[MenuMusicPlayer] crossFade to: " + newPath + " (loop=" + loop + ")");

        // 立即停止当前音乐，然后播放新音乐
        stopInternal();

        // 短暂延迟确保资源释放
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        play(newPath, volume, loop);
    }

    public float getVolume() {
        return 1.0f;
    }
}
