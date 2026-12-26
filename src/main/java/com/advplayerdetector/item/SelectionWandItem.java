package com.advplayerdetector.item;

import com.advplayerdetector.blockentity.PlayerDetectorBlockEntity;
import com.advplayerdetector.platform.PermissionCompat;
import com.advplayerdetector.platform.PlayerCompat;
import com.advplayerdetector.platform.TextCompat;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
//? if <1.21.2 {
import net.minecraft.world.InteractionResultHolder;
//?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//? if >=1.21.5 {
/*import net.minecraft.world.item.component.TooltipDisplay;
*///?}
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 检测器选区杖：仿照创世神（WorldEdit）魔杖的操作方式快速设定检测范围。
 *
 * <p>使用流程：
 * <ol>
 *   <li>手持选区杖右键「玩家检测器」方块 —— 关联该检测器，进入选区模式；</li>
 *   <li>走到目标位置后右键 —— 第一次设定 P1，第二次设定 P2（取玩家脚下的方块）；</li>
 *   <li>两次点完自动退出选区模式并写入检测器配置。</li>
 * </ol>
 *
 * <p>注意：{@link Item#use} 的触发范围比「右键空气」更宽 —— 客户端在
 * {@code interactBlock} 返回未受理（PASS）时仍会继续调用 {@code interactItem}，
 * 因此对着石头、泥土等不可交互方块右键同样会选点；反之，对着箱子等工作台类方块
 * 右键会被其界面拦截而不会选点。这是原版交互链路的固有行为。
 *
 * <p>检测模式由两点是否重合自动判定：两点重合即 1×1×1 的范围，自动切换为「单点」模式；
 * 否则切换为「区域」模式。
 *
 * <p>绑定关系仅保存在服务端内存中，不写入存档：断开连接、选区完成或潜行取消即失效；
 * 中途切换手持物品不会丢失会话，切回选区杖后可继续选点。
 */
public class SelectionWandItem extends Item {

    /** 每个玩家的选区会话；仅服务端使用 */
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    public SelectionWandItem(Properties settings) {
        super(settings);
    }

    // ═══════════════════════════════════════════════
    //  右键方块：关联检测器
    // ═══════════════════════════════════════════════

    /**
     * 关联检测器并进入选区模式。
     *
     * <p>注意：原版 {@code ServerPlayerInteractionManager.interactBlock} 会先调用
     * {@code BlockState.onUse}，只有它返回未受理时才会调用 {@code ItemStack.useOnBlock}。
     * 而检测器方块的 {@code onUse} 原本会返回受理（打开 GUI），因此绑定入口放在
     * {@link com.advplayerdetector.block.PlayerDetectorBlock#use} 中直接调用本方法，
     * 本类的 {@link #useOn} 仅作为潜行右键等绕过 {@code onUse} 场景的补充。
     *
     * @return 是否成功关联
     */
    public static boolean bind(Player player, Level world, BlockPos detectorPos) {
        if (world.isClientSide()) {
            return true;
        }
        if (!PermissionCompat.hasPermission(player, PermissionCompat.NODE_WAND)) {
            PlayerCompat.message(player, TextCompat.translatable("advplayerdetector.gui.no_permission"), true);
            return false;
        }
        SESSIONS.put(player.getUUID(), new Session(world.dimension(), detectorPos, null));
        PlayerCompat.message(player, TextCompat.translatable("advplayerdetector.selection.bound", formatPos(detectorPos)), false);
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos detectorPos = context.getClickedPos();

        // 不是检测器就交回原版处理
        if (!(world.getBlockEntity(detectorPos) instanceof PlayerDetectorBlockEntity)) {
            return InteractionResult.PASS;
        }

        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            // 客户端仅做预测，真正逻辑在服务端执行
            return InteractionResult.SUCCESS;
        }
        return bind(player, world, detectorPos) ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    // ═══════════════════════════════════════════════
    //  右键空气：依次设定 P1 / P2
    // ═══════════════════════════════════════════════

    //? if >=1.21.2 {
    /*@Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        handleUse(world, player, hand);
        return InteractionResult.SUCCESS;
    }
    *///?} else {
    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        handleUse(world, player, hand);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
    //?}

    private void handleUse(Level world, Player player, InteractionHand hand) {
        if (world.isClientSide()) {
            return;
        }

        // 选区过程中权限可能被撤销（OP 或权限节点），应用范围前重新校验，避免借旧会话越权修改检测器
        if (!PermissionCompat.hasPermission(player, PermissionCompat.NODE_WAND)) {
            SESSIONS.remove(player.getUUID());
            PlayerCompat.message(player, TextCompat.translatable("advplayerdetector.gui.no_permission"), true);
            return;
        }

        UUID playerId = player.getUUID();
        Session session = SESSIONS.get(playerId);
        if (session == null) {
            PlayerCompat.message(player, TextCompat.translatable("advplayerdetector.selection.no_session"), true);
            return;
        }

        // 潜行右键 = 放弃本次选区（安全出口，避免只能靠完成或断线退出）
        if (player.isShiftKeyDown()) {
            SESSIONS.remove(playerId);
            PlayerCompat.message(player, TextCompat.translatable("advplayerdetector.selection.cancelled"), false);
            return;
        }

        if (!world.dimension().equals(session.dimension())) {
            PlayerCompat.message(player, TextCompat.translatable("advplayerdetector.selection.wrong_dimension"), true);
            return;
        }

        // 先判断区块是否已加载，避免仅为校验而同步加载 / 生成区块
        if (world instanceof ServerLevel serverWorld
                && !serverWorld.getChunkSource().hasChunk(
                        session.detectorPos().getX() >> 4, session.detectorPos().getZ() >> 4)) {
            PlayerCompat.message(player, TextCompat.translatable("advplayerdetector.selection.chunk_unloaded"), true);
            return;
        }

        if (!(world.getBlockEntity(session.detectorPos()) instanceof PlayerDetectorBlockEntity detector)) {
            SESSIONS.remove(playerId);
            PlayerCompat.message(player, TextCompat.translatable("advplayerdetector.selection.missing"), false);
            return;
        }

        // 取玩家脚部的精确坐标（向下取整到 0.1），支持半格级别的选区
        Vec3 clicked = snap(player.position());

        // 第一次点击：记下 P1，等待 P2
        if (session.pendingP1() == null) {
            SESSIONS.put(playerId, new Session(session.dimension(), session.detectorPos(), clicked));
            PlayerCompat.message(player, TextCompat.translatable("advplayerdetector.selection.p1_set", formatPos(clicked)), false);
            return;
        }

        // 第二次点击：应用选区并自动退出
        Vec3 p1 = session.pendingP1();
        boolean singlePoint = p1.distanceToSqr(clicked) < 1.0e-9;
        // 区域模式下若某个轴没有厚度，盒子体积为 0、玩家永远进不来，因此向外补 1 格
        Vec3 p2 = singlePoint ? clicked : expandZeroExtent(p1, clicked);
        detector.applySelection(p1, p2);
        SESSIONS.remove(playerId);

        if (singlePoint) {
            PlayerCompat.message(player, TextCompat.translatable("advplayerdetector.selection.applied_single", formatPos(p1)), false);
        } else {
            // 展示规范化后的范围（取 min/max），与实际检测范围一致
            PlayerCompat.message(player, TextCompat.translatable("advplayerdetector.selection.applied_region",
                    formatPos(normalize(p1, p2, true)), formatPos(normalize(p1, p2, false))), false);
        }
        return;
    }

    /** 精确到 0.1 并向下取整，保证玩家本人落在以该点为角的盒子内 */
    private static Vec3 snap(Vec3 pos) {
        return new Vec3(snap(pos.x), snap(pos.y), snap(pos.z));
    }

    private static double snap(double value) {
        return Math.floor(value * 10.0) / 10.0;
    }

    /** 给没有厚度的轴补 1 格，避免生成体积为 0 的检测盒 */
    private static Vec3 expandZeroExtent(Vec3 a, Vec3 b) {
        return new Vec3(
                Math.abs(b.x - a.x) < 1.0e-6 ? a.x + 1.0 : b.x,
                Math.abs(b.y - a.y) < 1.0e-6 ? a.y + 1.0 : b.y,
                Math.abs(b.z - a.z) < 1.0e-6 ? a.z + 1.0 : b.z);
    }

    /** 取两点的最小角或最大角，与 {@code getDetectionBox} 的取角方式一致 */
    private static Vec3 normalize(Vec3 a, Vec3 b, boolean min) {
        return new Vec3(
                min ? Math.min(a.x, b.x) : Math.max(a.x, b.x),
                min ? Math.min(a.y, b.y) : Math.max(a.y, b.y),
                min ? Math.min(a.z, b.z) : Math.max(a.z, b.z));
    }

    // ═══════════════════════════════════════════════
    //  提示与状态清理
    // ═══════════════════════════════════════════════

    //? if >=1.21.5 {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        appendWandTooltip(tooltip);
    }
    *///?} else if >=1.20.5 {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        appendWandTooltip(tooltip::add);
    }
    *///?} else {
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag flag) {
        appendWandTooltip(tooltip::add);
    }
    //?}

    private static void appendWandTooltip(java.util.function.Consumer<Component> tooltip) {
        tooltip.accept(TextCompat.translatable("advplayerdetector.selection.wand.tooltip.bind").withStyle(ChatFormatting.GRAY));
        tooltip.accept(TextCompat.translatable("advplayerdetector.selection.wand.tooltip.point").withStyle(ChatFormatting.GRAY));
        tooltip.accept(TextCompat.translatable("advplayerdetector.selection.wand.tooltip.auto").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(TextCompat.translatable("advplayerdetector.selection.wand.tooltip.cancel").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** 玩家断线时清理选区会话，避免残留状态 */
    public static void clearSession(UUID playerId) {
        SESSIONS.remove(playerId);
    }

    /** 服务器停止时清空全部会话，避免静态状态跨服务器实例残留 */
    public static void clearAllSessions() {
        SESSIONS.clear();
    }

    private static Component formatPos(Vec3 pos) {
        return TextCompat.literal(formatCoord(pos.x) + ", " + formatCoord(pos.y) + ", " + formatCoord(pos.z));
    }

    /** 方块坐标（检测器位置）用整数显示 */
    private static Component formatPos(BlockPos pos) {
        return TextCompat.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
    }

    /** 坐标显示：整数不带小数位，否则保留最多 1 位小数 */
    private static String formatCoord(double value) {
        if (value == Math.rint(value) && Math.abs(value) < 1.0e15) {
            return Long.toString((long) value);
        }
        String text = String.format(java.util.Locale.ROOT, "%.1f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    /**
     * 一次选区会话。
     *
     * @param dimension   关联检测器所在的维度
     * @param detectorPos 关联的检测器方块坐标
     * @param pendingP1   已选定的第一个点（精确坐标）；为 null 表示还在等待第一次点击
     */
    private record Session(ResourceKey<Level> dimension, BlockPos detectorPos, @Nullable Vec3 pendingP1) {
    }
}
