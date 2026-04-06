package com.heypixel.heypixelmod.obsoverlay.panorama.render.shader.program;

import com.heypixel.heypixelmod.obsoverlay.panorama.render.DefaultVertexFormats;
import com.heypixel.heypixelmod.obsoverlay.panorama.render.shader.*;
import org.jetbrains.annotations.NotNull;

public final class TitleShader extends ShaderProgram {

    public final AbstractUniform uMaskSampler;
    public final AbstractUniform uBackgroundSampler;

    public TitleShader(@NotNull ShaderManager manager) {

        super(
                manager,
                Shaders.Vertex.BLIT,
                Shaders.Fragment.FANCY_BACKGROUND,
                DefaultVertexFormats.BLIT_SCREEN,
                UniformDefinition.builder()
                        .add("uMaskSampler",        UniformType.SAMPLER)
                        .add("uBackgroundSampler",  UniformType.SAMPLER)
                        .build()
        );

        this.uMaskSampler               = this.getUniform("uMaskSampler");
        this.uBackgroundSampler         = this.getUniform("uBackgroundSampler");
    }

}
