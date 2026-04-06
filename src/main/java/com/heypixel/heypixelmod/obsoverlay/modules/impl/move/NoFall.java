package com.heypixel.heypixelmod.obsoverlay.modules.impl.move;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventMotion;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventMoveInput;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.combat.KillAura;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.combat.Velocity;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.combat.Velocity2;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.combat.Velocity3;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.move.NoSlow;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.move.NoSlow3;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.move.Scaffold;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;

@ModuleInfo(
        name = "NoFall",
        cnName = "免摔伤害",
        description = "Prevents fall damage",
        category = Category.MOVEMENT
)
public class NoFall extends Module {
    private int fallCounter = 0;
    private double lastY = 0.0;
    private double totalFallDistance = 0.0;

    // NoFall 工作状态
    private boolean isWorking = false;
    private int workingTicks = 0; // 工作持续的 tick 数
    private static final int MAX_WORKING_TICKS = 200; // 10 秒（200 ticks）
    private int jumpCount = 0; // 跳跃次数
    private static final int MAX_JUMPS = 3; // 最多跳 3 次

    /**
     * 检查是否有冲突的模块正在工作
     */
    private boolean hasConflictModules() {
        // KillAura: 正在攻击时有目标
        KillAura killAura = Naven.getInstance().getModuleManager().getModule(KillAura.class);
        if (killAura.isEnabled() && killAura.target != null) {
            return true;
        }

        // Velocity: 正在处理击退
        Velocity velocity = Naven.getInstance().getModuleManager().getModule(Velocity.class);
        if (velocity.isEnabled() && velocity.isWorking()) {
            return true;
        }

        // Velocity2: 检查是否正在工作
        Velocity2 velocity2 = Naven.getInstance().getModuleManager().getModule(Velocity2.class);
        if (velocity2.isEnabled() && velocity2.isWorking()) {
            return true;
        }

        // Velocity3: 检查是否正在工作
        Velocity3 velocity3 = Naven.getInstance().getModuleManager().getModule(Velocity3.class);
        if (velocity3.isEnabled() && velocity3.isWorking()) {
            return true;
        }

        // NoSlow: 正在使用物品时工作
        NoSlow noSlow = Naven.getInstance().getModuleManager().getModule(NoSlow.class);
        if (noSlow.isEnabled() && mc.player != null && mc.player.getUseItemRemainingTicks() > 0) {
            return true;
        }

        // NoSlow3: 检查是否正在工作
        NoSlow3 noSlow3 = Naven.getInstance().getModuleManager().getModule(NoSlow3.class);
        if (noSlow3.isEnabled() && noSlow3.isWorking()) {
            return true;
        }

        // Scaffold: 启用时不工作
        Scaffold scaffold = Naven.getInstance().getModuleManager().getModule(Scaffold.class);
        if (scaffold.isEnabled()) {
            return true;
        }

        return false;
    }





    @EventTarget
    public void onPreMotion(EventMotion e) {
        if (e.getType() != EventType.PRE) return;
        if (mc.player == null) return;

        // 检查是否有冲突的模块启用
        if (hasConflictModules()) {
            return;
        }



        // 当玩家落地时
        if (mc.player.onGround() && mc.player.verticalCollision && fallCounter > 0) {
            double motionX = mc.player.getDeltaMovement().x;
            double motionZ = mc.player.getDeltaMovement().z;


            if (jumpCount == 0) {
                mc.getConnection().send(new ServerboundPlayerCommandPacket(
                        mc.player,
                        ServerboundPlayerCommandPacket.Action.START_FALL_FLYING
                ));
            }

            isWorking = true;
            workingTicks = 0;
        }

        // 更新工作计时器
        if (isWorking) {
            workingTicks++;
            if (workingTicks >= MAX_WORKING_TICKS) {

                isWorking = false;
                workingTicks = 0;
                jumpCount = 0;
                setEnabled(false);
            }
        }
    }

    @EventTarget
    public void onPostMotion(EventMotion e) {
        if (e.getType() != EventType.POST) return;
        if (mc.player == null) return;

        // 计算下落距离
        if (!mc.player.onGround()) {
            double currentY = mc.player.getY();
            if (lastY != 0.0) {
                double fallDelta = lastY - currentY;
                if (fallDelta > 0) {
                    totalFallDistance += fallDelta;
                }
            }
            lastY = currentY;
            fallCounter++;
        } else {

            totalFallDistance = 0.0;
            lastY = mc.player.getY();

            if (isWorking && jumpCount > 0 && jumpCount < MAX_JUMPS) {
                fallCounter = 0;
            }
        }
    }

    @Override
    public void onEnable() {
        super.onEnable();
        lastY = mc.player != null ? mc.player.getY() : 0.0;
        totalFallDistance = 0.0;
        jumpCount = 0;
    }

    @Override
    public void onDisable() {
        super.onDisable();
        // 重置状态
        fallCounter = 0;
        totalFallDistance = 0.0;
        lastY = 0.0;
        isWorking = false;
        workingTicks = 0;
        jumpCount = 0;
    }
}
