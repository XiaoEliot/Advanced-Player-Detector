package com.advplayerdetector.blockentity;

import com.advplayerdetector.CommandEntry;
import com.advplayerdetector.block.ModBlocks;
import com.advplayerdetector.block.PlayerDetectorBlock;
import com.advplayerdetector.core.Box;
import com.advplayerdetector.core.DetectionEngine;
import com.advplayerdetector.core.DetectorConfig;
import com.advplayerdetector.core.PlayerRef;
import com.advplayerdetector.core.WorldRef;
import com.advplayerdetector.platform.LevelCompat;
import com.advplayerdetector.platform.NbtCodec;
import com.advplayerdetector.platform.NbtCompat;
import com.advplayerdetector.platform.PermissionCompat;
import com.advplayerdetector.platform.PosCompat;
import com.advplayerdetector.platform.TextCompat;
import com.advplayerdetector.scheduler.DetectorScheduler;
//? if >=1.20.5 {
/*import com.advplayerdetector.screen.DetectorScreenData;
*///?}
//? if >=26.4 {
/*import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
*///?} else {
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
//?}
import net.minecraft.core.BlockPos;
//? if >=26.4 {
/*import net.minecraft.core.HolderGetter;
*///?} else if >=1.20.5 {
/*import net.minecraft.core.HolderLookup;
*///?}
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.11 {
/*import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?}
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 玩家检测器方块实体。
 *
 * <p>配置与检测逻辑已下沉到 {@link DetectorConfig} / {@link DetectionEngine}，
 * 本类只负责 Minecraft 侧适配：世界/玩家视图、红石更新、NBT 读写与 GUI 数据。
 */
//? if >=26.4 {
/*public class PlayerDetectorBlockEntity extends BlockEntity implements ExtendedMenuProvider<DetectorScreenData> {
*///?} else if >=1.20.5 {
/*public class PlayerDetectorBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<DetectorScreenData> {
*///?} else {
public class PlayerDetectorBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory {
//?}

    // ═══════════════════════════════════════════════
    //  常量别名（保持 GUI / 网络层引用不变）
    // ═══════════════════════════════════════════════
    public static final int MODE_SINGLE_POINT = DetectorConfig.MODE_SINGLE_POINT;
    public static final int MODE_AABB = DetectorConfig.MODE_AABB;

    public static final int MATCH_NEAREST = DetectorConfig.MATCH_NEAREST;
    public static final int MATCH_ALL_INDEPENDENT = DetectorConfig.MATCH_ALL_INDEPENDENT;
    public static final int MATCH_FIRST_COME = DetectorConfig.MATCH_FIRST_COME;

    public static final int CONFLICT_RESET = DetectorConfig.CONFLICT_RESET;
    public static final int CONFLICT_PARALLEL = DetectorConfig.CONFLICT_PARALLEL;
    public static final int CONFLICT_IGNORE = DetectorConfig.CONFLICT_IGNORE;

    public static final int REDSTONE_CONTINUOUS = DetectorConfig.REDSTONE_CONTINUOUS;
    public static final int REDSTONE_PULSE = DetectorConfig.REDSTONE_PULSE;

    public static final int DIRECTION_ANY = DetectorConfig.DIRECTION_ANY;
    public static final int DIRECTION_EAST = DetectorConfig.DIRECTION_EAST;
    public static final int DIRECTION_WEST = DetectorConfig.DIRECTION_WEST;
    public static final int DIRECTION_SOUTH = DetectorConfig.DIRECTION_SOUTH;
    public static final int DIRECTION_NORTH = DetectorConfig.DIRECTION_NORTH;
    public static final int DIRECTION_UP = DetectorConfig.DIRECTION_UP;
    public static final int DIRECTION_DOWN = DetectorConfig.DIRECTION_DOWN;
    public static final int DIRECTION_COUNT = DetectorConfig.DIRECTION_COUNT;

    // ── 配置与运行时状态 ──
    private final DetectorConfig config = new DetectorConfig();
    private final DetectionEngine engine = new DetectionEngine();

    public PlayerDetectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLAYER_DETECTOR_BE, pos, state);
    }

    // ═══════════════════════════════════════════════
    //  Server Tick
    // ═══════════════════════════════════════════════

    public static void serverTick(Level world, BlockPos pos, BlockState state, PlayerDetectorBlockEntity be) {
        if (world.isClientSide() || !(world instanceof ServerLevel serverLevel)) return;
        be.engine.tick(new ServerWorldRef(serverLevel, be), be.config);
    }

    // ═══════════════════════════════════════════════
    //  Minecraft 侧适配
    // ═══════════════════════════════════════════════

    /** 玩家视图：包装 ServerPlayer，隔离 core 层 */
    private record ServerPlayerRef(ServerPlayer player) implements PlayerRef {
        @Override
        public UUID uuid() {
            return player.getUUID();
        }

        @Override
        public double x() {
            return player.getX();
        }

        @Override
        public double y() {
            return player.getY();
        }

        @Override
        public double z() {
            return player.getZ();
        }

        @Override
        public String name() {
            return player.getName().getString();
        }

        @Override
        public boolean isSpectator() {
            return player.isSpectator();
        }
    }

    /** 世界视图：把检测引擎的调用转发到 ServerLevel 与全局调度器 */
    private static final class ServerWorldRef implements WorldRef {
        private final ServerLevel level;
        private final PlayerDetectorBlockEntity be;

        ServerWorldRef(ServerLevel level, PlayerDetectorBlockEntity be) {
            this.level = level;
            this.be = be;
        }

        @Override
        public List<PlayerRef> players() {
            List<PlayerRef> result = new ArrayList<>();
            for (ServerPlayer player : level.getPlayers(p -> !p.isSpectator())) {
                result.add(new ServerPlayerRef(player));
            }
            return result;
        }

        @Override
        public PlayerRef findPlayer(UUID uuid) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(uuid);
            return player != null ? new ServerPlayerRef(player) : null;
        }

        @Override
        public UUID startSession(PlayerRef player, List<CommandEntry> commands,
                                 boolean asConsole, boolean abortOnLeave, boolean fallback) {
            ServerPlayer serverPlayer = ((ServerPlayerRef) player).player();
            return DetectorScheduler.getInstance().scheduleCommands(
                    level.getServer(), serverPlayer, commands, be.worldPosition,
                    asConsole, abortOnLeave, fallback);
        }

        @Override
        public void cancelSession(UUID sessionId) {
            DetectorScheduler.getInstance().cancelSession(sessionId);
        }

        @Override
        public boolean hasActiveSession(UUID sessionId) {
            return DetectorScheduler.getInstance().hasActiveSession(sessionId);
        }

        @Override
        public void setRedstone(int strength) {
            be.applyRedstoneOutput(level, strength);
        }

        @Override
        public double centerX() {
            return PosCompat.center(be.worldPosition).x;
        }

        @Override
        public double centerY() {
            return PosCompat.center(be.worldPosition).y;
        }

        @Override
        public double centerZ() {
            return PosCompat.center(be.worldPosition).z;
        }
    }

    // ── 获取检测包围盒 ──
    public AABB getDetectionBox() {
        Box box = config.getDetectionBox();
        return new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    }

    // ── 应用红石输出（由检测引擎在数值变化时调用） ──
    private void applyRedstoneOutput(ServerLevel world, int newOutput) {
        setChanged();
        LevelCompat.updateNeighbors(world, worldPosition, ModBlocks.PLAYER_DETECTOR_BLOCK);
        world.setBlockAndUpdate(worldPosition,
                getBlockState().setValue(PlayerDetectorBlock.POWERED, newOutput > 0));
    }

    public int getRedstoneOutput() {
        return engine.getRedstoneOutput();
    }

    // ═══════════════════════════════════════════════
    //  NBT 序列化
    // ═══════════════════════════════════════════════

    //? if >=1.21.11 {
    /*@Override
    public void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        NbtCodec.writeConfig(output, config);
        // 保存运行时状态
        output.putInt("RedstoneOutput", engine.getRedstoneOutput());
        output.putInt("PulseRemaining", engine.getPulseRemainingTicks());
    }
    *///?} else if >=1.20.5 {
    /*@Override
    public void saveAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.saveAdditional(nbt, registries);
        writeExtraNbt(nbt);
    }
    *///?} else {
    @Override
    public void saveAdditional(CompoundTag nbt) {
        super.saveAdditional(nbt);
        writeExtraNbt(nbt);
    }
    //?}

    private void writeExtraNbt(CompoundTag nbt) {
        writeConfigNbt(nbt);
        // 保存运行时状态
        nbt.putInt("RedstoneOutput", engine.getRedstoneOutput());
        nbt.putInt("PulseRemaining", engine.getPulseRemainingTicks());
    }

    public void writeConfigNbt(CompoundTag nbt) {
        NbtCodec.writeConfig(nbt, config);
    }

    //? if >=1.21.11 {
    /*@Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        config.copyFrom(NbtCodec.readConfig(input));
        // 重置会话状态（重启后安全清理），再恢复红石运行时状态
        engine.resetRuntimeState();
        engine.restoreRuntimeState(input.getIntOr("RedstoneOutput", 0), input.getIntOr("PulseRemaining", 0));
    }
    *///?} else if >=1.20.5 {
    /*@Override
    public void loadAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        readExtraNbt(nbt);
    }
    *///?} else {
    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        readExtraNbt(nbt);
    }
    //?}

    private void readExtraNbt(CompoundTag nbt) {
        readConfigNbt(nbt);
        // 重置会话状态（重启后安全清理），再恢复红石运行时状态
        engine.resetRuntimeState();
        engine.restoreRuntimeState(NbtCompat.getInt(nbt, "RedstoneOutput"), NbtCompat.getInt(nbt, "PulseRemaining"));
    }

    public void readConfigNbt(CompoundTag nbt) {
        config.copyFrom(NbtCodec.readConfig(nbt));
    }

    // ═══════════════════════════════════════════════
    //  Screen Handler Factory
    // ═══════════════════════════════════════════════

    //? if >=1.20.5 {
    /*@Override
    public DetectorScreenData getScreenOpeningData(ServerPlayer player) {
        CompoundTag configNbt = new CompoundTag();
        writeConfigNbt(configNbt);
        return new DetectorScreenData(configNbt, worldPosition,
                PermissionCompat.hasPermission(player, PermissionCompat.NODE_SUGGEST));
    }
    *///?} else {
    @Override
    public void writeScreenOpeningData(ServerPlayer player, FriendlyByteBuf buf) {
        CompoundTag configNbt = new CompoundTag();
        writeConfigNbt(configNbt);
        buf.writeNbt(configNbt);
        buf.writeBlockPos(worldPosition);
        buf.writeBoolean(PermissionCompat.hasPermission(player, PermissionCompat.NODE_SUGGEST));
    }
    //?}

    @Override
    public Component getDisplayName() {
        return TextCompat.translatable("container.advplayerdetector.player_detector");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new com.advplayerdetector.screen.PlayerDetectorScreenHandler(syncId, playerInventory, this);
    }

    // ═══════════════════════════════════════════════
    //  配置访问器 (供 GUI 使用)
    // ═══════════════════════════════════════════════

    /**
     * 应用选区杖选定的范围。
     *
     * <p>两点完全重合时说明范围就是单个方块，此时自动切换为「单点」模式并把该点写入 P1；
     * 否则切换为「区域」模式并写入 P1 / P2（精确边界，支持小数）。
     *
     * @param p1 第一个点
     * @param p2 第二个点
     * @return 是否因此切换到了单点模式
     */
    public boolean applySelection(Vec3 p1, Vec3 p2) {
        config.p1x = p1.x;
        config.p1y = p1.y;
        config.p1z = p1.z;
        config.p2x = p2.x;
        config.p2y = p2.y;
        config.p2z = p2.z;

        boolean singlePoint = p1.distanceToSqr(p2) < 1.0e-9;
        config.detectionMode = singlePoint ? DetectorConfig.MODE_SINGLE_POINT : DetectorConfig.MODE_AABB;

        setChanged();
        return singlePoint;
    }

    public void applyConfigFromNbt(CompoundTag nbt) {
        readConfigNbt(nbt);
        setChanged();
    }

    public CompoundTag toConfigNbt() {
        CompoundTag nbt = new CompoundTag();
        writeConfigNbt(nbt);
        return nbt;
    }

    // ── Getters ──
    public int getDetectionMode() { return config.detectionMode; }
    public int getDetectionIntervalTicks() { return config.detectionIntervalTicks; }
    public int getMatchMode() { return config.matchMode; }
    public int getEntryDirection() { return config.entryDirection; }
    public List<CommandEntry> getCommands() { return config.commands; }
    public boolean isAbortOnLeave() { return config.abortOnLeave; }
    public boolean isFallbackEnabled() { return config.fallbackEnabled; }
    public List<CommandEntry> getFallbackCommands() { return config.fallbackCommands; }
    public int getConflictStrategy() { return config.conflictStrategy; }
    public boolean isExecuteAsConsole() { return config.executeAsConsole; }
    public int getRedstoneMode() { return config.redstoneMode; }
    public int getPulseDuration() { return config.pulseDuration; }
    public int getRedstoneStrength() { return config.redstoneStrength; }

    // ── 会话清理 ──
    public void cancelAllSessions() {
        engine.cancelAllSessions(sessionId -> DetectorScheduler.getInstance().cancelSession(sessionId));
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    //? if >=26.4 {
    /*@Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }
    *///?} else if >=1.20.5 {
    /*@Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
    *///?} else {
    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }
    //?}
}
