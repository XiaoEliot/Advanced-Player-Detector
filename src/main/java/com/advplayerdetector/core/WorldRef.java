package com.advplayerdetector.core;

import com.advplayerdetector.CommandEntry;

import java.util.List;
import java.util.UUID;

/**
 * 检测引擎看到的世界视图，隔离 Minecraft 世界、调度器与红石 API。
 */
public interface WorldRef {

    List<PlayerRef> players();

    PlayerRef findPlayer(UUID uuid);

    UUID startSession(PlayerRef player, List<CommandEntry> commands,
                      boolean asConsole, boolean abortOnLeave, boolean fallback);

    void cancelSession(UUID sessionId);

    boolean hasActiveSession(UUID sessionId);

    void setRedstone(int strength);

    double centerX();

    double centerY();

    double centerZ();
}
