package com.advplayerdetector.blockentity;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.block.ModBlocks;
import com.advplayerdetector.platform.Id;
import com.advplayerdetector.platform.RegistryCompat;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class ModBlockEntities {
    public static final BlockEntityType<PlayerDetectorBlockEntity> PLAYER_DETECTOR_BE =
            RegistryCompat.registerBlockEntity(
                    Id.of("player_detector_be"),
                    FabricBlockEntityTypeBuilder.create(
                            PlayerDetectorBlockEntity::new,
                            ModBlocks.PLAYER_DETECTOR_BLOCK
                    ).build()
            );

    public static void register() {
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Registering block entities...");
    }
}
