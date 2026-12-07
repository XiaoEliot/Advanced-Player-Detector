package com.advplayerdetector.item;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.block.ModBlocks;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModItems {
    public static final BlockItem PLAYER_DETECTOR_BLOCK_ITEM = Registry.register(
            Registries.ITEM,
            new Identifier(AdvPlayerDetectorMod.MOD_ID, "player_detector_block"),
            new BlockItem(ModBlocks.PLAYER_DETECTOR_BLOCK, new Item.Settings())
    );

    /** 选区杖：右键检测器关联，右键空气依次设定两个角点 */
    public static final Item SELECTION_WAND = Registry.register(
            Registries.ITEM,
            new Identifier(AdvPlayerDetectorMod.MOD_ID, "selection_wand"),
            new SelectionWandItem(new Item.Settings().maxCount(1))
    );

    public static void register() {
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Registering items...");

        // 将物品添加到创造模式的"红石"标签页
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.REDSTONE).register(entries -> {
            entries.add(PLAYER_DETECTOR_BLOCK_ITEM);
            entries.add(SELECTION_WAND);
        });
    }
}
