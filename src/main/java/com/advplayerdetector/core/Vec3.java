package com.advplayerdetector.core;

/**
 * 与 Minecraft 无关的三维坐标。
 */
public record Vec3(double x, double y, double z) {

    public double distanceTo(Vec3 other) {
        double dx = x - other.x;
        double dy = y - other.y;
        double dz = z - other.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
