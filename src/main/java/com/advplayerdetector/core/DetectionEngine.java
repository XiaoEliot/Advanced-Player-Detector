package com.advplayerdetector.core;

import com.advplayerdetector.CommandEntry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * 检测引擎：负责扫描玩家、匹配模式、进入方向过滤、会话生命周期与红石状态。
 * 通过 {@link WorldRef} / {@link PlayerRef} 与 Minecraft 解耦，可被所有版本复用。
 */
public final class DetectionEngine {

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
    private final Map<UUID, Vec3> lastPlayerPositions = new HashMap<>();

    // ═══════════════════════════════════════════════
    //  核心 Tick
    // ═══════════════════════════════════════════════

    public void tick(WorldRef world, DetectorConfig config) {
        // 清理已经执行完的会话记录，避免状态长期滞留
        pruneFinishedSessions(world);

        // 脉冲红石倒计时
        if (config.redstoneMode == DetectorConfig.REDSTONE_PULSE && pulseRemainingTicks > 0) {
            pulseRemainingTicks--;
            if (pulseRemainingTicks <= 0) {
                setRedstone(world, 0);
            }
        }

        // 检测间隔控制
        tickCounter++;
        if (tickCounter < config.detectionIntervalTicks) return;
        tickCounter = 0;

        Box detectionBox = config.getDetectionBox();

        // 获取区域内所有玩家；同时保留完整玩家列表，用于刷新方向判定所需的位置基线
        List<PlayerRef> allPlayers = world.players();
        Set<UUID> currentInRange = new HashSet<>();
        List<PlayerRef> playersInBox = new ArrayList<>();
        for (PlayerRef p : allPlayers) {
            if (detectionBox.contains(p.x(), p.y(), p.z())) {
                currentInRange.add(p.uuid());
                playersInBox.add(p);
            }
        }

        // 检测离开的玩家
        Set<UUID> leftPlayers = new HashSet<>(playersInRange);
        leftPlayers.removeAll(currentInRange);

        // 检测新进入的玩家
        Set<UUID> enteredPlayers = new HashSet<>(currentInRange);
        enteredPlayers.removeAll(playersInRange);

        // 处理离开的玩家
        for (UUID leftUuid : leftPlayers) {
            handlePlayerLeft(world, config, leftUuid);
        }

        // 进入方向过滤：只保留「朝指定方向进入」的玩家
        Set<UUID> eligibleEntries = enteredPlayers;
        if (config.entryDirection != DetectorConfig.DIRECTION_ANY) {
            eligibleEntries = new HashSet<>();
            for (PlayerRef p : playersInBox) {
                if (enteredPlayers.contains(p.uuid())
                        && config.matchesEntryDirection(lastPlayerPositions.get(p.uuid()),
                        new Vec3(p.x(), p.y(), p.z()))) {
                    eligibleEntries.add(p.uuid());
                }
            }
        }

        // 根据匹配模式处理新进入的玩家
        boolean filterByDirection = config.entryDirection != DetectorConfig.DIRECTION_ANY;
        if (!enteredPlayers.isEmpty() || !currentInRange.isEmpty()) {
            switch (config.matchMode) {
                case DetectorConfig.MATCH_NEAREST ->
                        handleNearestMode(world, config, playersInBox, eligibleEntries, filterByDirection);
                case DetectorConfig.MATCH_ALL_INDEPENDENT ->
                        handleAllIndependentMode(world, config, playersInBox, eligibleEntries);
                case DetectorConfig.MATCH_FIRST_COME ->
                        handleFirstComeMode(world, config, playersInBox, eligibleEntries);
            }
        }

        // 更新范围记录
        playersInRange.clear();
        playersInRange.addAll(currentInRange);

        // 刷新位置基线，供下一轮判断入场方向（必须在方向判定之后执行）
        Set<UUID> presentUuids = new HashSet<>();
        for (PlayerRef p : allPlayers) {
            presentUuids.add(p.uuid());
        }
        lastPlayerPositions.keySet().retainAll(presentUuids);
        for (PlayerRef p : allPlayers) {
            lastPlayerPositions.put(p.uuid(), new Vec3(p.x(), p.y(), p.z()));
        }

        // 更新持续状态红石 - 基于区域内玩家数量，独立于指令队列
        if (config.redstoneMode == DetectorConfig.REDSTONE_CONTINUOUS) {
            int targetOutput = !currentInRange.isEmpty() ? config.redstoneStrength : 0;
            setRedstone(world, targetOutput);
        }

        // 脉冲红石 - 有新玩家进入时触发（红石独立于指令序列，不受进入方向过滤影响）
        if (config.redstoneMode == DetectorConfig.REDSTONE_PULSE && !enteredPlayers.isEmpty()) {
            pulseRemainingTicks = config.pulseDuration;
            setRedstone(world, config.redstoneStrength);
        }
    }

    // ── 最近玩家模式 ──
    private void handleNearestMode(WorldRef world, DetectorConfig config, List<PlayerRef> playersInBox,
                                   Set<UUID> eligibleEntries, boolean filterByDirection) {
        if (playersInBox.isEmpty()) {
            pendingNearestEntries.clear();
            return;
        }

        // 清理已经离开的待处理玩家
        Set<UUID> presentUuids = new HashSet<>();
        for (PlayerRef p : playersInBox) {
            presentUuids.add(p.uuid());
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
        PlayerRef nearest = null;
        double minDist = Double.MAX_VALUE;
        Vec3 center = new Vec3(world.centerX(), world.centerY(), world.centerZ());
        for (PlayerRef p : playersInBox) {
            if (filterByDirection
                    && !eligibleEntries.contains(p.uuid())
                    && !pendingNearestEntries.contains(p.uuid())) {
                continue;
            }
            double dist = new Vec3(p.x(), p.y(), p.z()).distanceTo(center);
            if (dist < minDist) {
                minDist = dist;
                nearest = p;
            }
        }

        if (nearest != null) {
            nearestTriggeredPlayer = nearest.uuid();
            startSessionForPlayer(world, config, nearest);
        }
    }

    // ── 全员独立模式 ──
    private void handleAllIndependentMode(WorldRef world, DetectorConfig config,
                                          List<PlayerRef> playersInBox, Set<UUID> enteredPlayers) {
        for (PlayerRef p : playersInBox) {
            if (enteredPlayers.contains(p.uuid()) && !activePlayerSessions.containsKey(p.uuid())) {
                startSessionForPlayer(world, config, p);
            }
        }
    }

    // ── 抢占锁屏模式 ──
    private void handleFirstComeMode(WorldRef world, DetectorConfig config,
                                     List<PlayerRef> playersInBox, Set<UUID> enteredPlayers) {
        if (occupyPlayerUuid != null) {
            // 已有玩家锁定，检查是否还在
            boolean stillInRange = false;
            for (PlayerRef p : playersInBox) {
                if (p.uuid().equals(occupyPlayerUuid)) {
                    stillInRange = true;
                    break;
                }
            }
            if (!stillInRange) {
                handlePlayerLeft(world, config, occupyPlayerUuid);
                occupyPlayerUuid = null;
            }
            return;
        }

        // 没有锁定玩家，第一个进入的玩家触发
        for (UUID entered : enteredPlayers) {
            PlayerRef player = world.findPlayer(entered);
            if (player != null) {
                occupyPlayerUuid = entered;
                startSessionForPlayer(world, config, player);
                break;
            }
        }
    }

    // ── 为玩家启动指令会话 ──
    private void startSessionForPlayer(WorldRef world, DetectorConfig config, PlayerRef player) {
        if (config.commands.isEmpty()) return;

        // 冲突策略处理
        UUID existingSession = activePlayerSessions.get(player.uuid());
        if (existingSession != null) {
            switch (config.conflictStrategy) {
                case DetectorConfig.CONFLICT_RESET -> world.cancelSession(existingSession);
                case DetectorConfig.CONFLICT_IGNORE -> {
                    return; // 忽略新触发
                }
                case DetectorConfig.CONFLICT_PARALLEL -> {} // 并行，不取消旧的
            }
        }

        UUID sessionId = world.startSession(
                player, config.commands, config.executeAsConsole, config.abortOnLeave, false);
        activePlayerSessions.put(player.uuid(), sessionId);
    }

    // ── 处理玩家离开 ──
    private void handlePlayerLeft(WorldRef world, DetectorConfig config, UUID playerUuid) {
        UUID sessionId = activePlayerSessions.get(playerUuid);

        if (sessionId != null && config.abortOnLeave) {
            activePlayerSessions.remove(playerUuid);

            // 只有原序列仍在执行时才算「中断」，避免序列已跑完后误触发兜底指令
            if (world.hasActiveSession(sessionId)) {
                world.cancelSession(sessionId);

                // 兜底序列
                if (config.fallbackEnabled && !config.fallbackCommands.isEmpty()) {
                    PlayerRef player = world.findPlayer(playerUuid);
                    if (player != null) {
                        UUID fallbackId = world.startSession(
                                player, config.fallbackCommands, config.executeAsConsole, false, true);
                        UUID previousFallback = fallbackSessions.put(playerUuid, fallbackId);
                        if (previousFallback != null) {
                            // 同一玩家重复离开时，取消上一轮尚未执行完的兜底序列，避免叠加
                            world.cancelSession(previousFallback);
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
    private void pruneFinishedSessions(WorldRef world) {
        activePlayerSessions.values().removeIf(sessionId -> !world.hasActiveSession(sessionId));
        fallbackSessions.values().removeIf(sessionId -> !world.hasActiveSession(sessionId));
    }

    // ── 取消所有会话 ──
    public void cancelAllSessions(Consumer<UUID> canceller) {
        for (UUID sessionId : activePlayerSessions.values()) {
            canceller.accept(sessionId);
        }
        for (UUID sessionId : fallbackSessions.values()) {
            canceller.accept(sessionId);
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

    // ── 红石状态 ──
    private void setRedstone(WorldRef world, int strength) {
        if (redstoneOutput != strength) {
            redstoneOutput = strength;
            world.setRedstone(strength);
        }
    }

    public int getRedstoneOutput() {
        return redstoneOutput;
    }

    public int getPulseRemainingTicks() {
        return pulseRemainingTicks;
    }

    /** 从存档恢复运行时状态（红石输出与脉冲倒计时） */
    public void restoreRuntimeState(int redstoneOutput, int pulseRemainingTicks) {
        this.redstoneOutput = redstoneOutput;
        this.pulseRemainingTicks = pulseRemainingTicks;
    }

    /** 重置全部运行时状态（读盘、重启、方块重建时调用） */
    public void resetRuntimeState() {
        tickCounter = 0;
        redstoneOutput = 0;
        pulseRemainingTicks = 0;
        playersInRange.clear();
        occupyPlayerUuid = null;
        nearestTriggeredPlayer = null;
        pendingNearestEntries.clear();
        activePlayerSessions.clear();
        fallbackSessions.clear();
        lastPlayerPositions.clear();
    }
}
