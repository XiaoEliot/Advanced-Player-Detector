package com.advplayerdetector.core;

/**
 * 与 Minecraft 无关的轴对齐包围盒。
 * 语义与 Minecraft 的 AABB.contains 保持一致：min 包含、max 不包含。
 */
public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

    public boolean contains(double x, double y, double z) {
        return x >= minX && x < maxX
                && y >= minY && y < maxY
                && z >= minZ && z < maxZ;
    }
}
