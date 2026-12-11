package com.advplayerdetector.platform;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/**
 * 跨版本命令执行。
 * 1.19+ 使用 performPrefixedCommand，1.18 使用 performCommand（需去掉前导 /）。
 */
public final class CommandCompat {

    private CommandCompat() {
    }

    public static void execute(Commands commands, CommandSourceStack source, String command) {
        //? if >=1.19 {
        commands.performPrefixedCommand(source, command);
        //?} else {
        /*commands.performCommand(source, command.startsWith("/") ? command.substring(1) : command);
        *///?}
    }
}
