package com.heypixel.heypixelmod.obsoverlay.ui.notification;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRenderSkia;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.render.NotificationModule;
import com.heypixel.heypixelmod.obsoverlay.utils.SmoothAnimationTimer;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.Skia;
import com.heypixel.heypixelmod.obsoverlay.values.impl.DragValue;
import io.github.humbleui.skija.ClipMode;
import io.github.humbleui.skija.Path;
import io.github.humbleui.types.Rect;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class NotificationManager {
    private final List<Notification> notifications = new CopyOnWriteArrayList<>();
    private static final float GAP = 10.0F;
    private static final float OFFSET_X = 5.0F;
    private static final float OFFSET_Y = -5.0F;

    public NotificationManager() {

    }

    public void addNotification(Notification notification) {
        if (!this.notifications.contains(notification)) {
            this.notifications.add(notification);
        }
    }

    public void onRender(EventRenderSkia e, DragValue dragValue) {
        float screenWidth = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledWidth();
        float screenHeight = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledHeight();

        // 计算起始Y位置（从屏幕底部开始）
        float messageY = screenHeight - Notification.HEIGHT + OFFSET_Y;

        // 遍历所有通知进行更新和渲染
        for (int i = 0; i < notifications.size(); i++) {
            Notification notification = notifications.get(i);
            float width = notification.getWidth();

            // 初始化动画位置
            if (!notification.isInitialized()) {
                notification.getXTimer().target = screenWidth + OFFSET_Y;
                notification.getYTimer().target = messageY;
                notification.getXTimer().value = screenWidth + OFFSET_Y;
                notification.getYTimer().value = messageY;
                notification.setInitialized(true);
            }

            // 更新X动画
            long remainingTime = notification.getMaxAge() - (System.currentTimeMillis() - notification.getCreateTime());
            if (remainingTime < 0) {
                // 超时，向右侧滑出
                notification.getXTimer().target = screenWidth + 10.0F;
            } else {
                // 显示，从右侧滑入
                notification.getXTimer().target = screenWidth - width + OFFSET_X;
            }

            notification.getXTimer().update(true);

            // 检查是否应该移除通知
            if (notification.getXTimer().value > screenWidth + 0.5f) {
                notifications.remove(i);
                i--;
                continue;
            }

            // 更新Y动画
            notification.getYTimer().target = messageY;
            notification.getYTimer().update(true);

            // 计算下一个通知的Y位置
            if (notification.getXTimer().value < screenWidth - width / 2.0F) {
                messageY -= Notification.HEIGHT + GAP;
            }

            // 渲染通知
            NotificationModule nm = Naven.getInstance().getModuleManager().getModule(NotificationModule.class);
            String style = nm != null ? nm.getStyle() : "Default";
            String iconMode = nm != null ? nm.getIconMode() : "Builtin";
            String theme = nm != null ? nm.getTheme() : "White";
            notification.render(notification.getXTimer().value, notification.getYTimer().value, screenWidth, style, iconMode, theme);
        }
    }
}
