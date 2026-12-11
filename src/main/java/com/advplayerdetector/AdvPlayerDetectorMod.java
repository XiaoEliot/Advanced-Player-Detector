package com.advplayerdetector;

import com.advplayerdetector.block.ModBlocks;
import com.advplayerdetector.blockentity.ModBlockEntities;
import com.advplayerdetector.item.ModItems;
import com.advplayerdetector.item.SelectionWandItem;
import com.advplayerdetector.network.DetectorNetworkC2S;
import com.advplayerdetector.screen.ModScreenHandlers;
import com.advplayerdetector.scheduler.DetectorScheduler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AdvPlayerDetectorMod implements ModInitializer {
    public static final String MOD_ID = "adv_player_detector";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[Advanced Player Detector] Initializing...");

        ModBlocks.register();
        ModBlockEntities.register();
        ModItems.register();
        ModScreenHandlers.register();
        DetectorNetworkC2S.register();

        // 注册服务端 Tick 事件，驱动检测调度器
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            DetectorScheduler.getInstance().tick(server);
        });

        // 玩家断连时，通知所有相关方块实体处理中断逻辑
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            DetectorScheduler.getInstance().onPlayerDisconnect(handler.getPlayer().getUUID());
            SelectionWandItem.clearSession(handler.getPlayer().getUUID());
        });

        // 停服兜底：异常/主动停服时连接可能不经过 DISCONNECT 回调
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SelectionWandItem.clearAllSessions());

        LOGGER.info("[Advanced Player Detector] Initialization complete.");
    }
}
