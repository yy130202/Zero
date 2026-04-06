package com.heypixel.heypixelmod.mixin.O;

import com.heypixel.heypixelmod.obsoverlay.Naven;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRunTicks;
import com.heypixel.heypixelmod.obsoverlay.ui.LoginScreen;
import com.heypixel.heypixelmod.obsoverlay.ui.NvgMainMenuScreen;
import com.heypixel.heypixelmod.obsoverlay.utils.MenuMusicPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MixinMinecraft {
    
    private static boolean navenInitialized = false;

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void onSetScreen(Screen screen, CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        
        // 确保Naven已初始化
        if (!navenInitialized) {
            navenInitialized = true;
            Naven.initializeOnRenderThread();
        }

        // 当前是主菜单/登录界面，切换到任何非菜单界面（含 null）时停止音乐
        boolean currentIsMenu = mc.screen instanceof NvgMainMenuScreen || mc.screen instanceof LoginScreen;
        boolean targetIsMenu = screen instanceof NvgMainMenuScreen || screen instanceof LoginScreen || screen instanceof TitleScreen;
        if (currentIsMenu && !targetIsMenu) {
            MenuMusicPlayer.getInstance().stop();
        }

        // 只在尝试打开主菜单且未登录时显示登录界面
        if (!LoginScreen.isLoggedIn() && screen instanceof TitleScreen) {
            mc.execute(() -> mc.setScreen(new LoginScreen()));
            ci.cancel();
        }
        // 已登录时，用自定义主菜单替换原版主菜单
        else if (LoginScreen.isLoggedIn() && screen instanceof TitleScreen) {
            mc.execute(() -> mc.setScreen(new NvgMainMenuScreen()));
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void onTickPre(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        
        // 确保Naven已初始化
        if (!navenInitialized) {
            navenInitialized = true;
            Naven.getInstance();
        }
        
        // 在世界内时持续确保音乐已停止（单次触发不可靠）
        if (mc.level != null && MenuMusicPlayer.getInstance().isPlaying()) {
            MenuMusicPlayer.getInstance().stop();
        }
        
        Naven.getInstance().getEventManager().call(new EventRunTicks(EventType.PRE));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void onTickPost(CallbackInfo ci) {
        Naven.getInstance().getEventManager().call(new EventRunTicks(EventType.POST));
    }
}