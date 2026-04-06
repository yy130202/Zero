package com.heypixel.heypixelmod.mixin.O.accessors;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface AccessorAbstractContainerScreen {
    @Accessor("leftPos")
    int getLeftPos();

    @Accessor("leftPos")
    void setLeftPos(int value);

    @Accessor("topPos")
    int getTopPos();

    @Accessor("topPos")
    void setTopPos(int value);

    @Accessor("imageWidth")
    int getImageWidth();

    @Accessor("imageWidth")
    void setImageWidth(int value);

    @Accessor("imageHeight")
    int getImageHeight();

    @Accessor("imageHeight")
    void setImageHeight(int value);
}
