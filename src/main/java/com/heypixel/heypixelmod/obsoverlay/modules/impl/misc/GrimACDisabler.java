package com.heypixel.heypixelmod.obsoverlay.modules.impl.misc;

import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventPacket;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventUpdate;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.utils.NetworkUtils;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.ModeValue;
import net.minecraft.network.protocol.game.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundPongPacket;

import java.util.concurrent.ConcurrentLinkedQueue;

@ModuleInfo(name = "GrimACDisabler",cnName = "滚木反作弊移动禁用",description = "来自神秘人的禁用",category =Category.MISC)
public class GrimACDisabler extends Module {
    private final ModeValue mode = ValueBuilder.create(this, "Mode")
            .setModes("Transaction", "S08", "Full")
            .setDefaultModeIndex(0)
            .build()
            .getModeValue();
    private final ModeValue transMode = ValueBuilder.create(this,
    "TransMode")
            .setModes("Delay","Drop","Spam")
            .setDefaultModeIndex(0)
            .setVisibility(() -> mode.isCurrentMode("Transaction") || mode.isCurrentMode("Full"))
            .build()
            .getModeValue();
    private final ModeValue sO8Mode = ValueBuilder.create(this,
    "S08Mode")
            .setModes("Cancel","Fake")
            .setDefaultModeIndex(1)
            .setVisibility(() -> mode.isCurrentMode("so8")|| mode.isCurrentMode("Full"))
            .build()
            .getModeValue();
    private final BooleanValue debug = ValueBuilder.create(this,"Debug")
            .setDefaultBooleanValue(false)
            .build()
            .getBooleanValue();
    private final ConcurrentLinkedQueue<ServerboundPongPacket> transQueue = new ConcurrentLinkedQueue<>();
    private int transId =0;

    @Override
    public void onEnable() {
        transQueue.clear();
        transId = 0;
    }
    @Override
    public void onDisable() {
        while (!transQueue.isEmpty()){
        NetworkUtils.sendPacketNoEvent(transQueue.poll());
        }
    }
    @EventTarget
    public void onPacket(EventPacket e) {
        if (mc.player == null) return;
        if (e.getType() == EventType.RECEIVE){
            if (e.getPacket() instanceof ClientboundPingPacket packet) {
                handleTransaction(e, packet);
            } else if (e.getPacket() instanceof ClientboundPlayerPositionPacket packet){
                handles08(e, packet);
            }
        }
    }
    @EventTarget
    public void onUpdate(EventUpdate e) {
        if ((mode.isCurrentMode("Transaction") || mode.isCurrentMode("Full"))
                && transMode.isCurrentMode("Delay")) {
            if (!transQueue.isEmpty() && transId++ % 2 == 0) {
                ServerboundPongPacket packet = transQueue.poll();
                if (packet != null) {
                    NetworkUtils.sendPacketNoEvent(packet);
                    if (debug.getCurrentValue()) {
                        System.out.println("[ZeroDisabler] Released trans:" + packet.getId());
                    }
                }
            }
        }
    }
    private void handleTransaction(EventPacket e, ClientboundPingPacket packet) {
        if(!mode.isCurrentMode("Transaction") && !mode.isCurrentMode("Full")) return;

        int id = packet.getId();

        switch (transMode.getCurrentMode()) {
            case "Delay":
                e.setCancelled(true);
                transQueue.offer(new ServerboundPongPacket(id));
                break;
            case "Drop":
                if (id % 2 != 0) {
                    e.setCancelled(true);
                    break;
                }
            case "Spam":
                e.setCancelled(true);
                NetworkUtils.sendPacketNoEvent(new ServerboundPongPacket(id));
                NetworkUtils.sendPacketNoEvent(new ServerboundPongPacket(id)); // 重复
                break;
        }
    }

    private void handles08(EventPacket e, ClientboundPlayerPositionPacket packet) {
        if (!mode.isCurrentMode("s08") && !mode.isCurrentMode("Full")) return;

        switch (sO8Mode.getCurrentMode()){
            case "Cancel":
                e.setCancelled(true);
                NetworkUtils.sendPacketNoEvent(new ServerboundAcceptTeleportationPacket(packet.getId()));
                break;
            case "Fake":
                e.setCancelled(true);
                double oldX = mc.player.getX();
                double oldY = mc.player.getY();
                double oldZ = mc.player.getZ();
                NetworkUtils.sendPacketNoEvent(new ServerboundAcceptTeleportationPacket(packet.getId()));
                mc.player.setPos(oldX, oldY, oldZ);
                mc.player.setDeltaMovement(0,0,0);
                break;
        }
    }
}
