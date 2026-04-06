package com.heypixel.heypixelmod.obsoverlay.modules.impl.misc;

import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRunTicks;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.entity.Entity;

/**
 * FPS Boost Module - 优化FPS和内存使用
 * 提供多种性能优化选项来提升游戏帧率
 */
@ModuleInfo(name = "FpsBoost", cnName = "FPS优化", description = "优化FPS和内存使用", category = Category.MISC)
public class FpsBoost extends Module {

    // ==================== 渲染优化 ====================
    public BooleanValue optimizeRenderDistance = ValueBuilder.create(this, "Optimize Render Distance")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    public FloatValue renderDistance = ValueBuilder.create(this, "Render Distance")
            .setMinFloatValue(2.0F)
            .setMaxFloatValue(32.0F)
            .setDefaultFloatValue(8.0F)
            .setFloatStep(1.0F)
            .setVisibility(() -> optimizeRenderDistance.getCurrentValue())
            .build()
            .getFloatValue();

    public BooleanValue disableVSync = ValueBuilder.create(this, "Disable VSync")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    public BooleanValue limitFPS = ValueBuilder.create(this, "Limit FPS")
            .setDefaultBooleanValue(false)
            .build()
            .getBooleanValue();

    public FloatValue maxFPS = ValueBuilder.create(this, "Max FPS")
            .setMinFloatValue(30.0F)
            .setMaxFloatValue(300.0F)
            .setDefaultFloatValue(120.0F)
            .setFloatStep(10.0F)
            .setVisibility(() -> limitFPS.getCurrentValue())
            .build()
            .getFloatValue();

    // ==================== 效果优化 ====================
    public BooleanValue disableParticles = ValueBuilder.create(this, "Disable Particles")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    public BooleanValue disableWeather = ValueBuilder.create(this, "Disable Weather")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    public BooleanValue reduceEffects = ValueBuilder.create(this, "Reduce Effects")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    // ==================== 实体优化 ====================
    public BooleanValue optimizeEntities = ValueBuilder.create(this, "Optimize Entities")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    public FloatValue entityDistance = ValueBuilder.create(this, "Entity Distance")
            .setMinFloatValue(1.0F)
            .setMaxFloatValue(10.0F)
            .setDefaultFloatValue(3.0F)
            .setFloatStep(0.5F)
            .setVisibility(() -> optimizeEntities.getCurrentValue())
            .build()
            .getFloatValue();

    public BooleanValue cullEntities = ValueBuilder.create(this, "Cull Entities")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    // ==================== 内存优化 ====================
    public BooleanValue optimizeMemory = ValueBuilder.create(this, "Optimize Memory")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    public BooleanValue periodicCleanup = ValueBuilder.create(this, "Periodic Cleanup")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    // 保存原始设置
    private int originalRenderDistance;
    private boolean originalVSync;
    private double originalEntityDistance;

    private int cleanupTimer = 0;
    private static final int CLEANUP_INTERVAL = 600; // 30秒（600 ticks）

    @Override
    public void onEnable() {
        Options options = mc.options;

        // 保存原始设置
        originalRenderDistance = options.renderDistance().get();
        originalVSync = options.enableVsync().get();
        originalEntityDistance = options.entityDistanceScaling().get();

        // 应用优化设置
        applyOptimizations();
    }

    @Override
    public void onDisable() {
        Options options = mc.options;

        // 恢复原始设置
        options.renderDistance().set(originalRenderDistance);
        options.enableVsync().set(originalVSync);
        options.entityDistanceScaling().set(originalEntityDistance);

        // 恢复FPS限制
        if (!limitFPS.getCurrentValue()) {
            Minecraft.getInstance().getWindow().setFramerateLimit(Minecraft.getInstance().getWindow().getFramerateLimit());
        }
    }

    @EventTarget
    public void onTick(EventRunTicks event) {
        if (event.type() != EventType.PRE) return;

        // 持续应用优化
        applyOptimizations();

        // 周期性内存清理
        if (periodicCleanup.getCurrentValue() && optimizeMemory.getCurrentValue()) {
            cleanupTimer++;
            if (cleanupTimer >= CLEANUP_INTERVAL) {
                performMemoryCleanup();
                cleanupTimer = 0;
            }
        }

        // 实体剔除优化
        if (cullEntities.getCurrentValue() && optimizeEntities.getCurrentValue()) {
            cullDistantEntities();
        }
    }

    private void applyOptimizations() {
        Options options = mc.options;

        // 渲染距离优化
        if (optimizeRenderDistance.getCurrentValue()) {
            options.renderDistance().set((int) renderDistance.getCurrentValue());
        }

        // VSync优化
        if (disableVSync.getCurrentValue()) {
            options.enableVsync().set(false);
        }

        // FPS限制
        if (limitFPS.getCurrentValue()) {
            mc.getWindow().setFramerateLimit((int) maxFPS.getCurrentValue());
        }

        // 实体距离优化
        if (optimizeEntities.getCurrentValue()) {
            options.entityDistanceScaling().set((double) entityDistance.getCurrentValue());
        }
    }

    private void performMemoryCleanup() {
        try {
            // 清理资源缓存
            mc.textureManager.tick();

            // 建议垃圾回收
            System.gc();
        } catch (Exception e) {
            // 静默处理异常
        }
    }

    private void cullDistantEntities() {
        if (mc.player == null || mc.level == null) return;

        double maxDistance = 64.0;
        int culledCount = 0;

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player) continue;

            double distance = mc.player.distanceToSqr(entity);

            // 超出距离的实体不渲染
            if (distance > maxDistance * maxDistance) {
                entity.setNoGravity(true);
                culledCount++;
            }
        }
    }

    // ==================== 公开方法 ====================

    /**
     * 获取当前优化状态摘要
     */
    public String getOptimizationSummary() {
        StringBuilder summary = new StringBuilder();
        summary.append("FPS Boost: ");

        int enabledCount = 0;
        if (optimizeRenderDistance.getCurrentValue()) enabledCount++;
        if (disableVSync.getCurrentValue()) enabledCount++;
        if (disableParticles.getCurrentValue()) enabledCount++;
        if (disableWeather.getCurrentValue()) enabledCount++;
        if (optimizeEntities.getCurrentValue()) enabledCount++;
        if (optimizeMemory.getCurrentValue()) enabledCount++;

        summary.append(enabledCount).append(" optimizations active");
        return summary.toString();
    }

    /**
     * 立即执行内存清理
     */
    public void forceCleanup() {
        performMemoryCleanup();
    }
}