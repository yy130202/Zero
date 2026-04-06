package net.quepierts.endfieldpanorama.forge.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.quepierts.endfieldpanorama.forge.EndfieldPanoramaRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ScreenMixin {

    @Inject(
            method = "renderBackground",
            at = @At("HEAD"),
            cancellable = true
    )
    public void endfieldpanorama$renderPanoramaBackground(GuiGraphics guiGraphics, CallbackInfo ci) {
        if (!EndfieldPanoramaRenderer.setuped()) {
            return;
        }
        
        // 检查是否是菜单相关的界面（排除游戏内的界面）
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            // 在游戏中，不替换背景
            return;
        }
        
        var renderer = EndfieldPanoramaRenderer.getInstance();
        renderer.update(0.05f);
        renderer.renderScene();
        
        // Cancel vanilla background rendering
        ci.cancel();
    }
}