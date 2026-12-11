package com.advplayerdetector.platform;

import com.advplayerdetector.CommandEntry;
import com.advplayerdetector.core.DetectorConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.20.4 的 NBT 编解码实现。
 * 其他版本在各自版本目录下提供同名类，保持 core 层不依赖 NBT API。
 */
public final class NbtCodec {

    private NbtCodec() {
    }

    // ═══════════════════════════════════════════════
    //  配置读写
    // ═══════════════════════════════════════════════

    public static void writeConfig(CompoundTag nbt, DetectorConfig config) {
        nbt.putInt("DetectionMode", config.detectionMode);
        nbt.putDouble("P1X", config.p1x);
        nbt.putDouble("P1Y", config.p1y);
        nbt.putDouble("P1Z", config.p1z);
        nbt.putDouble("P2X", config.p2x);
        nbt.putDouble("P2Y", config.p2y);
        nbt.putDouble("P2Z", config.p2z);
        // 标记坐标已是「精确边界」格式，读取时据此判断是否需要迁移旧存档
        nbt.putBoolean("CoordsExact", true);
        nbt.putInt("DetectionInterval", config.detectionIntervalTicks);
        nbt.putInt("MatchMode", config.matchMode);
        nbt.putInt("EntryDirection", config.entryDirection);
        writeCommandList(nbt, "Commands", config.commands);
        nbt.putBoolean("AbortOnLeave", config.abortOnLeave);
        nbt.putBoolean("FallbackEnabled", config.fallbackEnabled);
        writeCommandList(nbt, "FallbackCommands", config.fallbackCommands);
        nbt.putInt("ConflictStrategy", config.conflictStrategy);
        nbt.putBoolean("ExecuteAsConsole", config.executeAsConsole);
        nbt.putInt("RedstoneMode", config.redstoneMode);
        nbt.putInt("PulseDuration", config.pulseDuration);
        nbt.putInt("RedstoneStrength", config.redstoneStrength);
    }

    public static DetectorConfig readConfig(CompoundTag nbt) {
        DetectorConfig config = new DetectorConfig();
        config.detectionMode = NbtCompat.getInt(nbt, "DetectionMode");

        // 旧存档没有 CoordsExact 标记，其区域盒子为 [min, max + 1]
        boolean legacy = !nbt.contains("CoordsExact");

        // getDouble 兼容旧的 INT 标签；clamp() 会做防御性收敛
        double x1 = NbtCompat.getDouble(nbt, "P1X");
        double y1 = NbtCompat.getDouble(nbt, "P1Y");
        double z1 = NbtCompat.getDouble(nbt, "P1Z");
        double x2 = NbtCompat.getDouble(nbt, "P2X");
        double y2 = NbtCompat.getDouble(nbt, "P2Y");
        double z2 = NbtCompat.getDouble(nbt, "P2Z");

        if (legacy && config.detectionMode == DetectorConfig.MODE_AABB) {
            // 迁移：旧盒子的 max 侧是「方块下标 + 1」，换算成精确边界
            double nx1 = Math.min(x1, x2);
            double ny1 = Math.min(y1, y2);
            double nz1 = Math.min(z1, z2);
            x2 = Math.max(x1, x2) + 1.0;
            y2 = Math.max(y1, y2) + 1.0;
            z2 = Math.max(z1, z2) + 1.0;
            x1 = nx1;
            y1 = ny1;
            z1 = nz1;
        }
        config.p1x = x1;
        config.p1y = y1;
        config.p1z = z1;
        config.p2x = x2;
        config.p2y = y2;
        config.p2z = z2;

        config.detectionIntervalTicks = NbtCompat.getInt(nbt, "DetectionInterval");
        config.matchMode = NbtCompat.getInt(nbt, "MatchMode");
        config.entryDirection = NbtCompat.getInt(nbt, "EntryDirection");
        config.commands = readCommandList(nbt, "Commands");
        config.abortOnLeave = NbtCompat.getBoolean(nbt, "AbortOnLeave");
        config.fallbackEnabled = NbtCompat.getBoolean(nbt, "FallbackEnabled");
        config.fallbackCommands = readCommandList(nbt, "FallbackCommands");
        config.conflictStrategy = NbtCompat.getInt(nbt, "ConflictStrategy");
        config.executeAsConsole = NbtCompat.getBoolean(nbt, "ExecuteAsConsole");
        config.redstoneMode = NbtCompat.getInt(nbt, "RedstoneMode");
        config.pulseDuration = NbtCompat.getInt(nbt, "PulseDuration");
        config.redstoneStrength = NbtCompat.getInt(nbt, "RedstoneStrength");

        config.clamp();
        return config;
    }

    // ═══════════════════════════════════════════════
    //  指令列表读写
    // ═══════════════════════════════════════════════

    public static void writeCommandList(CompoundTag root, String key, List<CommandEntry> entries) {
        ListTag list = new ListTag();
        for (CommandEntry entry : entries) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Command", entry.command());
            tag.putInt("Delay", entry.delayTicks());
            list.add(tag);
        }
        root.put(key, list);
    }

    public static List<CommandEntry> readCommandList(CompoundTag root, String key) {
        List<CommandEntry> entries = new ArrayList<>();
        if (root.contains(key)) {
            ListTag list = NbtCompat.getList(root, key);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag tag = NbtCompat.getCompound(list, i);
                entries.add(new CommandEntry(NbtCompat.getString(tag, "Command"), NbtCompat.getInt(tag, "Delay")));
            }
        }
        return entries;
    }
}
