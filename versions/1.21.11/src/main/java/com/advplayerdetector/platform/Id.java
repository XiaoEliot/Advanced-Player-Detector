package com.advplayerdetector.platform;

import com.advplayerdetector.AdvPlayerDetectorMod;
import net.minecraft.resources.Identifier;

/**
 * 1.21.11 的 Identifier 构造器。
 * 该版本将 ResourceLocation 重命名为 Identifier。
 */
public final class Id {

    private Id() {
    }

    public static Identifier of(String path) {
        return Identifier.fromNamespaceAndPath(AdvPlayerDetectorMod.MOD_ID, path);
    }
}
