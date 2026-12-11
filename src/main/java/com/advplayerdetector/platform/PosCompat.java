package com.advplayerdetector.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * 跨版本方块坐标访问。
 * 1.19.4+ 使用 BlockPos.getCenter()，1.18/1.19.2 使用 Vec3.atCenterOf()。
 */
public final class PosCompat {

    private PosCompat() {
    }

    public static Vec3 center(BlockPos pos) {
        //? if >=26.4 {
        /*return Vec3.atCenterOf(pos);
        *///?} else if >=1.19.4 {
        return pos.getCenter();
        //?} else {
        /*return Vec3.atCenterOf(pos);
        *///?}
    }
}
