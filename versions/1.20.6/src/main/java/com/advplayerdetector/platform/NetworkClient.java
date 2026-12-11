package com.advplayerdetector.platform;

import com.advplayerdetector.network.ConfigSyncPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/**
 * 1.21.1 客户端网络发送。
 */
public final class NetworkClient {

    private NetworkClient() {
    }

    public static void sendConfig(BlockPos pos, CompoundTag nbt) {
        ClientPlayNetworking.send(new ConfigSyncPayload(pos, nbt));
    }
}
