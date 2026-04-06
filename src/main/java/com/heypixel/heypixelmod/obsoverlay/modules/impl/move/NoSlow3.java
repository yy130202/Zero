package com.heypixel.heypixelmod.obsoverlay.modules.impl.move;

import com.google.common.collect.Queues;
import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventPacket;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventSlowdown;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventUpdate;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.utils.NetworkUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.protocol.game.ServerboundPongPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

import java.util.Queue;

@ModuleInfo(
        name = "NoSlow3",
        cnName = "无减速3",
        description = "Auto swap food to offhand + no slow + C0F bypass",
        category = Category.MOVEMENT
)
public class NoSlow3 extends Module {

    private Step step = Step.NONE;
    private int noUsingItemTicks = 0;
    private final Queue<Packet<?>> packets = Queues.newConcurrentLinkedQueue();
    private int pressUseDelay = 0;

    /**
     * 检查 NoSlow3 是否正在工作
     */
    public boolean isWorking() {
        return step != Step.NONE;
    }

    private enum Step {
        NONE,
        CANCEL_C0F,
        SWAP_HANDS,
        EATING
    }

    private void release() {
        // 发送队列中的包（按先进先出顺序）
        while (!packets.isEmpty()) {
            Packet<?> packet = packets.poll();
            if (packet != null) {
                NetworkUtils.sendPacketNoEvent(packet);
            }
        }

        // 只在状态不是 NONE 时才发送交换包恢复
        if (step != Step.NONE) {
            NetworkUtils.sendPacketNoEvent(new ServerboundPlayerActionPacket(
                    Action.SWAP_ITEM_WITH_OFFHAND,
                    BlockPos.ZERO,
                    Direction.DOWN
            ));
        }

        step = Step.NONE;
    }

    private boolean isUsable(UseAnim useAnim) {
        return useAnim == UseAnim.EAT || useAnim == UseAnim.DRINK;
    }

    @EventTarget
    public void onUpdate(EventUpdate event) {
        if (mc.player == null) return;

        // 处理使用键按下延迟
        if (pressUseDelay > 0) {
            pressUseDelay--;
            if (pressUseDelay == 0 && step == Step.SWAP_HANDS) {
                mc.options.keyUse.setDown(true);
                step = Step.EATING;
            }
        }

        // 只处理 EATING 状态下的 tick 计数
        if (step != Step.EATING) {
            noUsingItemTicks = 0;
            return;
        }

        if (mc.player.isUsingItem()) {
            noUsingItemTicks = 0;
        } else {
            noUsingItemTicks++;
            if (noUsingItemTicks >= 5) {
                release();
            }
        }
    }

    @EventTarget
    public void onPacket(EventPacket event) {
        if (mc.player == null) return;

        Packet<?> packet = event.getPacket();

        // 处理 C0F 包
        if (isC0FPacket(packet) && step != Step.NONE) {
            event.setCancelled(true);
            packets.add(packet);

            // 只在第一次拦截 C0F 包时发送交换包
            if (step == Step.CANCEL_C0F) {
                step = Step.SWAP_HANDS;
                NetworkUtils.sendPacketNoEvent(new ServerboundPlayerActionPacket(
                        Action.SWAP_ITEM_WITH_OFFHAND,
                        BlockPos.ZERO,
                        Direction.DOWN
                ));
                // 延迟 1 tick 重新按下使用键
                pressUseDelay = 1;
            }
            // 其他状态下的 C0F 包只需拦截并加入队列，不需要额外处理
            return;
        }

        // 拦截释放物品包
        if (packet instanceof ServerboundPlayerActionPacket actionPacket
                && actionPacket.getAction() == Action.RELEASE_USE_ITEM
                && step == Step.EATING) {
            release();
        }
    }

    @EventTarget
    public void onSlow(EventSlowdown event) {
        if (mc.player == null || !mc.player.isUsingItem()) return;

        ItemStack activeItem = mc.player.getUseItem();
        UseAnim useAction = activeItem.getUseAnimation();

        // 检查是否在可使用的物品列表中
        if (!isUsable(useAction) || mc.player.getUseItemRemainingTicks() <= 0) {
            return;
        }

        // 检查副手是否也有可使用的物品
        InteractionHand oppositeHand = mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND
                ? InteractionHand.OFF_HAND
                : InteractionHand.MAIN_HAND;

        if (isUsable(mc.player.getItemInHand(oppositeHand).getUseAnimation())) {
            return;
        }

        // 如果不是 EATING 状态，取消使用键
        if (step != Step.EATING) {
            mc.options.keyUse.setDown(false);
        }

        // 如果是 NONE 状态，开始交换流程
        if (step == Step.NONE) {
            step = Step.CANCEL_C0F;
        }

        // 如果是 EATING 状态，取消减速并强制冲刺
        if (step == Step.EATING) {
            mc.player.setSprinting(true);
            event.setSlowdown(false);
        }
    }

    @Override
    public void onEnable() {
        super.onEnable();
        step = Step.NONE;
        noUsingItemTicks = 0;
        pressUseDelay = 0;
        packets.clear();
    }

    @Override
    public void onDisable() {
        step = Step.NONE;
        noUsingItemTicks = 0;
        pressUseDelay = 0;
        // 按顺序发送队列中的包
        while (!packets.isEmpty()) {
            Packet<?> packet = packets.poll();
            if (packet != null) {
                NetworkUtils.sendPacketNoEvent(packet);
            }
        }
        packets.clear();
        super.onDisable();
    }

    /**
     * 判断是否为 C0F 包
     */
    private boolean isC0FPacket(Packet<?> packet) {
        return packet.getClass().getSimpleName().equals("ServerboundPongPacket");
    }
}