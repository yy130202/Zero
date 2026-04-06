package com.heypixel.heypixelmod.obsoverlay.modules.impl.render;

import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRenderSkia;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.misc.Teams;
import com.heypixel.heypixelmod.obsoverlay.utils.FriendManager;
import com.heypixel.heypixelmod.obsoverlay.utils.MathUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.ProjectionUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.Skia;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.font.Fonts;
import com.heypixel.heypixelmod.obsoverlay.utils.vector.Vector2f;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.ModeValue;
import io.github.humbleui.skija.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

@ModuleInfo(
        name = "NameTags",
        cnName = "名称标签",
        category = Category.RENDER,
        description = "Renders name tags"
)
public class NameTags extends Module {
    private final Map<Entity, Vector2f> entityPositions = new ConcurrentHashMap<>();

    public ModeValue styleMode = ValueBuilder.create(this, "Style")
            .setDefaultModeIndex(0)
            .setModes("Default", "Compact", "Outlined", "Gradient Bar", "Minimal", "CSGO")
            .setOnUpdate(value -> Module.update = true)
            .build()
            .getModeValue();

    public FloatValue scale = ValueBuilder.create(this, "Scale")
            .setDefaultFloatValue(0.3F)
            .setFloatStep(0.01F)
            .setMinFloatValue(0.1F)
            .setMaxFloatValue(1.0F)
            .build()
            .getFloatValue();
    public com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue blur = ValueBuilder.create(this, "Blur")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();
    public com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue bloom = ValueBuilder.create(this, "Bloom")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    private static final float BASE_SCALE = 10.0f;
    private static final float DISTANCE_CLAMP_MIN = 8.0f;
    private static final float DISTANCE_CLAMP_MAX = 16.0f;

    private static final Color BACKGROUND_COLOR = new Color(0, 0, 0, 100);
    private static final Color HEALTH_TEXT_COLOR = new Color(200, 200, 200);
    private static final Color HEART_ICON_COLOR = new Color(255, 85, 85);

    private final List<String> statusParts = new ArrayList<>();

    @EventTarget
    public void update(com.heypixel.heypixelmod.obsoverlay.events.impl.EventRender e) {
        try {
            this.updatePositions(e.getRenderPartialTicks());
        } catch (Exception ignored) {
        }
    }

    @EventTarget
    public void onRenderSkia(EventRenderSkia e) {
        float screenW = mc.getWindow().getGuiScaledWidth();
        float screenH = mc.getWindow().getGuiScaledHeight();

        for (Entry<Entity, Vector2f> entry : this.entityPositions.entrySet()) {
            if (entry.getKey() != mc.player && entry.getKey() instanceof Player living) {
                Vector2f position = entry.getValue();

                if (Float.isInfinite(position.x) || Float.isInfinite(position.y)
                        || Float.isNaN(position.x) || Float.isNaN(position.y)
                        || position.x == Float.MAX_VALUE || position.y == Float.MAX_VALUE
                        || position.x < -200 || position.x > screenW + 200
                        || position.y < -200 || position.y > screenH + 200) {
                    continue;
                }

                float hp = living.getHealth();
                if (hp > 20.0F) hp = 20.0F;

                float padding = 6.0f * scale.getCurrentValue();
                float radius = 6.0f * scale.getCurrentValue();
                float spacing = 4.0f * scale.getCurrentValue();
                float iconGap = 3.0f * scale.getCurrentValue();

                statusParts.clear();
                if (Teams.isSameTeam(living)) statusParts.add("§aTeam");
                if (FriendManager.isFriend(living)) statusParts.add("§aFriend");

                String statusText = String.join(" ", statusParts);
                String nameText = living.getName().getString();
                String healthText = String.valueOf(Math.round(hp));
                if (living.getAbsorptionAmount() > 0.0F) {
                    healthText += "+" + Math.round(living.getAbsorptionAmount());
                }

                float baseFontSize = 14f * scale.getCurrentValue();
                Font font = Fonts.getMiSans(baseFontSize);
                Font iconFont = Fonts.getIconFill(baseFontSize);

                String style = String.valueOf(styleMode.getCurrentValue());
                switch (style) {
                    case "Default", "0" -> renderDefault(position, padding, radius, spacing, iconGap, statusText, nameText, healthText, font, iconFont);
                    case "Compact", "1" -> renderCompact(position, padding, radius, iconGap, statusText, nameText, healthText, baseFontSize, font, iconFont);
                    case "Outlined", "2" -> renderOutlined(position, padding, radius, spacing, iconGap, statusText, nameText, healthText, font, iconFont);
                    case "Gradient Bar", "3" -> renderGradientBar(position, padding, radius, spacing, statusText, nameText, healthText, hp, baseFontSize, font);
                    case "Minimal", "4" -> renderMinimal(position, statusText, nameText, healthText, font);
                    case "CSGO", "5" -> renderCSGO(position, padding, spacing, statusText, nameText, healthText, hp, baseFontSize, font);
                }
            }
        }
    }

    private void renderDefault(Vector2f pos, float padding, float radius, float spacing, float iconGap, String statusText, String nameText, String healthText, Font font, Font iconFont) {
        float statusWidth = statusText.isEmpty() ? 0 : Skia.getStringWidth(statusText, font) + padding * 2;
        float nameWidth = Skia.getStringWidth(nameText, font) + padding * 2;
        float heartWidth = iconFont.measureTextWidth("\ue87d");
        float healthWidth = Skia.getStringWidth(healthText, font) + heartWidth + padding * 2 + iconGap;
        float totalWidth = nameWidth + healthWidth + (statusWidth > 0 ? statusWidth + spacing : 0) + spacing;
        float height = font.getSize() + padding * 1.5f;
        float startX = pos.x - totalWidth / 2f;
        float startY = pos.y - height / 2f;
        float currentX = startX;

        if (!statusText.isEmpty()) {
            renderSegment(currentX, startY, statusWidth, height, radius, padding, iconGap, statusText, font, Color.WHITE, null, null);
            currentX += statusWidth + spacing;
        }
        renderSegment(currentX, startY, nameWidth, height, radius, padding, iconGap, nameText, font, Color.WHITE, null, null);
        currentX += nameWidth + spacing;
        renderSegment(currentX, startY, healthWidth, height, radius, padding, iconGap, healthText, font, HEALTH_TEXT_COLOR, "\ue87d", iconFont);
    }

    private void renderCompact(Vector2f pos, float padding, float radius, float iconGap,
                               String statusText, String nameText, String healthText, float baseFontSize, Font font, Font iconFont) {
        String display = (statusText.isEmpty() ? "" : statusText + " §r") + nameText + " §7" + healthText;
        float heartW = iconFont.measureTextWidth("\ue87d");
        float textW = Skia.getStringWidth(display, font);
        float totalW = textW + heartW + iconGap + padding * 2;
        float height = baseFontSize + padding * 1.5f;
        float x = pos.x - totalW / 2f, y = pos.y - height / 2f;

        drawBackground(x, y, totalW, height, radius);
        float textY = y + height / 2f - font.getMetrics().getCapHeight() / 2f;
        Skia.drawText(display, x + padding, textY, Color.WHITE, font);
        Skia.drawText("\ue87d", x + padding + textW + iconGap, textY, HEART_ICON_COLOR, iconFont);
    }

    private void renderOutlined(Vector2f pos, float padding, float radius, float spacing, float iconGap,
                                String statusText, String nameText, String healthText, Font font, Font iconFont) {
        float heartW = iconFont.measureTextWidth("\ue87d");
        String fullText = (statusText.isEmpty() ? "" : statusText + " §r") + nameText;
        float textW = Skia.getStringWidth(fullText, font);
        float hpW = Skia.getStringWidth(healthText, font);
        float totalW = textW + spacing + hpW + heartW + iconGap + padding * 2;
        float height = font.getSize() + padding * 1.5f;
        float x = pos.x - totalW / 2f, y = pos.y - height / 2f;

        if (bloom.getCurrentValue()) Skia.drawShadow(x, y, totalW, height, radius);
        if (blur.getCurrentValue()) Skia.drawRoundedBlur(x, y, totalW, height, radius);
        Skia.drawRoundedRect(x, y, totalW, height, radius, new Color(0, 0, 0, 50));
        float stroke = 1.5f * scale.getCurrentValue();
        Skia.drawRoundedRect(x - stroke, y - stroke, totalW + stroke * 2, height + stroke * 2, radius + stroke, new Color(90, 170, 255, 200));
        Skia.drawRoundedRect(x, y, totalW, height, radius, new Color(0, 0, 0, 50));

        float textY = y + height / 2f - font.getMetrics().getCapHeight() / 2f;
        float cx = x + padding;
        Skia.drawText(fullText, cx, textY, Color.WHITE, font);
        cx += textW + spacing;
        Skia.drawText(healthText, cx, textY, HEALTH_TEXT_COLOR, font);Skia.drawText("\ue87d", cx + hpW + iconGap, textY, HEART_ICON_COLOR, iconFont);
    }

    private void renderGradientBar(Vector2f pos, float padding, float radius, float spacing,
                                   String statusText, String nameText, String healthText, float hp, float baseFontSize, Font font) {
        String topText = (statusText.isEmpty() ? "" : statusText + " §r") + nameText;
        float topW = Skia.getStringWidth(topText, font);
        float hpTextW = Skia.getStringWidth(healthText, font);
        float barH = 4f * scale.getCurrentValue();
        float barW = Math.max(topW + hpTextW + spacing + padding * 2, 80 * scale.getCurrentValue());
        float totalH = baseFontSize + padding * 1.5f + barH + spacing * 0.5f;
        float x = pos.x - barW / 2f, y = pos.y - totalH / 2f;

        drawBackground(x, y, barW, totalH, radius);

        float textY = y + padding + baseFontSize * 0.5f - font.getMetrics().getCapHeight() / 2f;
        Skia.drawText(topText, x + padding, textY, Color.WHITE, font);
        Skia.drawText(healthText, x + barW - padding - hpTextW, textY, HEALTH_TEXT_COLOR, font);

        float barY = y + totalH - barH - padding * 0.3f;
        float innerPad = padding * 0.5f;
        float innerW = barW - innerPad * 2;
        float pct = Math.min(hp / 20f, 1f);
        Skia.drawRoundedRect(x + innerPad, barY, innerW, barH, barH / 2, new Color(10, 15, 30, 120));
        if (pct > 0) {
            Color barStart = new Color(30, 60, 120);
            Color barEnd = new Color(80, 140, 220);
            float t = pct;
            Color barColor = new Color((int) (barStart.getRed() + (barEnd.getRed() - barStart.getRed()) * t),
                    (int) (barStart.getGreen() + (barEnd.getGreen() - barStart.getGreen()) * t),
                    (int) (barStart.getBlue() + (barEnd.getBlue() - barStart.getBlue()) * t),
                    220
            );
            Skia.drawRoundedRect(x + innerPad, barY, innerW * pct, barH, barH / 2, barColor);
        }
    }

    private void renderMinimal(Vector2f pos, String statusText, String nameText, String healthText, Font font) {
        String line = (statusText.isEmpty() ? "" : statusText + " §r") + nameText + " §7" + healthText + "❤";
        float w = Skia.getStringWidth(line, font);
        float x = pos.x - w / 2f, y = pos.y;
        Skia.drawText(line, x + 1, y + 1, new Color(0, 0, 0, 150), font);
        Skia.drawText(line, x, y, Color.WHITE, font);
    }

    private void renderCSGO(Vector2f pos, float padding, float spacing, String statusText, String nameText, String healthText, float hp, float baseFontSize, Font font) {
        float r = 2f * scale.getCurrentValue();
        float barH = 3.5f * scale.getCurrentValue();
        float accentH = 2f * scale.getCurrentValue();
        String topText = (statusText.isEmpty() ? "" : statusText + " §r") + nameText;
        float topW = Skia.getStringWidth(topText, font);
        float hpTextW = Skia.getStringWidth(healthText, font);
        float totalW = Math.max(topW + hpTextW + spacing + padding * 2, 90 * scale.getCurrentValue());
        float nameH = baseFontSize + padding;
        float totalH = nameH + barH + spacing * 0.5f;
        float x = pos.x - totalW / 2f, y = pos.y - totalH / 2f;

        if (bloom.getCurrentValue()) Skia.drawShadow(x, y, totalW, totalH, r);
        Skia.drawRoundedRect(x, y, totalW, totalH, r, new Color(20, 20, 20, 200));
        Skia.drawRoundedRect(x, y, totalW, accentH, r, new Color(80, 160, 255, 220));

        float textY = y + accentH + (nameH - accentH) / 2f - font.getMetrics().getCapHeight() / 2f;
        Skia.drawText(topText, x + padding, textY, Color.WHITE, font);
        Skia.drawText(healthText, x + totalW - padding - hpTextW, textY, HEALTH_TEXT_COLOR, font);

        float barY = y + nameH;
        float pct = Math.min(hp / 20f, 1f);
        Skia.drawRoundedRect(x, barY, totalW, barH, 0, new Color(40, 40, 40, 200));
        if (pct > 0) Skia.drawRoundedRect(x, barY, totalW * pct, barH, 0, hpColor(pct));
    }

    private void drawBackground(float x, float y, float w, float h, float r) {
        if (bloom.getCurrentValue()) Skia.drawShadow(x, y, w, h, r);
        if (blur.getCurrentValue()) Skia.drawRoundedBlur(x, y, w, h, r);
        Skia.drawRoundedRect(x, y, w, h, r, BACKGROUND_COLOR);
    }

    private Color hpColor(float pct) {
        if (pct > 0.5f) {
            float t = (pct - 0.5f) * 2f;
            return new Color((int) (255 * (1 - t)), 255, 50);
        }
        return new Color(255, (int) (255 * pct * 2f), 50);
    }

    private float computeScale(double distance) {
        double clampedDistance = Math.max(DISTANCE_CLAMP_MIN, Math.min(distance, DISTANCE_CLAMP_MAX));
        return (float) ((BASE_SCALE * this.scale.getCurrentValue()) / clampedDistance);
    }

    private void renderSegment(float x, float y, float width, float height, float radius, float padding, float iconGap, String text, Font font, Color textColor, String icon, Font iconFont) {
        drawBackground(x, y, width, height, radius);
        float textY = y + (height / 2.0f) - (font.getMetrics().getCapHeight() / 2.0f);
        float contentX = x + padding;
        Skia.drawText(text, contentX, textY, textColor, font);
        if (icon != null && iconFont != null) {
            float textWidth = Skia.getStringWidth(text, font);
            Skia.drawText(icon, contentX + textWidth + iconGap, textY, HEART_ICON_COLOR, iconFont);
        }
    }

    private void updatePositions(float renderPartialTicks) {
        this.entityPositions.clear();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof Player && !entity.getName().getString().startsWith("CIT-")) {
                double x = MathUtils.interpolate(entity.xo, entity.getX(), renderPartialTicks);
                double y = MathUtils.interpolate(entity.yo, entity.getY(), renderPartialTicks) + (double) entity.getBbHeight() + 0.5;
                double z = MathUtils.interpolate(entity.zo, entity.getZ(), renderPartialTicks);
                Vector2f vector = ProjectionUtils.project(x, y, z, renderPartialTicks);
                vector.setY(vector.getY() - 2.0F);
                this.entityPositions.put(entity, vector);
            }
        }
    }
}
