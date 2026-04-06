package com.heypixel.heypixelmod.mixin.O.accessors;

import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import javax.annotation.Nullable;

@Mixin(Gui.class)
public interface AccessorGui {
    @Accessor("title")
    @Nullable
    Component getTitle();

    @Accessor("title")
    void setTitle(@Nullable Component title);

    @Accessor("titleTime")
    int getTitleTime();

    @Accessor("titleTime")
    void setTitleTime(int time);

    @Accessor("titleFadeInTime")
    int getTitleFadeInTime();

    @Accessor("titleFadeInTime")
    void setTitleFadeInTime(int time);

    @Accessor("titleStayTime")
    int getTitleStayTime();

    @Accessor("titleStayTime")
    void setTitleStayTime(int time);

    @Accessor("titleFadeOutTime")
    int getTitleFadeOutTime();

    @Accessor("titleFadeOutTime")
    void setTitleFadeOutTime(int time);

    @Accessor("subtitle")
    @Nullable
    Component getSubtitle();

    @Accessor("subtitle")
    void setSubtitle(@Nullable Component subtitle);
}
