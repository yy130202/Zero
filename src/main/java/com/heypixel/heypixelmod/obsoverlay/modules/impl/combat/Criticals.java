package com.heypixel.heypixelmod.obsoverlay.modules.impl.combat;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventMotion;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventMoveInput;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventPacket;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRunTicks;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.utils.NetworkUtils;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.ModeValue;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Criticals 模块 - 暴击辅助
 */
@ModuleInfo(
        name = "Criticals",
        cnName = "暴击辅助",
        description = "Force critical hits on attack",
        category = Category.COMBAT
)
public class Criticals extends Module {

    // =============== 设置项 ===============

    ModeValue mode = ValueBuilder.create(this, "Mode")
            .setModes("Packet", "Jump", "Stuck")
            .setDefaultModeIndex(0)
            .build()
            .getModeValue();

    FloatValue criticalRange = ValueBuilder.create(this, "Critical Range")
            .setDefaultFloatValue(3.0f)
            .setMinFloatValue(0.1f)
            .setMaxFloatValue(6.0f)
            .setFloatStep(0.1f)
            .build()
            .getFloatValue();

    FloatValue stuckDuration = ValueBuilder.create(this, "Stuck Duration")
            .setDefaultFloatValue(5.0f)
            .setMinFloatValue(1.0f)
            .setMaxFloatValue(20.0f)
            .setFloatStep(1.0f)
            .setVisibility(() -> mode.isCurrentMode("Stuck"))
            .build()
            .getFloatValue();

    BooleanValue onlyKillAura = ValueBuilder.create(this, "Only KillAura")
            .setDefaultBooleanValue(false)
            .build()
            .getBooleanValue();

    /**
     * 是否在本次攻击中触发暴击 (Packet/Jump 模式)
     */
    private boolean shouldCrit = false;
    private long lastCritTick = 0;

    // =============== Stuck 模式相关 ===============

    private boolean stuckActive = false;
    private int stuckTicks = 0;
    private boolean usedStuckInFall = false;
    private final Queue<ServerboundPongPacket> pongQueue = new ConcurrentLinkedQueue<>();

    // =============== 生命周期方法 ===============

    @Override
    public void onDisable() {
        shouldCrit = false;
        stuckActive = false;
        stuckTicks = 0;
        usedStuckInFall = false;
        lastCritTick = 0;
        pongQueue.clear();
    }

    // =============== 事件处理器 ===============

    @EventTarget
    public void onTick(EventRunTicks event) {
        if (event.type() != EventType.PRE) return;
        if (mc.player == null) return;

        // Stuck 模式逻辑
        if (mode.isCurrentMode("Stuck")) {
            // 玩家在地面时重置标记
            if (mc.player.onGround()) {
                usedStuckInFall = false;
            }

            // 检查是否应该触发 Stuck
            if (!stuckActive && canCrit() && !usedStuckInFall) {
                KillAura killAura = Naven.getInstance().getModuleManager().getModule(KillAura.class);
                if (killAura != null && killAura.isEnabled() && killAura.target != null) {
                    Entity target = killAura.target;

                    if (mc.player.distanceTo(target) <= criticalRange.getCurrentValue()
                            && !shouldSkipCrit(target)) {
                        // 触发 Stuck
                        startStuck();
                    }
                }
            }

            // Stuck 持续中
            if (stuckActive) {
                stuckTicks++;

                // 达到指定持续时间后结束
                if (stuckTicks >= stuckDuration.getCurrentValue()) {
                    endStuck();
                }
            }
        }
    }

    @EventTarget
    public void onMotion(EventMotion event) {
        if (mc.player == null) return;
        if (event.getType() != EventType.PRE) return;

        String currentMode = mode.getCurrentMode();

        switch (currentMode) {
            case "Packet" -> {
                if (mc.player.onGround()) {
                    Entity target = getTargetInRange();
                    if (target != null) {
                        event.setOnGround(false);
                        event.setY(event.getY() + 0.0001);
                    }
                }
            }
            case "Jump" -> {
                if (mc.player.onGround() && !shouldCrit) {
                    Entity target = getTargetInRange();
                    if (target != null) {
                        mc.player.jumpFromGround();
                        shouldCrit = true;
                        lastCritTick = mc.level.getGameTime();
                    }
                }
                if (shouldCrit && mc.level.getGameTime() > lastCritTick) {
                    shouldCrit = false;
                }
            }
            case "Stuck" -> {
                if (stuckActive) {
                    // 停止玩家移动
                    mc.player.setDeltaMovement(0.0, 0.0, 0.0);
                }
            }
        }
    }

    @EventTarget
    public void onMoveInput(EventMoveInput event) {
        if (mode.isCurrentMode("Stuck") && stuckActive) {
            event.setForward(0.0F);
            event.setStrafe(0.0F);
            event.setJump(false);
            event.setSneak(false);
        }
    }

    @EventTarget(1)
    public void onPacket(EventPacket event) {
        if (!mode.isCurrentMode("Stuck")) return;
        if (!stuckActive) return;

        Packet<?> packet = event.getPacket();

        // 禁止所有移动包
        if (packet instanceof ServerboundMovePlayerPacket) {
            event.setCancelled(true);
        }
        // 缓存 Pong 包
        else if (packet instanceof ServerboundPongPacket pongPacket) {
            pongQueue.offer(pongPacket);
            event.setCancelled(true);
        }
        // 允许挥手动画包通过（修复 PacketOrderB）
        else if (packet instanceof ServerboundSwingPacket) {
            // 不取消，让挥手包正常发送
        }
        // 收到服务器位置同步包，被 setback 了
        else if (packet instanceof ClientboundPlayerPositionPacket) {
            // 清空 Pong 队列
            while (!pongQueue.isEmpty()) {
                NetworkUtils.sendPacketNoEvent(pongQueue.poll());
            }

            stuckActive = false;
            stuckTicks = 0;
        }
    }

    // =============== 辅助方法 ===============

    /**
     * 开始 Stuck 状态
     */
    private void startStuck() {
        if (mc.player == null) return;

        // 修复 PacketOrderF: 停止疾跑
        if (mc.player.isSprinting()) {
            NetworkUtils.sendPacketNoEvent(new ServerboundPlayerCommandPacket(
                    mc.player,
                    ServerboundPlayerCommandPacket.Action.STOP_SPRINTING
            ));
        }

        stuckActive = true;
        stuckTicks = 0;
        usedStuckInFall = true;
    }

    /**
     * 结束 Stuck 状态
     */
    private void endStuck() {
        if (mc.player == null) return;

        // 发送非法位置包触发服务器 setback
        NetworkUtils.sendPacketNoEvent(new ServerboundMovePlayerPacket.Pos(
                mc.player.getX() + 1337.0,
                mc.player.getY(),
                mc.player.getZ() + 1337.0,
                mc.player.onGround()
        ));

        // 清空 Pong 队列
        while (!pongQueue.isEmpty()) {
            NetworkUtils.sendPacketNoEvent(pongQueue.poll());
        }

        stuckActive = false;
        stuckTicks = 0;
    }

    private Entity getTargetInRange() {
        KillAura killAura = Naven.getInstance().getModuleManager().getModule(KillAura.class);

        if (onlyKillAura.getCurrentValue()) {
            if (killAura == null || !killAura.isEnabled() || killAura.target == null) {
                return null;
            }
            Entity target = killAura.target;
            if (mc.player.distanceTo(target) <= criticalRange.getCurrentValue() && !shouldSkipCrit(target)) {
                return target;
            }
            return null;
        }

        HitResult hitResult = mc.hitResult;
        if (hitResult instanceof EntityHitResult entityHitResult) {
            Entity target = entityHitResult.getEntity();
            if (target instanceof LivingEntity
                    && mc.player.distanceTo(target) <= criticalRange.getCurrentValue()
                    && !shouldSkipCrit(target)) {
                return target;
            }
        }

        if (killAura != null && killAura.isEnabled() && killAura.target != null) {
            Entity target = killAura.target;
            if (mc.player.distanceTo(target) <= criticalRange.getCurrentValue() && !shouldSkipCrit(target)) {
                return target;
            }
        }

        return null;
    }

    private boolean shouldSkipCrit(Entity entity) {
        if (mc.player == null) {
            return true;
        }

        if (!(entity instanceof LivingEntity livingTarget)) {
            return true;
        }

        return mc.player.isInWater()
                || mc.player.onClimbable()
                || mc.player.isPassenger()
                || mc.player.isFallFlying()
                || livingTarget.hurtTime > 10
                || livingTarget.getHealth() <= 0.0f;
    }

    public boolean canCrit() {
        if (mc.player == null) return false;
        return !mc.player.onGround() && mc.player.getDeltaMovement().y < 0.0;
    }

    public boolean isStuckActive() {
        return mode.isCurrentMode("Stuck") && stuckActive;
    }
}