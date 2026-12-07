package com.advplayerdetector.screen;

import com.advplayerdetector.AdvPlayerDetectorMod;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;

public class ModScreenHandlers {
    public static final ScreenHandlerType<PlayerDetectorScreenHandler> PLAYER_DETECTOR =
            Registry.register(
                    Registries.SCREEN_HANDLER,
                    new Identifier(AdvPlayerDetectorMod.MOD_ID, "player_detector"),
                    new ExtendedScreenHandlerType<>(PlayerDetectorScreenHandler::new)
            );

    public static void register() {
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Registering screen handlers...");
    }
}
