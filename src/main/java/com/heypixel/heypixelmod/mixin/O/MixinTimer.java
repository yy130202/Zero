package com.heypixel.heypixelmod.mixin.O;

import com.heypixel.heypixelmod.mixin.O.accessors.AccessorTimer;
import com.heypixel.heypixelmod.obsoverlay.Naven;
import net.minecraft.client.Timer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Timer.class})
public class MixinTimer {

    @Inject(
            method = {"advanceTime"},
            at = {@At("HEAD")},
            cancellable = true
    )
    private void beginRenderTickHook(long timeMillis, CallbackInfoReturnable<Integer> cir) {
        if (Naven.TICK_TIMER != 1.0F) {
            AccessorTimer accessor = (AccessorTimer) (Object) this;
            accessor.setTickDelta((float) (timeMillis - accessor.getLastMs()) / accessor.getMsPerTick() * Naven.TICK_TIMER);
            accessor.setLastMs(timeMillis);
            float partialTick = accessor.getPartialTick() + accessor.getTickDelta();
            int i = (int) partialTick;
            accessor.setPartialTick(partialTick - (float) i);
            cir.setReturnValue(i);
        }
    }
}
