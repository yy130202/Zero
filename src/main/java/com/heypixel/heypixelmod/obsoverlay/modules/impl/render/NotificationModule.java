package com.heypixel.heypixelmod.obsoverlay.modules.impl.render;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRenderSkia;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.DragValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.ModeValue;

@ModuleInfo(
        name = "Notification",
        cnName = "通知",
        description = "",
        category = Category.RENDER
)
public class NotificationModule extends Module {
    public DragValue dragValue = ValueBuilder.create(this, "Position")
            .setDefaultX(10f)
            .setDefaultY(50f)
            .build()
            .getDragValue();

    public ModeValue styleMode = ValueBuilder.create(this, "Style")
            .setModes("Default", "Frosted")
            .setDefaultModeIndex(0)
            .build()
            .getModeValue();

    public ModeValue iconMode = ValueBuilder.create(this, "Icon")
            .setModes("Builtin", "Pig")
            .setDefaultModeIndex(0)
            .build()
            .getModeValue();

    public ModeValue themeMode = ValueBuilder.create(this, "Theme")
            .setModes("White", "Black")
            .setDefaultModeIndex(0)
            .build()
            .getModeValue();

    public String getStyle() {
        return styleMode.getCurrentMode();
    }

    public String getIconMode() {
        return iconMode.getCurrentMode();
    }

    public String getTheme() {
        return themeMode.getCurrentMode();
    }

    @EventTarget
    public void onRenderSkia(EventRenderSkia event) {
        Naven.getInstance().getNotificationManager().onRender(event, dragValue);
    }
}
