package com.heypixel.heypixelmod.obsoverlay.modules.impl.combat;

import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventPacket;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRunTicks;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.utils.ChatUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.NetworkUtils;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.ModeValue;
import net.minecraft.network.protocol.game.*;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;

@ModuleInfo (
        name = "Velocity3",
        cnName = "无击退3",
        description = "FullVelocity",
        category = Category.COMBAT
)
public class Velocity3 extends Module {
    private final BooleanValue Full = ValueBuilder.create(this , "Full").setDefaultBooleanValue(false).build().getBooleanValue();
    private final BooleanValue fake = ValueBuilder.create(this , "Fake").setDefaultBooleanValue(false).build().getBooleanValue();
    private final BooleanValue velo = ValueBuilder.create(this , "Velo").setDefaultBooleanValue(false).build().getBooleanValue();

    private final FloatValue noise = ValueBuilder.create(this , "Level").setDefaultFloatValue(0.001f).setMinFloatValue(0.001f).setMaxFloatValue(0.1f).setFloatStep(0.001f).build().getFloatValue();
    private final BooleanValue debug = ValueBuilder.create(this , "Logging").setDefaultBooleanValue(false).build().getBooleanValue();

    private final ModeValue transMode = ValueBuilder.create(this, "Transaction")
            .setModes("None", "Delay", "Drop", "Spam")
            .setDefaultModeIndex(0)
            .build()
            .getModeValue();

    private final FloatValue transDelay = ValueBuilder.create(this, "Transaction Delay")
            .setDefaultFloatValue(50.0f)
            .setMinFloatValue(0.0f)
            .setMaxFloatValue(200.0f)
            .setFloatStep(10.0f)
            .setVisibility(() -> transMode.getCurrentMode().equals("Delay"))
            .build()
            .getFloatValue();

    private final Random rand = new Random();
    private final ConcurrentLinkedQueue<ServerboundPongPacket> transQueue = new ConcurrentLinkedQueue<>();

    /**
     * 检查 Velocity3 是否正在工作
     */
    public boolean isWorking() {
        return !transQueue.isEmpty();
    }

    private boolean isPerfect(float rot) {
        float abs = Math.abs(rot % 90);
        return abs < 0.01f || abs > 89.99f;
    }

    private void debug(String msg) {
        if (debug.getCurrentValue()) ChatUtils.addChatMessage("[Zero] " + msg);
    }

    private void handleTransaction(EventPacket e, ClientboundPingPacket packet) {
        int id = packet.getId();

        switch (transMode.getCurrentMode()) {
            case "Delay":
                e.setCancelled(true);
                transQueue.offer(new ServerboundPongPacket(id));
                debug("Delay Transaction: " + id);
                break;
            case "Drop":
                if (id % 2 != 0) {
                    e.setCancelled(true);
                    debug("Drop Transaction: " + id);
                }
                break;
            case "Spam":
                e.setCancelled(true);
                NetworkUtils.sendPacketNoEvent(new ServerboundPongPacket(id));
                NetworkUtils.sendPacketNoEvent(new ServerboundPongPacket(id));
                debug("Spam Transaction: " + id);
                break;
        }
    }

    @EventTarget
    public void onTick(EventRunTicks event) {
        if (event.type() != EventType.PRE) return;

        // 处理延迟的Transaction队列
        if (!transQueue.isEmpty() && transMode.getCurrentMode().equals("Delay")) {
            int delayTicks = (int) (transDelay.getCurrentValue() / 50.0f); // 转换为ticks

            // 每tick发送一个延迟的Transaction
            ServerboundPongPacket packet = transQueue.poll();
            if (packet != null) {
                NetworkUtils.sendPacketNoEvent(packet);
                debug("Send Delayed Transaction");
            }
        }
    }

    @EventTarget
    public void onPacket(EventPacket e) {
        if (mc.player == null || mc.level == null || e.isCancelled()) return;

        // 处理Transaction
        if (e.getType() == EventType.RECEIVE && e.getPacket() instanceof ClientboundPingPacket) {
            handleTransaction(e, (ClientboundPingPacket) e.getPacket());
            return;
        }

        if (Full.getCurrentValue() && e.getType() == EventType.SEND && e.getPacket() instanceof ServerboundMovePlayerPacket) {
            ServerboundMovePlayerPacket p = (ServerboundMovePlayerPacket)e.getPacket();

            if (!p.hasRotation()) return;

            float yaw = p.getYRot(0);
            float pitch = p.getXRot(0);

            if (isPerfect(yaw) || isPerfect(pitch)) {
                yaw += (rand.nextBoolean()? 1 :-1) * noise.getCurrentValue();
                pitch += (rand.nextBoolean()? 1 :-1) * noise.getCurrentValue();
                ServerboundInteractPacket replaced;
            }

            ServerboundMovePlayerPacket replaced;

            if (p.hasRotation()) {
                replaced = new ServerboundMovePlayerPacket.PosRot(p.getX(0) ,p.getY(0) ,p.getZ(0) ,yaw,pitch,p.isOnGround());
            } else {
                replaced = new ServerboundMovePlayerPacket.Rot(yaw ,pitch , p.isOnGround());
            }
            e.setPacket(replaced);
            debug("Full Rotaion");

        }

        if (fake.getCurrentValue() && e.getType() == EventType.RECEIVE && e.getPacket() instanceof ClientboundPlayerPositionPacket) {
            ClientboundPlayerPositionPacket s08 = (ClientboundPlayerPositionPacket)e.getPacket();
            mc.player.setPos(s08.getX(),s08.getY(),s08.getZ());
            mc.player.setDeltaMovement(0,0,0);
            e.setCancelled(true);
            debug("Fake S08");
        }

        if (velo.getCurrentValue() && e.getType() == EventType.RECEIVE && e.getPacket() instanceof ClientboundSetEntityMotionPacket) {
            ClientboundSetEntityMotionPacket vel = (ClientboundSetEntityMotionPacket)e.getPacket();
            if (vel.getId() == mc.player.getId())
                e.setCancelled(true);
            debug("Velo KK");
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();
        // 清空Transaction队列
        transQueue.clear();
    }
}