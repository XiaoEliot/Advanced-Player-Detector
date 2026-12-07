package com.advplayerdetector.block;

import com.advplayerdetector.blockentity.ModBlockEntities;
import com.advplayerdetector.blockentity.PlayerDetectorBlockEntity;
import com.advplayerdetector.item.ModItems;
import com.advplayerdetector.item.SelectionWandItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class PlayerDetectorBlock extends BlockWithEntity {

    public static final BooleanProperty POWERED = Properties.POWERED;

    public PlayerDetectorBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(POWERED, false));
    }

    public PlayerDetectorBlock() {
        this(Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .strength(3.5f)
                .sounds(BlockSoundGroup.METAL)
                .luminance(state -> 0)
                .nonOpaque());
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(PlayerDetectorBlock::new);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(POWERED, false);
    }

    // ── 方块实体创建 ──

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new PlayerDetectorBlockEntity(pos, state);
    }

    // ── Tick 调度 ──

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient()) return null;
        if (type == ModBlockEntities.PLAYER_DETECTOR_BE) {
            return (world1, pos, state1, be) ->
                    PlayerDetectorBlockEntity.serverTick(world1, pos, state1, (PlayerDetectorBlockEntity) be);
        }
        return null;
    }

    // ── 右键打开 GUI ──

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        // 手持选区杖：关联该检测器并进入选区模式，而不是打开 GUI。
        // 必须在此处理：interactBlock 先调用方块的 onUse，只有它返回未受理才会调用物品的 useOnBlock。
        if (player.getStackInHand(hand).isOf(ModItems.SELECTION_WAND)) {
            if (world.isClient()) return ActionResult.SUCCESS;
            // 无论成败都返回 CONSUME：失败提示已在 bind() 内发出，
            // 返回 FAIL 会让 interactBlock 继续调用 ItemStack.useOnBlock，导致提示重复发送
            SelectionWandItem.bind(player, world, pos);
            return ActionResult.CONSUME;
        }

        if (world.isClient()) return ActionResult.SUCCESS;

        // 权限校验
        if (!player.hasPermissionLevel(2)) {
            player.sendMessage(Text.translatable("advplayerdetector.gui.no_permission"), true);
            return ActionResult.FAIL;
        }

        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof PlayerDetectorBlockEntity) {
            NamedScreenHandlerFactory factory = state.createScreenHandlerFactory(world, pos);
            if (factory != null) {
                player.openHandledScreen(factory);
            }
        }
        return ActionResult.CONSUME;
    }

    // ── 红石输出 ──

    @Override
    public boolean emitsRedstonePower(BlockState state) {
        return true;
    }

    @Override
    public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof PlayerDetectorBlockEntity detector) {
            return detector.getRedstoneOutput();
        }
        return 0;
    }

    @Override
    public int getStrongRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        return getWeakRedstonePower(state, world, pos, direction);
    }

    // ── 方块移除时清理会话 ──

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock())) {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof PlayerDetectorBlockEntity detector) {
                detector.cancelAllSessions();
            }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    // ── 渲染类型 ──

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    // ── NamedScreenHandlerFactory ──

    @Nullable
    @Override
    public NamedScreenHandlerFactory createScreenHandlerFactory(BlockState state, World world, BlockPos pos) {
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof NamedScreenHandlerFactory factory) {
            return factory;
        }
        return null;
    }
}
