package com.advplayerdetector.platform;

import com.advplayerdetector.network.DetectorNetworkC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/**
 * 1.20.4 客户端网络发送（旧 PacketByteBuf 通道）。
 */
public final class NetworkClient {

    private NetworkClient() {
    }

    public static void sendConfig(BlockPos pos, CompoundTag nbt) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeBlockPos(pos);
        buf.writeNbt(nbt);
        ClientPlayNetworking.send(DetectorNetworkC2S.CONFIG_SYNC_PACKET, buf);
    }
}
