package com.heypixel.heypixelmod.mixin.O.accessors;

import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Connection.class)
public interface AccessorConnection {
    // No fields needed currently for MixinConnection
}
