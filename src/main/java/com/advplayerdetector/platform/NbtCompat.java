package com.advplayerdetector.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/**
 * 跨版本 NBT 读取。
 * 1.21.5+ 的 getter 返回 Optional，改用 getXxxOr / getListOrEmpty。
 */
public final class NbtCompat {

    private NbtCompat() {
    }

    public static int getInt(CompoundTag nbt, String key) {
        //? if >=1.21.5 {
        /*return nbt.getIntOr(key, 0);
        *///?} else {
        return nbt.getInt(key);
        //?}
    }

    public static double getDouble(CompoundTag nbt, String key) {
        //? if >=1.21.5 {
        /*return nbt.getDoubleOr(key, 0.0);
        *///?} else {
        return nbt.getDouble(key);
        //?}
    }

    public static boolean getBoolean(CompoundTag nbt, String key) {
        //? if >=1.21.5 {
        /*return nbt.getBooleanOr(key, false);
        *///?} else {
        return nbt.getBoolean(key);
        //?}
    }

    public static String getString(CompoundTag nbt, String key) {
        //? if >=1.21.5 {
        /*return nbt.getStringOr(key, "");
        *///?} else {
        return nbt.getString(key);
        //?}
    }

    public static ListTag getList(CompoundTag nbt, String key) {
        //? if >=1.21.5 {
        /*return nbt.getListOrEmpty(key);
        *///?} else {
        return nbt.getList(key, Tag.TAG_COMPOUND);
        //?}
    }

    public static CompoundTag getCompound(ListTag list, int index) {
        //? if >=1.21.5 {
        /*return list.getCompoundOrEmpty(index);
        *///?} else {
        return list.getCompound(index);
        //?}
    }
}
