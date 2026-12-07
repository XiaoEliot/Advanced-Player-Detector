package com.advplayerdetector.scheduler;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.CommandEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 延迟指令调度器 - 基于服务端 Tick 安全调度，禁止使用 Thread.sleep。
 * 管理所有检测器方块实体的延迟指令执行会话。
 */
public class DetectorScheduler {

    private static final DetectorScheduler INSTANCE = new DetectorScheduler();

    public static DetectorScheduler getInstance() {
        return INSTANCE;
    }

    // ── 调度任务（线程安全） ──
    private final List<ScheduledTask> tasks = new CopyOnWriteArrayList<>();
    // ── 会话查询：sessionId -> tasks（线程安全） ──
    private final Map<UUID, List<ScheduledTask>> sessionTasks = new ConcurrentHashMap<>();
    // ── 断连玩家追踪（线程安全） ──
    private final Set<UUID> disconnectedPlayers = ConcurrentHashMap.newKeySet();

    private DetectorScheduler() {}

    // ═══════════════════════════════════════════════
    //  公共 API
    // ═══════════════════════════════════════════════

    /**
     * 为玩家调度一组延迟指令，返回会话 UUID
     */
    public UUID scheduleCommands(MinecraftServer server, ServerPlayerEntity player,
                                  List<CommandEntry> commands, BlockPos detectorPos,
                                  boolean executeAsConsole, boolean isFallback) {
        UUID sessionId = UUID.randomUUID();
        List<ScheduledTask> sessionList = new CopyOnWriteArrayList<>();

        int cumulativeDelay = 0;
        for (CommandEntry entry : commands) {
            String resolvedCommand = entry.command().replace("%player%", player.getName().getString());
            ScheduledTask task = new ScheduledTask(
                    sessionId,
                    resolvedCommand,
                    cumulativeDelay + entry.delayTicks(),
                    player.getUuid(),
                    detectorPos,
                    executeAsConsole,
                    isFallback
            );
            tasks.add(task);
            sessionList.add(task);
            cumulativeDelay += entry.delayTicks();
        }

        sessionTasks.put(sessionId, sessionList);
        return sessionId;
    }

    /**
     * 取消指定会话的所有待执行任务
     */
    public void cancelSession(UUID sessionId) {
        List<ScheduledTask> sessionList = sessionTasks.remove(sessionId);
        if (sessionList != null) {
            tasks.removeAll(sessionList);
        }
    }

    /**
     * 检查指定会话是否仍有待执行任务
     */
    public boolean hasActiveSession(UUID sessionId) {
        return sessionTasks.containsKey(sessionId) && !sessionTasks.get(sessionId).isEmpty();
    }

    /**
     * 玩家断连时通知
     */
    public void onPlayerDisconnect(UUID playerUuid) {
        disconnectedPlayers.add(playerUuid);
    }

    // ═══════════════════════════════════════════════
    //  Tick 处理
    // ═══════════════════════════════════════════════

    public void tick(MinecraftServer server) {
        // 处理断连玩家标记（延迟清除，让中断逻辑有时间响应）
        if (!disconnectedPlayers.isEmpty()) {
            disconnectedPlayers.clear();
        }

        // 收集需要移除的任务（CopyOnWriteArrayList 不支持 Iterator.remove）
        List<ScheduledTask> toRemove = new ArrayList<>();

        for (ScheduledTask task : tasks) {
            task.remainingTicks--;

            if (task.remainingTicks <= 0) {
                executeCommand(server, task);
                toRemove.add(task);
                // 从会话映射中移除
                List<ScheduledTask> sessionList = sessionTasks.get(task.sessionId);
                if (sessionList != null) {
                    sessionList.remove(task);
                    if (sessionList.isEmpty()) {
                        sessionTasks.remove(task.sessionId);
                    }
                }
            }
        }

        // 批量移除已完成的任务
        if (!toRemove.isEmpty()) {
            tasks.removeAll(toRemove);
        }
    }

    private void executeCommand(MinecraftServer server, ScheduledTask task) {
        String command = task.command;

        // 跳过空指令
        if (command == null || command.trim().isEmpty()) return;

        // 确保指令以 / 开头
        if (!command.startsWith("/")) {
            command = "/" + command;
        }

        try {
            // 获取目标玩家（用于位置信息和执行）
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(task.targetPlayerUuid);

            if (task.executeAsConsole) {
                // 以控制台身份执行（静默模式，不广播到聊天栏）
                // 设置命令源位置为玩家位置，使 @p 等选择器能正常工作
                ServerCommandSource source = server.getCommandSource()
                        .withLevel(4)
                        .withSilent();

                // 如果玩家在线，将命令源位置设为玩家位置
                if (player != null && player.isAlive()) {
                    source = source.withPosition(player.getPos())
                            .withWorld(player.getServerWorld());
                }

                server.getCommandManager().executeWithPrefix(source, command);
            } else {
                // 以玩家身份执行（使用玩家自己的权限）
                if (player != null && player.isAlive()) {
                    server.getCommandManager().executeWithPrefix(player.getCommandSource(), command);
                }
            }
        } catch (Exception e) {
            AdvPlayerDetectorMod.LOGGER.warn("Failed to execute scheduled command '{}': {}", command, e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════
    //  内部数据类
    // ═══════════════════════════════════════════════

    private static class ScheduledTask {
        final UUID sessionId;
        final String command;
        int remainingTicks;
        final UUID targetPlayerUuid;
        final BlockPos detectorPos;
        final boolean executeAsConsole;
        final boolean isFallback;

        ScheduledTask(UUID sessionId, String command, int remainingTicks, UUID targetPlayerUuid,
                       BlockPos detectorPos, boolean executeAsConsole, boolean isFallback) {
            this.sessionId = sessionId;
            this.command = command;
            this.remainingTicks = remainingTicks;
            this.targetPlayerUuid = targetPlayerUuid;
            this.detectorPos = detectorPos;
            this.executeAsConsole = executeAsConsole;
            this.isFallback = isFallback;
        }
    }
}
