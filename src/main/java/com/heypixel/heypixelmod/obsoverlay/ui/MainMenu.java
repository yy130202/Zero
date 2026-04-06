package com.heypixel.heypixelmod.obsoverlay.ui;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.Version;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class MainMenu extends Screen {
    private long lastTime = System.currentTimeMillis();
    private float animationTime = 0;
    private final List<Particle> particles = new ArrayList<>();
    private int mouseX = 0;
    private int mouseY = 0;

    public MainMenu() {
        super(Component.literal("Zero Client "+ Version.getVersion()));
        initParticles();
    }

    private void initParticles() {
        particles.clear();
        for (int i = 0; i < 80; i++) {
            particles.add(new Particle());
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;

        long currentTime = System.currentTimeMillis();
        float deltaTime = (currentTime - lastTime) / 1000.0f;
        lastTime = currentTime;
        animationTime += deltaTime;

        // 绘制动态背景
        renderDynamicBackground(guiGraphics, deltaTime, mouseX, mouseY);

        // 绘制粒子效果
        renderParticles(guiGraphics, deltaTime);

        // 绘制客户端名称
        renderClientName(guiGraphics);

        // 绘制装饰元素
        renderDecorations(guiGraphics, animationTime);

        RenderSystem.enableDepthTest();
    }

    private void renderDynamicBackground(GuiGraphics guiGraphics, float deltaTime, int mouseX, int mouseY) {
        int width = this.width;
        int height = this.height;

        // 计算鼠标影响因子
        float mouseInfluenceX = (float) mouseX / width;
        float mouseInfluenceY = (float) mouseY / height;

        // 基础蓝色到青蓝色的渐变
        int color1 = interpolateColor(0x001A33, 0x003366, (float) Math.sin(animationTime * 0.3) * 0.5f + 0.5f);
        int color2 = interpolateColor(0x004080, 0x006699, (float) Math.cos(animationTime * 0.4) * 0.5f + 0.5f);

        // 随鼠标位置调整颜色
        color1 = shiftColor(color1, mouseInfluenceX * 30, mouseInfluenceY * 20);
        color2 = shiftColor(color2, mouseInfluenceX * 20, mouseInfluenceY * 30);

        // 绘制垂直渐变背景
        for (int y = 0; y < height; y += 2) {
            float t = (float) y / height;
            int gradientColor = interpolateColor(color1, color2, t);

            // 添加动态波浪效果
            float wave = (float) Math.sin(y * 0.01 + animationTime * 1.5) * 0.1f;
            wave += (float) Math.sin(y * 0.02 + animationTime * 0.8) * 0.05f;
            gradientColor = adjustBrightness(gradientColor, wave * 50);

            guiGraphics.fill(0, y, width, y + 2, gradientColor);
        }

        // 添加光晕效果
        renderGlowEffect(guiGraphics, width, height, animationTime, mouseInfluenceX, mouseInfluenceY);
    }

    private void renderGlowEffect(GuiGraphics guiGraphics, int width, int height, float time, float mouseX, float mouseY) {
        // 绘制多个光晕层，营造深度感
        int[][] glowPositions = {
            {(int)(width * 0.2 + Math.sin(time * 0.5) * 100), (int)(height * 0.3 + Math.cos(time * 0.6) * 80)},
            {(int)(width * 0.8 + Math.cos(time * 0.4) * 120), (int)(height * 0.7 + Math.sin(time * 0.5) * 100)},
            {(int)(width * 0.5 + Math.sin(time * 0.3) * 150), (int)(height * 0.5 + Math.cos(time * 0.4) * 120)},
            {(int)(width * (0.3 + mouseX * 0.2)), (int)(height * (0.4 + mouseY * 0.2))},
            {(int)(width * (0.7 - mouseX * 0.1)), (int)(height * (0.6 - mouseY * 0.1))}
        };

        int[] glowColors = {0x0040AA, 0x0080CC, 0x00A0DD, 0x0055BB, 0x0088DD};
        int[] glowSizes = {300, 250, 200, 180, 150};

        for (int i = 0; i < glowPositions.length; i++) {
            int x = glowPositions[i][0];
            int y = glowPositions[i][1];
            int color = glowColors[i];
            int size = glowSizes[i];

            // 动态调整光晕大小
            float pulse = (float) Math.sin(time * 2 + i) * 0.2f + 1.0f;
            int currentSize = (int)(size * pulse);

            // 绘制光晕渐变
            for (int r = currentSize; r > 0; r -= 15) {
                float alpha = (1.0f - (float) r / currentSize) * 0.3f;
                int glowColor = (int)(alpha * 255) << 24 | color;
                guiGraphics.fill(x - r, y - r, x + r, y + r, glowColor);
            }
        }
    }

    private void renderParticles(GuiGraphics guiGraphics, float deltaTime) {
        for (Particle particle : particles) {
            particle.update(deltaTime, width, height, mouseX, mouseY);
            particle.render(guiGraphics);
        }
    }

    private void renderClientName(GuiGraphics guiGraphics) {
        String displayName = Naven.CLIENT_DISPLAY_NAME;
        int textWidth = font.width(displayName);

        // 主标题
        float scale = 3.0f;
        float x = (width - textWidth * scale) / 2;
        float y = height * 0.15f;

        // 绘制标题背景光晕
        for (int i = 5; i > 0; i--) {
            int glowColor = 0x0066AA | ((int)(30 * (6 - i) / 5.0f) << 24);
            guiGraphics.drawString(font, displayName, (int)(x - i * 2), (int)(y - i * 2), glowColor, false);
        }

        // 绘制主标题
        int titleColor = interpolateColor(0x00CCFF, 0x0088DD, (float) Math.sin(animationTime * 1.2) * 0.5f + 0.5f);
        guiGraphics.drawString(font, displayName, (int)x, (int)y, titleColor, false);

        // 副标题
        String subtitle = "Premium Minecraft Client";
        int subtitleWidth = font.width(subtitle);
        float subtitleX = (width - subtitleWidth * 1.5f) / 2;
        float subtitleY = y + font.lineHeight * scale + 20;

        guiGraphics.drawString(font, subtitle, (int)subtitleX, (int)subtitleY, 0x66AACC, false);
    }

    private void renderDecorations(GuiGraphics guiGraphics, float time) {
        // 绘制装饰性线条
        int centerY = height / 2;
        int centerX = width / 2;

        // 顶部线条
        for (int i = 0; i < 3; i++) {
            float offset = (float) Math.sin(time + i * 0.5) * 20;
            int y = (int)(height * 0.25 + offset + i * 3);
            int alpha = 100 - i * 20;
            int color = alpha << 24 | 0x0099CC;
            guiGraphics.fill(centerX - 300 + i * 10, y, centerX + 300 - i * 10, y + 2, color);
        }

        // 底部线条
        for (int i = 0; i < 3; i++) {
            float offset = (float) Math.cos(time + i * 0.5) * 20;
            int y = (int)(height * 0.85 + offset + i * 3);
            int alpha = 100 - i * 20;
            int color = alpha << 24 | 0x0099CC;
            guiGraphics.fill(centerX - 300 + i * 10, y, centerX + 300 - i * 10, y + 2, color);
        }

        // 角落装饰
        renderCornerDecoration(guiGraphics, 0, 0, time, 1);
        renderCornerDecoration(guiGraphics, width, 0, time + 1, -1);
        renderCornerDecoration(guiGraphics, 0, height, time + 2, 1);
        renderCornerDecoration(guiGraphics, width, height, time + 3, -1);
    }

    private void renderCornerDecoration(GuiGraphics guiGraphics, int x, int y, float time, int direction) {
        int size = 150;
        int lineColor = 0x0088BB;
        float alpha = 0.3f + (float) Math.sin(time * 2) * 0.1f;

        // 绘制装饰性弧线
        for (int i = 0; i < 5; i++) {
            float offset = i * 5;
            float wave = (float) Math.sin(time + i) * 10;
            int currentAlpha = (int)(alpha * 255 * (1 - i * 0.15f));
            int color = currentAlpha << 24 | lineColor;

            int lineX = x + (direction == 1 ? (int)(10 + offset) : (int)(-10 - offset));
            int lineY = y + (int)(10 + offset);

            if (x == 0 || y == 0) {
                int endX = lineX + (direction == 1 ? (int)(80 - offset * 2) : (int)(-80 + offset * 2));
                guiGraphics.fill(lineX, lineY, endX, lineY + 2, color);
            } else {
                int endX = lineX + (direction == 1 ? (int)(80 - offset * 2) : (int)(-80 + offset * 2));
                guiGraphics.fill(lineX, lineY - 2, endX, lineY, color);
            }
        }
    }

    private int interpolateColor(int color1, int color2, float t) {
        int r1 = (color1 >> 16) & 0xFF;
        int g1 = (color1 >> 8) & 0xFF;
        int b1 = color1 & 0xFF;

        int r2 = (color2 >> 16) & 0xFF;
        int g2 = (color2 >> 8) & 0xFF;
        int b2 = color2 & 0xFF;

        int r = (int)(r1 + (r2 - r1) * t);
        int g = (int)(g1 + (g2 - g1) * t);
        int b = (int)(b1 + (b2 - b1) * t);

        return (r << 16) | (g << 8) | b;
    }

    private int shiftColor(int color, float shiftR, float shiftG) {
        int r = Math.min(255, Math.max(0, ((color >> 16) & 0xFF) + (int)shiftR));
        int g = Math.min(255, Math.max(0, ((color >> 8) & 0xFF) + (int)shiftG));
        int b = (color & 0xFF);

        return (r << 16) | (g << 8) | b;
    }

    private int adjustBrightness(int color, float adjustment) {
        int r = Math.min(255, Math.max(0, ((color >> 16) & 0xFF) + (int)adjustment));
        int g = Math.min(255, Math.max(0, ((color >> 8) & 0xFF) + (int)adjustment));
        int b = Math.min(255, Math.max(0, (color & 0xFF) + (int)adjustment));

        return (r << 16) | (g << 8) | b;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private static class Particle {
        private float x, y;
        private float size;
        private float speedX, speedY;
        private int color;
        private float alpha;
        private float life;
        private float maxLife;

        public Particle() {
            reset();
        }

        public void reset() {
            x = (float) Math.random() * Minecraft.getInstance().getWindow().getScreenWidth();
            y = (float) Math.random() * Minecraft.getInstance().getWindow().getScreenHeight();
            size = (float) (Math.random() * 3 + 1);
            speedX = (float) (Math.random() - 0.5) * 0.5f;
            speedY = (float) (Math.random() - 0.5) * 0.5f;
            color = Math.random() > 0.5 ? 0x00AAFF : 0x00CCDD;
            alpha = (float) (Math.random() * 0.5 + 0.2);
            life = 0;
            maxLife = (float) (Math.random() * 10 + 5);
        }

        public void update(float deltaTime, int width, int height, int mouseX, int mouseY) {
            x += speedX;
            y += speedY;
            life += deltaTime;

            // 鼠标影响
            float dx = mouseX - x;
            float dy = mouseY - y;
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            if (dist < 200 && dist > 0) {
                float force = (200 - dist) / 200 * 0.3f;
                speedX += (dx / dist) * force * deltaTime;
                speedY += (dy / dist) * force * deltaTime;
            }

            // 速度衰减
            speedX *= 0.99f;
            speedY *= 0.99f;

            // 边界检查
            if (x < 0 || x > width || y < 0 || y > height || life > maxLife) {
                reset();
            }

            // 生命周期淡入淡出
            float lifeProgress = life / maxLife;
            if (lifeProgress < 0.2f) {
                alpha = lifeProgress * 5 * 0.6f;
            } else if (lifeProgress > 0.8f) {
                alpha = (1 - lifeProgress) * 5 * 0.6f;
            }
        }

        public void render(GuiGraphics guiGraphics) {
            int alphaInt = (int)(alpha * 255);
            int colorWithAlpha = (alphaInt << 24) | color;
            int sizeInt = (int)size;

            // 绘制发光效果
            for (int i = 3; i > 0; i--) {
                int glowAlpha = alphaInt / (i + 1);
                int glowColor = (glowAlpha << 24) | color;
                guiGraphics.fill((int)x - i, (int)y - i, (int)x + sizeInt + i, (int)y + sizeInt + i, glowColor);
            }

            // 绘制核心
            guiGraphics.fill((int)x, (int)y, (int)x + sizeInt, (int)y + sizeInt, colorWithAlpha);
        }
    }
}