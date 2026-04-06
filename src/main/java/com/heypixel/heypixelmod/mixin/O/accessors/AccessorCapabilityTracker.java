package com.heypixel.heypixelmod.mixin.O.accessors;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = {"com.mojang.blaze3d.platform.GlStateManager$BooleanState"})
public interface AccessorCapabilityTracker {
    @Accessor("enabled")
    boolean isEnabled();

    @Accessor("enabled")
    void setEnabled(boolean value);
}
