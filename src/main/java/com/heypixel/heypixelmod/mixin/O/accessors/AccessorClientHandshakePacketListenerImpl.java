package com.heypixel.heypixelmod.mixin.O.accessors;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientHandshakePacketListenerImpl.class)
public interface AccessorClientHandshakePacketListenerImpl {
    @Accessor("connection")
    Connection getConnection();

    @Accessor("minecraft")
    Minecraft getMinecraft();
}
