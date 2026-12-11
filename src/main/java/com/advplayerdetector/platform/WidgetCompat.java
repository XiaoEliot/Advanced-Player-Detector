package com.advplayerdetector.platform;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * 跨版本控件访问。
 * 1.19.3+ 使用 getX/getY/setY，1.18/1.19.2 使用公开字段 x/y。
 */
public final class WidgetCompat {

    private WidgetCompat() {
    }

    public static int getX(AbstractWidget widget) {
        //? if >=1.19.3 {
        return widget.getX();
        //?} else {
        /*return widget.x;
        *///?}
    }

    public static int getY(AbstractWidget widget) {
        //? if >=1.19.3 {
        return widget.getY();
        //?} else {
        /*return widget.y;
        *///?}
    }

    public static void setY(AbstractWidget widget, int y) {
        //? if >=1.19.3 {
        widget.setY(y);
        //?} else {
        /*widget.y = y;
        *///?}
    }

    public static void setHint(EditBox box, Component hint) {
        //? if >=1.19.4 {
        box.setHint(hint);
        //?} else {
        /*box.setSuggestion(hint.getString());
        *///?}
    }

    public static void setVisible(AbstractWidget widget, boolean visible) {
        //? if >=26.4 {
        /*widget.setVisible(visible);
        *///?} else {
        widget.visible = visible;
        //?}
    }

    public static boolean isVisible(AbstractWidget widget) {
        //? if >=26.4 {
        /*return widget.isVisible();
        *///?} else {
        return widget.visible;
        //?}
    }
}
