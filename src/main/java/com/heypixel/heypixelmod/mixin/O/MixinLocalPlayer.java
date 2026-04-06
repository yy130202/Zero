package com.heypixel.heypixelmod.mixin.O;

import com.heypixel.heypixelmod.mixin.O.accessors.AccessorLocalPlayer;
import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventMotion;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventSlowdown;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventUpdate;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LocalPlayer.class})
public abstract class MixinLocalPlayer extends AbstractClientPlayer {

    public MixinLocalPlayer(ClientLevel pClientLevel, GameProfile pGameProfile) {
        super(pClientLevel, pGameProfile);
    }

    @Shadow
    protected abstract boolean isControlledCamera();

    @Shadow
    protected abstract void sendIsSprintingIfNeeded();

    @Inject(
            method = {"tick"},
            at = {@At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/AbstractClientPlayer;tick()V",
                    shift = Shift.BEFORE
            )}
    )
    public void injectUpdateEvent(CallbackInfo ci) {
        Naven.getInstance().getEventManager().call(new EventUpdate());
    }

    /**
     * @author b
     * @reason b
     */
    @Overwrite
    private void sendPosition() {
        AccessorLocalPlayer accessor = (AccessorLocalPlayer) (Object) this;
        EventMotion eventPre = new EventMotion(EventType.PRE, this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot(), this.onGround());
        Naven.getInstance().getEventManager().call(eventPre);
        if (eventPre.isCancelled()) {
            Naven.getInstance().getEventManager().call(new EventMotion(EventType.POST, eventPre.getYaw(), eventPre.getPitch()));
        } else {
            this.sendIsSprintingIfNeeded();
            boolean flag3 = this.isShiftKeyDown();
            if (flag3 != accessor.isWasShiftKeyDown()) {
                Action serverboundplayercommandpacket$action1 = flag3 ? Action.PRESS_SHIFT_KEY : Action.RELEASE_SHIFT_KEY;
                accessor.getConnection().send(new ServerboundPlayerCommandPacket(this, serverboundplayercommandpacket$action1));
                accessor.setWasShiftKeyDown(flag3);
            }

            if (this.isControlledCamera()) {
                double d4 = eventPre.getX() - accessor.getXLast();
                double d0 = eventPre.getY() - accessor.getYLast();
                double d1 = eventPre.getZ() - accessor.getZLast();
                double d2 = eventPre.getYaw() - accessor.getYRotLast();
                double d3 = eventPre.getPitch() - accessor.getXRotLast();
                accessor.setPositionReminder(accessor.getPositionReminder() + 1);
                boolean flag1 = Mth.lengthSquared(d4, d0, d1) > Mth.square(2.0E-4) || accessor.getPositionReminder() >= 20;
                boolean flag2 = d2 != 0.0 || d3 != 0.0;
                if (this.isPassenger()) {
                    Vec3 vec3 = this.getDeltaMovement();
                    accessor.getConnection().send(new PosRot(vec3.x, -999.0, vec3.z, eventPre.getYaw(), eventPre.getPitch(), eventPre.isOnGround()));
                    flag1 = false;
                } else if (flag1 && flag2) {
                    accessor.getConnection()
                            .send(new PosRot(eventPre.getX(), eventPre.getY(), eventPre.getZ(), eventPre.getYaw(), eventPre.getPitch(), eventPre.isOnGround()));
                } else if (flag1) {
                    accessor.getConnection().send(new Pos(eventPre.getX(), eventPre.getY(), eventPre.getZ(), eventPre.isOnGround()));
                } else if (flag2) {
                    accessor.getConnection().send(new Rot(eventPre.getYaw(), eventPre.getPitch(), eventPre.isOnGround()));
                } else if (accessor.isLastOnGround() != eventPre.isOnGround()) {
                    accessor.getConnection().send(new StatusOnly(eventPre.isOnGround()));
                }

                if (flag1) {
                    accessor.setXLast(eventPre.getX());
                    accessor.setYLast(eventPre.getY());
                    accessor.setZLast(eventPre.getZ());
                    accessor.setPositionReminder(0);
                }

                if (flag2) {
                    accessor.setYRotLast(eventPre.getYaw());
                    accessor.setXRotLast(eventPre.getPitch());
                }

                accessor.setLastOnGround(eventPre.isOnGround());
                accessor.setAutoJumpEnabled(accessor.getMinecraft().options.autoJump().get());
            }

            Naven.getInstance().getEventManager().call(new EventMotion(EventType.POST, eventPre.getYaw(), eventPre.getPitch()));
        }
    }

    @Redirect(
            method = {"aiStep"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z",
                    ordinal = 0
            )
    )
    public boolean onSlowdown(LocalPlayer localPlayer) {
        EventSlowdown event = new EventSlowdown(localPlayer.isUsingItem());
        Naven.getInstance().getEventManager().call(event);
        return event.isSlowdown();
    }
}
