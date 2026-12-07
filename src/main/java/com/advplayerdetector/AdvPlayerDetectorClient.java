package com.advplayerdetector;

import com.advplayerdetector.screen.ModScreenHandlers;
import com.advplayerdetector.screen.PlayerDetectorScreen;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screen.ingame.HandledScreens;

public class AdvPlayerDetectorClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HandledScreens.register(ModScreenHandlers.PLAYER_DETECTOR, PlayerDetectorScreen::new);
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Client initialized.");
    }
}
