package com.heypixel.heypixelmod.mixin.O;

import com.heypixel.heypixelmod.mixin.O.accessors.AccessorGameRendererFields;
import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRender;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRender2D;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRenderAfterWorld;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.render.FullBright;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.render.MotionBlur;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.render.NoHurtCam;
import com.heypixel.heypixelmod.obsoverlay.utils.AnimationUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({GameRenderer.class})
public class MixinGameRenderer {

    @Inject(
            method = {"getNightVisionScale"},
            at = {@At("HEAD")},
            cancellable = true
    )
    private static void getNightVisionScale(LivingEntity pLivingEntity, float pNanoTime, CallbackInfoReturnable<Float> cir) {
        FullBright module = Naven.getInstance().getModuleManager().getModule(FullBright.class);
        if (module.isEnabled()) {
            cir.setReturnValue(module.brightness.getCurrentValue());
            cir.cancel();
        }
    }

    @Inject(
            method = {"renderLevel"},
            at = {@At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;renderHand:Z",
                    opcode = 180,
                    ordinal = 0
            )}
    )
    private void renderLevel(float pPartialTicks, long pFinishTimeNano, PoseStack pMatrixStack, CallbackInfo ci) {
        Naven.getInstance().getEventManager().call(new EventRender(pPartialTicks, pMatrixStack));
    }

    @Inject(
            method = {"renderLevel"},
            at = {@At("TAIL")}
    )
    private void onRenderWorldTail(CallbackInfo info) {
        Naven.getInstance().getEventManager().call(new EventRenderAfterWorld());
    }

    @Inject(
            method = {"render"},
            at = {@At("TAIL")}
    )
    public void render(float tickDelta, long startTime, boolean tick, CallbackInfo ci) {
        MotionBlur motionblur = MotionBlur.instance;
        AccessorGameRendererFields accessor = (AccessorGameRendererFields) (Object) this;
        if (motionblur != null && motionblur.isEnabled() && accessor.getMinecraft().player != null && motionblur.shader != null) {
            motionblur.shader.process(tickDelta);
        }
    }

    @Inject(
            method = {"render"},
            at = {@At("HEAD")}
    )
    public void renderHead(float tickDelta, long startTime, boolean tick, CallbackInfo ci) {
        // 使用 tickDelta 来更新动画 delta 值
        // tickDelta 通常在 0-1 之间，转换为合适的毫秒值
        AnimationUtils.delta = (int)(tickDelta * 16.0F); // 调整为 16 以获得平滑动画
    }

    @Inject(
            method = {"render"},
            at = {@At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;F)V"
            )}
    )
    public void injectRender2DEvent(float p_109094_, long p_109095_, boolean p_109096_, CallbackInfo ci) {
        AccessorGameRendererFields accessor = (AccessorGameRendererFields) (Object) this;
        GuiGraphics e = new GuiGraphics(accessor.getMinecraft(), accessor.getRenderBuffers().bufferSource());
        EventRender2D event = new EventRender2D(e.pose(), e);
        Naven.getInstance().getEventManager().call(event);
    }

    @Inject(
            method = {"bobHurt"},
            at = {@At("HEAD")},
            cancellable = true
    )
    private void bobHurt(PoseStack pMatrixStack, float pPartialTicks, CallbackInfo ci) {
        NoHurtCam module = Naven.getInstance().getModuleManager().getModule(NoHurtCam.class);
        if (module.isEnabled()) {
            ci.cancel();
        }
    }
}
