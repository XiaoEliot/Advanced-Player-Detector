package com.advplayerdetector.platform;

import com.advplayerdetector.blockentity.PlayerDetectorBlockEntity;
import com.advplayerdetector.screen.PlayerDetectorScreenHandler;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * 跨版本注册表访问。
 * 1.19.3+ 使用 BuiltInRegistries，1.18/1.19.2 使用 Registry 静态字段。
 */
public final class RegistryCompat {

    private RegistryCompat() {
    }

    public static Block registerBlock(ResourceLocation id, Block block) {
        //? if >=1.19.3 {
        return Registry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK, id, block);
        //?} else {
        /*return Registry.register(Registry.BLOCK, id, block);
        *///?}
    }

    public static Item registerItem(ResourceLocation id, Item item) {
        //? if >=1.19.3 {
        return Registry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, id, item);
        //?} else {
        /*return Registry.register(Registry.ITEM, id, item);
        *///?}
    }

    public static BlockEntityType<PlayerDetectorBlockEntity> registerBlockEntity(
            ResourceLocation id, BlockEntityType<PlayerDetectorBlockEntity> type) {
        //? if >=1.19.3 {
        return Registry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE, id, type);
        //?} else {
        /*return Registry.register(Registry.BLOCK_ENTITY_TYPE, id, type);
        *///?}
    }

    public static MenuType<PlayerDetectorScreenHandler> registerMenu(
            ResourceLocation id, MenuType<PlayerDetectorScreenHandler> type) {
        //? if >=1.19.3 {
        return Registry.register(net.minecraft.core.registries.BuiltInRegistries.MENU, id, type);
        //?} else {
        /*return Registry.register(Registry.MENU, id, type);
        *///?}
    }
}
