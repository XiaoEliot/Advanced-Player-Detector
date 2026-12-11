package com.advplayerdetector.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

/**
 * 跨版本方块更新。
 * 1.21.5+ 使用 updateNeighborsAt，旧版本使用 blockUpdated。
 */
public final class LevelCompat {

    private LevelCompat() {
    }

    public static void updateNeighbors(ServerLevel level, BlockPos pos, Block block) {
        //? if >=1.21.5 {
        /*level.updateNeighborsAt(pos, block);
        *///?} else {
        level.blockUpdated(pos, block);
        //?}
    }
}
