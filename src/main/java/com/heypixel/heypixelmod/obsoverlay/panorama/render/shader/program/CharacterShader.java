package com.heypixel.heypixelmod.obsoverlay.panorama.render.shader.program;

import com.heypixel.heypixelmod.obsoverlay.panorama.render.DefaultVertexFormats;
import com.heypixel.heypixelmod.obsoverlay.panorama.render.shader.*;
import org.jetbrains.annotations.NotNull;

public final class CharacterShader extends ShaderProgram {

    public final AbstractUniform uModelMatrix;
    public final AbstractUniform uTexture;

    public CharacterShader(@NotNull ShaderManager manager) {

        super(
                manager,
                Shaders.Vertex.CHARACTER,
                Shaders.Fragment.CHARACTER,
                DefaultVertexFormats.CHARACTER,
                UniformDefinition.builder()
                        .add("uModelMatrix",    UniformType.MAT4)
                        .add("uTexture",        UniformType.SAMPLER)
                        .build()
        );

        this.uModelMatrix   = this.getUniform("uModelMatrix");
        this.uTexture       = this.getUniform("uTexture");

    }

}
