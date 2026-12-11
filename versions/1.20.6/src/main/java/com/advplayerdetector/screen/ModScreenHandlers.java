package com.advplayerdetector.screen;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.platform.Id;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;

public class ModScreenHandlers {
    public static final MenuType<PlayerDetectorScreenHandler> PLAYER_DETECTOR =
            Registry.register(
                    BuiltInRegistries.MENU,
                    Id.of("player_detector"),
                    new ExtendedScreenHandlerType<>(
                            PlayerDetectorScreenHandler::new,
                            DetectorScreenData.PACKET_CODEC)
            );

    public static void register() {
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Registering screen handlers...");
    }
}
