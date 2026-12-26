package com.advplayerdetector.network;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.blockentity.PlayerDetectorBlockEntity;
import com.advplayerdetector.platform.NbtCompat;
import com.advplayerdetector.platform.PermissionCompat;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public class DetectorNetworkC2S {

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(ConfigSyncPayload.TYPE, ConfigSyncPayload.PACKET_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ConfigSyncPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() ->
                    handleConfigSync(player, payload.pos(), payload.config()));
        });

        AdvPlayerDetectorMod.LOGGER.info("[Advanced Player Detector] Network packets registered.");
    }

    private static void handleConfigSync(ServerPlayer player, BlockPos pos, CompoundTag configNbt) {
        // 权限校验
        if (!PermissionCompat.hasPermission(player, PermissionCompat.NODE_EDIT)) {
            AdvPlayerDetectorMod.LOGGER.warn("Player {} attempted to configure detector without permission.", player.getName().getString());
            return;
        }

        // 验证方块实体存在
        if (player.level() == null || player.level().getBlockEntity(pos) == null) {
            AdvPlayerDetectorMod.LOGGER.warn("Config sync target block entity at {} does not exist.", pos);
            return;
        }

        if (!(player.level().getBlockEntity(pos) instanceof PlayerDetectorBlockEntity detector)) {
            AdvPlayerDetectorMod.LOGGER.warn("Block entity at {} is not a PlayerDetectorBlockEntity.", pos);
            return;
        }

        // 验证玩家距离（防止远程修改）
        double distance = player.position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(pos));
        if (distance > 10.0) {
            AdvPlayerDetectorMod.LOGGER.warn("Player {} is too far from detector at {} (distance: {}).",
                    player.getName().getString(), pos, distance);
            return;
        }

        // 验证并应用配置
        try {
            validateConfig(configNbt);
            detector.applyConfigFromNbt(configNbt);
            AdvPlayerDetectorMod.LOGGER.info("Detector at {} configured by player {}.",
                    pos, player.getName().getString());
        } catch (Exception e) {
            AdvPlayerDetectorMod.LOGGER.error("Invalid config data from player {}: {}",
                    player.getName().getString(), e.getMessage());
        }
    }

    /**
     * 验证配置数据的合法性，防止恶意数据
     */
    private static void validateConfig(CompoundTag nbt) {
        // 坐标范围验证（Minecraft 世界边界）；支持小数，非有限值一律归零
        String[] coordKeys = {"P1X", "P1Y", "P1Z", "P2X", "P2Y", "P2Z"};
        for (String key : coordKeys) {
            double val = NbtCompat.getDouble(nbt, key);
            if (!Double.isFinite(val)) {
                val = 0.0;
            }
            nbt.putDouble(key, Math.max(-30000000.0, Math.min(30000000.0, val)));
        }
        // Y 坐标限制在世界高度范围内
        nbt.putDouble("P1Y", Math.max(-64.0, Math.min(320.0, NbtCompat.getDouble(nbt, "P1Y"))));
        nbt.putDouble("P2Y", Math.max(-64.0, Math.min(320.0, NbtCompat.getDouble(nbt, "P2Y"))));

        // 检测间隔 1-12000 ticks（最多10分钟）
        int interval = NbtCompat.getInt(nbt, "DetectionInterval");
        nbt.putInt("DetectionInterval", Math.max(1, Math.min(12000, interval)));

        // 红石强度 1-15
        int strength = NbtCompat.getInt(nbt, "RedstoneStrength");
        nbt.putInt("RedstoneStrength", Math.max(1, Math.min(15, strength)));

        // 脉冲持续时间 1-1200 ticks（最多1分钟）
        int pulse = NbtCompat.getInt(nbt, "PulseDuration");
        nbt.putInt("PulseDuration", Math.max(1, Math.min(1200, pulse)));

        // 枚举值范围验证
        nbt.putInt("MatchMode", Math.max(0, Math.min(2, NbtCompat.getInt(nbt, "MatchMode"))));
        nbt.putInt("ConflictStrategy", Math.max(0, Math.min(2, NbtCompat.getInt(nbt, "ConflictStrategy"))));
        nbt.putInt("DetectionMode", Math.max(0, Math.min(1, NbtCompat.getInt(nbt, "DetectionMode"))));
        nbt.putInt("RedstoneMode", Math.max(0, Math.min(1, NbtCompat.getInt(nbt, "RedstoneMode"))));
        nbt.putInt("EntryDirection",
                Math.max(0, Math.min(PlayerDetectorBlockEntity.DIRECTION_COUNT - 1, NbtCompat.getInt(nbt, "EntryDirection"))));

        // 指令列表验证（最多16条指令，每条最多1024字符）
        validateCommandList(nbt, "Commands");
        validateCommandList(nbt, "FallbackCommands");
    }

    private static void validateCommandList(CompoundTag nbt, String key) {
        if (!nbt.contains(key)) return;
        var list = NbtCompat.getList(nbt, key); // COMPOUND_TYPE = 10
        // 限制最多16条指令
        while (list.size() > 16) {
            list.remove(list.size() - 1);
        }
        for (int i = 0; i < list.size(); i++) {
            var cmd = NbtCompat.getCompound(list, i);
            String command = NbtCompat.getString(cmd, "Command");
            if (command.length() > 1024) {
                cmd.putString("Command", command.substring(0, 1024));
            }
            int delay = NbtCompat.getInt(cmd, "Delay");
            cmd.putInt("Delay", Math.max(0, Math.min(12000, delay)));
        }
    }
}
