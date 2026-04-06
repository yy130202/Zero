package com.heypixel.heypixelmod.mixin.O.accessors;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRenderer.class)
public interface AccessorGameRendererFields {
    @Accessor("minecraft")
    Minecraft getMinecraft();

    @Accessor("renderBuffers")
    RenderBuffers getRenderBuffers();
}
