package com.heypixel.heypixelmod.obsoverlay.modules.impl.misc;

import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventMotion;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.move.Scaffold;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

@ModuleInfo(name = "BlockIn",
        cnName = "自围",
        description = "Surrounds yourself with blocks to safely break enemy beds",
        category = Category.MISC
)
public class BlockIn extends Module {

    private final FloatValue placeDelay = ValueBuilder.create(this, "Place Delay (Ticks)")
            .setDefaultFloatValue(1.0F)
            .setFloatStep(1.0F)
            .setMinFloatValue(0.0F)
            .setMaxFloatValue(10.0F)
            .build()
            .getFloatValue();

    private final FloatValue blocksPerTick = ValueBuilder.create(this, "Blocks/Tick")
            .setDefaultFloatValue(1.0F)
            .setFloatStep(1.0F)
            .setMinFloatValue(1.0F)
            .setMaxFloatValue(4.0F)
            .build()
            .getFloatValue();

    private final BooleanValue topLayer = ValueBuilder.create(this, "Top")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    private final BooleanValue diagonalOption = ValueBuilder.create(this, "Diagonal")
            .setDefaultBooleanValue(false)
            .build()
            .getBooleanValue();

    private final BooleanValue centerPlayer = ValueBuilder.create(this, "Center Player")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    private final BooleanValue autoDisable = ValueBuilder.create(this, "Auto Disable")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    private double startX, startY, startZ;
    private final List<BlockPos> placeQueue = new ArrayList<>();
    private int currentIndex = 0;
    private int tickCounter = 0;
    private boolean shouldPlace = false;
    private boolean centered = false;
    private int centerTicks = 0;

    // 保存真实视角用于恢复
    private float realYaw, realPitch;
    private float realHeadYaw;
    private float realYawOld, realPitchOld;
    private float realHeadYawOld;
    private float realBodyYaw, realBodyYawOld;

    @Override
    public void onEnable() {
        super.onEnable();
        if (mc.player == null || mc.level == null) {
            this.toggle();
            return;
        }

        currentIndex = 0;
        tickCounter = 0;
        shouldPlace = false;
        centered = !centerPlayer.getCurrentValue();
        centerTicks = 0;

        if (centerPlayer.getCurrentValue()) {
            BlockPos pos = mc.player.blockPosition();
            mc.player.setPos(pos.getX() + 0.5, mc.player.getY(), pos.getZ() + 0.5);
        }

        startX = mc.player.getX();
        startY = mc.player.getY();
        startZ = mc.player.getZ();

        buildPlaceQueue();

        if (placeQueue.isEmpty()) {
            if (autoDisable.getCurrentValue()) this.toggle();
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();
        placeQueue.clear();
        shouldPlace = false;
    }

    private void buildPlaceQueue() {
        placeQueue.clear();
        BlockPos base = mc.player.blockPosition();

        int[][] cardinal = {
                {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}
        };
        int[][] diag = {
                {-1, 0, -1}, {1, 0, -1}, {-1, 0, 1}, {1, 0, 1}
        };

        boolean useDiag = diagonalOption.getCurrentValue();

        // 脚下支撑层 (y-1)
        for (int[] off : cardinal) addIfNeeded(base.offset(off[0], -1, off[2]));
        if (useDiag) for (int[] off : diag) addIfNeeded(base.offset(off[0], -1, off[2]));

        // 脚部层 (y+0)
        for (int[] off : cardinal) addIfNeeded(base.offset(off[0], 0, off[2]));
        if (useDiag) for (int[] off : diag) addIfNeeded(base.offset(off[0], 0, off[2]));

        // 头部层 (y+1)
        for (int[] off : cardinal) addIfNeeded(base.offset(off[0], 1, off[2]));
        if (useDiag) for (int[] off : diag) addIfNeeded(base.offset(off[0], 1, off[2]));

        // 封顶 (y+2)
        if (topLayer.getCurrentValue()) addIfNeeded(base.offset(0, 2, 0));
    }

    private void addIfNeeded(BlockPos pos) {
        if (mc.level.getBlockState(pos).canBeReplaced()) {
            placeQueue.add(pos);
        }
    }

    @EventTarget(1)
    public void onMotion(EventMotion e) {
        if (mc.player == null || mc.level == null) return;

        if (!centered) {
            centerTicks++;
            if (centerTicks > 3) centered = true;
            mc.player.input.leftImpulse = 0;
            mc.player.input.forwardImpulse = 0;
            mc.player.input.jumping = false;
            return;
        }

        // 检测移动
        double dx = mc.player.getX() - startX;
        double dy = mc.player.getY() - startY;
        double dz = mc.player.getZ() - startZ;
        if (dx * dx + dy * dy + dz * dz > 0.2) {
            this.toggle();
            return;
        }

        // 阻止移动
        mc.player.input.leftImpulse = 0;
        mc.player.input.forwardImpulse = 0;
        mc.player.input.jumping = false;
        mc.player.setDeltaMovement(0, mc.player.getDeltaMovement().y, 0);

        if (e.getType() == EventType.PRE) {
            tickCounter++;
            if (tickCounter < (int) placeDelay.getCurrentValue()) return;

            skipPlaced();

            if (currentIndex >= placeQueue.size()) {
                rebuildIfNeeded();
                if (currentIndex >= placeQueue.size()) {
                    if (autoDisable.getCurrentValue()) this.toggle();
                    return;
                }
            }

            if (findBlockSlot() == -1) {
                this.toggle();
                return;
            }

            BlockPos target = placeQueue.get(currentIndex);
            PlaceInfo info = findPlaceInfo(target);
            if (info == null) {
                currentIndex++;
                return;
            }

            // 保存真实视角（所有相关字段）
            saveRealRotation();

            // 计算放方块需要的旋转
            float[] rot = calcRotations(info.hitVec);

            // 同时设置服务端和客户端旋转 — 保持同步
            e.setYaw(rot[0]);
            e.setPitch(rot[1]);
            applyClientRotation(rot[0], rot[1]);

            shouldPlace = true;

        } else if (e.getType() == EventType.POST) {
            if (shouldPlace) {
                shouldPlace = false;

                int blocksPlaced = 0;
                int maxBlocks = (int) blocksPerTick.getCurrentValue();

                while (blocksPlaced < maxBlocks && currentIndex < placeQueue.size()) {
                    skipPlaced();
                    if (currentIndex >= placeQueue.size()) break;

                    BlockPos target = placeQueue.get(currentIndex);
                    if (!mc.level.getBlockState(target).canBeReplaced()) {
                        currentIndex++;
                        continue;
                    }

                    int blockSlot = findBlockSlot();
                    if (blockSlot == -1) {
                        restoreRealRotation();
                        this.toggle();
                        return;
                    }

                    PlaceInfo info = findPlaceInfo(target);
                    if (info == null) {
                        currentIndex++;
                        continue;
                    }

                    // 如果不是第一个方块，需要更新旋转
                    if (blocksPlaced > 0) {
                        float[] rot = calcRotations(info.hitVec);
                        mc.player.setYRot(rot[0]);
                        mc.player.setXRot(rot[1]);
                        mc.player.yHeadRot = rot[0];
                    }

                    int oldSlot = mc.player.getInventory().selected;
                    mc.player.getInventory().selected = blockSlot;

                    BlockHitResult hitResult = new BlockHitResult(
                            info.hitVec, info.face, info.neighbor, false
                    );
                    mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hitResult);
                    mc.player.swing(InteractionHand.MAIN_HAND);

                    mc.player.getInventory().selected = oldSlot;
                    currentIndex++;
                    blocksPlaced++;
                }

                // 放完后立刻恢复真实视角
                restoreRealRotation();
                tickCounter = 0;

                if (currentIndex >= placeQueue.size()) {
                    rebuildIfNeeded();
                }
            }
        }
    }

    /**
     * 保存客户端所有旋转相关字段
     */
    private void saveRealRotation() {
        realYaw = mc.player.getYRot();
        realPitch = mc.player.getXRot();
        realYawOld = mc.player.yRotO;
        realPitchOld = mc.player.xRotO;
        realHeadYaw = mc.player.yHeadRot;
        realHeadYawOld = mc.player.yHeadRotO;
        realBodyYaw = mc.player.yBodyRot;
        realBodyYawOld = mc.player.yBodyRotO;
    }

    /**
     * 同时设置客户端旋转（让客户端和服务端一致）
     */
    private void applyClientRotation(float yaw, float pitch) {
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yRotO = yaw;
        mc.player.xRotO = pitch;
        mc.player.yHeadRot = yaw;
        mc.player.yHeadRotO = yaw;
        mc.player.yBodyRot = yaw;
        mc.player.yBodyRotO = yaw;
    }

    /**
     * 恢复客户端真实视角
     */
    private void restoreRealRotation() {
        mc.player.setYRot(realYaw);
        mc.player.setXRot(realPitch);
        mc.player.yRotO = realYawOld;
        mc.player.xRotO = realPitchOld;
        mc.player.yHeadRot = realHeadYaw;
        mc.player.yHeadRotO = realHeadYawOld;
        mc.player.yBodyRot = realBodyYaw;
        mc.player.yBodyRotO = realBodyYawOld;
    }

    private void skipPlaced() {
        while (currentIndex < placeQueue.size()
                && !mc.level.getBlockState(placeQueue.get(currentIndex)).canBeReplaced()) {
            currentIndex++;
        }
    }

    private void rebuildIfNeeded() {
        BlockPos base = mc.player.blockPosition();
        boolean hasGap = false;

        int[][] cardinal = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
        int[][] diag = {{-1, 0, -1}, {1, 0, -1}, {-1, 0, 1}, {1, 0, 1}};
        boolean useDiag = diagonalOption.getCurrentValue();

        for (int y = 0; y <= 1; y++) {
            for (int[] off : cardinal) {
                if (mc.level.getBlockState(base.offset(off[0], y, off[2])).canBeReplaced()) {
                    hasGap = true;
                    break;
                }
            }
            if (hasGap) break;
            if (useDiag) {
                for (int[] off : diag) {
                    if (mc.level.getBlockState(base.offset(off[0], y, off[2])).canBeReplaced()) {
                        hasGap = true;
                        break;
                    }
                }
                if (hasGap) break;
            }
        }
        if (!hasGap && topLayer.getCurrentValue()) {
            hasGap = mc.level.getBlockState(base.offset(0, 2, 0)).canBeReplaced();
        }

        if (hasGap) {
            currentIndex = 0;
            buildPlaceQueue();
        } else if (autoDisable.getCurrentValue()) {
            this.toggle();
        }
    }

    private record PlaceInfo(BlockPos neighbor, Direction face, Vec3 hitVec) {}

    private PlaceInfo findPlaceInfo(BlockPos target) {
        BlockPos playerFeet = mc.player.blockPosition();
        BlockPos playerHead = playerFeet.above();

        Direction[] priority = {
                Direction.DOWN, Direction.NORTH, Direction.SOUTH,
                Direction.WEST, Direction.EAST, Direction.UP
        };

        for (Direction dir : priority) {
            BlockPos neighbor = target.relative(dir);

            if (neighbor.equals(playerFeet) || neighbor.equals(playerHead)) continue;

            if (!mc.level.getBlockState(neighbor).canBeReplaced()
                    && !mc.level.getBlockState(neighbor).liquid()
                    && mc.level.getBlockState(neighbor).isSolid()) {
                Direction placeFace = dir.getOpposite();
                Vec3 hitVec = Vec3.atCenterOf(neighbor)
                        .add(placeFace.getStepX() * 0.5,
                                placeFace.getStepY() * 0.5,
                                placeFace.getStepZ() * 0.5);
                return new PlaceInfo(neighbor, placeFace, hitVec);
            }
        }
        return null;
    }

    private float[] calcRotations(Vec3 target) {
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        double dx = target.x - eyePos.x;
        double dy = target.y - eyePos.y;
        double dz = target.z - eyePos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
        float pitch = (float) -(Math.atan2(dy, dist) * 180.0 / Math.PI);
        return new float[]{yaw, pitch};
    }

    private int findBlockSlot() {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (!stack.isEmpty()
                    && stack.getItem() instanceof BlockItem
                    && Scaffold.isValidStack(stack)) {
                return i;
            }
        }
        return -1;
    }
}
