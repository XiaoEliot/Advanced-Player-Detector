package com.advplayerdetector.platform;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSourceStack;

/**
 * 跨版本客户端命令源。
 * 1.21.4+ 移除了 LocalPlayer.createCommandSourceStack()，改为手动构造。
 */
public final class CommandSourceCompat {

    private CommandSourceCompat() {
    }

    public static CommandSourceStack clientSource(LocalPlayer player) {
        //? if >=26.4 {
        /*return new CommandSourceStack(
                net.minecraft.commands.CommandSource.NULL,
                player.position(),
                net.minecraft.world.phys.Vec2.ZERO,
                null,
                net.minecraft.server.permissions.PermissionSet.NO_PERMISSIONS,
                null,
                player);
        *///?} else if >=1.21.11 {
        /*return new CommandSourceStack(
                net.minecraft.commands.CommandSource.NULL,
                player.position(),
                net.minecraft.world.phys.Vec2.ZERO,
                null,
                net.minecraft.server.permissions.PermissionSet.NO_PERMISSIONS,
                player.getName().getString(),
                player.getDisplayName(),
                null,
                player);
        *///?} else if >=1.21.4 {
        /*return new CommandSourceStack(
                net.minecraft.commands.CommandSource.NULL,
                player.position(),
                net.minecraft.world.phys.Vec2.ZERO,
                null,
                0,
                player.getName().getString(),
                player.getDisplayName(),
                null,
                player);
        *///?} else {
        return player.createCommandSourceStack();
        //?}
    }
}
