package com.advplayerdetector.blockentity;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.CommandEntry;
import com.advplayerdetector.block.ModBlocks;
import com.advplayerdetector.block.PlayerDetectorBlock;
import com.advplayerdetector.scheduler.DetectorScheduler;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class PlayerDetectorBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory {

    // ═══════════════════════════════════════════════
    //  检测模式
    // ═══════════════════════════════════════════════
    public static final int MODE_SINGLE_POINT = 0;
    public static final int MODE_AABB = 1;

    // ═══════════════════════════════════════════════
    //  匹配模式
    // ═══════════════════════════════════════════════
    public static final int MATCH_NEAREST = 0;
    public static final int MATCH_ALL_INDEPENDENT = 1;
    public static final int MATCH_FIRST_COME = 2;

    // ═══════════════════════════════════════════════
    //  冲突策略
    // ═══════════════════════════════════════════════
    public static final int CONFLICT_RESET = 0;
    public static final int CONFLICT_PARALLEL = 1;
    public static final int CONFLICT_IGNORE = 2;

    // ═══════════════════════════════════════════════
    //  红石模式
    // ═══════════════════════════════════════════════
    public static final int REDSTONE_CONTINUOUS = 0;
    public static final int REDSTONE_PULSE = 1;

    // ═══════════════════════════════════════════════
    //  进入方向
    // ═══════════════════════════════════════════════
    public static final int DIRECTION_ANY = 0;
    public static final int DIRECTION_EAST = 1;  // +X
    public static final int DIRECTION_WEST = 2;  // -X
    public static final int DIRECTION_SOUTH = 3; // +Z
    public static final int DIRECTION_NORTH = 4; // -Z
    public static final int DIRECTION_UP = 5;    // +Y
    public static final int DIRECTION_DOWN = 6;  // -Y
    public static final int DIRECTION_COUNT = 7;

    // ── 配置字段 ──
    private int detectionMode = MODE_SINGLE_POINT;
    /** 检测范围坐标，支持小数；区域模式下 P1/P2 就是盒子的两个角 */
    private double p1x, p1y, p1z;
    private double p2x, p2y, p2z;
    private int detectionIntervalTicks = 20;
    private int matchMode = MATCH_NEAREST;
    /** 进入方向过滤：仅当玩家朝该方向进入检测范围时才触发 */
    private int entryDirection = DIRECTION_ANY;
    private List<CommandEntry> commands = new ArrayList<>();
    private boolean abortOnLeave = true;
    private boolean fallbackEnabled = false;
    private List<CommandEntry> fallbackCommands = new ArrayList<>();
    private int conflictStrategy = CONFLICT_IGNORE;
    private boolean executeAsConsole = true;
    private int redstoneMode = REDSTONE_CONTINUOUS;
    private int pulseDuration = 5;
    private int redstoneStrength = 15;

    // ── 运行时状态 ──
    private int tickCounter = 0;
    private int redstoneOutput = 0;
    private int pulseRemainingTicks = 0;
    private final Set<UUID> playersInRange = new HashSet<>();
    private UUID occupyPlayerUuid = null; // FIRST_COME 模式下的锁定玩家
    /** NEAREST 模式下本轮已触发的玩家；其仍在区域内时不重复触发 */
    private UUID nearestTriggeredPlayer = null;
    /** 占用期间按进入方向符合条件、但尚未触发的玩家；空闲后补触发 */
    private final Set<UUID> pendingNearestEntries = new HashSet<>();
    private final Map<UUID, UUID> activePlayerSessions = new HashMap<>(); // playerUUID -> sessionUUID
    /** 已排队的兜底序列（playerUUID -> sessionUUID）；按玩家去重，方块被破坏时一并取消 */
    private final Map<UUID, UUID> fallbackSessions = new HashMap<>();
    /** 上一轮扫描时各玩家所在位置，用于判断从哪个方向进入检测范围 */
    private final Map<UUID, Vec3d> lastPlayerPositions = new HashMap<>();

    public PlayerDetectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLAYER_DETECTOR_BE, pos, state);
    }

    // ═══════════════════════════════════════════════
    //  Server Tick (核心检测逻辑)
    // ═══════════════════════════════════════════════

    public static void serverTick(World world, BlockPos pos, BlockState state, PlayerDetectorBlockEntity be) {
        if (world.isClient() || !(world instanceof ServerWorld serverWorld)) return;

        // 清理已经执行完的会话记录，避免状态长期滞留
        be.pruneFinishedSessions();

        // 脉冲红石倒计时
        if (be.redstoneMode == REDSTONE_PULSE && be.pulseRemainingTicks > 0) {
            be.pulseRemainingTicks--;
            if (be.pulseRemainingTicks <= 0) {
                be.updateRedstoneOutput(serverWorld, 0);
            }
        }

        // 检测间隔控制
        be.tickCounter++;
        if (be.tickCounter < be.detectionIntervalTicks) return;
        be.tickCounter = 0;

        MinecraftServer server = serverWorld.getServer();
        Box detectionBox = be.getDetectionBox();

        // 获取区域内所有玩家；同时保留完整玩家列表，用于刷新方向判定所需的位置基线
        List<ServerPlayerEntity> allPlayers = serverWorld.getPlayers(p -> !p.isSpectator());
        Set<UUID> currentInRange = new HashSet<>();
        List<ServerPlayerEntity> playersInBox = new ArrayList<>();
        for (ServerPlayerEntity p : allPlayers) {
            if (detectionBox.contains(p.getPos())) {
                currentInRange.add(p.getUuid());
                playersInBox.add(p);
            }
        }

        // 检测离开的玩家
        Set<UUID> leftPlayers = new HashSet<>(be.playersInRange);
        leftPlayers.removeAll(currentInRange);

        // 检测新进入的玩家
        Set<UUID> enteredPlayers = new HashSet<>(currentInRange);
        enteredPlayers.removeAll(be.playersInRange);

        // 处理离开的玩家
        for (UUID leftUuid : leftPlayers) {
            be.handlePlayerLeft(server, serverWorld, leftUuid);
        }

        // 进入方向过滤：只保留「朝指定方向进入」的玩家
        Set<UUID> eligibleEntries = enteredPlayers;
        if (be.entryDirection != DIRECTION_ANY) {
            eligibleEntries = new HashSet<>();
            for (ServerPlayerEntity p : playersInBox) {
                if (enteredPlayers.contains(p.getUuid())
                        && be.matchesEntryDirection(be.lastPlayerPositions.get(p.getUuid()), p.getPos())) {
                    eligibleEntries.add(p.getUuid());
                }
            }
        }

        // 根据匹配模式处理新进入的玩家
        boolean filterByDirection = be.entryDirection != DIRECTION_ANY;
        if (!enteredPlayers.isEmpty() || !currentInRange.isEmpty()) {
            switch (be.matchMode) {
                case MATCH_NEAREST ->
                        be.handleNearestMode(server, serverWorld, playersInBox, eligibleEntries, filterByDirection);
                case MATCH_ALL_INDEPENDENT ->
                        be.handleAllIndependentMode(server, serverWorld, playersInBox, eligibleEntries);
                case MATCH_FIRST_COME ->
                        be.handleFirstComeMode(server, serverWorld, playersInBox, eligibleEntries);
            }
        }

        // 更新范围记录
        be.playersInRange.clear();
        be.playersInRange.addAll(currentInRange);

        // 刷新位置基线，供下一轮判断入场方向（必须在方向判定之后执行）
        Set<UUID> presentUuids = new HashSet<>();
        for (ServerPlayerEntity p : allPlayers) {
            presentUuids.add(p.getUuid());
        }
        be.lastPlayerPositions.keySet().retainAll(presentUuids);
        for (ServerPlayerEntity p : allPlayers) {
            be.lastPlayerPositions.put(p.getUuid(), p.getPos());
        }

        // 更新持续状态红石 - 基于区域内玩家数量，独立于指令队列
        if (be.redstoneMode == REDSTONE_CONTINUOUS) {
            int targetOutput = !currentInRange.isEmpty() ? be.redstoneStrength : 0;
            be.updateRedstoneOutput(serverWorld, targetOutput);
        }

        // 脉冲红石 - 有新玩家进入时触发（红石独立于指令序列，不受进入方向过滤影响）
        if (be.redstoneMode == REDSTONE_PULSE && !enteredPlayers.isEmpty()) {
            be.pulseRemainingTicks = be.pulseDuration;
            be.updateRedstoneOutput(serverWorld, be.redstoneStrength);
        }
    }

    /**
     * 判断玩家是否从指定方向进入。
     *
     * @param from 上一轮扫描时的位置；为 null（首次出现、刚登录、跨维度）时无法判断，返回 false 以免误触发
     * @param to   本轮位置
     */
    private boolean matchesEntryDirection(@Nullable Vec3d from, Vec3d to) {
        if (entryDirection == DIRECTION_ANY) {
            return true;
        }
        if (from == null) {
            return false;
        }

        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double ax = Math.abs(dx);
        double ay = Math.abs(dy);
        double az = Math.abs(dz);

        // 两次扫描间几乎没动，无法判定方向
        if (ax < 1.0e-4 && ay < 1.0e-4 && az < 1.0e-4) {
            return false;
        }

        // 以位移最大的轴作为主移动方向
        if (ax >= ay && ax >= az) {
            return switch (entryDirection) {
                case DIRECTION_EAST -> dx > 0;
                case DIRECTION_WEST -> dx < 0;
                default -> false;
            };
        }
        if (ay >= ax && ay >= az) {
            return switch (entryDirection) {
                case DIRECTION_UP -> dy > 0;
                case DIRECTION_DOWN -> dy < 0;
                default -> false;
            };
        }
        return switch (entryDirection) {
            case DIRECTION_SOUTH -> dz > 0;
            case DIRECTION_NORTH -> dz < 0;
            default -> false;
        };
    }

    // ── 最近玩家模式 ──
    private void handleNearestMode(MinecraftServer server, ServerWorld world, List<ServerPlayerEntity> playersInBox,
                                   Set<UUID> eligibleEntries, boolean filterByDirection) {
        if (playersInBox.isEmpty()) {
            pendingNearestEntries.clear();
            return;
        }

        // 清理已经离开的待处理玩家
        Set<UUID> presentUuids = new HashSet<>();
        for (ServerPlayerEntity p : playersInBox) {
            presentUuids.add(p.getUuid());
        }
        pendingNearestEntries.retainAll(presentUuids);

        // 上一次触发的玩家仍在区域内：视为已处理，等其离开后再触发
        if (nearestTriggeredPlayer != null) {
            if (presentUuids.contains(nearestTriggeredPlayer)) {
                // 记录占用期间从正确方向进入的玩家，空闲后补触发
                pendingNearestEntries.addAll(eligibleEntries);
                return;
            }
            nearestTriggeredPlayer = null;
        }

        // 已有活跃会话时不重复触发（忽略新玩家）
        if (hasActivePlayers()) {
            pendingNearestEntries.addAll(eligibleEntries);
            return;
        }

        // 找最近的玩家；启用方向过滤时只在「符合方向的进入者」中挑选
        ServerPlayerEntity nearest = null;
        double minDist = Double.MAX_VALUE;
        for (ServerPlayerEntity p : playersInBox) {
            if (filterByDirection
                    && !eligibleEntries.contains(p.getUuid())
                    && !pendingNearestEntries.contains(p.getUuid())) {
                continue;
            }
            double dist = p.getPos().distanceTo(pos.toCenterPos());
            if (dist < minDist) {
                minDist = dist;
                nearest = p;
            }
        }

        if (nearest != null) {
            nearestTriggeredPlayer = nearest.getUuid();
            startSessionForPlayer(server, nearest);
        }
    }

    // ── 全员独立模式 ──
    private void handleAllIndependentMode(MinecraftServer server, ServerWorld world,
                                           List<ServerPlayerEntity> playersInBox, Set<UUID> enteredPlayers) {
        for (ServerPlayerEntity p : playersInBox) {
            if (enteredPlayers.contains(p.getUuid()) && !activePlayerSessions.containsKey(p.getUuid())) {
                startSessionForPlayer(server, p);
            }
        }
    }

    // ── 抢占锁屏模式 ──
    private void handleFirstComeMode(MinecraftServer server, ServerWorld world,
                                      List<ServerPlayerEntity> playersInBox, Set<UUID> enteredPlayers) {
        if (occupyPlayerUuid != null) {
            // 已有玩家锁定，检查是否还在
            boolean stillInRange = false;
            for (ServerPlayerEntity p : playersInBox) {
                if (p.getUuid().equals(occupyPlayerUuid)) {
                    stillInRange = true;
                    break;
                }
            }
            if (!stillInRange) {
                handlePlayerLeft(server, world, occupyPlayerUuid);
                occupyPlayerUuid = null;
            }
            return;
        }

        // 没有锁定玩家，第一个进入的玩家触发
        for (UUID entered : enteredPlayers) {
            ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(entered);
            if (player != null) {
                occupyPlayerUuid = entered;
                startSessionForPlayer(server, player);
                break;
            }
        }
    }

    // ── 为玩家启动指令会话 ──
    private void startSessionForPlayer(MinecraftServer server, ServerPlayerEntity player) {
        if (commands.isEmpty()) return;

        // 冲突策略处理
        UUID existingSession = activePlayerSessions.get(player.getUuid());
        if (existingSession != null) {
            switch (conflictStrategy) {
                case CONFLICT_RESET -> DetectorScheduler.getInstance().cancelSession(existingSession);
                case CONFLICT_IGNORE -> {
                    return; // 忽略新触发
                }
                case CONFLICT_PARALLEL -> {} // 并行，不取消旧的
            }
        }

        UUID sessionId = DetectorScheduler.getInstance().scheduleCommands(
                server, player, commands, pos, executeAsConsole, abortOnLeave, false);
        activePlayerSessions.put(player.getUuid(), sessionId);
    }

    // ── 处理玩家离开 ──
    private void handlePlayerLeft(MinecraftServer server, ServerWorld world, UUID playerUuid) {
        UUID sessionId = activePlayerSessions.get(playerUuid);

        if (sessionId != null && abortOnLeave) {
            activePlayerSessions.remove(playerUuid);
            DetectorScheduler scheduler = DetectorScheduler.getInstance();

            // 只有原序列仍在执行时才算「中断」，避免序列已跑完后误触发兜底指令
            if (scheduler.hasActiveSession(sessionId)) {
                scheduler.cancelSession(sessionId);

                // 兜底序列
                if (fallbackEnabled && !fallbackCommands.isEmpty()) {
                    ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerUuid);
                    if (player != null) {
                        UUID fallbackId = scheduler.scheduleCommands(
                                server, player, fallbackCommands, pos, executeAsConsole, false, true);
                        UUID previousFallback = fallbackSessions.put(playerUuid, fallbackId);
                        if (previousFallback != null) {
                            // 同一玩家重复离开时，取消上一轮尚未执行完的兜底序列，避免叠加
                            scheduler.cancelSession(previousFallback);
                        }
                    }
                }
            }
        }
        // abortOnLeave=false 时保留会话记录，交给冲突策略判断；
        // 序列执行完后由 pruneFinishedSessions() 自动清理

        if (occupyPlayerUuid != null && occupyPlayerUuid.equals(playerUuid)) {
            occupyPlayerUuid = null;
        }
        if (nearestTriggeredPlayer != null && nearestTriggeredPlayer.equals(playerUuid)) {
            nearestTriggeredPlayer = null;
        }
    }

    // ── 清理已执行完的会话 ──
    private void pruneFinishedSessions() {
        DetectorScheduler scheduler = DetectorScheduler.getInstance();
        activePlayerSessions.values().removeIf(sessionId -> !scheduler.hasActiveSession(sessionId));
        fallbackSessions.values().removeIf(sessionId -> !scheduler.hasActiveSession(sessionId));
    }

    // ── 取消所有会话 ──
    public void cancelAllSessions() {
        DetectorScheduler scheduler = DetectorScheduler.getInstance();
        for (UUID sessionId : activePlayerSessions.values()) {
            scheduler.cancelSession(sessionId);
        }
        for (UUID sessionId : fallbackSessions.values()) {
            scheduler.cancelSession(sessionId);
        }
        activePlayerSessions.clear();
        fallbackSessions.clear();
        occupyPlayerUuid = null;
        nearestTriggeredPlayer = null;
        pendingNearestEntries.clear();
        playersInRange.clear();
    }

    // ── 判断是否有活跃玩家 ──
    private boolean hasActivePlayers() {
        return !activePlayerSessions.isEmpty();
    }

    // ── 获取检测包围盒 ──
    public Box getDetectionBox() {
        if (detectionMode == MODE_SINGLE_POINT) {
            // 单点：以该坐标为角的 1×1×1 方块
            return new Box(p1x, p1y, p1z, p1x + 1.0, p1y + 1.0, p1z + 1.0);
        }
        // 区域：P1/P2 就是盒子的两个角，支持小数，不再额外扩展 1 格
        return new Box(
                Math.min(p1x, p2x), Math.min(p1y, p2y), Math.min(p1z, p2z),
                Math.max(p1x, p2x), Math.max(p1y, p2y), Math.max(p1z, p2z));
    }

    // ── 更新红石输出 ──
    private void updateRedstoneOutput(ServerWorld world, int newOutput) {
        if (this.redstoneOutput != newOutput) {
            this.redstoneOutput = newOutput;
            markDirty();
            world.updateNeighbors(pos, ModBlocks.PLAYER_DETECTOR_BLOCK);
            world.setBlockState(pos, getCachedState().with(PlayerDetectorBlock.POWERED, newOutput > 0));
        }
    }

    public int getRedstoneOutput() {
        return redstoneOutput;
    }

    // ═══════════════════════════════════════════════
    //  NBT 序列化
    // ═══════════════════════════════════════════════

    @Override
    public void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        writeConfigNbt(nbt);
        // 保存运行时状态
        nbt.putInt("RedstoneOutput", redstoneOutput);
        nbt.putInt("PulseRemaining", pulseRemainingTicks);
    }

    public void writeConfigNbt(NbtCompound nbt) {
        nbt.putInt("DetectionMode", detectionMode);
        nbt.putDouble("P1X", p1x);
        nbt.putDouble("P1Y", p1y);
        nbt.putDouble("P1Z", p1z);
        nbt.putDouble("P2X", p2x);
        nbt.putDouble("P2Y", p2y);
        nbt.putDouble("P2Z", p2z);
        // 标记坐标已是「精确边界」格式，读取时据此判断是否需要迁移旧存档
        nbt.putBoolean("CoordsExact", true);
        nbt.putInt("DetectionInterval", detectionIntervalTicks);
        nbt.putInt("MatchMode", matchMode);
        nbt.putInt("EntryDirection", entryDirection);
        CommandEntry.writeList(nbt, "Commands", commands);
        nbt.putBoolean("AbortOnLeave", abortOnLeave);
        nbt.putBoolean("FallbackEnabled", fallbackEnabled);
        CommandEntry.writeList(nbt, "FallbackCommands", fallbackCommands);
        nbt.putInt("ConflictStrategy", conflictStrategy);
        nbt.putBoolean("ExecuteAsConsole", executeAsConsole);
        nbt.putInt("RedstoneMode", redstoneMode);
        nbt.putInt("PulseDuration", pulseDuration);
        nbt.putInt("RedstoneStrength", redstoneStrength);
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        readConfigNbt(nbt);
        // 恢复运行时状态
        redstoneOutput = nbt.getInt("RedstoneOutput");
        pulseRemainingTicks = nbt.getInt("PulseRemaining");
        // 重置会话状态（重启后安全清理）
        activePlayerSessions.clear();
        fallbackSessions.clear();
        occupyPlayerUuid = null;
        nearestTriggeredPlayer = null;
        pendingNearestEntries.clear();
        playersInRange.clear();
        lastPlayerPositions.clear();
        tickCounter = 0;
    }

    public void readConfigNbt(NbtCompound nbt) {
        detectionMode = clampInt(nbt.getInt("DetectionMode"), MODE_SINGLE_POINT, MODE_AABB);
        // 旧存档没有 CoordsExact 标记，其区域盒子为 [min, max + 1]
        boolean legacy = !nbt.contains("CoordsExact");

        // getDouble 兼容旧的 INT 标签；同时做防御性收敛，避免手工编辑 NBT 写入越界值
        double x1 = clampCoordXZ(nbt.getDouble("P1X"));
        double y1 = clampCoordY(nbt.getDouble("P1Y"));
        double z1 = clampCoordXZ(nbt.getDouble("P1Z"));
        double x2 = clampCoordXZ(nbt.getDouble("P2X"));
        double y2 = clampCoordY(nbt.getDouble("P2Y"));
        double z2 = clampCoordXZ(nbt.getDouble("P2Z"));

        if (legacy && detectionMode == MODE_AABB) {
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
        p1x = x1;
        p1y = y1;
        p1z = z1;
        p2x = x2;
        p2y = y2;
        p2z = z2;

        if (detectionMode == MODE_AABB) {
            // 任一轴厚度为 0 时盒子体积为 0、永远检测不到玩家，补 1 格保证配置可用
            if (Math.abs(p2x - p1x) < 1.0e-6) p2x = p1x + 1.0;
            if (Math.abs(p2y - p1y) < 1.0e-6) p2y = p1y + 1.0;
            if (Math.abs(p2z - p1z) < 1.0e-6) p2z = p1z + 1.0;
        }

        detectionIntervalTicks = clampInt(nbt.getInt("DetectionInterval"), 1, 12000);
        matchMode = clampInt(nbt.getInt("MatchMode"), MATCH_NEAREST, MATCH_FIRST_COME);
        entryDirection = clampInt(nbt.getInt("EntryDirection"), 0, DIRECTION_COUNT - 1);
        commands = CommandEntry.readList(nbt, "Commands");
        abortOnLeave = nbt.getBoolean("AbortOnLeave");
        fallbackEnabled = nbt.getBoolean("FallbackEnabled");
        fallbackCommands = CommandEntry.readList(nbt, "FallbackCommands");
        conflictStrategy = clampInt(nbt.getInt("ConflictStrategy"), CONFLICT_RESET, CONFLICT_IGNORE);
        executeAsConsole = nbt.getBoolean("ExecuteAsConsole");
        redstoneMode = clampInt(nbt.getInt("RedstoneMode"), REDSTONE_CONTINUOUS, REDSTONE_PULSE);
        pulseDuration = clampInt(nbt.getInt("PulseDuration"), 1, 1200);
        redstoneStrength = clampInt(nbt.getInt("RedstoneStrength"), 1, 15);
    }

    /** 枚举/数值字段收敛到合法区间，防止手工编辑 NBT 写入非法值 */
    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /** 水平坐标收敛到世界边界；非有限值归零 */
    private static double clampCoordXZ(double value) {
        return Double.isFinite(value) ? Math.max(-30000000.0, Math.min(30000000.0, value)) : 0.0;
    }

    /** Y 坐标收敛到世界高度范围；非有限值归零 */
    private static double clampCoordY(double value) {
        return Double.isFinite(value) ? Math.max(-64.0, Math.min(320.0, value)) : 0.0;
    }

    // ═══════════════════════════════════════════════
    //  Screen Handler Factory
    // ═══════════════════════════════════════════════

    @Override
    public void writeScreenOpeningData(ServerPlayerEntity player, PacketByteBuf buf) {
        NbtCompound configNbt = new NbtCompound();
        writeConfigNbt(configNbt);
        buf.writeNbt(configNbt);
        buf.writeBlockPos(pos);
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable("container.advplayerdetector.player_detector");
    }

    @Nullable
    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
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
    public boolean applySelection(Vec3d p1, Vec3d p2) {
        p1x = p1.x;
        p1y = p1.y;
        p1z = p1.z;
        p2x = p2.x;
        p2y = p2.y;
        p2z = p2.z;

        boolean singlePoint = p1.squaredDistanceTo(p2) < 1.0e-9;
        detectionMode = singlePoint ? MODE_SINGLE_POINT : MODE_AABB;

        markDirty();
        return singlePoint;
    }

    public void applyConfigFromNbt(NbtCompound nbt) {
        readConfigNbt(nbt);
        markDirty();
    }

    public NbtCompound toConfigNbt() {
        NbtCompound nbt = new NbtCompound();
        writeConfigNbt(nbt);
        return nbt;
    }

    // ── Getters ──
    public int getDetectionMode() { return detectionMode; }
    public int getDetectionIntervalTicks() { return detectionIntervalTicks; }
    public int getMatchMode() { return matchMode; }
    public int getEntryDirection() { return entryDirection; }
    public List<CommandEntry> getCommands() { return commands; }
    public boolean isAbortOnLeave() { return abortOnLeave; }
    public boolean isFallbackEnabled() { return fallbackEnabled; }
    public List<CommandEntry> getFallbackCommands() { return fallbackCommands; }
    public int getConflictStrategy() { return conflictStrategy; }
    public boolean isExecuteAsConsole() { return executeAsConsole; }
    public int getRedstoneMode() { return redstoneMode; }
    public int getPulseDuration() { return pulseDuration; }
    public int getRedstoneStrength() { return redstoneStrength; }

    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() {
        return createNbt();
    }
}
