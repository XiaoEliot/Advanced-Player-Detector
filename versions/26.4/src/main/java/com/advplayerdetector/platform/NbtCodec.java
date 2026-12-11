package com.advplayerdetector.platform;

import com.advplayerdetector.CommandEntry;
import com.advplayerdetector.core.DetectorConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.21.11 的 NBT 编解码实现。
 *
 * <p>方块实体改用 ValueOutput / ValueInput 数据 API，GUI 与网络仍使用 CompoundTag。
 * 两条路径写入的键名完全一致，保证跨版本存档可平滑升级。
 */
public final class NbtCodec {

    private NbtCodec() {
    }

    // ═══════════════════════════════════════════════
    //  CompoundTag（GUI / 网络）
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

    // ═══════════════════════════════════════════════
    //  ValueOutput / ValueInput（方块实体）
    // ═══════════════════════════════════════════════

    public static void writeConfig(ValueOutput out, DetectorConfig config) {
        out.putInt("DetectionMode", config.detectionMode);
        out.putDouble("P1X", config.p1x);
        out.putDouble("P1Y", config.p1y);
        out.putDouble("P1Z", config.p1z);
        out.putDouble("P2X", config.p2x);
        out.putDouble("P2Y", config.p2y);
        out.putDouble("P2Z", config.p2z);
        out.putBoolean("CoordsExact", true);
        out.putInt("DetectionInterval", config.detectionIntervalTicks);
        out.putInt("MatchMode", config.matchMode);
        out.putInt("EntryDirection", config.entryDirection);
        writeCommandList(out, "Commands", config.commands);
        out.putBoolean("AbortOnLeave", config.abortOnLeave);
        out.putBoolean("FallbackEnabled", config.fallbackEnabled);
        writeCommandList(out, "FallbackCommands", config.fallbackCommands);
        out.putInt("ConflictStrategy", config.conflictStrategy);
        out.putBoolean("ExecuteAsConsole", config.executeAsConsole);
        out.putInt("RedstoneMode", config.redstoneMode);
        out.putInt("PulseDuration", config.pulseDuration);
        out.putInt("RedstoneStrength", config.redstoneStrength);
    }

    public static DetectorConfig readConfig(ValueInput in) {
        DetectorConfig config = new DetectorConfig();
        config.detectionMode = in.getIntOr("DetectionMode", 0);

        // 旧存档没有 CoordsExact 标记，其区域盒子为 [min, max + 1]
        boolean legacy = !in.getBooleanOr("CoordsExact", false);

        double x1 = in.getDoubleOr("P1X", 0.0);
        double y1 = in.getDoubleOr("P1Y", 0.0);
        double z1 = in.getDoubleOr("P1Z", 0.0);
        double x2 = in.getDoubleOr("P2X", 0.0);
        double y2 = in.getDoubleOr("P2Y", 0.0);
        double z2 = in.getDoubleOr("P2Z", 0.0);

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

        config.detectionIntervalTicks = in.getIntOr("DetectionInterval", 0);
        config.matchMode = in.getIntOr("MatchMode", 0);
        config.entryDirection = in.getIntOr("EntryDirection", 0);
        config.commands = readCommandList(in, "Commands");
        config.abortOnLeave = in.getBooleanOr("AbortOnLeave", false);
        config.fallbackEnabled = in.getBooleanOr("FallbackEnabled", false);
        config.fallbackCommands = readCommandList(in, "FallbackCommands");
        config.conflictStrategy = in.getIntOr("ConflictStrategy", 0);
        config.executeAsConsole = in.getBooleanOr("ExecuteAsConsole", false);
        config.redstoneMode = in.getIntOr("RedstoneMode", 0);
        config.pulseDuration = in.getIntOr("PulseDuration", 0);
        config.redstoneStrength = in.getIntOr("RedstoneStrength", 0);

        config.clamp();
        return config;
    }

    private static void writeCommandList(ValueOutput out, String key, List<CommandEntry> entries) {
        ValueOutput.TypedOutputList<CompoundTag> list = out.list(key, CompoundTag.CODEC);
        for (CommandEntry entry : entries) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Command", entry.command());
            tag.putInt("Delay", entry.delayTicks());
            list.add(tag);
        }
    }

    private static List<CommandEntry> readCommandList(ValueInput in, String key) {
        List<CommandEntry> entries = new ArrayList<>();
        in.listOrEmpty(key, CompoundTag.CODEC).stream().forEach(tag ->
                entries.add(new CommandEntry(tag.getStringOr("Command", ""), tag.getIntOr("Delay", 0))));
        return entries;
    }
}
