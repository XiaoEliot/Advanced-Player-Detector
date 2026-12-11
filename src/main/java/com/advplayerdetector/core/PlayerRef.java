package com.advplayerdetector.core;

import java.util.UUID;

/**
 * 检测引擎看到的玩家视图，隔离 Minecraft 实体类型。
 */
public interface PlayerRef {

    UUID uuid();

    double x();

    double y();

    double z();

    String name();

    boolean isSpectator();
}
