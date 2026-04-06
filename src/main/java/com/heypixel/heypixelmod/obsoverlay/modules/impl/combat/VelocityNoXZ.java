package com.heypixel.heypixelmod.obsoverlay.modules.impl.combat;

import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventPacket;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.utils.ChatUtils;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * VelocityNoXZ - 绕过 GrimAC 的 Y 轴击退模块
 * 
 * 绕过原理：
 * 1. 收到击退包时，如果玩家疾跑，立即发送攻击包
 * 2. GrimAC 追踪攻击减速 (attackSlow)
 * 3. 预测引擎生成多个可能的移动向量（包含攻击减速）
 * 4. 客户端实际移动匹配其中一个预测向量
 * 5. 不修改任何击退包，只发送攻击包
 */
@ModuleInfo(
        name = "VelocityNoXZ",
        cnName = "Y轴击退",
        description = "Bypass GrimAC velocity - attack packets before knockback.",
        category = Category.COMBAT
)
public class VelocityNoXZ extends Module {

    private final FloatValue yMultiplier = ValueBuilder.create(this, "YMultiplier")
            .setDefaultFloatValue(1.0F)
            .setFloatStep(0.1F)
            .setMinFloatValue(0.0F)
            .setMaxFloatValue(2.0F)
            .build()
            .getFloatValue();

    private final FloatValue attackCount = ValueBuilder.create(this, "Attacks")
            .setDefaultFloatValue(5.0F)
            .setFloatStep(1.0F)
            .setMinFloatValue(1.0F)
            .setMaxFloatValue(5.0F)
            .build()
            .getFloatValue();

    private final FloatValue attackRange = ValueBuilder.create(this, "Range")
            .setDefaultFloatValue(3.5F)
            .setFloatStep(0.1F)
            .setMinFloatValue(1.0F)
            .setMaxFloatValue(6.0F)
            .build()
            .getFloatValue();

    private final BooleanValue debug = ValueBuilder.create(this, "Debug")
            .setDefaultBooleanValue(false)
            .build()
            .getBooleanValue();

    private long lastTriggerTime = 0;
    private static final long COOLDOWN = 300;

    @Override
    public void onEnable() {
        super.onEnable();
        lastTriggerTime = 0;
    }

    @Override
    public void onDisable() {
        super.onDisable();
        lastTriggerTime = 0;
    }

    @EventTarget
    public void onPacket(EventPacket event) {
        if (mc.player == null || mc.level == null || mc.getConnection() == null) return;

        Packet<?> packet = event.getPacket();

        if (event.getType() == EventType.RECEIVE) {
            if (packet instanceof ClientboundSetEntityMotionPacket motionPacket) {
                if (motionPacket.getId() == mc.player.getId()) {
                    handleVelocityPacket(motionPacket);
                }
            }
        }
    }

    private void handleVelocityPacket(ClientboundSetEntityMotionPacket motionPacket) {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastTriggerTime < COOLDOWN) {
            return;
        }

        double y = motionPacket.getYa() / 8000.0;
        if (y <= 0) return;

        double x = motionPacket.getXa() / 8000.0;
        double z = motionPacket.getZa() / 8000.0;

        if (debug.getCurrentValue()) {
            ChatUtils.addChatMessage(String.format("§a[VelocityNoXZ] §fMotion: X=%.4f Y=%.4f Z=%.4f", x, y, z));
        }

        lastTriggerTime = currentTime;

        // 关键：如果玩家疾跑，立即发送攻击包
        if (mc.player.isSprinting()) {
            Entity target = findTarget();
            
            if (target != null) {
                int attacks = (int) attackCount.getCurrentValue();
                
                if (debug.getCurrentValue()) {
                    ChatUtils.addChatMessage(String.format("§a[VelocityNoXZ] §fSprinting! Sending %d attacks to %s", 
                        attacks, target.getName().getString()));
                }

                // 立即发送攻击包（不修改击退包）
                for (int i = 0; i < attacks; i++) {
                    mc.getConnection().send(ServerboundInteractPacket.createAttackPacket(
                        target, mc.player.isShiftKeyDown()));
                    mc.player.swing(InteractionHand.MAIN_HAND);
                }

                if (debug.getCurrentValue()) {
                    ChatUtils.addChatMessage(String.format("§a[VelocityNoXZ] §fAttacks sent, XZ should reduce by %.1f%%", 
                        (1 - Math.pow(0.6, attacks)) * 100));
                }
            } else {
                if (debug.getCurrentValue()) {
                    ChatUtils.addChatMessage("§a[VelocityNoXZ] §fSprinting but no target");
                }
            }
        } else {
            if (debug.getCurrentValue()) {
                ChatUtils.addChatMessage("§a[VelocityNoXZ] §fNot sprinting, no attack packets sent");
            }
        }
    }

    private Entity findTarget() {
        if (mc.player == null || mc.level == null) return null;

        double range = attackRange.getCurrentValue();
        List<Entity> entities = mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(range + 2.0));
        Entity closest = null;
        double closestDist = Double.MAX_VALUE;

        for (Entity entity : entities) {
            if (entity instanceof LivingEntity && entity != mc.player && entity.isAlive()) {
                double dist = entity.distanceTo(mc.player);
                if (dist < closestDist && dist <= range) {
                    closestDist = dist;
                    closest = entity;
                }
            }
        }

        return closest;
    }

    public String getDisplayInfo() {
        return String.format("Y:%.1fx", yMultiplier.getCurrentValue());
    }
}
