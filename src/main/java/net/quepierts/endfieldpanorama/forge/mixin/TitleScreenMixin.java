package net.quepierts.endfieldpanorama.forge.mixin;

import net.minecraft.client.gui.screens.TitleScreen;
import net.quepierts.endfieldpanorama.forge.EndfieldPanoramaRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public class TitleScreenMixin {

    private boolean endfieldpanorama$triggered = false;

    @Inject(
            method = "render",
            at = @At("HEAD")
    )
    public void endfieldpanorama$onRender(net.minecraft.client.gui.GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!endfieldpanorama$triggered && EndfieldPanoramaRenderer.setuped()) {
            EndfieldPanoramaRenderer.getInstance().trigger();
            endfieldpanorama$triggered = true;
        }
    }
}