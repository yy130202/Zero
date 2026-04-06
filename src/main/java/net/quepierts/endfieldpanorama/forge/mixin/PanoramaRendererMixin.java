package net.quepierts.endfieldpanorama.forge.mixin;

import net.minecraft.client.renderer.PanoramaRenderer;
import net.quepierts.endfieldpanorama.forge.EndfieldPanoramaRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PanoramaRenderer.class)
public class PanoramaRendererMixin {

    @Inject(
            method = "render",
            at = @At("RETURN")
    )
    public void endfieldpanorama$renderScene(float delta, float alpha, CallbackInfo ci) {
        if (!EndfieldPanoramaRenderer.setuped()) {
            return;
        }
        var renderer = EndfieldPanoramaRenderer.getInstance();
        renderer.update(delta);
        renderer.renderScene();
    }

}