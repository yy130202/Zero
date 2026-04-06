package com.heypixel.heypixelmod.obsoverlay.modules.impl.move;

import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.*;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.utils.InventoryUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.MathUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.MoveUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.NetworkUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.RenderUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.rotation.RayCastUtil;
import com.heypixel.heypixelmod.obsoverlay.utils.rotation.Rotation;
import com.heypixel.heypixelmod.obsoverlay.utils.rotation.RotationManager;
import com.heypixel.heypixelmod.obsoverlay.utils.rotation.RotationUtils;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.protocol.game.*;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

@ModuleInfo(name = "Scaffold",
        cnName = "自动搭路",
        description = "Automatically places blocks under you",
        category = Category.MOVEMENT
)
public class Scaffold extends Module {

    public static final List<Block> blacklistedBlocks = Arrays.asList(
            Blocks.AIR,
            Blocks.WATER,
            Blocks.LAVA,
            Blocks.ENCHANTING_TABLE,
            Blocks.GLASS_PANE,
            Blocks.GLASS_PANE,
            Blocks.IRON_BARS,
            Blocks.SNOW,
            Blocks.COAL_ORE,
            Blocks.DIAMOND_ORE,
            Blocks.EMERALD_ORE,
            Blocks.CHEST,
            Blocks.TRAPPED_CHEST,
            Blocks.TORCH,
            Blocks.ANVIL,
            Blocks.TRAPPED_CHEST,
            Blocks.NOTE_BLOCK,
            Blocks.JUKEBOX,
            Blocks.TNT,
            Blocks.GOLD_ORE,
            Blocks.IRON_ORE,
            Blocks.LAPIS_ORE,
            Blocks.STONE_PRESSURE_PLATE,
            Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE,
            Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE,
            Blocks.STONE_BUTTON,
            Blocks.LEVER,
            Blocks.TALL_GRASS,
            Blocks.TRIPWIRE,
            Blocks.TRIPWIRE_HOOK,
            Blocks.RAIL,
            Blocks.CORNFLOWER,
            Blocks.RED_MUSHROOM,
            Blocks.BROWN_MUSHROOM,
            Blocks.VINE,
            Blocks.SUNFLOWER,
            Blocks.LADDER,
            Blocks.FURNACE,
            Blocks.SAND,
            Blocks.CACTUS,
            Blocks.DISPENSER,
            Blocks.DROPPER,
            Blocks.CRAFTING_TABLE,
            Blocks.COBWEB,
            Blocks.PUMPKIN,
            Blocks.COBBLESTONE_WALL,
            Blocks.OAK_FENCE,
            Blocks.REDSTONE_TORCH,
            Blocks.FLOWER_POT
    );

    BooleanValue telly = ValueBuilder.create(this, "Telly").setDefaultBooleanValue(true).build().getBooleanValue();
    BooleanValue fast = ValueBuilder.create(this, "Fast").setDefaultBooleanValue(false)
            .setVisibility(() -> !telly.getCurrentValue())
            .build()
            .getBooleanValue();
    BooleanValue fast2 = ValueBuilder.create(this, "Fast2").setDefaultBooleanValue(false)
            .setVisibility(() -> !telly.getCurrentValue() && !fast.getCurrentValue())
            .setVisibility(() -> !telly.getCurrentValue())
            .build()
            .getBooleanValue();
    BooleanValue fast3 = ValueBuilder.create(this, "Fast3").setDefaultBooleanValue(false).setVisibility(() -> !telly.getCurrentValue() && !fast.getCurrentValue() && !fast2.getCurrentValue())
            .build()
            .getBooleanValue();
    BooleanValue snap = ValueBuilder.create(this, "Snap").setDefaultBooleanValue(false)
            .setVisibility(() -> !telly.getCurrentValue() && !fast.getCurrentValue() && !fast2.getCurrentValue() && !fast3.getCurrentValue())
            .build()
            .getBooleanValue();

    FloatValue rotateSpeed = ValueBuilder.create(this, "Rotation Speed")
            .setDefaultFloatValue(180.0F)
            .setFloatStep(1.0F)
            .setMinFloatValue(1.0F)
            .setMaxFloatValue(180.0F)
            .build()
            .getFloatValue();
    FloatValue rotateBackSpeed = ValueBuilder.create(this, "Rotation Back Speed")
            .setDefaultFloatValue(180.0F)
            .setFloatStep(1.0F)
            .setMinFloatValue(1.0F)
            .setMaxFloatValue(180.0F)
            .setVisibility(() -> telly.getCurrentValue() || fast.getCurrentValue() || fast2.getCurrentValue() || fast3.getCurrentValue())
            .build()
            .getFloatValue();
    FloatValue tellyTick = ValueBuilder.create(this, "Telly Ticks")
            .setDefaultFloatValue(1.0F)
            .setFloatStep(1.0F)
            .setMinFloatValue(0.0F)
            .setMaxFloatValue(6.0F)
            .setVisibility(telly::getCurrentValue)
            .build()
            .getFloatValue();
    BooleanValue safeWalk = ValueBuilder.create(this, "SafeWalk").setDefaultBooleanValue(true)
            .setVisibility(() -> !telly.getCurrentValue() && !fast.getCurrentValue())
            .build()
            .getBooleanValue();
    BooleanValue esp = ValueBuilder.create(this, "ESP").setDefaultBooleanValue(true).build().getBooleanValue();
    BooleanValue blockCounter = ValueBuilder.create(this, "Block Counter").setDefaultBooleanValue(true).build().getBooleanValue();

    // ===== Auto Stuck 设置 =====
    BooleanValue autoStuck = ValueBuilder.create(this, "Auto Stuck").setDefaultBooleanValue(true).build().getBooleanValue();
    FloatValue stuckThreshold = ValueBuilder.create(this, "Stuck Threshold")
            .setDefaultFloatValue(20.0F)
            .setFloatStep(1.0F)
            .setMinFloatValue(5.0F)
            .setMaxFloatValue(60.0F)
            .setVisibility(autoStuck::getCurrentValue)
            .build()
            .getFloatValue();
    FloatValue stuckDropInterval = ValueBuilder.create(this, "Drop Interval")
            .setDefaultFloatValue(8.0F)
            .setFloatStep(1.0F)
            .setMinFloatValue(2.0F)
            .setMaxFloatValue(30.0F)
            .setVisibility(autoStuck::getCurrentValue)
            .build()
            .getFloatValue();
    FloatValue stuckDropDuration = ValueBuilder.create(this, "Drop Duration")
            .setDefaultFloatValue(2.0F)
            .setFloatStep(1.0F)
            .setMinFloatValue(1.0F)
            .setMaxFloatValue(10.0F)
            .setVisibility(autoStuck::getCurrentValue)
            .build()
            .getFloatValue();

    private int airTick;
    private int yLevel;
    private BlockPos blockPos;
    private Direction enumFacing;
    private int oldSlot = -1;

    // Fast模式相关
    private float fastPitchProgress = 0.0F;
    private boolean fastRotatingDown = false;

    // 卡空相关
    private boolean stuckActive = false;
    private boolean stuckDropping = false;  // 是否处于下落阶段
    private int stuckCycleTicks = 0;        // 当前卡空/下落周期内的tick计数
    private int stuckDropTicks = 0;         // 下落阶段的tick计数
    private int stuckTotalTicks = 0;        // stuck总持续tick数（用于安全上限）
    private int offGroundTicks = 0;
    private int noPlaceTicks = 0;           // 未成功放置方块的tick计数
    private boolean lastPlaceSuccess = false; // 上一次place()是否成功
    private final Queue<ServerboundPongPacket> stuckPackets = new ConcurrentLinkedQueue<>();
    private static final int STUCK_ABSOLUTE_MAX_TICKS = 200; // 安全上限，防止永久卡住

    public static Vec3 getVec3(BlockPos pos, Direction face) {
        double x = (double) pos.getX() + 0.5;
        double y = (double) pos.getY() + 0.5;
        double z = (double) pos.getZ() + 0.5;
        if (face != Direction.UP && face != Direction.DOWN) {
            y += 0.08;
        } else {
            x += MathUtils.getRandomDoubleInRange(0.3, -0.3);
            z += MathUtils.getRandomDoubleInRange(0.3, -0.3);
        }
        if (face == Direction.WEST || face == Direction.EAST) {
            z += MathUtils.getRandomDoubleInRange(0.3, -0.3);
        }
        if (face == Direction.SOUTH || face == Direction.NORTH) {
            x += MathUtils.getRandomDoubleInRange(0.3, -0.3);
        }
        return new Vec3(x, y, z);
    }

    public static boolean isValidStack(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof BlockItem) || stack.getCount() <= 1) {
            return false;
        } else if (!InventoryUtils.isItemValid(stack)) {
            return false;
        } else {
            String string = stack.getDisplayName().getString();
            if (string.contains("Click") || string.contains("点击")) {
                return false;
            } else if (stack.getItem() instanceof ItemNameBlockItem) {
                return false;
            } else {
                Block block = ((BlockItem) stack.getItem()).getBlock();
                if (block instanceof FlowerBlock) {
                    return false;
                } else if (block instanceof BushBlock) {
                    return false;
                } else if (block instanceof FungusBlock) {
                    return false;
                } else if (block instanceof CropBlock) {
                    return false;
                } else {
                    return !(block instanceof SlabBlock) && !blacklistedBlocks.contains(block);
                }
            }
        }
    }

    private int getBlockCount() {
        if (mc.player == null) return 0;
        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (isValidStack(stack)) count += stack.getCount();
        }
        return count;
    }

    private boolean isAboveVoid() {
        if (mc.player == null || mc.level == null) return false;
        int playerX = Mth.floor(mc.player.getX());
        int playerZ = Mth.floor(mc.player.getZ());
        int playerY = Mth.floor(mc.player.getY());
        for (int y = playerY - 1; y >= mc.level.getMinBuildHeight(); y--) {
            if (!mc.level.getBlockState(new BlockPos(playerX, y, playerZ)).isAir()) return false;
        }
        return true;
    }

    private void activateStuck() {
        if (stuckActive) return;
        stuckActive = true;
        stuckDropping = false;
        stuckCycleTicks = 0;
        stuckDropTicks = 0;
        stuckTotalTicks = 0;
        stuckPackets.clear();
    }

    private void deactivateStuck() {
        if (!stuckActive) return;
        // 发送无效坐标让服务端纠正位置
        NetworkUtils.sendPacketNoEvent(new ServerboundMovePlayerPacket.Pos(
                mc.player.getX() + 1337.0,
                mc.player.getY(),
                mc.player.getZ() + 1337.0,
                mc.player.onGround()
        ));
        // 释放所有缓存的pong包
        while (!stuckPackets.isEmpty()) {
            NetworkUtils.sendPacketNoEvent(stuckPackets.poll());
        }
        stuckActive = false;
        stuckDropping = false;
        stuckCycleTicks = 0;
        stuckDropTicks = 0;
        stuckTotalTicks = 0;
    }

    private boolean hasBlockDirectlyBelow() {
        if (mc.player == null || mc.level == null) return false;
        BlockPos below = new BlockPos(Mth.floor(mc.player.getX()), Mth.floor(mc.player.getY()) - 1, Mth.floor(mc.player.getZ()));
        return isSolidAndNonInteractive(mc.level.getBlockState(below), mc.level, below);
    }

    @EventTarget
    public void onPreTick(EventRunTicks event) {
        if (mc.player == null || mc.level == null || event.type() != EventType.PRE) return;

        // 选择方块
        int slotID = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (isValidStack(stack)) {
                slotID = i;
                break;
            }
        }
        if (slotID != -1 && mc.player.getInventory().selected != slotID) {
            mc.player.getInventory().selected = slotID;
        }
        if (mc.player.onGround()) yLevel = (int) Math.floor(mc.player.getY()) - 1;

        // offGroundTicks 计数
        if (mc.player.onGround()) {
            offGroundTicks = 0;
            noPlaceTicks = 0; // 落地重置
        } else {
            offGroundTicks++;
        }

        // 重置放置标记
        lastPlaceSuccess = false;

        getBlockInfo();

        // ===== Auto Stuck 逻辑 =====
        if (autoStuck.getCurrentValue()) {

            // 未放置方块计数（仅在空中时计数）
            if (!mc.player.onGround() && !stuckActive) {
                noPlaceTicks++;
            }

            // 触发条件：模块开启后超过阈值tick未成功放置方块，且在空中
            if (!stuckActive && !mc.player.onGround()
                    && noPlaceTicks >= (int) stuckThreshold.getCurrentValue()) {
                activateStuck();
            }

            // Stuck 激活状态处理
            if (stuckActive) {
                stuckTotalTicks++;

                // 安全上限：防止永久卡住
                if (stuckTotalTicks >= STUCK_ABSOLUTE_MAX_TICKS) {
                    deactivateStuck();
                    noPlaceTicks = 0;
                    return;
                }

                if (!stuckDropping) {
                    // ===== 卡空阶段：冻结玩家，尝试放置方块 =====
                    mc.player.setDeltaMovement(0.0, 0.0, 0.0);
                    stuckCycleTicks++;

                    // 尝试放置方块
                    Rotation rotation = getRotation(blockPos, enumFacing);
                    RotationManager.setRotations(rotation, rotateSpeed.getCurrentValue());
                    place();

                    // 放置成功或脚下有方块 → 退出stuck
                    if (lastPlaceSuccess || hasBlockDirectlyBelow()) {
                        deactivateStuck();
                        noPlaceTicks = 0;
                        return;
                    }

                    // 到达下落间隔 → 进入下落阶段
                    if (stuckCycleTicks >= (int) stuckDropInterval.getCurrentValue()) {
                        stuckDropping = true;
                        stuckDropTicks = 0;
                        // 释放缓存的包，让玩家开始下落
                        NetworkUtils.sendPacketNoEvent(new ServerboundMovePlayerPacket.Pos(
                                mc.player.getX() + 1337.0,
                                mc.player.getY(),
                                mc.player.getZ() + 1337.0,
                                mc.player.onGround()
                        ));
                        while (!stuckPackets.isEmpty()) {
                            NetworkUtils.sendPacketNoEvent(stuckPackets.poll());
                        }
                    }
                } else {
                    // ===== 下落阶段：让玩家自由下落一小段 =====
                    stuckDropTicks++;

                    // 下落期间也尝试刷新方块信息和放置
                    getBlockInfo();
                    Rotation rotation = getRotation(blockPos, enumFacing);
                    RotationManager.setRotations(rotation, rotateSpeed.getCurrentValue());
                    place();

                    // 如果下落期间放置成功或落地 → 退出stuck
                    if (lastPlaceSuccess || hasBlockDirectlyBelow() || mc.player.onGround()) {
                        deactivateStuck();
                        noPlaceTicks = 0;
                        return;
                    }

                    // 下落时间到 → 重新进入卡空阶段
                    if (stuckDropTicks >= (int) stuckDropDuration.getCurrentValue()) {
                        stuckDropping = false;
                        stuckCycleTicks = 0;
                        stuckPackets.clear();
                    }
                }
                return; // stuck期间跳过正常scaffold逻辑
            }
        }

        // ===== 正常 Scaffold 逻辑 =====
        if (telly.getCurrentValue()) {
            if (mc.player.onGround()) {
                airTick = 0;
                blockPos = null;
                enumFacing = null;
                Rotation rotation = new Rotation(mc.player.getYRot(), mc.player.getXRot());
                RotationManager.setRotations(rotation, rotateBackSpeed.getCurrentValue());
            } else {
                if (airTick >= tellyTick.getCurrentValue()) {
                    Rotation rotation = getRotation(blockPos, enumFacing);
                    RotationManager.setRotations(rotation, rotateSpeed.getCurrentValue());
                    place();
                }
                airTick++;
            }
            this.setSuffix("Telly");
        } else if (fast.getCurrentValue()) {
            if (mc.player.onGround()) {
                airTick = 0;
                fastRotatingDown = false;
                fastPitchProgress = mc.player.getXRot();
                Rotation rotation = new Rotation(mc.player.getYRot(), mc.player.getXRot());
                RotationManager.setRotations(rotation, rotateBackSpeed.getCurrentValue());
            } else {
                airTick++;
                if (onAir() && blockPos != null) {
                    Rotation targetRotation = getRotation(blockPos, enumFacing);

                    if (!fastRotatingDown) {
                        fastRotatingDown = true;
                        fastPitchProgress = RotationManager.getRotation().getPitch();
                    }

                    float targetPitch = targetRotation.getPitch();
                    float yaw = targetRotation.getYaw();

                    float pitchDiff = targetPitch - fastPitchProgress;
                    if (Math.abs(pitchDiff) > 0.1F) {
                        float step = Math.min(rotateSpeed.getCurrentValue(), Math.abs(pitchDiff));
                        fastPitchProgress += Math.signum(pitchDiff) * step;
                    } else {
                        fastPitchProgress = targetPitch;
                    }

                    Rotation fastRotation = new Rotation(yaw, fastPitchProgress);
                    RotationManager.setRotations(fastRotation, rotateSpeed.getCurrentValue());
                    place();
                } else if (!onAir()) {
                    fastRotatingDown = false;
                }
            }
            this.setSuffix("Fast");

        } else if (fast2.getCurrentValue()) {
            mc.player.setSprinting(true);

            float moveYaw = mc.player.getYRot();

            mc.player.yBodyRot = moveYaw;
            mc.player.yBodyRotO = moveYaw;

            if (onAir() && blockPos != null) {
                Rotation targetRotation = getRotation(blockPos, enumFacing);
                float headYaw = moveYaw + 180.0F;
                Rotation fast2Rotation = new Rotation(headYaw, targetRotation.getPitch());
                RotationManager.setRotations(fast2Rotation, 360.0F);
                place();
            } else {
                Rotation rotation = new Rotation(mc.player.getYRot(), mc.player.getXRot());
                RotationManager.setRotations(rotation, rotateBackSpeed.getCurrentValue());
            }
            this.setSuffix("Fast2");
        } else if (fast3.getCurrentValue()) {
            mc.player.setSprinting(true);

            float moveYaw = mc.player.getYRot();
            mc.player.yBodyRot = moveYaw;
            mc.player.yBodyRotO = moveYaw;

            if (onAir() && blockPos != null) {
                Rotation targetRotation = getRotation(blockPos, enumFacing);
                RotationManager.setRotations(targetRotation, 360.0F);
                place();
            } else {
                RotationManager.setRotations(new Rotation(moveYaw + 180.0F, 80.0F), 360.0F);
            }
            this.setSuffix("Fast3");
        } else {
            if (blockPos == null) {
                RotationManager.setRotations(new Rotation(Mth.wrapDegrees(mc.player.getYRot() - 180), 89.64F), rotateSpeed.getCurrentValue());
            }
            if (onAir() || !snap.getCurrentValue()) {
                Rotation rotation = getRotation(blockPos, enumFacing);
                RotationManager.setRotations(rotation, rotateSpeed.getCurrentValue());
            }
            place();
            this.setSuffix(snap.getCurrentValue() ? "Snap" : "Normal");
        }

        // 正常scaffold放置成功时重置计数
        if (lastPlaceSuccess) {
            noPlaceTicks = 0;
        }
    }

    public void place() {
        if (!onAir()) return;
        boolean hasRotated = RayCastUtil.overBlock(RotationManager.getRotation(), blockPos);
        if (hasRotated) {
            InteractionResult interactionResult = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(getVec3(blockPos, enumFacing), enumFacing, blockPos, false));
            if (interactionResult == InteractionResult.SUCCESS) {
                mc.player.swing(InteractionHand.MAIN_HAND);
                lastPlaceSuccess = true;
                noPlaceTicks = 0; // 放置成功立即重置
            }
        }
    }

    @EventTarget
    public void onMoveInput(EventMoveInput event) {
        // stuck卡空阶段冻结输入，下落阶段不冻结
        if (stuckActive && !stuckDropping) {
            event.setForward(0.0F);
            event.setStrafe(0.0F);
            event.setJump(false);
            event.setSneak(false);
            return;
        }
        if (mc.player.onGround() && !mc.options.keyJump.isDown() && MoveUtils.isMoving() && (telly.getCurrentValue() || fast.getCurrentValue()))
            event.setJump(true);
        if (mc.player.onGround() && !mc.options.keyJump.isDown() && MoveUtils.isMoving() && (telly.getCurrentValue() || fast.getCurrentValue()))
            event.setJump(true);
    }

    @EventTarget(1)
    public void onPacket(EventPacket e) {
        // 只在stuck激活且非下落阶段时拦截包
        if (!stuckActive || stuckDropping) return;
        if (e.getPacket() instanceof ServerboundMovePlayerPacket) {
            e.setCancelled(true);
        } else if (e.getPacket() instanceof ServerboundPongPacket) {
            stuckPackets.offer((ServerboundPongPacket) e.getPacket());
            e.setCancelled(true);
        } else if (e.getPacket() instanceof ClientboundPlayerPositionPacket) {
            // 服务端强制传送 → 立即退出stuck
            while (!stuckPackets.isEmpty()) {
                NetworkUtils.sendPacketNoEvent(stuckPackets.poll());
            }
            stuckActive = false;
            stuckDropping = false;
            stuckCycleTicks = 0;
            stuckDropTicks = 0;
            stuckTotalTicks = 0;
        }
    }

    public int getYLevel() {
        if (!mc.options.keyJump.isDown() && MoveUtils.isMoving() && mc.player.fallDistance <= 0.25 && (telly.getCurrentValue() || fast.getCurrentValue())) {
            return yLevel;
        } else {
            return (int) Math.floor(mc.player.getY()) - 1;
        }
    }

    public void getBlockInfo() {
        Vec3 baseVec = mc.player.getEyePosition();
        BlockPos base = BlockPos.containing(baseVec.x, getYLevel(), baseVec.z);
        int baseX = base.getX();
        int baseZ = base.getZ();
        if (isSolidAndNonInteractive(mc.level.getBlockState(base), mc.level, base)) return;
        if (checkBlock(baseVec, base)) return;
        for (int d = 1; d <= 6; d++) {
            if (checkBlock(baseVec, new BlockPos(baseX, getYLevel() - d, baseZ))) return;
            for (int x = 0; x <= d; x++) {
                for (int z = 0; z <= d - x; z++) {
                    int y = d - x - z;
                    for (int rev1 = 0; rev1 <= 1; rev1++) {
                        for (int rev2 = 0; rev2 <= 1; rev2++) {
                            if (checkBlock(baseVec, new BlockPos(baseX + (rev1 == 0 ? x : -x), getYLevel() - y, baseZ + (rev2 == 0 ? z : -z))))
                                return;
                        }
                    }
                }
            }
        }
    }

    public boolean isSolidAndNonInteractive(BlockState state, Level level, BlockPos pos) {
        boolean hasCollision = !state.getCollisionShape(level, pos).isEmpty();
        boolean hasNoMenu = state.getMenuProvider(level, pos) == null;
        return hasCollision && hasNoMenu;
    }

    private boolean checkBlock(Vec3 baseVec, BlockPos pos) {
        if (!(mc.level.getBlockState(pos).getBlock() instanceof AirBlock) && !(mc.level.getBlockState(pos).getBlock() instanceof WaterlilyBlock)) {
            return false;
        }
        if (pos.getY() > getYLevel()) return false;
        Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        for (Direction dir : Direction.values()) {
            Vec3 hit = center.add(new Vec3(dir.getNormal().getX(), dir.getNormal().getY(), dir.getNormal().getZ()).scale(0.5));
            Vec3i baseBlock = pos.offset(dir.getNormal());
            BlockPos baseBlockPos = new BlockPos(baseBlock.getX(), baseBlock.getY(), baseBlock.getZ());
            if (!isSolidAndNonInteractive(mc.level.getBlockState(baseBlockPos), mc.level, baseBlockPos)) continue;
            Vec3 relevant = hit.subtract(baseVec);
            if (relevant.lengthSqr() <= 4.5 * 4.5 && relevant.dot(new Vec3(dir.getNormal().getX(), dir.getNormal().getY(), dir.getNormal().getZ())) >= 0) {
                if (dir.getOpposite() == Direction.UP && MoveUtils.isMoving() && !mc.options.keyJump.isDown())
                    continue;
                blockPos = new BlockPos(baseBlock);
                enumFacing = dir.getOpposite();
                return true;
            }
        }
        return false;
    }

    public BlockPos getIntBlockPos(double x, double y, double z) {
        return new BlockPos((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    @EventTarget
    public void onMotion(EventMotion e) {
        // stuck卡空阶段冻结运动，下落阶段不冻结
        if (stuckActive && !stuckDropping && e.getType() == EventType.PRE) {
            mc.player.setDeltaMovement(0.0, 0.0, 0.0);
            return;
        }
        if (e.getType() == EventType.PRE && safeWalk.getCurrentValue() && !telly.getCurrentValue() && !fast.getCurrentValue()) {
            mc.options.keyShift.setDown(mc.player.onGround() && SafeWalk.isOnBlockEdge(0.3F));
        }
    }

    @EventTarget
    public void onRender(EventRender event) {
        if (blockPos != null && esp.getCurrentValue()) {
            PoseStack stack = event.getPMatrixStack();
            stack.pushPose();
            Vec3 cameraPos = RenderUtils.getCameraPos();
            stack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.setShader(GameRenderer::getPositionShader);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.4F);
            AABB box = new AABB(blockPos);
            RenderUtils.drawSolidBox(box, stack);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
            stack.popPose();
        }
        if (blockCounter.getCurrentValue() && mc.player != null) {
            renderBlockCounter();
        }
    }

    private void renderBlockCounter() {
        int count = getBlockCount();
        String text = count + " blocks";
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        int textWidth = mc.font.width(text);
        int padX = 10, padY = 6;
        int boxWidth = textWidth + padX * 2;
        int boxHeight = mc.font.lineHeight + padY * 2;
        int x = (screenWidth - boxWidth) / 2;
        int y = screenHeight / 2 + 30;
        int accent = count > 64 ? 0xFF4ADE80 : count > 16 ? 0xFFFBBF24 : 0xFFEF4444;

        GuiGraphics gui = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        gui.fill(x, y, x + boxWidth, y + boxHeight, 0xAA1E1E2E);
        gui.fill(x, y, x + boxWidth, y + 2, accent);
        gui.fill(x, y, x + 2, y + boxHeight, accent);

        if (stuckActive) {
            String stuckState = stuckDropping ? "DROPPING" : "STUCK";
            int stuckColor = stuckDropping ? 0xFFFFA500 : 0xFFFF6B6B;
            String stuckText = stuckState + " [" + stuckTotalTicks + "t]";
            int stuckWidth = mc.font.width(stuckText);
            gui.fill(x, y + boxHeight, x + boxWidth, y + boxHeight + mc.font.lineHeight + 4, 0xAA2E1E1E);
            gui.drawString(mc.font, stuckText, x + (boxWidth - stuckWidth) / 2, y + boxHeight + 2, stuckColor, true);
        }

        gui.drawString(mc.font, text, x + padX, y + padY, 0xFFFFFFFF, true);
        ItemStack held = mc.player.getMainHandItem();
        if (held.getItem() instanceof BlockItem && isValidStack(held)) {
            gui.renderItem(held, x - 18, y + (boxHeight - 16) / 2);
        }
        gui.flush();
    }

    @Override
    public void onEnable() {
        if (mc.player != null) oldSlot = mc.player.getInventory().selected;
        airTick = 0;
        blockPos = null;
        enumFacing = null;
        stuckActive = false;
        stuckDropping = false;
        stuckCycleTicks = 0;
        stuckDropTicks = 0;
        stuckTotalTicks = 0;
        offGroundTicks = 0;
        noPlaceTicks = 0;
        lastPlaceSuccess = false;
        stuckPackets.clear();
        fastRotatingDown = false;
        fastPitchProgress = 0.0F;
    }

    @Override
    public void onDisable() {
        if (stuckActive) deactivateStuck();
        boolean isHoldingShift = InputConstants.isKeyDown(mc.getWindow().getWindow(), mc.options.keyShift.getKey().getValue());
        mc.options.keyShift.setDown(isHoldingShift);
        if (mc.player != null && oldSlot != -1) {
            mc.player.getInventory().selected = oldSlot;
        }
        fastRotatingDown = false;
        noPlaceTicks = 0;
        lastPlaceSuccess = false;
    }

    public Rotation getRotation(BlockPos pos, Direction direction) {
        Rotation rotations = onAir() ? RotationUtils.calculate(pos, direction) : RotationUtils.calculate(pos.getCenter());
        Rotation reverseYaw = new Rotation(Mth.wrapDegrees(mc.player.getYRot() - 180), rotations.getPitch());
        boolean hasRotated = RayCastUtil.overBlock(reverseYaw, pos);
        if (hasRotated) return reverseYaw;
        else return rotations;
    }

    private boolean onAir() {
        Vec3 baseVec = mc.player.getEyePosition();
        BlockPos base = BlockPos.containing(baseVec.x, getYLevel(), baseVec.z);
        return mc.level.getBlockState(base).getBlock() instanceof AirBlock || mc.level.getBlockState(base).getBlock() instanceof WaterlilyBlock;
    }
}