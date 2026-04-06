package com.heypixel.heypixelmod.obsoverlay.modules.impl.combat;
import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventHandlePacket;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventMoveInput;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRespawn;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRunTicks;
import com.heypixel.heypixelmod.obsoverlay.modules.Category;
import com.heypixel.heypixelmod.obsoverlay.modules.Module;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleInfo;
import com.heypixel.heypixelmod.obsoverlay.utils.ChatUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.rotation.Rotation;
import com.heypixel.heypixelmod.obsoverlay.utils.rotation.RotationUtils;
import com.heypixel.heypixelmod.obsoverlay.utils.rotation.RotationManager;
import com.heypixel.heypixelmod.obsoverlay.utils.rotation.RayCastUtil;
import com.heypixel.heypixelmod.obsoverlay.values.ValueBuilder;
import com.heypixel.heypixelmod.obsoverlay.values.impl.BooleanValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.FloatValue;
import com.heypixel.heypixelmod.obsoverlay.values.impl.ModeValue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.concurrent.LinkedBlockingDeque;
import net.minecraft.world.entity.projectile.Projectile;
@ModuleInfo(name = "VelocityTest", cnName = "反击退Test", description = "Reduce KB or Conditional Delay Packets.", category = Category.COMBAT)
public class Velocity2 extends Module {
    public ModeValue mode = ValueBuilder.create(this, "Mode")
            .setDefaultModeIndex(0)
            .setModes("NoXZ")
            .build().getModeValue();
    private final FloatValue alinkTimeout = ValueBuilder.create(this, "Link Timeout")
            .setDefaultFloatValue(100.0f).setMinFloatValue(1.0f).setMaxFloatValue(200.0f).setFloatStep(1.0f)
            .setVisibility(() -> mode.getCurrentMode().equals("NoXZ"))
            .build().getFloatValue();
    private final FloatValue attacks = ValueBuilder.create(this, "Attack Count")
            .setDefaultFloatValue(2.0f).setMinFloatValue(1.0f).setMaxFloatValue(10.0f).setFloatStep(1.0f)
            .setVisibility(() -> mode.getCurrentMode().equals("NoXZ"))
            .build().getFloatValue();
    private final BooleanValue needSprint = ValueBuilder.create(this, "Need Sprint")
            .setDefaultBooleanValue(true)
            .setVisibility(() -> mode.getCurrentMode().equals("NoXZ"))
            .build().getBooleanValue();
    private final BooleanValue enforceSprint = ValueBuilder.create(this, "Enforce Sprint")
            .setDefaultBooleanValue(true)
            .setVisibility(() -> mode.getCurrentMode().equals("NoXZ"))
            .build().getBooleanValue();
    private final FloatValue fovAngle = ValueBuilder.create(this, "FOV Angle")
            .setDefaultFloatValue(120.0f).setMinFloatValue(30.0f).setMaxFloatValue(360.0f).setFloatStep(1.0f)
            .setVisibility(() -> mode.getCurrentMode().equals("NoXZ"))
            .build().getFloatValue();
    private final BooleanValue onlyInCombat = ValueBuilder.create(this, "Only In Combat")
            .setDefaultBooleanValue(false)
            .setVisibility(() -> mode.getCurrentMode().equals("NoXZ"))
            .build().getBooleanValue();
    private final BooleanValue enableSkipTicks = ValueBuilder.create(this, "Enable InfinityNoxz")
            .setDefaultBooleanValue(true)
            .setVisibility(() -> mode.getCurrentMode().equals("NoXZ"))
            .build().getBooleanValue();
    private final FloatValue skipTicksAmount = ValueBuilder.create(this, "InfinityNoxz")
            .setDefaultFloatValue(1.0f).setMinFloatValue(1.0f).setMaxFloatValue(2.0f).setFloatStep(1.0f)
            .setVisibility(() -> mode.getCurrentMode().equals("NoXZ") && this.enableSkipTicks.getCurrentValue())
            .build().getFloatValue();
    private final BooleanValue auraBalancer = ValueBuilder.create(this, "Aura Balancer")
            .setDefaultBooleanValue(true)
            .setVisibility(() -> mode.getCurrentMode().equals("NoXZ"))
            .build().getBooleanValue();
    private final BooleanValue noXZRotation = ValueBuilder.create(this, "Rotation")
            .setDefaultBooleanValue(false)
            .setVisibility(() -> mode.getCurrentMode().equals("NoXZ"))
            .build().getBooleanValue();
    private final BooleanValue OnlyDelayS12 = ValueBuilder.create(this, "Only Delay S12")
            .setDefaultBooleanValue(true)
            .setVisibility(() -> mode.getCurrentMode().equals("NoXZ"))
            .build().getBooleanValue();
    private final FloatValue attackRange = ValueBuilder.create(this, "Attack Range")
            .setDefaultFloatValue(3.0f).setMinFloatValue(0.0f).setMaxFloatValue(6.0f).setFloatStep(0.1f)
            .build().getFloatValue();
    private final BooleanValue logging = ValueBuilder.create(this, "Logging")
            .setDefaultBooleanValue(false)
            .build().getBooleanValue();
    private boolean velocityInput = false;
    private boolean receiveDamage = false;
    private Entity targetEntity = null;
    private boolean delayed = false;
    private int alinkTicks = 0;
    private int blockMoveTicks = 0;
    private boolean isReleasing = false;
    private volatile boolean isProcessingAttack = false;
    private ClientboundSetEntityMotionPacket velocityPacket;
    private final LinkedBlockingDeque<Packet<?>> packets = new LinkedBlockingDeque<>();
    private boolean hitByProjectile = false;
    private long enableTime = 0;
    private static final long DELAY_MS = 1;
    private static final int TIMEOUT_RECOVER_TICKS = 4;
    public static boolean isVelocityAttacking = false;
    public static int velocityAttackCount = 0;
    private float oldForward = 0f;
    private float oldStrafe = 0f;
    private boolean shouldRestoreInputs = false;
    private int timeoutRecoverTicks = 0;
    private int preAimTicks = 0;
    public void reset() {
        this.velocityInput = false;
        this.targetEntity = null;
        this.receiveDamage = false;
        this.delayed = false;
        this.alinkTicks = 0;
        this.blockMoveTicks = 0;
        this.velocityPacket = null;
        this.isReleasing = true;
        this.isProcessingAttack = false;
        releaseAll();
        this.isReleasing = false;
        this.packets.clear();
        isVelocityAttacking = false;
        velocityAttackCount = 0;
        this.shouldRestoreInputs = false;
        this.timeoutRecoverTicks = 0;
        this.preAimTicks = 0;
        this.hitByProjectile = false;
    }
    @Override
    public void onEnable() {
        reset();
        enableTime = System.currentTimeMillis();
    }
    @Override
    public void onDisable() {
        reset();
    }
    @EventTarget
    public void onWorld(EventRespawn eventRespawn) {
        reset();
        enableTime = System.currentTimeMillis();
    }
    private boolean isDelayActive() {
        return System.currentTimeMillis() - enableTime < DELAY_MS;
    }
    private Entity getBestTarget() {
        if (RotationManager.isActive() && RotationManager.getRotation() != null) {
            HitResult result = RayCastUtil.rayCast(RotationManager.getRotation(), this.attackRange.getCurrentValue(), 0.0f);
            if (result != null && result.getType() == HitResult.Type.ENTITY) {
                EntityHitResult entityHitResult = (EntityHitResult) result;
                Entity hit = entityHitResult.getEntity();
                if (hit instanceof Player && hit != mc.player && hit.isAlive()) {
                    return hit;
                }
            }
        }
        return findTargetOwn();
    }
    private Entity findTargetOwn() {
        ClientLevel level = mc.level;
        if (level == null) return null;
        double range = this.attackRange.getCurrentValue();
        Vec3 eyePos = mc.player.getEyePosition(1.0F);
        float maxFov = this.fovAngle.getCurrentValue() / 2.0f;
        double closestDist = Double.MAX_VALUE;
        Entity target = null;
        List<Entity> list = level.getEntities(mc.player, mc.player.getBoundingBox().inflate(range + 2.0));
        for (Entity e : list) {
            if (e != mc.player && e instanceof Player && !e.isSpectator() && e.isAlive()) {
                AABB targetBox = e.getBoundingBox();
                double closestX = Math.max(targetBox.minX, Math.min(eyePos.x, targetBox.maxX));
                double closestY = Math.max(targetBox.minY, Math.min(eyePos.y, targetBox.maxY));
                double closestZ = Math.max(targetBox.minZ, Math.min(eyePos.z, targetBox.maxZ));
                double edgeDist = eyePos.distanceTo(new Vec3(closestX, closestY, closestZ));
                if (edgeDist <= range) {
                    double dx = e.getX() - mc.player.getX();
                    double dz = e.getZ() - mc.player.getZ();
                    float targetYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
                    float yawDiff = Math.abs(targetYaw - mc.player.getYRot()) % 360.0f;
                    if (yawDiff > 180.0f) {
                        yawDiff = 360.0f - yawDiff;
                    }
                    boolean closeRange = edgeDist <= 1.0;
                    if (closeRange || yawDiff <= maxFov) {
                        if (edgeDist < closestDist) {
                            closestDist = edgeDist;
                            target = e;
                        }
                    }
                }
            }
        }
        return target;
    }
    @EventTarget
    public void onTick(EventRunTicks eventRunTicks) {
        if (mc.player == null) return;
        if (eventRunTicks.type() == EventType.PRE) {
            if (this.timeoutRecoverTicks > 0) {
                this.timeoutRecoverTicks--;
            }
            if (this.blockMoveTicks > 0) {
                this.blockMoveTicks--;
            }
            if (mode.getCurrentMode().equals("NoXZ")) {
                if (mc.player.hurtTime == 0) this.velocityInput = false;
                isVelocityAttacking = false;
                if (delayed) {
                    alinkTicks++;
                    if (!hasEnemyNearby(6.0)) {
                        if (this.logging.getCurrentValue()) {
                            ChatUtils.addChatMessage("NoXZ: No enemies");
                        }
                        this.timeoutRecoverTicks = TIMEOUT_RECOVER_TICKS;
                        resetBufferState();
                        return;
                    }
                    if (alinkTicks >= this.alinkTimeout.getCurrentValue()) {
                        if (this.logging.getCurrentValue()) {
                            ChatUtils.addChatMessage("NoXZ: Timeout reached");
                        }
                        this.timeoutRecoverTicks = TIMEOUT_RECOVER_TICKS;
                        resetBufferState();
                        return;
                    }
                }
                if (this.delayed && this.velocityPacket != null) {
                    handleNoXZRotation(eventRunTicks);
                    this.targetEntity = getBestTarget();
                    processAttackLogic();
                }
            }
        } else if (eventRunTicks.type() == EventType.POST) {
            if (this.shouldRestoreInputs) {
                mc.player.input.forwardImpulse = this.oldForward;
                mc.player.input.leftImpulse = this.oldStrafe;
                this.shouldRestoreInputs = false;
            }
        }
    }
    @EventTarget
    public void onMoveInput(EventMoveInput event) {
    }
    private void handleNoXZRotation(EventRunTicks eventRunTicks) {
        if (this.noXZRotation.getCurrentValue() && this.velocityPacket != null) {
            double x = this.velocityPacket.getXa() / 8000.0;
            double z = this.velocityPacket.getZa() / 8000.0;
            if (Math.abs(x) > 0.001 || Math.abs(z) > 0.001) {
                Vec3 pos = mc.player.position();
                Rotation finalRotation = RotationUtils.calculate(pos, pos.add(x, 0, z));
                RotationManager.setRotations(finalRotation, 360.0);
                this.oldForward = mc.player.input.forwardImpulse;
                this.oldStrafe = mc.player.input.leftImpulse;
                this.shouldRestoreInputs = true;
                mc.player.input.forwardImpulse = 1.0f;
                mc.player.input.leftImpulse = 0.0f;
                mc.player.setSprinting(true);
            }
        }
    }
    @EventTarget
    public void onPacket(EventHandlePacket event) {
        if (mc.player == null || mc.getConnection() == null || isReleasing) return;
        if (isDelayActive()) return;
        Packet<?> packet = event.getPacket();
        if (packet instanceof ClientboundDisconnectPacket) {
            reset();
            return;
        }
        if (packet instanceof ClientboundPlayerPositionPacket) {
            reset();
            return;
        }
        if (mode.getCurrentMode().equals("NoXZ")) {
            handleNoXZPacket(event, packet);
        }
    }
    private void handleNoXZPacket(EventHandlePacket event, Packet<?> packet) {
        if (packet instanceof ClientboundDamageEventPacket damagePacket) {
            if (damagePacket.entityId() == mc.player.getId()) {
                this.receiveDamage = true;
                Entity directEntity = mc.level.getEntity(damagePacket.sourceDirectId());
                this.hitByProjectile = (directEntity instanceof Projectile);
            }
        }
        if (packet instanceof ClientboundSetEntityMotionPacket wrapper) {
            if (wrapper.getId() == mc.player.getId()) {
                if (handleNoXZVelocityTrigger(wrapper)) {
                    event.setCancelled(true);
                    return;
                }
            }
        }
        if (this.delayed) {
            if (OnlyDelayS12.getCurrentValue()) {
                if (packet instanceof ClientboundSetEntityMotionPacket || packet instanceof ClientboundPingPacket || packet instanceof ClientboundBundlePacket) {
                    event.setCancelled(true);
                    synchronized (packets) {
                        packets.add(packet);
                    }
                }
            } else {
                boolean isWhitelisted = packet instanceof ClientboundSystemChatPacket ||
                        packet instanceof ClientboundSoundPacket ||
                        packet instanceof ClientboundMoveEntityPacket ||
                        packet instanceof ClientboundUpdateAttributesPacket ||
                        packet instanceof ClientboundBlockUpdatePacket ||
                        packet instanceof ClientboundSectionBlocksUpdatePacket ||
                        packet instanceof ClientboundRotateHeadPacket ||
                        packet instanceof ClientboundTeleportEntityPacket ||
                        packet instanceof ClientboundSetEntityDataPacket ||
                        packet instanceof ClientboundEntityEventPacket ||
                        packet instanceof ClientboundDamageEventPacket ||
                        packet instanceof ClientboundAddEntityPacket ||
                        packet instanceof ClientboundRemoveEntitiesPacket;
                if (true) {
                    event.setCancelled(true);
                    synchronized (packets) {
                        packets.add(packet);
                    }
                }
            }
        }
    }
    private boolean handleNoXZVelocityTrigger(ClientboundSetEntityMotionPacket wrapper) {
        boolean shouldTrigger = this.receiveDamage || !this.onlyInCombat.getCurrentValue();
        if (wrapper.getYa() <= 0 || !shouldTrigger) {
            this.receiveDamage = false;
            return false;
        }
        if (this.delayed) {
            synchronized (packets) {
                packets.add(wrapper);
            }
            this.receiveDamage = false;
            return true;
        }
        if (this.enableSkipTicks.getCurrentValue()) {
            Naven.skipTicks = (int) this.skipTicksAmount.getCurrentValue();
        }
        this.targetEntity = getBestTarget();
        enterBufferState(wrapper);
        return true;
    }
    private void enterBufferState(ClientboundSetEntityMotionPacket wrapper) {
        this.velocityPacket = wrapper;
        this.delayed = true;
        this.alinkTicks = 0;
        this.velocityInput = true;
        this.receiveDamage = false;
        this.preAimTicks = 0;
    }
    @SuppressWarnings("unchecked")
    private void releaseFullVelocity() {
        if (this.velocityPacket != null && mc.getConnection() != null) {
            try {
                ((Packet<net.minecraft.network.protocol.game.ClientGamePacketListener>) this.velocityPacket).handle(mc.getConnection());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
    private void processAttackLogic() {
        if (this.isProcessingAttack) return;
        this.isProcessingAttack = true;
        try {
            processAttackLogicInternal();
        } finally {
            this.isProcessingAttack = false;
        }
    }
    private void processAttackLogicInternal() {
        if (this.targetEntity != null) {
            if (mc.player.isUsingItem()) {
                this.preAimTicks = 0;
                return;
            }
            Rotation lookAtTarget = RotationUtils.calculate(this.targetEntity);
            Vec3 eyePos = mc.player.getEyePosition(1.0F);
            AABB targetBox = this.targetEntity.getBoundingBox();
            double closestX = Math.max(targetBox.minX, Math.min(eyePos.x, targetBox.maxX));
            double closestY = Math.max(targetBox.minY, Math.min(eyePos.y, targetBox.maxY));
            double closestZ = Math.max(targetBox.minZ, Math.min(eyePos.z, targetBox.maxZ));
            double edgeDistance = eyePos.distanceTo(new Vec3(closestX, closestY, closestZ));
            if (edgeDistance > this.attackRange.getCurrentValue() + 0.2) {
                this.preAimTicks = 0;
                return;
            }
            if (!canHitEntityReasonable(this.targetEntity, this.attackRange.getCurrentValue())) {
                this.preAimTicks = 0;
                return;
            }
            RotationManager.setRotations(lookAtTarget, 360.0);
            if (mc.player.isSprinting() || !this.needSprint.getCurrentValue()) {
                int attackCount = (int) this.attacks.getCurrentValue();
                if (mc.player.isInWater() || mc.level.getBlockState(mc.player.blockPosition()).is(net.minecraft.world.level.block.Blocks.COBWEB)) {
                    attackCount = Math.max(1, attackCount / 2);
                }
                if (this.auraBalancer.getCurrentValue()) {
                    isVelocityAttacking = true;
                    velocityAttackCount = attackCount;
                }
                releaseFullVelocity();
                releaseAll();
                if (mc.player != null) mc.player.setSprinting(false);
                for (int i = 0; i < attackCount; i++) {
                    if (mc.getConnection() != null) {
                        mc.getConnection().send(ServerboundInteractPacket.createAttackPacket(this.targetEntity, mc.player.isShiftKeyDown()));
                        mc.player.swing(InteractionHand.MAIN_HAND);
                        Vec3 currentMotion = mc.player.getDeltaMovement();
                        mc.player.setDeltaMovement(new Vec3(currentMotion.x * 0.6, currentMotion.y, currentMotion.z * 0.6));
                    }
                }
                if (this.logging.getCurrentValue()) ChatUtils.addChatMessage("NoXZ: Attacked " + attackCount + "x");
                this.delayed = false;
                this.alinkTicks = 0;
                this.velocityPacket = null;
                this.targetEntity = null;
                this.preAimTicks = 0;
            }
        } else {
            this.preAimTicks = 0;
        }
    }
    private void resetBufferState() {
        this.isReleasing = true;
        releaseFullVelocity();
        releaseAll();
        this.isReleasing = false;
        this.delayed = false;
        this.alinkTicks = 0;
        this.velocityPacket = null;
        this.targetEntity = null;
        this.preAimTicks = 0;
        this.hitByProjectile = false;
    }
    @SuppressWarnings("unchecked")
    private void releaseAll() {
        synchronized (packets) {
            while (!packets.isEmpty()) {
                try {
                    Packet<?> packet = packets.poll();
                    if (packet == null) break;
                    if (mc.getConnection() != null) {
                        ((Packet<net.minecraft.network.protocol.game.ClientGamePacketListener>) packet).handle(mc.getConnection());
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }
    private boolean hasEnemyNearby(double range) {
        if (mc.player == null || mc.level == null) return false;
        Vec3 pos = mc.player.position();
        for (Entity e : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(range + 1.0))) {
            if (e instanceof Player && e != mc.player && !e.isSpectator() && e.isAlive()
                    && e.position().distanceTo(pos) <= range) {
                return true;
            }
        }
        return false;
    }
    private boolean canHitEntityReasonable(Entity target, double maxRange) {
        if (mc.player == null || mc.level == null || target == null) return false;
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        AABB box = target.getBoundingBox();
        Vec3[] testPoints = new Vec3[]{
                new Vec3(box.getCenter().x, box.minY + box.getYsize() * 0.85, box.getCenter().z),
                box.getCenter(),
                new Vec3(box.getCenter().x, box.minY + 0.1, box.getCenter().z),
                new Vec3(box.minX, box.getCenter().y, box.minZ),
                new Vec3(box.maxX, box.getCenter().y, box.maxZ)
        };
        for (Vec3 scanPoint : testPoints) {
            if (eyePos.distanceTo(scanPoint) > maxRange) {
                continue;
            }
            HitResult blockHit = mc.level.clip(new ClipContext(
                    eyePos,
                    scanPoint,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    mc.player));
            if (blockHit.getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }
    public boolean isActiveNoXZ() {
        if (!this.isEnabled()) return false;
        if (!this.mode.getCurrentMode().equals("NoXZ")) return false;
        return this.delayed || this.velocityInput || this.velocityPacket != null || isVelocityAttacking;
    }
    public boolean isTimeoutRecovering() {
        if (!this.isEnabled()) return false;
        return this.timeoutRecoverTicks > 0;
    }
    public boolean isWorking() {
        return this.delayed || this.velocityPacket != null || isVelocityAttacking;
    }
}