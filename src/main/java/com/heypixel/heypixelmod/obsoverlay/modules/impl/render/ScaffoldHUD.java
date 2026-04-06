package com.heypixel.heypixelmod.obsoverlay.modules.impl.render;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRenderSkia;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.misc.InventoryCleaner;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.move.Scaffold;
import com.heypixel.heypixelmod.obsoverlay.utils.InventoryUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.Skia;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.font.Fonts;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.DragValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import io.github.humbleui.skija.Font;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.awt.Color;

@ModuleInfo(
        name = "ScaffoldHUD",
        cnName = "搭路显示器",
        description = "显示Scaffold方块数量（当DynamicIsland未开启时）",
        category = Category.RENDER
)
public class ScaffoldHUD extends Module {
    private final DragValue dragValue = ValueBuilder.create(this, "Position")
            .setDefaultX(10f)
            .setDefaultY(100f)
            .build()
            .getDragValue();

    private final FloatValue scale = ValueBuilder.create(this, "Scale")
            .setDefaultFloatValue(1.0f)
            .setMinFloatValue(0.5f)
            .setMaxFloatValue(2.0f)
            .setFloatStep(0.1f)
            .build()
            .getFloatValue();

    private final FloatValue backgroundOpacity = ValueBuilder.create(this, "Background Opacity")
            .setDefaultFloatValue(120.0f)
            .setMinFloatValue(0.0f)
            .setMaxFloatValue(255.0f)
            .setFloatStep(5.0f)
            .build()
            .getFloatValue();

    private final com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue debugMode = ValueBuilder.create(this, "Debug Mode")
            .setDefaultBooleanValue(false)
            .build()
            .getBooleanValue();

    private static final Color ACCENT_COLOR = new Color(0, 255, 255, 255); // 蓝青色

    @EventTarget
    public void onRender(EventRenderSkia event) {
        // 调试模式：即使Scaffold没开启也显示
        if (debugMode.getCurrentValue()) {
            render();
            return;
        }

        // 检查Scaffold是否开启
        Module scaffoldModule = Naven.getInstance().getModuleManager().getModule(Scaffold.class);
        if (scaffoldModule == null || !scaffoldModule.isEnabled()) {
            return;
        }

        // 检查DynamicIsland是否开启
        Module dynamicIslandModule = Naven.getInstance().getModuleManager().getModule(DynamicIslandHud.class);
        if (dynamicIslandModule != null && dynamicIslandModule.isEnabled()) {
            return;
        }

        render();
    }

    private void render() {
        float scale = this.scale.getCurrentValue();
        float padding = 8.0f * scale;
        float iconSize = 16.0f * scale;
        float barWidth = 3.0f * scale;
        float textSize = 12.0f * scale;

        // 获取方块数量
        int blockCount = InventoryUtils.getBlockCountInInventory();
        int maxCount = Math.max(1, InventoryCleaner.getMaxBlockSize());

        // 获取玩家当前拿的方块
        Block currentBlock = getCurrentHeldBlock();

        // 计算尺寸
        Font font = Fonts.getMiSans(textSize);
        String text = blockCount + "/" + maxCount;
        float textWidth = Skia.getStringWidth(text, font);

        float width = padding + iconSize + padding + textWidth + padding + barWidth;
        float height = padding + iconSize + padding;

        float x = dragValue.getX();
        float y = dragValue.getY();

        // 绘制阴影
        Skia.drawShadow(x, y, width, height, 6.0f * scale);

        // 绘制毛玻璃效果
        Skia.drawRoundedBlur(x, y, width, height, 6.0f * scale);

        // 绘制背景
        int alpha = (int) Math.max(0, Math.min(255, backgroundOpacity.getCurrentValue()));
        Color bgColor = new Color(0, 0, 0, alpha);
        Skia.drawRoundedRect(x, y, width, height, 6.0f * scale, bgColor);

        // 绘制左侧蓝青色圆角长条
        Color barColor = ACCENT_COLOR;
        Skia.drawRoundedRect(x, y, barWidth, height, 6.0f * scale, barColor);

        // 绘制方块图标（使用玩家当前拿的方块）
        float iconX = x + barWidth + padding;
        float iconY = y + (height - iconSize) / 2.0f;
        renderItemIcon(iconX, iconY, iconSize, currentBlock);

        // 绘制方块数量文本
        float textX = iconX + iconSize + padding;
        float textY = y + (height - textSize) / 2.0f;
        Skia.drawText(text, textX, textY, Color.WHITE, font);

        // 更新拖动尺寸
        dragValue.setWidth(width);
        dragValue.setHeight(height);
    }

    private Block getCurrentHeldBlock() {
        if (mc.player == null) {
            return Blocks.GRASS_BLOCK;
        }

        ItemStack heldItem = mc.player.getMainHandItem();
        if (heldItem.isEmpty()) {
            return Blocks.GRASS_BLOCK;
        }

        // 获取物品对应的方块
        Block heldBlock = Block.byItem(heldItem.getItem());
        if (heldBlock == null || heldBlock == Blocks.AIR) {
            return Blocks.GRASS_BLOCK;
        }

        return heldBlock;
    }

    private void renderItemIcon(float x, float y, float size, Block block) {
        // 根据方块类型选择颜色
        Color fillColor = getBlockColor(block);
        Color borderColor = new Color(
                Math.min(255, fillColor.getRed() + 50),
                Math.min(255, fillColor.getGreen() + 20),
                Math.min(255, fillColor.getBlue() + 50),
                255
        );
        Color topColor = new Color(
                Math.min(255, fillColor.getRed() + 60),
                Math.min(255, fillColor.getGreen() + 40),
                Math.min(255, fillColor.getBlue() + 60),
                220
        );

        float borderSize = 1.0f;

        // 绘制方块主体
        Skia.drawRoundedRect(x, y, size, size, 2.0f, fillColor);

        // 绘制边框
        Skia.drawRoundedRect(x, y, size, borderSize, 1.0f, borderColor);
        Skia.drawRoundedRect(x, y, borderSize, size, 1.0f, borderColor);
        Skia.drawRoundedRect(x + size - borderSize, y, borderSize, size, 1.0f, borderColor);
        Skia.drawRoundedRect(x, y + size - borderSize, size, borderSize, 1.0f, borderColor);

        // 绘制一个小的"顶部"来模拟3D效果
        float topHeight = size * 0.3f;
        Skia.drawRoundedRect(x + borderSize, y + borderSize, size - borderSize * 2, topHeight, 1.0f, topColor);
    }

    private Color getBlockColor(Block block) {
        // 根据方块类型返回不同的颜色
        if (block == Blocks.GRASS_BLOCK) {
            return new Color(100, 200, 100, 200);
        } else if (block == Blocks.DIRT) {
            return new Color(139, 69, 19, 200);
        } else if (block == Blocks.STONE) {
            return new Color(128, 128, 128, 200);
        } else if (block == Blocks.COBBLESTONE) {
            return new Color(105, 105, 105, 200);
        } else if (block == Blocks.OAK_PLANKS) {
            return new Color(205, 133, 63, 200);
        } else if (block == Blocks.SPRUCE_PLANKS) {
            return new Color(139, 69, 19, 200);
        } else if (block == Blocks.BIRCH_PLANKS) {
            return new Color(222, 184, 135, 200);
        } else if (block == Blocks.SAND) {
            return new Color(238, 214, 175, 200);
        } else if (block == Blocks.GRAVEL) {
            return new Color(169, 169, 169, 200);
        } else if (block == Blocks.NETHERRACK) {
            return new Color(128, 0, 0, 200);
        } else if (block == Blocks.SANDSTONE) {
            return new Color(210, 180, 140, 200);
        } else {
            // 默认使用灰色
            return new Color(128, 128, 128, 200);
        }
    }
}