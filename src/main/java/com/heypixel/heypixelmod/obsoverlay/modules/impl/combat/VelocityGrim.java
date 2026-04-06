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
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * VelocityGrim 模块 - 绕过 GrimAC 的击退检测
 * 
 * <p>GrimAC 检测原理：
 * <ul>
 *   <li>Grim 在击退包前后发送 transaction 包（三明治结构）</li>
 *   <li>记录预期击退速度</li>
 *   <li>通过预测引擎计算可能的移动向量</li>
 *   <li>检测玩家实际移动与预测的 offset</li>
 *   <li>阈值默认 0.001 blocks，非常严格</li>
 * </ul>
 * 
 * <p>绕过策略（attackSlow 机制）：
 * <ul>
 *   <li>Grim 追踪玩家攻击时的减速效果（疾跑攻击减速 0.6 倍水平速度）</li>
 *   <li>在收到击退包后立即发送攻击包</li>
 *   <li>Grim 的预测引擎会生成包含攻击减速的移动向量</li>
 *   <li>客户端实际移动匹配预测向量，不会触发检测</li>
 *   <li>关键：不直接修改速度，让 Grim 的预测自然匹配</li>
 * </ul>
 */
@ModuleInfo(
        name = "VelocityGrim",
        cnName = "滚木反击退",
        description = "Bypass GrimAC velocity checks using attackSlow",
        category = Category.COMBAT
)
public class VelocityGrim extends Module {

    // =============== 设置项 ===============

    FloatValue attackCount = ValueBuilder.create(this, "Attacks")
            .setDefaultFloatValue(1.0F)
            .setFloatStep(1.0F)
            .setMinFloatValue(1.0F)
            .setMaxFloatValue(5.0F)
            .build()
            .getFloatValue();

    FloatValue attackRange = ValueBuilder.create(this, "Range")
            .setDefaultFloatValue(3.5F)
            .setFloatStep(0.1F)
            .setMinFloatValue(1.0F)
            .setMaxFloatValue(6.0F)
            .build()
            .getFloatValue();

    BooleanValue requireSprint = ValueBuilder.create(this, "RequireSprint")
            .setDefaultBooleanValue(true)
            .build()
            .getBooleanValue();

    BooleanValue debug = ValueBuilder.create(this, "Debug")
            .setDefaultBooleanValue(false)
            .build()
            .getBooleanValue();

    // =============== 状态 ===============

    private long lastTriggerTime = 0;
    private static final long COOLDOWN = 300; // 防止重复触发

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

    // =============== 事件处理 ===============

    @EventTarget
    public void onPacket(EventPacket event) {
        if (mc.player == null || mc.level == null || mc.getConnection() == null) return;

        if (event.getType() == EventType.RECEIVE) {
            Packet<?> packet = event.getPacket();

            // 爆炸击退
            if (packet instanceof ClientboundExplodePacket explode) {
                handleExplosion(explode);
            }
            // 实体速度包（玩家击退）
            else if (packet instanceof ClientboundSetEntityMotionPacket motion) {
                handleMotion(motion);
            }
        }
    }

    private void handleExplosion(ClientboundExplodePacket packet) {
        double x = packet.getKnockbackX();
        double y = packet.getKnockbackY();
        double z = packet.getKnockbackZ();

        if (x == 0 && y == 0 && z == 0) return;

        // 爆炸也可以利用 attackSlow
        triggerAttackSlow("Explosion");
    }

    private void handleMotion(ClientboundSetEntityMotionPacket packet) {
        if (packet.getId() != mc.player.getId()) return;

        // 速度值需要除以 8000.0（固定点数转换）
        double x = packet.getXa() / 8000.0;
        double y = packet.getYa() / 8000.0;
        double z = packet.getZa() / 8000.0;

        if (x == 0 && y == 0 && z == 0) return;

        if (debug.getCurrentValue()) {
            ChatUtils.addChatMessage(String.format("§a[VelocityGrim] §fKnockback: X=%.3f Y=%.3f Z=%.3f", x, y, z));
        }

        triggerAttackSlow("Knockback");
    }

    /**
     * 核心方法：触发 attackSlow 机制
     * 
     * Grim 的 attackSlow 追踪：
     * - 当疾跑玩家攻击时，Grim 增加 minAttackSlow 和 maxAttackSlow
     * - 预测引擎会生成 speed * 0.6 的水平速度预测
     * - 如果客户端实际移动匹配预测，不会触发检测
     * 
     * 关键：不修改任何速度，只发送攻击包
     */
    private void triggerAttackSlow(String source) {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastTriggerTime < COOLDOWN) {
            return;
        }

        // 检查是否需要疾跑
        if (requireSprint.getCurrentValue() && !mc.player.isSprinting()) {
            if (debug.getCurrentValue()) {
                ChatUtils.addChatMessage("§a[VelocityGrim] §fNot sprinting, skip");
            }
            return;
        }

        // 寻找攻击目标
        Entity target = findTarget();
        if (target == null) {
            if (debug.getCurrentValue()) {
                ChatUtils.addChatMessage("§a[VelocityGrim] §fNo target found");
            }
            return;
        }

        lastTriggerTime = currentTime;
        int attacks = (int) attackCount.getCurrentValue();

        if (debug.getCurrentValue()) {
            double reduction = 1.0 - Math.pow(0.6, attacks);
            ChatUtils.addChatMessage(String.format(
                    "§a[VelocityGrim] §f%s: Sending %d attacks to %s (XZ reduce: %.1f%%)",
                    source, attacks, target.getName().getString(), reduction * 100));
        }

        // 发送攻击包
        // Grim 的 PacketPlayerAttack 会追踪这些攻击并设置 attackSlow
        for (int i = 0; i < attacks; i++) {
            // 使用 ServerboundInteractPacket 发送攻击包
            mc.getConnection().send(ServerboundInteractPacket.createAttackPacket(
                    target, mc.player.isShiftKeyDown()));
            // 注意：这里不调用 swing，因为 swing 会触发客户端动画
            // 但根据 PacketOrderB 修复，1.9+ 需要先攻击再挥手
        }

        // 最后挥手一次（修复 PacketOrderB: 1.9+ 要求 INTERACT -> ANIMATION）
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    /**
     * 寻找攻击目标
     */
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

    /**
     * 获取显示信息
     */
    public String getDisplayInfo() {
        return String.format("Attacks: %d", (int) attackCount.getCurrentValue());
    }
}