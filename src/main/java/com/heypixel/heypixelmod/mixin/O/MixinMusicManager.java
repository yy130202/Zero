package com.heypixel.heypixelmod.mixin.O;

import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MixinMusicManager - 禁用原版音乐播放
 * 完全阻止 Minecraft 原版音乐系统，使用自定义音乐播放器
 */
@Mixin(MusicManager.class)
public class MixinMusicManager {

    /**
     * 阻止 tick 更新（防止原版音乐自动播放）
     */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void onTick(CallbackInfo ci) {
        // 完全取消原版音乐管理器的 tick，使用自定义音乐系统
        ci.cancel();
    }
}