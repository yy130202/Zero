package net.quepierts.endfieldpanorama.forge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Custom loading overlay - currently disabled for Forge 1.20.1
 * 
 * The earlywindow rendering requires additional runtime integration work.
 * This class falls back to vanilla loading overlay behavior.
 */
@SuppressWarnings("unused")
public final class Overlay extends LoadingOverlay {

    public Overlay(
            Minecraft minecraft,
            ReloadInstance reload,
            Consumer<Optional<Throwable>> onFinish,
            boolean fadeIn
    ) {
        super(minecraft, reload, onFinish, fadeIn);
    }

    @Override
    public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Use vanilla rendering for now
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

}