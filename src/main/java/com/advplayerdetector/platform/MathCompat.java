package com.advplayerdetector.platform;

/**
 * 跨版本数值工具。
 * 26.4 移除了 Mth.clamp，改用 Java 21+ 的 Math.clamp。
 */
public final class MathCompat {

    private MathCompat() {
    }

    public static int clamp(int value, int min, int max) {
        //? if >=26.4 {
        /*return Math.clamp(value, min, max);
        *///?} else {
        return net.minecraft.util.Mth.clamp(value, min, max);
        //?}
    }
}
