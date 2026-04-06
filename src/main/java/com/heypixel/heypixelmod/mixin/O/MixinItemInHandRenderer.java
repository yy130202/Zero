package com.heypixel.heypixelmod.mixin.O;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRenderHand;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventUpdateHeldItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemInHandRenderer.class})
public class MixinItemInHandRenderer {

    @Inject(
            method = "renderArmWithItem",
            at = @At("HEAD")
    )
    private void onRenderArmWithItem(AbstractClientPlayer player, float partialTicks,
                                     float pitch, InteractionHand hand, float swingProgress,
                                     ItemStack stack, float equipProgress,
                                     PoseStack poseStack, MultiBufferSource buffer,
                                     int combinedLight, CallbackInfo ci) {
        if (player == Minecraft.getInstance().player) {
            EventRenderHand event = new EventRenderHand(poseStack, hand, EventType.PRE);
            Naven.getInstance().getEventManager().call(event);
        }
    }

    @Redirect(
            method = {"tick"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"
            )
    )
    public ItemStack hookMainHand(LocalPlayer player) {
        EventUpdateHeldItem event = new EventUpdateHeldItem(InteractionHand.MAIN_HAND, player.getMainHandItem());
        if (player == Minecraft.getInstance().player) {
            Naven.getInstance().getEventManager().call(event);
        }
        return event.getItem();
    }

    @Redirect(
            method = {"tick"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"
            )
    )
    public ItemStack hookOffHand(LocalPlayer player) {
        EventUpdateHeldItem event = new EventUpdateHeldItem(InteractionHand.OFF_HAND, player.getOffhandItem());
        if (player == Minecraft.getInstance().player) {
            Naven.getInstance().getEventManager().call(event);
        }
        return event.getItem();
    }
}
