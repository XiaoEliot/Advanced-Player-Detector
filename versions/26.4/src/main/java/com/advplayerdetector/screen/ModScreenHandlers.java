package com.advplayerdetector.screen;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.platform.Id;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;

/**
 * 26.4 的菜单类型注册。
 * Fabric 将 screenhandler API 重命名为 menu API。
 */
public class ModScreenHandlers {
    public static final MenuType<PlayerDetectorScreenHandler> PLAYER_DETECTOR =
            Registry.register(
                    BuiltInRegistries.MENU,
                    Id.of("player_detector"),
                    new ExtendedMenuType<>(
                            PlayerDetectorScreenHandler::new,
                            DetectorScreenData.PACKET_CODEC)
            );

    public static void register() {
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Registering screen handlers...");
    }
}
