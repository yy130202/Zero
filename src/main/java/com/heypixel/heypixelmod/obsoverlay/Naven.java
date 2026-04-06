package com.heypixel.heypixelmod.obsoverlay;

import cn.paradisemc.ZKMIndy;
import com.heypixel.heypixelmod.obsoverlay.commands.CommandManager;
import com.heypixel.heypixelmod.obsoverlay.events.api.EventManager;
import com.heypixel.heypixelmod.obsoverlay.events.api.EventTarget;
import com.heypixel.heypixelmod.obsoverlay.events.api.types.EventType;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventRunTicks;
import com.heypixel.heypixelmod.obsoverlay.events.impl.EventShutdown;
import com.heypixel.heypixelmod.obsoverlay.files.FileManager;
import com.heypixel.heypixelmod.obsoverlay.modules.ModuleManager;
import com.heypixel.heypixelmod.obsoverlay.modules.impl.render.ClickGUIModule;
import com.heypixel.heypixelmod.obsoverlay.ui.notification.NotificationManager;
import com.heypixel.heypixelmod.obsoverlay.utils.*;
import com.heypixel.heypixelmod.obsoverlay.utils.renderer.Fonts;
import com.heypixel.heypixelmod.obsoverlay.utils.renderer.PostProcessRenderer;
import com.heypixel.heypixelmod.obsoverlay.utils.renderer.Shaders;
import com.heypixel.heypixelmod.obsoverlay.utils.rotation.RotationManager;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.Skia;
import com.heypixel.heypixelmod.obsoverlay.utils.skia.context.SkiaContext;
import com.heypixel.heypixelmod.obsoverlay.values.HasValueManager;
import com.heypixel.heypixelmod.obsoverlay.values.ValueManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;

import java.awt.*;
import java.io.IOException;

@ZKMIndy
public class Naven {
    public static final String CLIENT_NAME = "Zero";
    public static final String CLIENT_DISPLAY_NAME = CLIENT_NAME + " - " + Version.getVersion();
    public static float TICK_TIMER = 1.0F;
    public static int skipTicks;
    private static volatile Naven instance;
    public boolean canPlaySound = false;
    private EventManager eventManager;
    private EventWrapper eventWrapper;
    private ValueManager valueManager;
    private HasValueManager hasValueManager;
    private RotationManager rotationManager;
    private ModuleManager moduleManager;
    private CommandManager commandManager;
    private FileManager fileManager;
    private NotificationManager notificationManager;
    private boolean initialized = false;

    private Naven() {
        // 构造函数不执行初始化，等待显式调用 init()
    }

    public static Naven getInstance() {
        if (instance == null) {
            synchronized (Naven.class) {
                if (instance == null) {
                    instance = new Naven();
                    instance.init();
                }
            }
        }
        return instance;
    }
    
    /**
     * 在渲染线程初始化客户端
     */
    public static void initializeOnRenderThread() {
        if (instance == null || !instance.initialized) {
            RenderSystem.recordRenderCall(() -> {
                try {
                    Naven.getInstance();
                } catch (Exception e) {
                    System.err.println("Failed to load client");
                    e.printStackTrace(System.err);
                }
            });
        }
    }

    private void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        
        this.eventManager = new EventManager();
        Window window = Minecraft.getInstance().getWindow();
        SkiaContext.createSurface(window.getWidth(), window.getHeight());
        Shaders.init();
        PostProcessRenderer.init();

        try {
            Fonts.loadFonts();
        } catch (IOException var2) {
            throw new RuntimeException(var2);
        } catch (FontFormatException var3) {
            throw new RuntimeException(var3);
        }

        this.eventWrapper = new EventWrapper();
        this.valueManager = new ValueManager();
        this.hasValueManager = new HasValueManager();
        this.moduleManager = ModuleManager.b("加载客户端");
        this.rotationManager = new RotationManager();
        this.commandManager = new CommandManager();
        this.fileManager = new FileManager();
        this.notificationManager = new NotificationManager();
        this.fileManager.load();
        this.moduleManager.getModule(ClickGUIModule.class).setEnabled(false);
        this.eventManager.register(this);
        this.eventManager.register(this.eventWrapper);
        this.eventManager.register(new RotationManager());
        this.eventManager.register(new NetworkUtils());
        this.eventManager.register(new ServerUtils());
        this.eventManager.register(new EntityWatcher());
        this.eventManager.register(new Skia.SkiaEventHandler());
        MinecraftForge.EVENT_BUS.register(this.eventWrapper);
        canPlaySound = true;
    }

    @EventTarget
    public void onShutdown(EventShutdown e) {
        this.fileManager.save();
        LogUtils.close();
    }

    @EventTarget(0)
    public void onEarlyTick(EventRunTicks e) {
        if (e.type() == EventType.PRE) {
            TickTimeHelper.update();
        }
    }

    public EventManager getEventManager() {
        return this.eventManager;
    }

    public EventWrapper getEventWrapper() {
        return this.eventWrapper;
    }

    public ValueManager getValueManager() {
        return this.valueManager;
    }

    public HasValueManager getHasValueManager() {
        return this.hasValueManager;
    }

    public RotationManager getRotationManager() {
        return this.rotationManager;
    }

    public ModuleManager getModuleManager() {
        // 返回单例模块管理器
        return this.moduleManager;
    }

    public CommandManager getCommandManager() {
        return this.commandManager;
    }

    public FileManager getFileManager() {
        return this.fileManager;
    }

    public NotificationManager getNotificationManager() {
        return this.notificationManager;
    }
}
