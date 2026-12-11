package com.advplayerdetector.screen;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * 1.21.1 的 GUI 打开数据：配置 NBT + 方块坐标。
 */
public record DetectorScreenData(CompoundTag config, BlockPos pos) {

    public static final StreamCodec<RegistryFriendlyByteBuf, DetectorScreenData> PACKET_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.COMPOUND_TAG, DetectorScreenData::config,
                    BlockPos.STREAM_CODEC, DetectorScreenData::pos,
                    DetectorScreenData::new);
}
