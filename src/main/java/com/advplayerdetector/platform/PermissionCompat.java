package com.advplayerdetector.platform;

import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * 跨版本权限兼容：
 * - 1.21.11+ 命令源权限使用 PermissionSet，旧版本使用 int 权限等级；
 * - 功能权限通过 Fabric Permissions API 判定（LuckPerms 等权限模组安装时生效），
 *   节点未定义或未安装权限模组时回退原版 OP 等级 2+。
 */
public final class PermissionCompat {

    /** 打开检测器 GUI 与保存配置 */
    public static final String NODE_EDIT = "adv_player_detector.edit";
    /** 选区杖绑定检测器与应用选区 */
    public static final String NODE_WAND = "adv_player_detector.wand";
    /** GUI 指令输入框 Tab 命令补全 */
    public static final String NODE_SUGGEST = "adv_player_detector.suggest";

    private PermissionCompat() {
    }

    /**
     * 权限节点判定：显式 TRUE/FALSE 以权限模组结论为准；
     * 未定义（TriState.DEFAULT）或未安装权限模组时回退原版 OP 等级 2+。
     */
    public static boolean hasPermission(Player player, String node) {
        // 权限判定只在服务端进行，非服务端玩家一律拒绝（避免客户端伪造本地状态）
        if (!(player instanceof ServerPlayer)) {
            return false;
        }
        TriState state = Permissions.getPermissionValue(player, node);
        if (state == TriState.TRUE) {
            return true;
        }
        if (state == TriState.FALSE) {
            return false;
        }
        return hasVanillaPermission(player, 2);
    }

    /**
     * 原版 OP 等级校验（跨版本兼容）。
     */
    public static boolean hasVanillaPermission(Player player, int level) {
        //? if >=1.21.11 {
        /*return player.permissions().hasPermission(level >= 2
                ? net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER
                : net.minecraft.server.permissions.Permissions.COMMANDS_MODERATOR);
        *///?} else {
        return player.hasPermissions(level);
        //?}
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
