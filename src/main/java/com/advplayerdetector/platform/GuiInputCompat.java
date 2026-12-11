package com.advplayerdetector.platform;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.world.entity.player.Player;

/**
 * 跨版本 GUI 输入兼容。
 * 1.21.11+ 使用 KeyEvent / MouseButtonEvent，旧版本使用原始 int 参数。
 */
public final class GuiInputCompat {

    private GuiInputCompat() {
    }

    public static boolean keyPressed(EditBox box, int keyCode, int scanCode, int modifiers) {
        //? if >=26.4 {
        /*return box.keyPressed(new net.minecraft.client.input.KeyEvent(keyCode, scanCode, modifiers, false));
        *///?} else if >=1.21.11 {
        /*return box.keyPressed(new net.minecraft.client.input.KeyEvent(keyCode, scanCode, modifiers));
        *///?} else {
        return box.keyPressed(keyCode, scanCode, modifiers);
        //?}
    }

    public static boolean matches(KeyMapping mapping, int keyCode, int scanCode) {
        //? if >=26.4 {
        /*return mapping.matches(new net.minecraft.client.input.KeyEvent(keyCode, scanCode, 0, false));
        *///?} else if >=1.21.11 {
        /*return mapping.matches(new net.minecraft.client.input.KeyEvent(keyCode, scanCode, 0));
        *///?} else {
        return mapping.matches(keyCode, scanCode);
        //?}
    }

    public static boolean hasPermission(Player player, int level) {
        //? if >=1.21.11 {
        /*return player.permissions().hasPermission(level >= 2
                ? net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER
                : net.minecraft.server.permissions.Permissions.COMMANDS_MODERATOR);
        *///?} else {
        return player.hasPermissions(level);
        //?}
    }
}
