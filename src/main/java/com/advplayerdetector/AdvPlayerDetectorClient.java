package com.advplayerdetector;

import com.advplayerdetector.screen.ModScreenHandlers;
import com.advplayerdetector.screen.PlayerDetectorScreen;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

public class AdvPlayerDetectorClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        //? if >=26.4 {
        /*// 26.4 的菜单界面改为客户端注册表；Fabric 在客户端初始化完成后才冻结该注册表，
        // 因此这里直接写入 BuiltInClientRegistries.MENU_SCREEN 即可
        @SuppressWarnings("unchecked")
        net.minecraft.core.WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> menuScreens =
                (net.minecraft.core.WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>)
                        (net.minecraft.core.WritableRegistry<?>)
                                net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN;
        MenuScreens.register(menuScreens, ModScreenHandlers.PLAYER_DETECTOR, PlayerDetectorScreen::new);
        *///?} else {
        MenuScreens.register(ModScreenHandlers.PLAYER_DETECTOR, PlayerDetectorScreen::new);
        //?}
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Client initialized.");
    }
}
