package com.advplayerdetector.block;

import com.advplayerdetector.blockentity.ModBlockEntities;
import com.advplayerdetector.blockentity.PlayerDetectorBlockEntity;
import com.advplayerdetector.item.ModItems;
import com.advplayerdetector.item.SelectionWandItem;
import com.advplayerdetector.platform.Id;
import com.advplayerdetector.platform.PermissionCompat;
import com.advplayerdetector.platform.PlayerCompat;
import com.advplayerdetector.platform.TextCompat;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
//? if >=1.20.5 {
/*import net.minecraft.world.item.ItemStack;
*///?}
//? if >=1.20.5 && <1.21.2 {
/*import net.minecraft.world.ItemInteractionResult;
*///?}
//? if >=1.21.5 {
import net.minecraft.server.level.ServerLevel;
//?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
//? if >=26.4 {
/*import net.minecraft.world.level.block.sounds.BlockSoundSets;
*///?} else {
import net.minecraft.world.level.block.SoundType;
//?}
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
//? if >=1.20 {
import net.minecraft.world.level.material.MapColor;
//?} else {
/*import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;
*///?}
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class PlayerDetectorBlock extends BaseEntityBlock {

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public PlayerDetectorBlock(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(POWERED, false));
    }

    public PlayerDetectorBlock() {
        //? if >=1.20 {
        this(Properties.of()
        //?} else {
        /*this(Properties.of(Material.METAL)
        *///?}
                //? if >=1.20 {
                .mapColor(MapColor.METAL)
                //?} else {
                /*.color(MaterialColor.METAL)
                *///?}
                .strength(3.5f)
                //? if >=1.21.4 {
                /*.setId(net.minecraft.resources.ResourceKey.create(
                        net.minecraft.core.registries.Registries.BLOCK, Id.of(ModBlocks.PLAYER_DETECTOR_BLOCK_ID)))
                *///?}
                //? if >=26.4 {
                /*.sound(BlockSoundSets.METAL)
                *///?} else {
                .sound(SoundType.METAL)
                //?}
                .lightLevel(state -> 0)
                .noOcclusion());
    }

    //? if >=1.20.3 && <26.4 {
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(PlayerDetectorBlock::new);
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(POWERED, false);
    }

    // ── 方块实体创建 ──

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlayerDetectorBlockEntity(pos, state);
    }

    // ── Tick 调度 ──

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        if (world.isClientSide()) return null;
        if (type == ModBlockEntities.PLAYER_DETECTOR_BE) {
            return (world1, pos, state1, be) ->
                    PlayerDetectorBlockEntity.serverTick(world1, pos, state1, (PlayerDetectorBlockEntity) be);
        }
        return null;
    }

    // ── 右键打开 GUI ──

    /** 交互结果，隔离 1.20.4 与 1.21+ 不同的返回类型 */
    private enum UseResult { PASS, SUCCESS, CONSUME, FAIL }

    //? if >=1.21.2 {
    /*@Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        return switch (handleUse(state, world, pos, player, hand)) {
            case SUCCESS -> InteractionResult.SUCCESS;
            case CONSUME -> InteractionResult.CONSUME;
            case FAIL -> InteractionResult.FAIL;
            case PASS -> InteractionResult.PASS;
        };
    }
    *///?} else if >=1.20.5 {
    /*@Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        return switch (handleUse(state, world, pos, player, hand)) {
            case SUCCESS -> ItemInteractionResult.SUCCESS;
            case CONSUME -> ItemInteractionResult.CONSUME;
            case FAIL -> ItemInteractionResult.FAIL;
            case PASS -> ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        };
    }
    *///?} else {
    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        return switch (handleUse(state, world, pos, player, hand)) {
            case SUCCESS -> InteractionResult.SUCCESS;
            case CONSUME -> InteractionResult.CONSUME;
            case FAIL -> InteractionResult.FAIL;
            case PASS -> InteractionResult.PASS;
        };
    }
    //?}

    private static UseResult handleUse(BlockState state, Level world, BlockPos pos,
                                       Player player, InteractionHand hand) {
        // 手持选区杖：关联该检测器并进入选区模式，而不是打开 GUI。
        // 必须在此处理：interactBlock 先调用方块的 onUse，只有它返回未受理才会调用物品的 useOnBlock。
        if (player.getItemInHand(hand).is(ModItems.SELECTION_WAND)) {
            if (world.isClientSide()) return UseResult.SUCCESS;
            // 无论成败都返回 CONSUME：失败提示已在 bind() 内发出，
            // 返回 FAIL 会让 interactBlock 继续调用 ItemStack.useOnBlock，导致提示重复发送
            SelectionWandItem.bind(player, world, pos);
            return UseResult.CONSUME;
        }

        if (world.isClientSide()) return UseResult.SUCCESS;

        // 权限校验
        if (!PermissionCompat.hasPermission(player, PermissionCompat.NODE_EDIT)) {
            PlayerCompat.message(player, TextCompat.translatable("advplayerdetector.gui.no_permission"), true);
            return UseResult.FAIL;
        }

        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof PlayerDetectorBlockEntity) {
            MenuProvider factory = state.getMenuProvider(world, pos);
            if (factory != null) {
                player.openMenu(factory);
            }
        }
        return UseResult.CONSUME;
    }

    // ── 红石输出 ──

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof PlayerDetectorBlockEntity detector) {
            return detector.getRedstoneOutput();
        }
        return 0;
    }

    @Override
    public int getDirectSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        return getSignal(state, world, pos, direction);
    }

    // ── 方块移除时清理会话 ──

    //? if >=1.21.5 {
    /*@Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel world, BlockPos pos, boolean moved) {
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof PlayerDetectorBlockEntity detector) {
            detector.cancelAllSessions();
        }
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }
    *///?} else {
    @Override
    public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof PlayerDetectorBlockEntity detector) {
                detector.cancelAllSessions();
            }
        }
        super.onRemove(state, world, pos, newState, moved);
    }
    //?}

    // ── 渲染类型 ──

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    // ── NamedScreenHandlerFactory ──

    @Nullable
    @Override
    public MenuProvider getMenuProvider(BlockState state, Level world, BlockPos pos) {
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof MenuProvider factory) {
            return factory;
        }
        return null;
    }
}
