package com.advplayerdetector.mixin;

import com.advplayerdetector.item.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.19.2 及更早版本没有 ItemGroupEvents，
 * 通过注入原版红石标签页的 fillItemList 追加本模组物品。
 */
@Mixin(CreativeModeTab.class)
public class CreativeModeTabMixin {

    @Inject(method = "fillItemList", at = @At("TAIL"))
    private void advPlayerDetector$addItems(NonNullList<ItemStack> items, CallbackInfo ci) {
        CreativeModeTab self = (CreativeModeTab) (Object) this;
        if (self == CreativeModeTab.TAB_REDSTONE) {
            items.add(new ItemStack(ModItems.PLAYER_DETECTOR_BLOCK_ITEM));
            items.add(new ItemStack(ModItems.SELECTION_WAND));
        }
    }
}
