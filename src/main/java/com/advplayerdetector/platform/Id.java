package com.advplayerdetector.platform;

import com.advplayerdetector.AdvPlayerDetectorMod;
import net.minecraft.resources.ResourceLocation;

/**
 * 跨版本 ResourceLocation 构造器。
 * 1.21+ 移除了公开构造器，改用 fromNamespaceAndPath。
 */
public final class Id {

    private Id() {
    }

    public static ResourceLocation of(String path) {
        //? if >=1.21 {
        /*return ResourceLocation.fromNamespaceAndPath(AdvPlayerDetectorMod.MOD_ID, path);
        *///?} else {
        return new ResourceLocation(AdvPlayerDetectorMod.MOD_ID, path);
        //?}
    }
}
