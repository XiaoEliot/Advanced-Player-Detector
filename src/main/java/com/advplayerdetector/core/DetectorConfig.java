package com.advplayerdetector.core;

import com.advplayerdetector.CommandEntry;

import java.util.ArrayList;
import java.util.List;

/**
 * 检测器配置模型：纯 Java，不依赖任何 Minecraft 类型。
 * 所有字段的合法区间收敛集中在 {@link #clamp()}。
 */
public final class DetectorConfig {

    // ── 检测模式 ──
    public static final int MODE_SINGLE_POINT = 0;
    public static final int MODE_AABB = 1;

    // ── 匹配模式 ──
    public static final int MATCH_NEAREST = 0;
    public static final int MATCH_ALL_INDEPENDENT = 1;
    public static final int MATCH_FIRST_COME = 2;

    // ── 冲突策略 ──
    public static final int CONFLICT_RESET = 0;
    public static final int CONFLICT_PARALLEL = 1;
    public static final int CONFLICT_IGNORE = 2;

    // ── 红石模式 ──
    public static final int REDSTONE_CONTINUOUS = 0;
    public static final int REDSTONE_PULSE = 1;

    // ── 进入方向 ──
    public static final int DIRECTION_ANY = 0;
    public static final int DIRECTION_EAST = 1;  // +X
    public static final int DIRECTION_WEST = 2;  // -X
    public static final int DIRECTION_SOUTH = 3; // +Z
    public static final int DIRECTION_NORTH = 4; // -Z
    public static final int DIRECTION_UP = 5;    // +Y
    public static final int DIRECTION_DOWN = 6;  // -Y
    public static final int DIRECTION_COUNT = 7;

    public int detectionMode = MODE_SINGLE_POINT;
    /** 检测范围坐标，支持小数；区域模式下 P1/P2 就是盒子的两个角 */
    public double p1x, p1y, p1z;
    public double p2x, p2y, p2z;
    public int detectionIntervalTicks = 20;
    public int matchMode = MATCH_NEAREST;
    /** 进入方向过滤：仅当玩家朝该方向进入检测范围时才触发 */
    public int entryDirection = DIRECTION_ANY;
    public List<CommandEntry> commands = new ArrayList<>();
    public boolean abortOnLeave = true;
    public boolean fallbackEnabled = false;
    public List<CommandEntry> fallbackCommands = new ArrayList<>();
    public int conflictStrategy = CONFLICT_IGNORE;
    public boolean executeAsConsole = true;
    public int redstoneMode = REDSTONE_CONTINUOUS;
    public int pulseDuration = 5;
    public int redstoneStrength = 15;

    /** 获取检测包围盒；单点模式为 1×1×1，区域模式直接使用 P1/P2 两个角 */
    public Box getDetectionBox() {
        if (detectionMode == MODE_SINGLE_POINT) {
            return new Box(p1x, p1y, p1z, p1x + 1.0, p1y + 1.0, p1z + 1.0);
        }
        return new Box(
                Math.min(p1x, p2x), Math.min(p1y, p2y), Math.min(p1z, p2z),
                Math.max(p1x, p2x), Math.max(p1y, p2y), Math.max(p1z, p2z));
    }

    /**
     * 判断玩家是否从指定方向进入。
     *
     * @param from 上一轮扫描时的位置；为 null（首次出现、刚登录、跨维度）时无法判断，返回 false 以免误触发
     * @param to   本轮位置
     */
    public boolean matchesEntryDirection(Vec3 from, Vec3 to) {
        if (entryDirection == DIRECTION_ANY) {
            return true;
        }
        if (from == null) {
            return false;
        }

        double dx = to.x() - from.x();
        double dy = to.y() - from.y();
        double dz = to.z() - from.z();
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

    /** 枚举/数值字段收敛到合法区间，防止手工编辑 NBT 或恶意网络包写入非法值 */
    public void clamp() {
        detectionMode = clampInt(detectionMode, MODE_SINGLE_POINT, MODE_AABB);
        p1x = clampCoordXZ(p1x);
        p1y = clampCoordY(p1y);
        p1z = clampCoordXZ(p1z);
        p2x = clampCoordXZ(p2x);
        p2y = clampCoordY(p2y);
        p2z = clampCoordXZ(p2z);

        if (detectionMode == MODE_AABB) {
            // 任一轴厚度为 0 时盒子体积为 0、永远检测不到玩家，补 1 格保证配置可用
            if (Math.abs(p2x - p1x) < 1.0e-6) p2x = p1x + 1.0;
            if (Math.abs(p2y - p1y) < 1.0e-6) p2y = p1y + 1.0;
            if (Math.abs(p2z - p1z) < 1.0e-6) p2z = p1z + 1.0;
        }

        detectionIntervalTicks = clampInt(detectionIntervalTicks, 1, 12000);
        matchMode = clampInt(matchMode, MATCH_NEAREST, MATCH_FIRST_COME);
        entryDirection = clampInt(entryDirection, 0, DIRECTION_COUNT - 1);
        conflictStrategy = clampInt(conflictStrategy, CONFLICT_RESET, CONFLICT_IGNORE);
        redstoneMode = clampInt(redstoneMode, REDSTONE_CONTINUOUS, REDSTONE_PULSE);
        pulseDuration = clampInt(pulseDuration, 1, 1200);
        redstoneStrength = clampInt(redstoneStrength, 1, 15);
    }

    /** 从另一份配置复制全部字段（保持当前对象引用不变） */
    public void copyFrom(DetectorConfig other) {
        this.detectionMode = other.detectionMode;
        this.p1x = other.p1x;
        this.p1y = other.p1y;
        this.p1z = other.p1z;
        this.p2x = other.p2x;
        this.p2y = other.p2y;
        this.p2z = other.p2z;
        this.detectionIntervalTicks = other.detectionIntervalTicks;
        this.matchMode = other.matchMode;
        this.entryDirection = other.entryDirection;
        this.commands = new ArrayList<>(other.commands);
        this.abortOnLeave = other.abortOnLeave;
        this.fallbackEnabled = other.fallbackEnabled;
        this.fallbackCommands = new ArrayList<>(other.fallbackCommands);
        this.conflictStrategy = other.conflictStrategy;
        this.executeAsConsole = other.executeAsConsole;
        this.redstoneMode = other.redstoneMode;
        this.pulseDuration = other.pulseDuration;
        this.redstoneStrength = other.redstoneStrength;
    }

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
}
