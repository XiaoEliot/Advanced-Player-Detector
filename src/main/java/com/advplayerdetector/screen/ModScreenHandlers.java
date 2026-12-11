package com.advplayerdetector.screen;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.platform.Id;
import com.advplayerdetector.platform.RegistryCompat;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.world.inventory.MenuType;

public class ModScreenHandlers {
    public static final MenuType<PlayerDetectorScreenHandler> PLAYER_DETECTOR =
            RegistryCompat.registerMenu(
                    Id.of("player_detector"),
                    new ExtendedScreenHandlerType<>(PlayerDetectorScreenHandler::new)
            );

    public static void register() {
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Registering screen handlers...");
    }
}
