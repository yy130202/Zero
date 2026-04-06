package com.heypixel.heypixelmod.obsoverlay.panorama.animation;

public interface AnimationStateView extends WritableTarget {

    int getCursor(int cid);

    void setCursor(int cid, int cursor);

}
