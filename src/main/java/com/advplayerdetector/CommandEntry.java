package com.advplayerdetector;

/**
 * 指令条目：纯数据 record，不依赖任何 Minecraft 类型。
 * NBT 序列化由平台层的 NbtCodec 负责。
 */
public record CommandEntry(String command, int delayTicks) {
}
