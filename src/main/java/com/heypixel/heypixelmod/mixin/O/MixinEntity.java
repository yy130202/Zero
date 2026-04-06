package com.heypixel.heypixelmod.mixin.O;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventStrafe;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventStuckInBlock;
import com.heypixel.heypixelmod.obsoverlay.utils.BlinkingPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Entity.class})
public abstract class MixinEntity {
    @ModifyArg(
            method = {"moveRelative"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;getInputVector(Lnet/minecraft/world/phys/Vec3;FF)Lnet/minecraft/world/phys/Vec3;",
                    ordinal = 0
            ),
            index = 2
    )
    private float modifyYaw(float yaw) {
        EventStrafe strafe = new EventStrafe(yaw);
        Naven.getInstance().getEventManager().call(strafe);
        return strafe.getYaw();
    }

    @Inject(
            method = {"makeStuckInBlock"},
            at = {@At("HEAD")},
            cancellable = true
    )
    private void onMakeStuckInBlock(BlockState pState, Vec3 pMotionMultiplier, CallbackInfo ci) {
        Entity thisEntity = (Entity) (Object) this;
        if (Minecraft.getInstance().player == thisEntity) {
            EventStuckInBlock event = new EventStuckInBlock(pState, pMotionMultiplier);
            Naven.getInstance().getEventManager().call(event);
            if (event.isCancelled()) {
                ci.cancel();
            }
        }
    }

    @Inject(
            method = {"push(Lnet/minecraft/world/entity/Entity;)V"},
            at = {@At("HEAD")},
            cancellable = true
    )
    public void push(Entity pEntity, CallbackInfo ci) {
        if (pEntity instanceof BlinkingPlayer) {
            ci.cancel();
        }
    }
}
