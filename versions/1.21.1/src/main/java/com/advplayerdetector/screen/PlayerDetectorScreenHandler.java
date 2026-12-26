package com.advplayerdetector.screen;

import com.advplayerdetector.blockentity.PlayerDetectorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * 玩家检测器 GUI 的 ScreenHandler（1.21.1）。
 * 服务端持有 BlockEntity 引用；客户端持有从网络接收的配置 NBT。
 */
public class PlayerDetectorScreenHandler extends AbstractContainerMenu {

    @Nullable
    private final PlayerDetectorBlockEntity be;
    private final CompoundTag configData;
    private final BlockPos blockPos;
    /** 仅客户端使用：由界面打开数据下发；服务端实例保持默认 false */
    private boolean canSuggest;

    // ── 服务端构造器（从 ExtendedScreenHandlerFactory.createMenu 调用） ──
    public PlayerDetectorScreenHandler(int syncId, Inventory playerInventory, PlayerDetectorBlockEntity be) {
        super(ModScreenHandlers.PLAYER_DETECTOR, syncId);
        this.be = be;
        this.configData = be.toConfigNbt();
        this.blockPos = be.getBlockPos();
    }

    // ── 客户端构造器（从 ExtendedScreenHandlerType 反序列化调用） ──
    public PlayerDetectorScreenHandler(int syncId, Inventory playerInventory, DetectorScreenData data) {
        super(ModScreenHandlers.PLAYER_DETECTOR, syncId);
        this.be = null;
        this.configData = data.config() != null ? data.config() : new CompoundTag();
        this.blockPos = data.pos();
        this.canSuggest = data.canSuggest();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    /**
     * 获取当前配置数据（客户端从网络读取的，或服务端从 BE 读取的）
     */
    public CompoundTag getConfigData() {
        return configData;
    }

    /**
     * 获取方块位置
     */
    public BlockPos getBlockPos() {
        return blockPos;
    }

    /**
     * 是否允许在 GUI 指令输入框中触发 Tab 命令补全（服务端按权限节点计算后随打开数据下发）
     */
    public boolean canSuggest() {
        return canSuggest;
    }

    /**
     * 是否在客户端
     */
    public boolean isClientSide() {
        return be == null;
    }

    /**
     * 获取方块实体引用（仅服务端有效）
     */
    @Nullable
    public PlayerDetectorBlockEntity getBlockEntity() {
        return be;
    }
}
