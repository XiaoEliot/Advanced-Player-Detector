package com.advplayerdetector.platform;

import com.advplayerdetector.blockentity.PlayerDetectorBlockEntity;
import com.advplayerdetector.screen.PlayerDetectorScreenHandler;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * 1.21.11 的注册表访问。
 * 该版本将 ResourceLocation 重命名为 Identifier。
 */
public final class RegistryCompat {

    private RegistryCompat() {
    }

    public static Block registerBlock(Identifier id, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, id, block);
    }

    public static Item registerItem(Identifier id, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    public static BlockEntityType<PlayerDetectorBlockEntity> registerBlockEntity(
            Identifier id, BlockEntityType<PlayerDetectorBlockEntity> type) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id, type);
    }

    public static MenuType<PlayerDetectorScreenHandler> registerMenu(
            Identifier id, MenuType<PlayerDetectorScreenHandler> type) {
        return Registry.register(BuiltInRegistries.MENU, id, type);
    }
}
