package com.advplayerdetector;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtElement;

import java.util.ArrayList;
import java.util.List;

public record CommandEntry(String command, int delayTicks) {

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("Command", command);
        nbt.putInt("Delay", delayTicks);
        return nbt;
    }

    public static CommandEntry fromNbt(NbtCompound nbt) {
        return new CommandEntry(nbt.getString("Command"), nbt.getInt("Delay"));
    }

    public static void writeList(NbtCompound root, String key, List<CommandEntry> entries) {
        NbtList list = new NbtList();
        for (CommandEntry entry : entries) {
            list.add(entry.toNbt());
        }
        root.put(key, list);
    }

    public static List<CommandEntry> readList(NbtCompound root, String key) {
        List<CommandEntry> entries = new ArrayList<>();
        if (root.contains(key, NbtElement.LIST_TYPE)) {
            NbtList list = root.getList(key, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                entries.add(CommandEntry.fromNbt(list.getCompound(i)));
            }
        }
        return entries;
    }
}
