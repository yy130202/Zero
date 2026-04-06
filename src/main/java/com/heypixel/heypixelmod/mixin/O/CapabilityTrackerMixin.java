package com.heypixel.heypixelmod.mixin.O;

import com.heypixel.heypixelmod.mixin.O.accessors.AccessorCapabilityTracker;
import com.heypixel.heypixelmod.obsoverlay.utils.ICapabilityTracker;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(
        targets = {"com.mojang.blaze3d.platform.GlStateManager$BooleanState"}
)
public abstract class CapabilityTrackerMixin implements ICapabilityTracker {

    @Override
    public boolean get() {
        return ((AccessorCapabilityTracker) (Object) this).isEnabled();
    }

    @Override
    public void set(boolean state) {
        ((AccessorCapabilityTracker) (Object) this).setEnabled(state);
    }
}
