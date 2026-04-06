package com.heypixel.heypixelmod.obsoverlay.panorama.render.shader.program;

import com.heypixel.heypixelmod.obsoverlay.panorama.render.DefaultVertexFormats;
import com.heypixel.heypixelmod.obsoverlay.panorama.render.shader.*;
import org.jetbrains.annotations.NotNull;

public final class TestShader extends ShaderProgram {

    public final AbstractUniform uTexture;

    public TestShader(@NotNull ShaderManager manager) {
        super(
                manager,
                Shaders.Vertex.BLIT,
                "test",
                DefaultVertexFormats.BLIT_SCREEN,
                UniformDefinition.builder()
                        .add("uTexture", UniformType.SAMPLER)
                        .build()
        );

        this.uTexture = this.getUniform("uTexture");

    }
}
