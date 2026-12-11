package com.advplayerdetector.scheduler;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.CommandEntry;
import com.advplayerdetector.platform.CommandCompat;
import com.advplayerdetector.platform.PermissionCompat;
import com.advplayerdetector.platform.PlayerCompat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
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

    /**
     * 「以控制台身份」执行时授予的权限等级。
     * 配置 GUI 只要求 OP 等级 2，若控制台以等级 4 执行，OP 2 玩家就能借配置界面
     * 执行 op / ban / whitelist 等高权限命令。这里固定为 2（游戏管理员），
     * 常规玩法命令可用，同时堵住提权路径。
     */
    public static final int CONSOLE_PERMISSION_LEVEL = 2;

    // ── 调度任务（线程安全） ──
    private final List<ScheduledTask> tasks = new CopyOnWriteArrayList<>();
    // ── 会话查询：sessionId -> tasks（线程安全） ──
    private final Map<UUID, List<ScheduledTask>> sessionTasks = new ConcurrentHashMap<>();

    private DetectorScheduler() {}

    // ═══════════════════════════════════════════════
    //  公共 API
    // ═══════════════════════════════════════════════

    /**
     * 为玩家调度一组延迟指令，返回会话 UUID
     */
    public UUID scheduleCommands(MinecraftServer server, ServerPlayer player,
                                  List<CommandEntry> commands, BlockPos detectorPos,
                                  boolean executeAsConsole, boolean abortOnLeave, boolean isFallback) {
        UUID sessionId = UUID.randomUUID();
        List<ScheduledTask> sessionList = new CopyOnWriteArrayList<>();

        int cumulativeDelay = 0;
        for (CommandEntry entry : commands) {
            String resolvedCommand = entry.command().replace("%player%", player.getName().getString());
            ScheduledTask task = new ScheduledTask(
                    sessionId,
                    resolvedCommand,
                    cumulativeDelay + entry.delayTicks(),
                    player.getUUID(),
                    detectorPos,
                    executeAsConsole,
                    abortOnLeave,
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
     * 玩家断连时通知：取消该玩家「离开即中断」的会话。
     *
     * <p>检测器方块实体在区块卸载时不会再 tick，仅靠它无法在断线时取消已排队的指令；
     * 这里由全局调度器兜底。{@code abortOnLeave == false} 的会话（以及兜底指令）
     * 会继续执行，保留「离开后仍执行」的语义。
     */
    public void onPlayerDisconnect(UUID playerUuid) {
        List<UUID> sessionsToCancel = new ArrayList<>();
        for (Map.Entry<UUID, List<ScheduledTask>> entry : sessionTasks.entrySet()) {
            List<ScheduledTask> sessionList = entry.getValue();
            if (sessionList.isEmpty()) continue;
            ScheduledTask first = sessionList.get(0);
            if (first.abortOnLeave && first.targetPlayerUuid.equals(playerUuid)) {
                sessionsToCancel.add(entry.getKey());
            }
        }
        for (UUID sessionId : sessionsToCancel) {
            cancelSession(sessionId);
        }
    }

    // ═══════════════════════════════════════════════
    //  Tick 处理
    // ═══════════════════════════════════════════════

    public void tick(MinecraftServer server) {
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
            ServerPlayer player = server.getPlayerList().getPlayer(task.targetPlayerUuid);

            if (task.executeAsConsole) {
                // 以控制台身份执行（静默模式，不广播到聊天栏）
                // 设置命令源位置为玩家位置，使 @p 等选择器能正常工作
                CommandSourceStack source = PermissionCompat.withPermission(
                        server.createCommandSourceStack(), CONSOLE_PERMISSION_LEVEL).withSuppressedOutput();

                // 如果玩家在线，将命令源位置设为玩家位置
                if (player != null && player.isAlive()) {
                    source = source.withPosition(player.position())
                            .withLevel(PlayerCompat.level(player));
                }

                CommandCompat.execute(server.getCommands(), source, command);
            } else {
                // 以玩家身份执行（使用玩家自己的权限）
                if (player != null && player.isAlive()) {
                    CommandCompat.execute(server.getCommands(), player.createCommandSourceStack(), command);
                }
            }
        } catch (Exception e) {
            AdvPlayerDetectorMod.LOGGER.warn("Failed to execute scheduled command '{}'", command, e);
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
        final boolean abortOnLeave;
        final boolean isFallback;

        ScheduledTask(UUID sessionId, String command, int remainingTicks, UUID targetPlayerUuid,
                      BlockPos detectorPos, boolean executeAsConsole,
                      boolean abortOnLeave, boolean isFallback) {
            this.sessionId = sessionId;
            this.command = command;
            this.remainingTicks = remainingTicks;
            this.targetPlayerUuid = targetPlayerUuid;
            this.detectorPos = detectorPos;
            this.executeAsConsole = executeAsConsole;
            this.abortOnLeave = abortOnLeave;
            this.isFallback = isFallback;
        }
    }
}
