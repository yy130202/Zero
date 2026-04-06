package net.quepierts.endfieldpanorama.forge;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.Minecraft;
import net.quepierts.endfieldpanorama.earlywindow.ResourceManager;
import net.quepierts.endfieldpanorama.earlywindow.MinecraftProfile;
import net.quepierts.endfieldpanorama.earlywindow.scene.RenderScene;
import org.jetbrains.annotations.NotNull;

public final class EndfieldPanoramaRenderer {

    private static EndfieldPanoramaRenderer instance;

    private RenderTarget mainTarget;

    private float cachedPartialTick;

    private RenderScene scene;
    private ResourceManager manager;
    private MinecraftProfile profile;

    private boolean triggered;
    private float triggerTimer;

    private EndfieldPanoramaRenderer() {
    }

    public void init() {
        Minecraft minecraft = Minecraft.getInstance();
        this.mainTarget = minecraft.getMainRenderTarget();
        
        this.manager = new ResourceManager();
        this.profile = new MinecraftProfile(minecraft.getUser().getName());
        this.scene = new RenderScene(this.manager, this.profile);
        
        // Resize to current window size
        var window = minecraft.getWindow();
        this.scene.resize(window.getWidth(), window.getHeight());
    }

    public void update(float partialTick) {
        this.cachedPartialTick = partialTick * 0.05f;
    }

    public void renderScene() {
        if (scene == null || mainTarget == null) return;
        
        var delta = this.cachedPartialTick;
        
        // Handle trigger animation
        if (!triggered && this.triggerTimer > 0.0f) {
            this.triggerTimer -= delta;

            if (this.triggerTimer <= 0.0f) {
                this.triggered = true;
                this.scene.trigger();
            }
        }

        this.mainTarget.bindWrite(false);
        this.scene.render(delta, () -> this.mainTarget.bindWrite(false));

        VertexBuffer.unbind();
    }

    public void resize(int width, int height) {
        if (this.scene != null) {
            this.scene.resize(width, height);
        }
    }

    public void destroy() {
        if (this.manager != null) {
            this.manager.free();
        }
    }

    public static void setup() {
        if (instance != null) {
            return;
        }

        instance = new EndfieldPanoramaRenderer();
        instance.init();
    }

    @NotNull
    public static EndfieldPanoramaRenderer getInstance() {
        return instance;
    }

    public static boolean setuped() {
        return instance != null && instance.scene != null;
    }

    public void trigger() {
        this.triggerTimer = 1.0f;
    }
}
