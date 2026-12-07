package com.advplayerdetector.screen;

import com.advplayerdetector.blockentity.PlayerDetectorBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * 玩家检测器 GUI 的 ScreenHandler。
 * 服务端持有 BlockEntity 引用；客户端持有从网络接收的配置 NBT。
 */
public class PlayerDetectorScreenHandler extends ScreenHandler {

    @Nullable
    private final PlayerDetectorBlockEntity be;
    private final NbtCompound configData;
    private final BlockPos blockPos;

    // ── 服务端构造器（从 ExtendedScreenHandlerFactory.createMenu 调用） ──
    public PlayerDetectorScreenHandler(int syncId, PlayerInventory playerInventory, PlayerDetectorBlockEntity be) {
        super(ModScreenHandlers.PLAYER_DETECTOR, syncId);
        this.be = be;
        this.configData = be.toConfigNbt();
        this.blockPos = be.getPos();
    }

    // ── 客户端构造器（从 ExtendedScreenHandlerType 反序列化调用） ──
    public PlayerDetectorScreenHandler(int syncId, PlayerInventory playerInventory, PacketByteBuf buf) {
        super(ModScreenHandlers.PLAYER_DETECTOR, syncId);
        this.be = null;
        NbtCompound received = buf.readNbt();
        this.configData = received != null ? received : new NbtCompound();
        this.blockPos = buf.readBlockPos();
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return true;
    }

    /**
     * 获取当前配置数据（客户端从网络读取的，或服务端从 BE 读取的）
     */
    public NbtCompound getConfigData() {
        return configData;
    }

    /**
     * 获取方块位置
     */
    public BlockPos getBlockPos() {
        return blockPos;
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
