package com.heypixel.heypixelmod.mixin.O.accessors;

import com.mojang.blaze3d.vertex.VertexBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(VertexBuffer.class)
public interface AccessorVertexBuffer {
    @Accessor("indexBufferId")
    int getIndexBufferId();

    @Accessor("indexBufferId")
    void setIndexBufferId(int value);
}
