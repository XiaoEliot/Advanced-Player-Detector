package com.advplayerdetector.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * 跨版本玩家世界访问。
 * 1.20+ 使用 serverLevel()，1.19 及更早使用 getLevel()。
 */
public final class PlayerCompat {

    private PlayerCompat() {
    }

    public static ServerLevel level(ServerPlayer player) {
        //? if >=1.21.11 {
        /*return player.level();
        *///?} else if >=1.20 {
        return player.serverLevel();
        //?} else {
        /*return player.getLevel();
        *///?}
    }

    /** 向玩家发送消息；overlay 为 true 时显示在物品栏上方 */
    public static void message(Player player, Component text, boolean overlay) {
        //? if >=26.4 {
        /*if (overlay) {
            player.sendOverlayMessage(text);
        } else {
            player.sendSystemMessage(text);
        }
        *///?} else {
        player.displayClientMessage(text, overlay);
        //?}
    }
}
