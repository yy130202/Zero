package com.heypixel.heypixelmod.mixin.O.accessors;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Window.class)
public interface AccessorWindow {
    @Accessor("width")
    int getWidth();

    @Accessor("width")
    void setWidth(int value);

    @Accessor("height")
    int getHeight();

    @Accessor("height")
    void setHeight(int value);
}
