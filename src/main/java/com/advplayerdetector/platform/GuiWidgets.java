package com.advplayerdetector.platform;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * 跨版本按钮创建。
 * 1.19.3+ 使用 builder，1.18/1.19.2 使用旧构造器。
 */
public final class GuiWidgets {

    private GuiWidgets() {
    }

    public static Button button(int x, int y, int w, int h, Component text, Button.OnPress onPress) {
        //? if >=1.19.3 {
        return Button.builder(text, onPress).bounds(x, y, w, h).build();
        //?} else {
        /*return new Button(x, y, w, h, text, onPress);
        *///?}
    }
}
