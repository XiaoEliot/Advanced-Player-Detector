package com.advplayerdetector.item;

import com.advplayerdetector.blockentity.PlayerDetectorBlockEntity;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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

    public SelectionWandItem(Settings settings) {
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
     * {@link com.advplayerdetector.block.PlayerDetectorBlock#onUse} 中直接调用本方法，
     * 本类的 {@link #useOnBlock} 仅作为潜行右键等绕过 {@code onUse} 场景的补充。
     *
     * @return 是否成功关联
     */
    public static boolean bind(PlayerEntity player, World world, BlockPos detectorPos) {
        if (world.isClient()) {
            return true;
        }
        if (!player.hasPermissionLevel(2)) {
            player.sendMessage(Text.translatable("advplayerdetector.gui.no_permission"), true);
            return false;
        }
        SESSIONS.put(player.getUuid(), new Session(world.getRegistryKey(), detectorPos, null));
        player.sendMessage(Text.translatable("advplayerdetector.selection.bound", formatPos(detectorPos)), false);
        return true;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos detectorPos = context.getBlockPos();

        // 不是检测器就交回原版处理
        if (!(world.getBlockEntity(detectorPos) instanceof PlayerDetectorBlockEntity)) {
            return ActionResult.PASS;
        }

        PlayerEntity player = context.getPlayer();
        if (player == null) {
            return ActionResult.PASS;
        }
        if (world.isClient()) {
            // 客户端仅做预测，真正逻辑在服务端执行
            return ActionResult.SUCCESS;
        }
        return bind(player, world, detectorPos) ? ActionResult.CONSUME : ActionResult.FAIL;
    }

    // ═══════════════════════════════════════════════
    //  右键空气：依次设定 P1 / P2
    // ═══════════════════════════════════════════════

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (world.isClient()) {
            return TypedActionResult.success(stack);
        }

        // 选区过程中可能被撤销 OP，应用范围前重新校验，避免借旧会话越权修改检测器
        if (!player.hasPermissionLevel(2)) {
            SESSIONS.remove(player.getUuid());
            player.sendMessage(Text.translatable("advplayerdetector.gui.no_permission"), true);
            return TypedActionResult.success(stack);
        }

        UUID playerId = player.getUuid();
        Session session = SESSIONS.get(playerId);
        if (session == null) {
            player.sendMessage(Text.translatable("advplayerdetector.selection.no_session"), true);
            return TypedActionResult.success(stack);
        }

        // 潜行右键 = 放弃本次选区（安全出口，避免只能靠完成或断线退出）
        if (player.isSneaking()) {
            SESSIONS.remove(playerId);
            player.sendMessage(Text.translatable("advplayerdetector.selection.cancelled"), false);
            return TypedActionResult.success(stack);
        }

        if (!world.getRegistryKey().equals(session.dimension())) {
            player.sendMessage(Text.translatable("advplayerdetector.selection.wrong_dimension"), true);
            return TypedActionResult.success(stack);
        }

        // 先判断区块是否已加载，避免仅为校验而同步加载 / 生成区块
        if (world instanceof ServerWorld serverWorld
                && !serverWorld.getChunkManager().isChunkLoaded(
                        session.detectorPos().getX() >> 4, session.detectorPos().getZ() >> 4)) {
            player.sendMessage(Text.translatable("advplayerdetector.selection.chunk_unloaded"), true);
            return TypedActionResult.success(stack);
        }

        if (!(world.getBlockEntity(session.detectorPos()) instanceof PlayerDetectorBlockEntity detector)) {
            SESSIONS.remove(playerId);
            player.sendMessage(Text.translatable("advplayerdetector.selection.missing"), false);
            return TypedActionResult.success(stack);
        }

        // 取玩家脚部的精确坐标（向下取整到 0.1），支持半格级别的选区
        Vec3d clicked = snap(player.getPos());

        // 第一次点击：记下 P1，等待 P2
        if (session.pendingP1() == null) {
            SESSIONS.put(playerId, new Session(session.dimension(), session.detectorPos(), clicked));
            player.sendMessage(Text.translatable("advplayerdetector.selection.p1_set", formatPos(clicked)), false);
            return TypedActionResult.success(stack);
        }

        // 第二次点击：应用选区并自动退出
        Vec3d p1 = session.pendingP1();
        boolean singlePoint = p1.squaredDistanceTo(clicked) < 1.0e-9;
        // 区域模式下若某个轴没有厚度，盒子体积为 0、玩家永远进不来，因此向外补 1 格
        Vec3d p2 = singlePoint ? clicked : expandZeroExtent(p1, clicked);
        detector.applySelection(p1, p2);
        SESSIONS.remove(playerId);

        if (singlePoint) {
            player.sendMessage(Text.translatable("advplayerdetector.selection.applied_single", formatPos(p1)), false);
        } else {
            // 展示规范化后的范围（取 min/max），与实际检测范围一致
            player.sendMessage(Text.translatable("advplayerdetector.selection.applied_region",
                    formatPos(normalize(p1, p2, true)), formatPos(normalize(p1, p2, false))), false);
        }
        return TypedActionResult.success(stack);
    }

    /** 精确到 0.1 并向下取整，保证玩家本人落在以该点为角的盒子内 */
    private static Vec3d snap(Vec3d pos) {
        return new Vec3d(snap(pos.x), snap(pos.y), snap(pos.z));
    }

    private static double snap(double value) {
        return Math.floor(value * 10.0) / 10.0;
    }

    /** 给没有厚度的轴补 1 格，避免生成体积为 0 的检测盒 */
    private static Vec3d expandZeroExtent(Vec3d a, Vec3d b) {
        return new Vec3d(
                Math.abs(b.x - a.x) < 1.0e-6 ? a.x + 1.0 : b.x,
                Math.abs(b.y - a.y) < 1.0e-6 ? a.y + 1.0 : b.y,
                Math.abs(b.z - a.z) < 1.0e-6 ? a.z + 1.0 : b.z);
    }

    /** 取两点的最小角或最大角，与 {@code getDetectionBox} 的取角方式一致 */
    private static Vec3d normalize(Vec3d a, Vec3d b, boolean min) {
        return new Vec3d(
                min ? Math.min(a.x, b.x) : Math.max(a.x, b.x),
                min ? Math.min(a.y, b.y) : Math.max(a.y, b.y),
                min ? Math.min(a.z, b.z) : Math.max(a.z, b.z));
    }

    // ═══════════════════════════════════════════════
    //  提示与状态清理
    // ═══════════════════════════════════════════════

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.translatable("advplayerdetector.selection.wand.tooltip.bind").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("advplayerdetector.selection.wand.tooltip.point").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("advplayerdetector.selection.wand.tooltip.auto").formatted(Formatting.DARK_GRAY));
        tooltip.add(Text.translatable("advplayerdetector.selection.wand.tooltip.cancel").formatted(Formatting.DARK_GRAY));
    }

    /** 玩家断线时清理选区会话，避免残留状态 */
    public static void clearSession(UUID playerId) {
        SESSIONS.remove(playerId);
    }

    /** 服务器停止时清空全部会话，避免静态状态跨服务器实例残留 */
    public static void clearAllSessions() {
        SESSIONS.clear();
    }

    private static Text formatPos(Vec3d pos) {
        return Text.literal(formatCoord(pos.x) + ", " + formatCoord(pos.y) + ", " + formatCoord(pos.z));
    }

    /** 方块坐标（检测器位置）用整数显示 */
    private static Text formatPos(BlockPos pos) {
        return Text.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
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
    private record Session(RegistryKey<World> dimension, BlockPos detectorPos, @Nullable Vec3d pendingP1) {
    }
}
