package com.advplayerdetector.blockentity;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.block.ModBlocks;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModBlockEntities {
    public static final BlockEntityType<PlayerDetectorBlockEntity> PLAYER_DETECTOR_BE =
            Registry.register(
                    Registries.BLOCK_ENTITY_TYPE,
                    new Identifier(AdvPlayerDetectorMod.MOD_ID, "player_detector_be"),
                    FabricBlockEntityTypeBuilder.create(
                            PlayerDetectorBlockEntity::new,
                            ModBlocks.PLAYER_DETECTOR_BLOCK
                    ).build()
            );

    public static void register() {
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Registering block entities...");
    }
}
