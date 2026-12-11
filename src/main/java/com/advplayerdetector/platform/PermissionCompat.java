package com.advplayerdetector.platform;

import net.minecraft.commands.CommandSourceStack;

/**
 * 跨版本命令源权限。
 * 1.21.11+ 使用 PermissionSet，旧版本使用 int 权限等级。
 */
public final class PermissionCompat {

    private PermissionCompat() {
    }

    public static CommandSourceStack withPermission(CommandSourceStack source, int level) {
        //? if >=1.21.11 {
        /*return source.withPermission(level >= 2
                ? net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER
                : net.minecraft.server.permissions.LevelBasedPermissionSet.MODERATOR);
        *///?} else {
        return source.withPermission(level);
        //?}
    }
}
