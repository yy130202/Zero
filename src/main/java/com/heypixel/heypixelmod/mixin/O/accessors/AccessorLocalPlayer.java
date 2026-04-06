package com.heypixel.heypixelmod.mixin.O.accessors;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LocalPlayer.class)
public interface AccessorLocalPlayer {
    @Accessor("connection")
    ClientPacketListener getConnection();

    @Accessor("minecraft")
    Minecraft getMinecraft();

    @Accessor("wasSprinting")
    boolean isWasSprinting();

    @Accessor("wasSprinting")
    void setWasSprinting(boolean value);

    @Accessor("wasShiftKeyDown")
    boolean isWasShiftKeyDown();

    @Accessor("wasShiftKeyDown")
    void setWasShiftKeyDown(boolean value);

    @Accessor("xLast")
    double getXLast();

    @Accessor("xLast")
    void setXLast(double value);

    @Accessor("yLast1")
    double getYLast();

    @Accessor("yLast1")
    void setYLast(double value);

    @Accessor("zLast")
    double getZLast();

    @Accessor("zLast")
    void setZLast(double value);

    @Accessor("yRotLast")
    float getYRotLast();

    @Accessor("yRotLast")
    void setYRotLast(float value);

    @Accessor("xRotLast")
    float getXRotLast();

    @Accessor("xRotLast")
    void setXRotLast(float value);

    @Accessor("positionReminder")
    int getPositionReminder();

    @Accessor("positionReminder")
    void setPositionReminder(int value);

    @Accessor("lastOnGround")
    boolean isLastOnGround();

    @Accessor("lastOnGround")
    void setLastOnGround(boolean value);

    @Accessor("autoJumpEnabled")
    boolean isAutoJumpEnabled();

    @Accessor("autoJumpEnabled")
    void setAutoJumpEnabled(boolean value);
}
