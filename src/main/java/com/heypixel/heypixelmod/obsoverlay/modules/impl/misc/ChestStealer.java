package com.heypixel.heypixelmod.obsoverlay.modules.impl.misc;

import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventMotion;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRender;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRender2D;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.move.Scaffold;
import com.heypixel.heypixelmod.obsoverlay.utils.InventoryUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.MathUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.TickTimeHelper;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.ModeValue;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@ModuleInfo(name = "ChestStealer",
        cnName = "箱子小偷",
        description = "Automatically steals items from chests",
        category = Category.MISC
)
public class ChestStealer extends Module {
    private static final TickTimeHelper timer = new TickTimeHelper();

    private final FloatValue delay = ValueBuilder.create(this, "Min Delay (Ticks)")
            .setDefaultFloatValue(2.0F).setFloatStep(1.0F)
            .setMinFloatValue(0.0F).setMaxFloatValue(10.0F)
            .build().getFloatValue();

    private final FloatValue maxDelay = ValueBuilder.create(this, "Max Delay (Ticks)")
            .setDefaultFloatValue(6.0F).setFloatStep(1.0F)
            .setMinFloatValue(0.0F).setMaxFloatValue(10.0F)
            .build().getFloatValue();

    private final BooleanValue pickEnderChest = ValueBuilder.create(this, "Ender Chest")
            .setDefaultBooleanValue(false).build().getBooleanValue();

    private final BooleanValue hideGui = ValueBuilder.create(this, "Hide GUI")
            .setDefaultBooleanValue(true).build().getBooleanValue();

    private final ModeValue guiStyle = ValueBuilder.create(this, "GUI Style")
            .setModes("Modern", "Glassmorphism", "Cyberpunk", "Minimal", "Gradient")
            .setDefaultModeIndex(0)
            .setVisibility(() -> hideGui.getCurrentValue())
            .build().getModeValue();

    private final FloatValue scale = ValueBuilder.create(this, "3D Scale")
            .setDefaultFloatValue(1.0F).setFloatStep(0.1F)
            .setMinFloatValue(0.3F).setMaxFloatValue(5.0F)
            .build().getFloatValue();

    private Screen lastTickScreen;
    private boolean isStealingActive = false;
    private BlockPos chestPos = null;
    private long openTime = 0;

    private final List<SlotScreenPos> slotScreenPositions = new ArrayList<>();

    private record SlotScreenPos(int slotIndex, int screenX, int screenY, int size, ItemStack stack) {}

    public static boolean isWorking() {
        return !timer.delay(3);
    }

    // ======================== isItemUseful (不变) ========================

    public static boolean isItemUseful(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        } else if (InventoryUtils.isGodItem(stack) || InventoryUtils.isSharpnessAxe(stack)) {
            return true;
        } else if (stack.getItem() instanceof ArmorItem item) {
            float protection = InventoryUtils.getProtection(stack);
            float bestArmor = InventoryUtils.getBestArmorScore(item.getEquipmentSlot());
            return !(protection <= bestArmor);
        } else if (stack.getItem() instanceof SwordItem) {
            float damage = InventoryUtils.getSwordDamage(stack);
            float bestDamage = InventoryUtils.getBestSwordDamage();
            return !(damage <= bestDamage);
        } else if (stack.getItem() instanceof PickaxeItem) {
            float score = InventoryUtils.getToolScore(stack);
            float bestScore = InventoryUtils.getBestPickaxeScore();
            return !(score <= bestScore);
        } else if (stack.getItem() instanceof AxeItem) {
            float score = InventoryUtils.getToolScore(stack);
            float bestScore = InventoryUtils.getBestAxeScore();
            return !(score <= bestScore);
        } else if (stack.getItem() instanceof ShovelItem) {
            float score = InventoryUtils.getToolScore(stack);
            float bestScore = InventoryUtils.getBestShovelScore();
            return !(score <= bestScore);
        } else if (stack.getItem() instanceof CrossbowItem) {
            float score = InventoryUtils.getCrossbowScore(stack);
            float bestScore = InventoryUtils.getBestCrossbowScore();
            return !(score <= bestScore);
        } else if (stack.getItem() instanceof BowItem && InventoryUtils.isPunchBow(stack)) {
            float score = InventoryUtils.getPunchBowScore(stack);
            float bestScore = InventoryUtils.getBestPunchBowScore();
            return !(score <= bestScore);
        } else if (stack.getItem() instanceof BowItem && InventoryUtils.isPowerBow(stack)) {
            float score = InventoryUtils.getPowerBowScore(stack);
            float bestScore = InventoryUtils.getBestPowerBowScore();
            return !(score <= bestScore);
        } else if (stack.getItem() == Items.COMPASS) {
            return !InventoryUtils.hasItem(stack.getItem());
        } else if (stack.getItem() == Items.WATER_BUCKET && InventoryUtils.getItemCount(Items.WATER_BUCKET) >= InventoryCleaner.getWaterBucketCount()) {
            return false;
        } else if (stack.getItem() == Items.LAVA_BUCKET && InventoryUtils.getItemCount(Items.LAVA_BUCKET) >= InventoryCleaner.getLavaBucketCount()) {
            return false;
        } else if (stack.getItem() instanceof BlockItem
                && Scaffold.isValidStack(stack)
                && InventoryUtils.getBlockCountInInventory() + stack.getCount() >= InventoryCleaner.getMaxBlockSize()) {
            return false;
        } else if (stack.getItem() == Items.ARROW && InventoryUtils.getItemCount(Items.ARROW) + stack.getCount() >= InventoryCleaner.getMaxArrowSize()) {
            return false;
        } else if (stack.getItem() instanceof FishingRodItem && InventoryUtils.getItemCount(Items.FISHING_ROD) >= 1) {
            return false;
        } else if (stack.getItem() != Items.SNOWBALL && stack.getItem() != Items.EGG
                || InventoryUtils.getItemCount(Items.SNOWBALL) + InventoryUtils.getItemCount(Items.EGG) + stack.getCount() < InventoryCleaner.getMaxProjectileSize()
                && InventoryCleaner.shouldKeepProjectile()) {
            return !(stack.getItem() instanceof ItemNameBlockItem) && InventoryUtils.isCommonItemUseful(stack);
        } else {
            return false;
        }
    }

    // ======================== 逻辑 (不变) ========================

    @EventTarget(1)
    public void onMotion(EventMotion e) {
        if (e.getType() == EventType.PRE) {
            Screen currentScreen = mc.screen;
            if (currentScreen instanceof ContainerScreen container) {
                ChestMenu menu = container.getMenu();
                if (currentScreen != this.lastTickScreen) {
                    timer.reset();
                    openTime = System.currentTimeMillis();
                } else {
                    String chestTitle = container.getTitle().getString();
                    String chest = Component.translatable("container.chest").getString();
                    String largeChest = Component.translatable("container.chestDouble").getString();
                    String enderChest = Component.translatable("container.enderchest").getString();
                    if (chestTitle.equals(chest)
                            || chestTitle.equals(largeChest)
                            || chestTitle.equals("Chest")
                            || this.pickEnderChest.getCurrentValue() && chestTitle.equals(enderChest)) {

                        if (!isStealingActive && mc.hitResult instanceof BlockHitResult blockHit) {
                            chestPos = blockHit.getBlockPos();
                        }
                        isStealingActive = true;
                        if (this.isChestEmpty(menu) && timer.delay(MathUtils.getGaussianRandomIntInRange((int) this.delay.getCurrentValue(), (int) this.maxDelay.getCurrentValue()))) {
                            mc.player.closeContainer();
                            isStealingActive = false;
                            chestPos = null;
                        } else {
                            List<Integer> slots = IntStream.range(0, menu.getRowCount() * 9).boxed().collect(Collectors.toList());
                            Collections.shuffle(slots);
                            for (Integer pSlotId : slots) {
                                ItemStack stack = menu.getSlot(pSlotId).getItem();
                                if (isItemUseful(stack) && this.isBestItemInChest(menu, stack) && timer.delay(MathUtils.getGaussianRandomIntInRange((int) this.delay.getCurrentValue(), (int) this.maxDelay.getCurrentValue()))) {
                                    mc.gameMode.handleInventoryMouseClick(menu.containerId, pSlotId, 0, ClickType.QUICK_MOVE, mc.player);
                                    timer.reset();
                                    break;
                                }
                            }
                        }
                    } else {
                        isStealingActive = false;
                        chestPos = null;
                    }
                }
            } else {
                isStealingActive = false;
                chestPos = null;
            }
            this.lastTickScreen = currentScreen;
        }
    }

    // ======================== 统计数据 ========================

    private record ChestStats(int totalSlots, int emptyCount, int usefulCount, int remainingCount, float progress) {}

    private ChestStats getStats(ChestMenu menu) {
        int totalSlots = menu.getRowCount() * 9;
        int emptyCount = 0, usefulCount = 0, remainingCount = 0;
        for (int i = 0; i < totalSlots; i++) {
            ItemStack stack = menu.getSlot(i).getItem();
            if (stack.isEmpty()) {
                emptyCount++;
            } else {
                remainingCount++;
                if (isItemUseful(stack) && isBestItemInChest(menu, stack)) usefulCount++;
            }
        }
        return new ChestStats(totalSlots, emptyCount, usefulCount, remainingCount, (float) emptyCount / totalSlots);
    }

    // ======================== 3D 渲染入口 ========================

    @EventTarget
    public void onRender(EventRender e) {
        if (!hideGui.getCurrentValue() || !isStealingActive) return;
        if (!(mc.screen instanceof ContainerScreen container)) return;
        if (chestPos == null) return;

        ChestMenu menu = container.getMenu();
        PoseStack poseStack = e.getPMatrixStack();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        int rows = menu.getRowCount();
        int cols = 9;
        float s = scale.getCurrentValue();

        float slotSize = 0.06f * s;
        float padding = 0.04f * s;
        float titleHeight = 0.08f * s;
        float panelWidth = cols * slotSize + padding * 2;
        float panelHeight = rows * slotSize + padding * 2 + titleHeight;

        poseStack.pushPose();
        poseStack.translate(chestPos.getX() + 0.5 - cam.x, chestPos.getY() + 1.3 - cam.y, chestPos.getZ() + 0.5 - cam.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-mc.gameRenderer.getMainCamera().getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(mc.gameRenderer.getMainCamera().getXRot()));
        poseStack.scale(-1, -1, 1);

        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        Matrix4f matrix = poseStack.last().pose();
        float startX = -panelWidth / 2;
        float startY = -panelHeight / 2;
        ChestStats stats = getStats(menu);

        int currentStyle = guiStyle.getCurrentValue();
        switch (currentStyle) {
            case 0 -> render3DModern(matrix, menu, rows, cols, slotSize, padding, titleHeight, panelWidth, panelHeight, startX, startY, s, stats);
            case 1 -> render3DGlass(matrix, menu, rows, cols, slotSize, padding, titleHeight, panelWidth, panelHeight, startX, startY, s, stats);
            case 2 -> render3DCyberpunk(matrix, menu, rows, cols, slotSize, padding, titleHeight, panelWidth, panelHeight, startX, startY, s, stats);
            case 3 -> render3DMinimal(matrix, menu, rows, cols, slotSize, padding, titleHeight, panelWidth, panelHeight, startX, startY, s, stats);
            case 4 -> render3DGradient(matrix, menu, rows, cols, slotSize, padding, titleHeight, panelWidth, panelHeight, startX, startY, s, stats);
        }


        // 投影计算 — 所有样式共用
        computeSlotProjections(matrix, menu, rows, cols, slotSize, padding, titleHeight, startX, startY, s);

        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        poseStack.popPose();
    }

    private void computeSlotProjections(Matrix4f matrix, ChestMenu menu, int rows, int cols,
                                        float slotSize, float padding, float titleHeight,
                                        float startX, float startY, float s) {
        Matrix4f projMatrix = RenderSystem.getProjectionMatrix();
        int windowW = mc.getWindow().getWidth();
        int windowH = mc.getWindow().getHeight();
        float guiScale = (float) mc.getWindow().getGuiScale();
        float gap = 0.005f * s;
        float itemStartX = startX + padding;
        float itemStartY = startY + padding + titleHeight;

        slotScreenPositions.clear();
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int slotIndex = row * cols + col;
                float x = itemStartX + col * slotSize;
                float y = itemStartY + row * slotSize;
                ItemStack itemStack = menu.getSlot(slotIndex).getItem();
                if (!itemStack.isEmpty()) {
                    float cx = x + (slotSize - gap) / 2;
                    float cy = y + (slotSize - gap) / 2;
                    Vector4f worldPos = new Vector4f(cx, cy, 0, 1.0f);
                    worldPos.mul(matrix);
                    worldPos.mul(projMatrix);
                    if (worldPos.w() > 0) {
                        float ndcX = worldPos.x() / worldPos.w();
                        float ndcY = worldPos.y() / worldPos.w();
                        int screenX = (int) ((ndcX + 1.0f) / 2.0f * windowW / guiScale);
                        int screenY = (int) ((1.0f - ndcY) / 2.0f * windowH / guiScale);
                        Vector4f cornerPos = new Vector4f(x, y, 0, 1.0f);
                        cornerPos.mul(matrix);
                        cornerPos.mul(projMatrix);
                        float cndcX = cornerPos.x() / cornerPos.w();
                        int cornerScreenX = (int) ((cndcX + 1.0f) / 2.0f * windowW / guiScale);
                        int pixelSize = Math.max(8, Math.abs(screenX - cornerScreenX) * 2);
                        slotScreenPositions.add(new SlotScreenPos(slotIndex, screenX - pixelSize / 2, screenY - pixelSize / 2, pixelSize, itemStack));
                    }
                }
            }
        }
    }

    // ======================== 3D 样式: Modern ========================

    private void render3DModern(Matrix4f m, ChestMenu menu, int rows, int cols,
                                float slotSize, float padding, float titleH, float pw, float ph,
                                float sx, float sy, float s, ChestStats stats) {
        float gap = 0.005f * s;
        float border = 0.002f * s;
        // 背景面板
        fillWorldQuad(m, sx - 0.01f * s, sy - 0.01f * s, sx + pw + 0.01f * s, sy + ph + 0.01f * s, 0xB0101020);
        // 顶部白线
        fillWorldQuad(m, sx, sy, sx + pw, sy + 0.005f * s, 0x60FFFFFF);

        float ix = sx + padding, iy = sy + padding + titleH;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                float x = ix + c * slotSize, y = iy + r * slotSize;
                ItemStack stack = menu.getSlot(r * cols + c).getItem();
                int bg = stack.isEmpty() ? 0x30FFFFFF : (isItemUseful(stack) ? 0x4000FF00 : 0x40FF0000);
                fillWorldQuad(m, x, y, x + slotSize - gap, y + slotSize - gap, bg);
                // 四边border
                fillWorldQuad(m, x, y, x + slotSize - gap, y + border, 0x50FFFFFF);
                fillWorldQuad(m, x, y + slotSize - gap - border, x + slotSize - gap, y + slotSize - gap, 0x50FFFFFF);
                fillWorldQuad(m, x, y, x + border, y + slotSize - gap, 0x50FFFFFF);
                fillWorldQuad(m, x + slotSize - gap - border, y, x + slotSize - gap, y + slotSize - gap, 0x50FFFFFF);
            }
        }
        // 进度条
        float barY = sy + ph + 0.015f * s, barH = 0.015f * s;
        fillWorldQuad(m, sx, barY, sx + pw, barY + barH, 0x60000000);
        fillWorldQuad(m, sx, barY, sx + pw * stats.progress, barY + barH, 0xA000FF00);
    }

    // ======================== 3D 样式: Glassmorphism ========================

    private void render3DGlass(Matrix4f m, ChestMenu menu, int rows, int cols,
                               float slotSize, float padding, float titleH, float pw, float ph,
                               float sx, float sy, float s, ChestStats stats) {
        float gap = 0.005f * s;
        // 外发光层
        fillWorldQuad(m, sx - 0.02f * s, sy - 0.02f * s, sx + pw + 0.02f * s, sy + ph + 0.02f * s, 0x0CFFFFFF);
        fillWorldQuad(m, sx - 0.01f * s, sy - 0.01f * s, sx + pw + 0.01f * s, sy + ph + 0.01f * s, 0x15FFFFFF);
        // 主面板 — 磨砂白
        fillWorldQuad(m, sx, sy, sx + pw, sy + ph, 0x30FFFFFF);
        // 上半部分更亮
        fillWorldQuad(m, sx, sy, sx + pw, sy + ph * 0.35f, 0x18FFFFFF);
        // 顶部彩色线
        fillWorldQuad(m, sx, sy, sx + pw * 0.5f, sy + 0.004f * s, 0x90A78BFA);
        fillWorldQuad(m, sx + pw * 0.5f, sy, sx + pw, sy + 0.004f * s, 0x9060A5FA);

        float ix = sx + padding, iy = sy + padding + titleH;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                float x = ix + c * slotSize, y = iy + r * slotSize;
                ItemStack stack = menu.getSlot(r * cols + c).getItem();
                int bg;
                if (stack.isEmpty()) bg = 0x12FFFFFF;
                else if (isItemUseful(stack)) bg = 0x2860A5FA;
                else bg = 0x28FA6060;
                fillWorldQuad(m, x, y, x + slotSize - gap, y + slotSize - gap, bg);
                // 玻璃高光 — 上边缘
                fillWorldQuad(m, x, y, x + slotSize - gap, y + 0.002f * s, 0x20FFFFFF);
            }
        }
        // 进度条
        float barY = sy + ph + 0.01f * s, barH = 0.01f * s;
        fillWorldQuad(m, sx, barY, sx + pw, barY + barH, 0x18FFFFFF);
        // 紫色渐变进度
        fillWorldQuad(m, sx, barY, sx + pw * stats.progress * 0.5f, barY + barH, 0xA0A78BFA);
        fillWorldQuad(m, sx + pw * stats.progress * 0.5f, barY, sx + pw * stats.progress, barY + barH, 0xA060A5FA);
    }

    // ======================== 3D 样式: Cyberpunk ========================

    private void render3DCyberpunk(Matrix4f m, ChestMenu menu, int rows, int cols,
                                   float slotSize, float padding, float titleH, float pw, float ph,
                                   float sx, float sy, float s, ChestStats stats) {
        float gap = 0.005f * s;
        float t = (System.currentTimeMillis() % 2000) / 2000.0f;
        float pulse = (float) (Math.sin(t * Math.PI * 2) * 0.3 + 0.7);
        int pAlpha = (int) (pulse * 0xFF);

        // 深色背景
        fillWorldQuad(m, sx, sy, sx + pw, sy + ph, 0xD0080010);
        // 霓虹边框 — 上下左右
        float bw = 0.003f * s;
        int neonCyan = (pAlpha << 24) | 0x00FFFF;
        int neonMagenta = (pAlpha << 24) | 0xFF00FF;
        fillWorldQuad(m, sx - bw, sy - bw, sx + pw + bw, sy, neonCyan);
        fillWorldQuad(m, sx - bw, sy + ph, sx + pw + bw, sy + ph + bw, neonMagenta);
        fillWorldQuad(m, sx - bw, sy, sx, sy + ph, neonCyan);
        fillWorldQuad(m, sx + pw, sy, sx + pw + bw, sy + ph, neonMagenta);

        // 扫描线
        float scanY = sy + (t * ph * 1.2f);
        if (scanY < sy + ph) {
            fillWorldQuad(m, sx, scanY, sx + pw, scanY + 0.003f * s, 0x4000FFFF);
        }

        // 角落 L 形装饰
        float cs = 0.025f * s;
        fillWorldQuad(m, sx - bw * 2, sy - bw * 2, sx + cs, sy - bw, neonCyan);
        fillWorldQuad(m, sx - bw * 2, sy - bw * 2, sx - bw, sy + cs, neonCyan);
        fillWorldQuad(m, sx + pw - cs, sy - bw * 2, sx + pw + bw * 2, sy - bw, neonCyan);
        fillWorldQuad(m, sx + pw + bw, sy - bw * 2, sx + pw + bw * 2, sy + cs, neonCyan);
        fillWorldQuad(m, sx - bw * 2, sy + ph + bw, sx + cs, sy + ph + bw * 2, neonMagenta);
        fillWorldQuad(m, sx - bw * 2, sy + ph - cs, sx - bw, sy + ph + bw * 2, neonMagenta);
        fillWorldQuad(m, sx + pw - cs, sy + ph + bw, sx + pw + bw * 2, sy + ph + bw * 2, neonMagenta);
        fillWorldQuad(m, sx + pw + bw, sy + ph - cs, sx + pw + bw * 2, sy + ph + bw * 2, neonMagenta);

        float ix = sx + padding, iy = sy + padding + titleH;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                float x = ix + c * slotSize, y = iy + r * slotSize;
                ItemStack stack = menu.getSlot(r * cols + c).getItem();
                if (stack.isEmpty()) {
                    // 小十字
                    float cx = x + (slotSize - gap) / 2, cy = y + (slotSize - gap) / 2;
                    float cLen = 0.008f * s, cW = 0.001f * s;
                    fillWorldQuad(m, cx - cLen, cy - cW, cx + cLen, cy + cW, 0x3000FFFF);
                    fillWorldQuad(m, cx - cW, cy - cLen, cx + cW, cy + cLen, 0x3000FFFF);
                } else {
                    int bg = isItemUseful(stack) ? 0x3000FFDD : 0x30FF0066;
                    fillWorldQuad(m, x, y, x + slotSize - gap, y + slotSize - gap, bg);
                    int edge = isItemUseful(stack) ? 0x7000FFDD : 0x70FF0066;
                    float eb = 0.0015f * s;
                    fillWorldQuad(m, x, y, x + slotSize - gap, y + eb, edge);
                    fillWorldQuad(m, x, y + slotSize - gap - eb, x + slotSize - gap, y + slotSize - gap, edge);
                }
            }
        }
        // 进度条
        float barY = sy + ph + 0.015f * s, barH = 0.012f * s;
        fillWorldQuad(m, sx, barY, sx + pw, barY + barH, 0x40080010);
        fillWorldQuad(m, sx, barY, sx + pw * stats.progress, barY + barH, 0xC000FFFF);
        // 末端光点
        if (stats.progress > 0) {
            float gx = sx + pw * stats.progress;
            fillWorldQuad(m, gx - 0.006f * s, barY - 0.003f * s, gx + 0.006f * s, barY + barH + 0.003f * s, 0x5000FFFF);
        }
    }

    // ======================== 3D 样式: Minimal ========================

    private void render3DMinimal(Matrix4f m, ChestMenu menu, int rows, int cols,
                                 float slotSize, float padding, float titleH, float pw, float ph,
                                 float sx, float sy, float s, ChestStats stats) {
        float gap = 0.005f * s;
        float bw = 0.002f * s;
        // 极淡底色
        fillWorldQuad(m, sx, sy, sx + pw, sy + ph, 0x10000000);
        // 外框线
        fillWorldQuad(m, sx, sy, sx + pw, sy + bw, 0x70FFFFFF);
        fillWorldQuad(m, sx, sy + ph - bw, sx + pw, sy + ph, 0x70FFFFFF);
        fillWorldQuad(m, sx, sy, sx + bw, sy + ph, 0x70FFFFFF);
        fillWorldQuad(m, sx + pw - bw, sy, sx + pw, sy + ph, 0x70FFFFFF);
        // 标题分割线
        float divY = sy + padding + titleH - 0.01f * s;
        fillWorldQuad(m, sx + padding * 0.5f, divY, sx + pw - padding * 0.5f, divY + bw, 0x40FFFFFF);

        float ix = sx + padding, iy = sy + padding + titleH;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                float x = ix + c * slotSize, y = iy + r * slotSize;
                ItemStack stack = menu.getSlot(r * cols + c).getItem();
                if (stack.isEmpty()) {
                    // 小圆点
                    float cx = x + (slotSize - gap) / 2, cy = y + (slotSize - gap) / 2;
                    float ds = 0.003f * s;
                    fillWorldQuad(m, cx - ds, cy - ds, cx + ds, cy + ds, 0x30FFFFFF);
                } else {
                    int col3d = isItemUseful(stack) ? 0x6000FF88 : 0x60FF5555;
                    // 只画底部标记线
                    fillWorldQuad(m, x + gap, y + slotSize - gap - bw * 2, x + slotSize - gap * 2, y + slotSize - gap, col3d);
                }
            }
        }
        // 进度 — 底线
        float barY = sy + ph + 0.008f * s;
        fillWorldQuad(m, sx, barY, sx + pw, barY + bw, 0x25FFFFFF);
        fillWorldQuad(m, sx, barY, sx + pw * stats.progress, barY + bw, 0xB0FFFFFF);
    }

    // ======================== 3D 样式: Gradient ========================

    private void render3DGradient(Matrix4f m, ChestMenu menu, int rows, int cols,
                                  float slotSize, float padding, float titleH, float pw, float ph,
                                  float sx, float sy, float s, ChestStats stats) {
        float gap = 0.005f * s;
        // 多层渐变背景
        fillWorldQuad(m, sx, sy, sx + pw, sy + ph * 0.33f, 0xC0182040);
        fillWorldQuad(m, sx, sy + ph * 0.33f, sx + pw, sy + ph * 0.66f, 0xC0142838);
        fillWorldQuad(m, sx, sy + ph * 0.66f, sx + pw, sy + ph, 0xC0103030);
        // 阴影
        for (int i = 3; i >= 1; i--) {
            float off = 0.005f * s * i;
            fillWorldQuad(m, sx - off, sy - off, sx + pw + off, sy + ph + off, (8 * (4 - i)) << 24);
        }
        // 顶部双色线
        fillWorldQuad(m, sx, sy, sx + pw * 0.4f, sy + 0.005f * s, 0xA0FF6B6B);
        fillWorldQuad(m, sx + pw * 0.4f, sy, sx + pw * 0.7f, sy + 0.005f * s, 0xA0FECA57);
        fillWorldQuad(m, sx + pw * 0.7f, sy, sx + pw, sy + 0.005f * s, 0xA048DBFB);

        float ix = sx + padding, iy = sy + padding + titleH;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                float x = ix + c * slotSize, y = iy + r * slotSize;
                int slotIndex = r * cols + c;
                ItemStack stack = menu.getSlot(slotIndex).getItem();
                // 根据位置渐变颜色
                float ratio = (float) c / (cols - 1);
                if (stack.isEmpty()) {
                    int emptyBg = lerpColor(0x15FF6B6B, 0x1548DBFB, ratio);
                    fillWorldQuad(m, x, y, x + slotSize - gap, y + slotSize - gap, emptyBg);
                } else {
                    int baseBg;
                    if (isItemUseful(stack)) {
                        baseBg = lerpColor(0x40FF6B6B, 0x4048DBFB, ratio);
                    } else {
                        baseBg = 0x35808080;
                    }
                    fillWorldQuad(m, x, y, x + slotSize - gap, y + slotSize - gap, baseBg);
                    // 顶部高光
                    fillWorldQuad(m, x, y, x + slotSize - gap, y + 0.002f * s, 0x20FFFFFF);
                }
            }
        }
        // 进度条 — 三色渐变
        float barY = sy + ph + 0.012f * s, barH = 0.013f * s;
        fillWorldQuad(m, sx, barY, sx + pw, barY + barH, 0x40000000);
        float prog = stats.progress;
        if (prog > 0) {
            fillWorldQuad(m, sx, barY, sx + pw * prog * 0.33f, barY + barH, 0xA0FF6B6B);
            fillWorldQuad(m, sx + pw * prog * 0.33f, barY, sx + pw * prog * 0.66f, barY + barH, 0xA0FECA57);
            fillWorldQuad(m, sx + pw * prog * 0.66f, barY, sx + pw * prog, barY + barH, 0xA048DBFB);
        }
    }

    // ======================== 2D 渲染入口 ========================

    @EventTarget
    public void onRender2D(EventRender2D e) {
        if (!hideGui.getCurrentValue() || !isStealingActive) return;
        if (!(mc.screen instanceof ContainerScreen container)) return;

        if (chestPos != null) {
            GuiGraphics g = e.guiGraphics();
            for (SlotScreenPos pos : slotScreenPositions) {
                if (!pos.stack.isEmpty()) {
                    g.pose().pushPose();
                    float itemScale = pos.size / 16.0f;
                    g.pose().translate(pos.screenX, pos.screenY, 200);
                    g.pose().scale(itemScale, itemScale, 1);
                    g.renderItem(pos.stack, 0, 0);
                    g.renderItemDecorations(mc.font, pos.stack, 0, 0);
                    g.pose().popPose();
                }
            }
            return;
        }

        // 2D 回退
        ChestMenu menu = container.getMenu();
        GuiGraphics g = e.guiGraphics();
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int rows = menu.getRowCount(), cols = 9, slotSize = 18, pad = 8, th = 14;
        int ww = cols * slotSize + pad * 2;
        int wh = rows * slotSize + pad * 2 + th;
        int wx = (sw - ww) / 2, wy = (sh - wh) / 2 - 30;
        ChestStats stats = getStats(menu);

        switch (guiStyle.getCurrentValue()) {
            case 0 -> render2DModern(g, menu, container, rows, cols, slotSize, pad, th, ww, wh, wx, wy, stats);
            case 1 -> render2DGlass(g, menu, container, rows, cols, slotSize, pad, th, ww, wh, wx, wy, stats);
            case 2 -> render2DCyberpunk(g, menu, container, rows, cols, slotSize, pad, th, ww, wh, wx, wy, stats);
            case 3 -> render2DMinimal(g, menu, container, rows, cols, slotSize, pad, th, ww, wh, wx, wy, stats);
            case 4 -> render2DGradient(g, menu, container, rows, cols, slotSize, pad, th, ww, wh, wx, wy, stats);
        }

    }

    // ======================== 2D 样式: Modern ========================

    private void render2DModern(GuiGraphics g, ChestMenu menu, ContainerScreen ct,
                                int rows, int cols, int ss, int pad, int th,
                                int ww, int wh, int wx, int wy, ChestStats stats) {
        drawBlurredBackground(g, wx, wy, ww, wh);
        g.drawString(mc.font, ct.getTitle().getString(), wx + pad, wy + pad, 0xFFFFFFFF);
        int sx = wx + pad, sy = wy + pad + th;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int x = sx + c * ss, y = sy + r * ss;
                ItemStack stack = menu.getSlot(r * cols + c).getItem();
                int bg = stack.isEmpty() ? 0x30FFFFFF : (isItemUseful(stack) ? 0x4000FF00 : 0x40FF0000);
                g.fill(x, y, x + ss - 1, y + ss - 1, bg);
                g.fill(x, y, x + ss - 1, y + 1, 0x50FFFFFF);
                g.fill(x, y + ss - 2, x + ss - 1, y + ss - 1, 0x50FFFFFF);
                g.fill(x, y, x + 1, y + ss - 1, 0x50FFFFFF);
                g.fill(x + ss - 2, y, x + ss - 1, y + ss - 1, 0x50FFFFFF);
                if (!stack.isEmpty()) { g.renderItem(stack, x + 1, y + 1); g.renderItemDecorations(mc.font, stack, x + 1, y + 1); }
            }
        }
        g.drawString(mc.font, "\u00a7a拿取: " + stats.usefulCount + " \u00a77| \u00a7f剩余: " + stats.remainingCount + " \u00a77| \u00a7e总计: " + stats.totalSlots, wx + pad, wy + wh + 4, 0xFFFFFFFF);
    }

    // ======================== 2D 样式: Glassmorphism ========================

    private void render2DGlass(GuiGraphics g, ChestMenu menu, ContainerScreen ct,
                               int rows, int cols, int ss, int pad, int th,
                               int ww, int wh, int wx, int wy, ChestStats stats) {
        // 外发光
        g.fill(wx - 4, wy - 4, wx + ww + 4, wy + wh + 4, 0x0CFFFFFF);
        g.fill(wx - 2, wy - 2, wx + ww + 2, wy + wh + 2, 0x15FFFFFF);
        // 磨砂面板
        g.fill(wx, wy, wx + ww, wy + wh, 0x30FFFFFF);
        g.fill(wx, wy, wx + ww, wy + (int)(wh * 0.35f), 0x18FFFFFF);
        // 顶部双色线
        g.fill(wx, wy, wx + ww / 2, wy + 2, 0x90A78BFA);
        g.fill(wx + ww / 2, wy, wx + ww, wy + 2, 0x9060A5FA);
        g.drawString(mc.font, ct.getTitle().getString(), wx + pad, wy + pad, 0xFFE8E0FF);

        int sx = wx + pad, sy = wy + pad + th;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int x = sx + c * ss, y = sy + r * ss;
                ItemStack stack = menu.getSlot(r * cols + c).getItem();
                int bg = stack.isEmpty() ? 0x12FFFFFF : (isItemUseful(stack) ? 0x2860A5FA : 0x28FA6060);
                g.fill(x, y, x + ss - 1, y + ss - 1, bg);
                g.fill(x, y, x + ss - 1, y + 1, 0x18FFFFFF);
                if (!stack.isEmpty()) { g.renderItem(stack, x + 1, y + 1); g.renderItemDecorations(mc.font, stack, x + 1, y + 1); }
            }
        }
        // 紫色渐变进度条
        int barY = wy + wh + 4;
        g.fill(wx, barY, wx + ww, barY + 5, 0x18FFFFFF);
        int half = (int)(ww * stats.progress * 0.5f);
        g.fill(wx, barY, wx + half, barY + 5, 0xA0A78BFA);
        g.fill(wx + half, barY, wx + (int)(ww * stats.progress), barY + 5, 0xA060A5FA);
        g.drawString(mc.font, "\u00a7d拿取: " + stats.usefulCount + " \u00a77| \u00a7f剩余: " + stats.remainingCount, wx + pad, barY + 8, 0xFFE8E0FF);
    }

    // ======================== 2D 样式: Cyberpunk ========================

    private void render2DCyberpunk(GuiGraphics g, ChestMenu menu, ContainerScreen ct,
                                   int rows, int cols, int ss, int pad, int th,
                                   int ww, int wh, int wx, int wy, ChestStats stats) {
        float t = (System.currentTimeMillis() % 2000) / 2000.0f;
        float pulse = (float) (Math.sin(t * Math.PI * 2) * 0.3 + 0.7);
        int pa = (int) (pulse * 0xFF);

        g.fill(wx, wy, wx + ww, wy + wh, 0xD0080010);
        int nc = (pa << 24) | 0x00FFFF, nm = (pa << 24) | 0xFF00FF;
        g.fill(wx - 1, wy - 1, wx + ww + 1, wy, nc);
        g.fill(wx - 1, wy + wh, wx + ww + 1, wy + wh + 1, nm);
        g.fill(wx - 1, wy, wx, wy + wh, nc);
        g.fill(wx + ww, wy, wx + ww + 1, wy + wh, nm);
        g.fill(wx, wy, wx + ww, wy + 3, (pa << 24) | 0xFF00FF);

        // 角落装饰
        int csz = 8;
        g.fill(wx - 2, wy - 2, wx + csz, wy - 1, nc);
        g.fill(wx - 2, wy - 2, wx - 1, wy + csz, nc);
        g.fill(wx + ww - csz, wy - 2, wx + ww + 2, wy - 1, nc);
        g.fill(wx + ww + 1, wy - 2, wx + ww + 2, wy + csz, nc);
        g.fill(wx - 2, wy + wh + 1, wx + csz, wy + wh + 2, nm);
        g.fill(wx - 2, wy + wh - csz, wx - 1, wy + wh + 2, nm);
        g.fill(wx + ww - csz, wy + wh + 1, wx + ww + 2, wy + wh + 2, nm);
        g.fill(wx + ww + 1, wy + wh - csz, wx + ww + 2, wy + wh + 2, nm);

        // 扫描线
        int scanY = wy + (int)(t * wh);
        g.fill(wx, scanY, wx + ww, scanY + 2, 0x4000FFFF);

        g.drawString(mc.font, ">> " + ct.getTitle().getString(), wx + pad, wy + pad, 0xFF00FFFF);

        int sx = wx + pad, sy = wy + pad + th;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int x = sx + c * ss, y = sy + r * ss;
                ItemStack stack = menu.getSlot(r * cols + c).getItem();
                if (stack.isEmpty()) {
                    int cx = x + ss / 2, cy = y + ss / 2;
                    g.fill(cx - 3, cy, cx + 3, cy + 1, 0x3000FFFF);
                    g.fill(cx, cy - 3, cx + 1, cy + 3, 0x3000FFFF);
                } else {
                    int bg = isItemUseful(stack) ? 0x3000FFDD : 0x30FF0066;
                    g.fill(x, y, x + ss - 1, y + ss - 1, bg);
                    int edge = isItemUseful(stack) ? 0x7000FFDD : 0x70FF0066;
                    g.fill(x, y, x + ss - 1, y + 1, edge);
                    g.fill(x, y + ss - 2, x + ss - 1, y + ss - 1, edge);
                    g.renderItem(stack, x + 1, y + 1);
                    g.renderItemDecorations(mc.font, stack, x + 1, y + 1);
                }
            }
        }
        int barY = wy + wh + 5;
        g.fill(wx, barY, wx + ww, barY + 5, 0x40080010);
        g.fill(wx, barY, wx + (int)(ww * stats.progress), barY + 5, 0xC000FFFF);
        g.drawString(mc.font, "\u00a7b>> Take: " + stats.usefulCount + " \u00a77| \u00a7fLeft: " + stats.remainingCount, wx + pad, barY + 8, 0xFF00FFFF);
    }

    // ======================== 2D 样式: Minimal ========================

    private void render2DMinimal(GuiGraphics g, ChestMenu menu, ContainerScreen ct,
                                 int rows, int cols, int ss, int pad, int th,
                                 int ww, int wh, int wx, int wy, ChestStats stats) {
        g.fill(wx, wy, wx + ww, wy + wh, 0x10000000);
        g.fill(wx, wy, wx + ww, wy + 1, 0x70FFFFFF);
        g.fill(wx, wy + wh - 1, wx + ww, wy + wh, 0x70FFFFFF);
        g.fill(wx, wy, wx + 1, wy + wh, 0x70FFFFFF);
        g.fill(wx + ww - 1, wy, wx + ww, wy + wh, 0x70FFFFFF);
        g.fill(wx + pad, wy + pad + th - 2, wx + ww - pad, wy + pad + th - 1, 0x40FFFFFF);
        g.drawString(mc.font, ct.getTitle().getString(), wx + pad, wy + pad, 0xB0FFFFFF);

        int sx = wx + pad, sy = wy + pad + th;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int x = sx + c * ss, y = sy + r * ss;
                ItemStack stack = menu.getSlot(r * cols + c).getItem();
                if (stack.isEmpty()) {
                    g.fill(x + ss / 2 - 1, y + ss / 2 - 1, x + ss / 2 + 1, y + ss / 2 + 1, 0x30FFFFFF);
                } else {
                    int col2d = isItemUseful(stack) ? 0x6000FF88 : 0x60FF5555;
                    g.fill(x, y + ss - 3, x + ss - 1, y + ss - 1, col2d);
                    g.renderItem(stack, x + 1, y + 1);
                    g.renderItemDecorations(mc.font, stack, x + 1, y + 1);
                }
            }
        }
        int barY = wy + wh + 3;
        g.fill(wx, barY, wx + ww, barY + 2, 0x25FFFFFF);
        g.fill(wx, barY, wx + (int)(ww * stats.progress), barY + 2, 0xB0FFFFFF);
        g.drawString(mc.font, stats.usefulCount + "/" + stats.remainingCount, wx + pad, barY + 5, 0x90FFFFFF);
    }

    // ======================== 2D 样式: Gradient ========================

    private void render2DGradient(GuiGraphics g, ChestMenu menu, ContainerScreen ct,
                                  int rows, int cols, int ss, int pad, int th,
                                  int ww, int wh, int wx, int wy, ChestStats stats) {
        // 多层阴影
        for (int i = 3; i >= 1; i--) {
            int off = 2 * i;
            g.fill(wx - off, wy - off, wx + ww + off, wy + wh + off, (8 * (4 - i)) << 24);
        }
        // 渐变背景
        g.fill(wx, wy, wx + ww, wy + (int)(wh * 0.33f), 0xC0182040);
        g.fill(wx, wy + (int)(wh * 0.33f), wx + ww, wy + (int)(wh * 0.66f), 0xC0142838);
        g.fill(wx, wy + (int)(wh * 0.66f), wx + ww, wy + wh, 0xC0103030);
        // 顶部三色线
        int w1 = (int)(ww * 0.4f), w2 = (int)(ww * 0.7f);
        g.fill(wx, wy, wx + w1, wy + 2, 0xA0FF6B6B);
        g.fill(wx + w1, wy, wx + w2, wy + 2, 0xA0FECA57);
        g.fill(wx + w2, wy, wx + ww, wy + 2, 0xA048DBFB);

        g.drawString(mc.font, ct.getTitle().getString(), wx + pad, wy + pad, 0xFFFFE0D0);

        int sx = wx + pad, sy = wy + pad + th;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int x = sx + c * ss, y = sy + r * ss;
                ItemStack stack = menu.getSlot(r * cols + c).getItem();
                float ratio = (float) c / (cols - 1);
                int bg;
                if (stack.isEmpty()) {
                    bg = lerpColor(0x15FF6B6B, 0x1548DBFB, ratio);
                } else if (isItemUseful(stack)) {
                    bg = lerpColor(0x40FF6B6B, 0x4048DBFB, ratio);
                } else {
                    bg = 0x30808080;
                }
                g.fill(x, y, x + ss - 1, y + ss - 1, bg);
                g.fill(x, y, x + ss - 1, y + 1, 0x18FFFFFF);
                if (!stack.isEmpty()) { g.renderItem(stack, x + 1, y + 1); g.renderItemDecorations(mc.font, stack, x + 1, y + 1); }
            }
        }
        // 三色进度条
        int barY = wy + wh + 4;
        g.fill(wx, barY, wx + ww, barY + 5, 0x40000000);
        float p = stats.progress;
        if (p > 0) {
            g.fill(wx, barY, wx + (int)(ww * p * 0.33f), barY + 5, 0xA0FF6B6B);
            g.fill(wx + (int)(ww * p * 0.33f), barY, wx + (int)(ww * p * 0.66f), barY + 5, 0xA0FECA57);
            g.fill(wx + (int)(ww * p * 0.66f), barY, wx + (int)(ww * p), barY + 5, 0xA048DBFB);
        }
        g.drawString(mc.font, "\u00a7c拿取: " + stats.usefulCount + " \u00a77| \u00a7f剩余: " + stats.remainingCount + " \u00a77| \u00a7b总计: " + stats.totalSlots, wx + pad, barY + 8, 0xFFFFE0D0);
    }

    // ======================== 工具方法 ========================

    private static int lerpColor(int c1, int c2, float t) {
        int a1 = (c1 >> 24) & 0xFF, r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >> 24) & 0xFF, r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int)(a1 + (a2 - a1) * t);
        int r = (int)(r1 + (r2 - r1) * t);
        int g = (int)(g1 + (g2 - g1) * t);
        int b = (int)(b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static void fillWorldQuad(Matrix4f matrix, float x1, float y1, float x2, float y2, int color) {
        float a = (color >> 24 & 0xFF) / 255.0f;
        float r = (color >> 16 & 0xFF) / 255.0f;
        float g = (color >> 8 & 0xFF) / 255.0f;
        float b = (color & 0xFF) / 255.0f;
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buf.vertex(matrix, x1, y1, 0).color(r, g, b, a).endVertex();
        buf.vertex(matrix, x1, y2, 0).color(r, g, b, a).endVertex();
        buf.vertex(matrix, x2, y2, 0).color(r, g, b, a).endVertex();
        buf.vertex(matrix, x2, y1, 0).color(r, g, b, a).endVertex();
        Tesselator.getInstance().end();
    }

    private void drawBlurredBackground(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0x60000000);
        g.fill(x, y, x + w, y + h, 0xB0101020);
        g.fill(x, y, x + w, y + 1, 0x60FFFFFF);
        g.fill(x, y, x + 1, y + h, 0x40FFFFFF);
        g.fill(x, y + h - 1, x + w, y + h, 0x60000000);
        g.fill(x + w - 1, y, x + w, y + h, 0x60000000);
    }

    public boolean shouldHideChestGui() { return this.isEnabled() && hideGui.getCurrentValue(); }
    public boolean isHideGuiEnabled() { return hideGui.getCurrentValue(); }

    private boolean isBestItemInChest(ChestMenu menu, ItemStack stack) {
        if (!InventoryUtils.isGodItem(stack) && !InventoryUtils.isSharpnessAxe(stack)) {
            for (int i = 0; i < menu.getRowCount() * 9; i++) {
                ItemStack cs = menu.getSlot(i).getItem();
                if (stack.getItem() instanceof ArmorItem item && cs.getItem() instanceof ArmorItem ci) {
                    if (item.getEquipmentSlot() == ci.getEquipmentSlot() && InventoryUtils.getProtection(cs) > InventoryUtils.getProtection(stack)) return false;
                } else if (stack.getItem() instanceof SwordItem && cs.getItem() instanceof SwordItem) {
                    if (InventoryUtils.getSwordDamage(cs) > InventoryUtils.getSwordDamage(stack)) return false;
                } else if (stack.getItem() instanceof PickaxeItem && cs.getItem() instanceof PickaxeItem) {
                    if (InventoryUtils.getToolScore(cs) > InventoryUtils.getToolScore(stack)) return false;
                } else if (stack.getItem() instanceof AxeItem && cs.getItem() instanceof AxeItem) {
                    if (InventoryUtils.getToolScore(cs) > InventoryUtils.getToolScore(stack)) return false;
                } else if (stack.getItem() instanceof ShovelItem && cs.getItem() instanceof ShovelItem && InventoryUtils.getToolScore(cs) > InventoryUtils.getToolScore(stack)) {
                    return false;
                }
            }
            return true;
        }
        return true;
    }

    private boolean isChestEmpty(ChestMenu menu) {
        for (int i = 0; i < menu.getRowCount() * 9; i++) {
            ItemStack item = menu.getSlot(i).getItem();
            if (!item.isEmpty() && isItemUseful(item) && this.isBestItemInChest(menu, item)) return false;
        }
        return true;
    }
}
