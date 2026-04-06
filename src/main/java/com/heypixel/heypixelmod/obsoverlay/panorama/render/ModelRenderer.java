package com.heypixel.heypixelmod.obsoverlay.panorama.render;

import lombok.Getter;
import com.heypixel.heypixelmod.obsoverlay.panorama.Resource;
import com.heypixel.heypixelmod.obsoverlay.panorama.render.model.AbstractModel;
import com.heypixel.heypixelmod.obsoverlay.panorama.render.shader.ShaderProgram;
import com.heypixel.heypixelmod.obsoverlay.panorama.scene.Transform;
import org.jetbrains.annotations.NotNull;

@Getter
public final class ModelRenderer implements Resource {

    @Getter
    private final Transform transform   = new Transform();

    private final AbstractModel model;
    private final ShaderProgram shader;

    public ModelRenderer(@NotNull AbstractModel model, @NotNull ShaderProgram shader) {
        this.model = model;
        this.shader = shader;
    }

    public void render() {
        this.model.draw(this.shader);
    }

    @Override
    public void free() {
        this.model.free();
        this.shader.free();
    }
}
