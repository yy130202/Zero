package net.quepierts.endfieldpanorama.forge.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    // Initialization moved to EndfieldPanorama client setup
}