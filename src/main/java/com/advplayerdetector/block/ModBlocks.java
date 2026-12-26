package com.advplayerdetector.block;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.platform.Id;
import com.advplayerdetector.platform.RegistryCompat;
import net.minecraft.world.level.block.Block;

public class ModBlocks {
    /** 方块注册 ID 路径（需与 PlayerDetectorBlock 构造时设置的 Properties id 保持一致） */
    public static final String PLAYER_DETECTOR_BLOCK_ID = "player_detector_block";

    public static final Block PLAYER_DETECTOR_BLOCK = RegistryCompat.registerBlock(
            Id.of(PLAYER_DETECTOR_BLOCK_ID),
            new PlayerDetectorBlock()
    );

    public static void register() {
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Registering blocks...");
    }
}
