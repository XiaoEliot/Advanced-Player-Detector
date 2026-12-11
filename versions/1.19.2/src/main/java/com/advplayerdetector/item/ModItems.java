package com.advplayerdetector.item;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.block.ModBlocks;
import com.advplayerdetector.platform.Id;
import com.advplayerdetector.platform.RegistryCompat;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

/**
 * 1.19.2 及更早版本的物品注册。
 * 创造模式标签页由 CreativeModeTabMixin 注入。
 */
public class ModItems {
    public static final BlockItem PLAYER_DETECTOR_BLOCK_ITEM = (BlockItem) RegistryCompat.registerItem(
            Id.of("player_detector_block"),
            new BlockItem(ModBlocks.PLAYER_DETECTOR_BLOCK, new Item.Properties())
    );

    /** 选区杖：右键检测器关联，右键空气依次设定两个角点 */
    public static final Item SELECTION_WAND = RegistryCompat.registerItem(
            Id.of("selection_wand"),
            new SelectionWandItem(new Item.Properties().stacksTo(1))
    );

    public static void register() {
        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Registering items...");
    }
}
