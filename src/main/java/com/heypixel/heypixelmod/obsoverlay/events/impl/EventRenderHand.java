package com.heypixel.heypixelmod.obsoverlay.events.impl;

import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.api.events.Event;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.InteractionHand;

public class EventRenderHand implements Event {
    private final PoseStack poseStack;
    private final InteractionHand hand;
    private final EventType type;

    public EventRenderHand(PoseStack poseStack, InteractionHand hand, EventType type) {
        this.poseStack = poseStack;
        this.hand = hand;
        this.type = type;
    }

    public PoseStack getPoseStack() {
        return poseStack;
    }

    public InteractionHand getHand() {
        return hand;
    }

    public EventType type() {
        return type;
    }
}
