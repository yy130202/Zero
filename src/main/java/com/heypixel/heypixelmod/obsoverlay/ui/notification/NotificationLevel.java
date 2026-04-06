package com.heypixel.heypixelmod.obsoverlay.ui.notification;

import java.awt.*;

public enum NotificationLevel {
    SUCCESS(new Color(52, 199, 89, 255)),
    INFO(new Color(94, 156, 255, 255)),
    WARNING(new Color(255, 179, 64, 255)),
    ERROR(new Color(255, 69, 58, 255));

    private final Color color;

    NotificationLevel(Color color) {
        this.color = color;
    }

    public Color getColor() {
        return this.color;
    }
}
