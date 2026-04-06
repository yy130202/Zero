package com.heypixel.heypixelmod.obsoverlay.panorama;

public interface Resource {
    void free();

    default void bind() {}

    default void unbind() {}
}
