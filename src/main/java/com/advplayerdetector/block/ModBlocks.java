package com.advplayerdetector.block;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.platform.Id;
import com.advplayerdetector.platform.RegistryCompat;
import net.minecraft.world.level.block.Block;

public class ModBlocks {
    public static final Block PLAYER_DETECTOR_BLOCK = RegistryCompat.registerBlock(
            Id.of("player_detector_block"),
            new PlayerDetectorBlock()
    );

    public static void register() {
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Registering blocks...");
    }
}
