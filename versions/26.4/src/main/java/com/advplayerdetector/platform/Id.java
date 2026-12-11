package com.advplayerdetector.platform;

import com.advplayerdetector.AdvPlayerDetectorMod;
import net.minecraft.resources.Identifier;

/**
 * 26.4 的 Identifier 构造器。
 */
public final class Id {

    private Id() {
    }

    public static Identifier of(String path) {
        return Identifier.fromNamespaceAndPath(AdvPlayerDetectorMod.MOD_ID, path);
    }
}
