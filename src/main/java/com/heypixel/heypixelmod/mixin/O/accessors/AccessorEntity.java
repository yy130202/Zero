package com.heypixel.heypixelmod.mixin.O.accessors;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Entity.class)
public interface AccessorEntity {
    @Accessor(value = "yRot")
    float getYRot();
    
    @Accessor(value = "yRot")
    void setYRot(float value);
    
    @Accessor(value = "xRot")
    float getXRot();
    
    @Accessor(value = "xRot")
    void setXRot(float value);
    
    @Accessor(value = "yRotO")
    float getYRotO();
    
    @Accessor(value = "yRotO")
    void setYRotO(float value);
    
    @Accessor(value = "xRotO")
    float getXRotO();
    
    @Accessor(value = "xRotO")
    void setXRotO(float value);
    
    // Legacy aliases - same as above but with different names
    @Accessor(value = "yRotO")
    float getPreviousYRot();
    
    @Accessor(value = "xRotO")
    float getPreviousXRot();
}
