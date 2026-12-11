package com.advplayerdetector.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * 跨版本文本组件构造。
 * 1.19+ 使用 Component.translatable/literal，1.18 使用 TranslatableComponent/TextComponent。
 */
public final class TextCompat {

    private TextCompat() {
    }

    public static MutableComponent translatable(String key, Object... args) {
        //? if >=1.19 {
        return Component.translatable(key, args);
        //?} else {
        /*return new net.minecraft.network.chat.TranslatableComponent(key, args);
        *///?}
    }

    public static MutableComponent literal(String text) {
        //? if >=1.19 {
        return Component.literal(text);
        //?} else {
        /*return new net.minecraft.network.chat.TextComponent(text);
        *///?}
    }
}
