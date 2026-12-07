package com.advplayerdetector.block;

import com.advplayerdetector.AdvPlayerDetectorMod;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModBlocks {
    public static final Block PLAYER_DETECTOR_BLOCK = Registry.register(
            Registries.BLOCK,
            new Identifier(AdvPlayerDetectorMod.MOD_ID, "player_detector_block"),
            new PlayerDetectorBlock()
    );

    public static void register() {
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Registering blocks...");
    }
}
