package com.advplayerdetector.network;

import com.advplayerdetector.platform.Id;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * 1.21.1 的配置同步 C2S 负载。
 */
public record ConfigSyncPayload(BlockPos pos, CompoundTag config) implements CustomPacketPayload {

    public static final Type<ConfigSyncPayload> TYPE = new Type<>(Id.of("config_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigSyncPayload> PACKET_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, ConfigSyncPayload::pos,
                    ByteBufCodecs.COMPOUND_TAG, ConfigSyncPayload::config,
                    ConfigSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
