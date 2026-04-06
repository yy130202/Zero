package com.heypixel.heypixelmod.mixin.O.accessors;

import net.minecraft.client.Timer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Timer.class)
public interface AccessorTimer {
    @Accessor("partialTick")
    float getPartialTick();

    @Accessor("partialTick")
    void setPartialTick(float value);

    @Accessor("tickDelta")
    float getTickDelta();

    @Accessor("tickDelta")
    void setTickDelta(float value);

    @Accessor("lastMs")
    long getLastMs();

    @Accessor("lastMs")
    void setLastMs(long value);

    @Accessor("msPerTick")
    float getMsPerTick();
}
