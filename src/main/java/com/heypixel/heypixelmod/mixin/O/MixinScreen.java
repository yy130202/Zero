package com.heypixel.heypixelmod.mixin.O;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class MixinScreen {
    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void cancelBackground(GuiGraphics guiGraphics, CallbackInfo ci) {
        // 只在主菜单界面取消背景（游戏外），游戏中保持正常渲染
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            // 在游戏中，不取消背景渲染
            return;
        }
        ci.cancel();
    }
}
