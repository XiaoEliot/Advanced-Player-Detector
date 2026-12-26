package com.advplayerdetector.item;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.block.ModBlocks;
import com.advplayerdetector.platform.Id;
import com.advplayerdetector.platform.RegistryCompat;
//? if >=26.4 {
/*import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
*///?} else {
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
//?}
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public class ModItems {
    public static final BlockItem PLAYER_DETECTOR_BLOCK_ITEM = (BlockItem) RegistryCompat.registerItem(
            Id.of("player_detector_block"),
            new BlockItem(ModBlocks.PLAYER_DETECTOR_BLOCK, new Item.Properties()
                    //? if >=1.21.4 {
                    /*.setId(net.minecraft.resources.ResourceKey.create(
                            net.minecraft.core.registries.Registries.ITEM, Id.of("player_detector_block")))
                    *///?}
            )
    );

    /** 选区杖：右键检测器关联，右键空气依次设定两个角点 */
    public static final Item SELECTION_WAND = RegistryCompat.registerItem(
            Id.of("selection_wand"),
            new SelectionWandItem(new Item.Properties().stacksTo(1)
                    //? if >=1.21.4 {
                    /*.setId(net.minecraft.resources.ResourceKey.create(
                            net.minecraft.core.registries.Registries.ITEM, Id.of("selection_wand")))
                    *///?}
            )
    );

    public static void register() {
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Registering items...");

        // 将物品添加到创造模式的"红石"标签页
        //? if >=26.4 {
        /*CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(output -> {
            output.accept(PLAYER_DETECTOR_BLOCK_ITEM);
            output.accept(SELECTION_WAND);
        });
        *///?} else {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(entries -> {
            entries.accept(PLAYER_DETECTOR_BLOCK_ITEM);
            entries.accept(SELECTION_WAND);
        });
        //?}
    }
}
