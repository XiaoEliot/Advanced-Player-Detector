package com.advplayerdetector.screen;

import com.advplayerdetector.CommandEntry;
import com.advplayerdetector.blockentity.PlayerDetectorBlockEntity;
import com.advplayerdetector.network.DetectorNetworkC2S;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 玩家检测器配置界面。
 *
 * <p>
 * 布局模型：
 * <ul>
 * <li>面板尺寸固定，不随指令数量增长，分为「标题栏 / 内容区 / 底部按钮栏」三段；</li>
 * <li>内容区整体上下滚动（鼠标滚轮或拖动右侧滚动条 / 点击轨道），
 * 滚动范围由内容总高度决定，指令可无限添加；</li>
 * <li>所有标签、提示与控件在 {@link #buildContent()} 中沿同一个游标生成，
 * 因此坐标天然一致，不会再出现标签与控件错位；</li>
 * <li>滚动只更新控件的 Y 坐标与可见性，不重建控件，
 * 因此不会丢失输入焦点与正在编辑的文本；</li>
 * <li>底部「保存 / 取消」固定在面板底栏，任何情况下都可见可点击。</li>
 * </ul>
 *
 * <p>
 * 坐标系约定：{@link #fills}、{@link #labels}、{@link #scrollItems} 中保存的
 * X 为「面板相对坐标」，Y 为「内容相对坐标」，绘制时统一经
 * {@link #absX(int)} / {@link #absY(int)} 转换。
 */
public class PlayerDetectorScreen extends HandledScreen<PlayerDetectorScreenHandler> {

    // ═══════════════════════════════════════════════
    // 颜色
    // ═══════════════════════════════════════════════
    private static final int PANEL_BG = 0xC0101010;
    private static final int BAR_BG = 0xD0222222;
    private static final int BORDER_COLOR = 0xFF555555;
    private static final int SEPARATOR_COLOR = 0x60FFFFFF;
    private static final int ROW_LINE_COLOR = 0x18FFFFFF;
    private static final int SECTION_BG = 0xC0333333;
    private static final int LABEL_COLOR = 0xFFAAAAAA;
    private static final int SECTION_COLOR = 0xFFFFFFFF;
    private static final int HINT_COLOR = 0xFF7F8C8D;
    private static final int AXIS_COLOR = 0xFF666666;
    private static final int SCROLL_TRACK = 0x28FFFFFF;
    private static final int SCROLL_THUMB = 0xB0AAAAAA;
    private static final int SUGGESTION_BG = 0xDD111111;
    private static final int SUGGESTION_HOVER = 0xFF555555;

    // ═══════════════════════════════════════════════
    // 尺寸常量
    // ═══════════════════════════════════════════════
    private static final int PANEL_MAX_W = 420;
    private static final int PANEL_MAX_H = 330;
    private static final int PANEL_MIN_H = 110;
    private static final int TITLE_H = 16;
    private static final int FOOTER_H = 26;
    private static final int SECTION_H = 16;
    private static final int CTRL_H = 16;
    private static final int ROW_STEP = 22;
    private static final int CMD_ROW_H = 18;
    private static final int GBtn = 60;
    private static final int CONTENT_INSET = 8;
    private static final int CONTENT_PAD = 4;
    private static final int HINT_LINE_H = 10;
    private static final int SCROLLBAR_W = 4;
    private static final int SCROLL_STEP = 22;
    private static final int ADD_BTN_W = 52;
    private static final int ADD_BTN_H = 14;
    private static final int DELAY_FIELD_W = 28;
    private static final int PULSE_FIELD_W = 40;
    private static final int STRENGTH_FIELD_W = 30;
    private static final int INTERVAL_FIELD_W = 40;
    private static final int COORD_FIELD_W = 58;
    /** 每个指令列表的条数上限，需与服务端 DetectorNetworkC2S 的校验保持一致 */
    private static final int MAX_COMMANDS_PER_LIST = 16;
    /** 单条指令的延迟上限（刻），需与服务端 DetectorNetworkC2S 的校验保持一致 */
    private static final int MAX_DELAY_TICKS = 12000;

    // ═══════════════════════════════════════════════
    // 配置状态
    // ═══════════════════════════════════════════════
    private int detectionMode;
    /** 检测范围坐标，支持小数（区域模式下 P1/P2 即盒子的两个角） */
    private double p1x, p1y, p1z, p2x, p2y, p2z;
    private int interval;
    private int matchMode;
    private int conflictStrategy;
    /** 进入方向过滤：仅当玩家朝该方向进入检测范围时才触发 */
    private int entryDirection;
    private boolean abortOnLeave;
    private boolean fallbackEnabled;
    private boolean executeAsConsole;
    private int redstoneMode;
    private int pulseDuration;
    private int redstoneStrength;
    private final List<CommandEntry> commands = new ArrayList<>();
    private final List<CommandEntry> fallbackCommands = new ArrayList<>();

    // ═══════════════════════════════════════════════
    // 布局与滚动状态
    // ═══════════════════════════════════════════════
    private int panelW, panelH;
    private int vpTop, vpBottom; // 内容视口上下边界（面板相对坐标）
    private int contentTop; // 内容原点 Y（面板相对坐标）
    private int contentHeight; // 内容总高度
    private int scrollOffset;
    private int cursor; // 构建布局时的内容游标
    private boolean draggingScrollbar;

    private final List<Fill> fills = new ArrayList<>();
    private final List<Label> labels = new ArrayList<>();
    private final List<ScrollItem> scrollItems = new ArrayList<>();
    private final List<ClickableWidget> footerWidgets = new ArrayList<>();

    // ── 输入控件 ──
    private TextFieldWidget p1xField, p1yField, p1zField;
    private TextFieldWidget p2xField, p2yField, p2zField;
    private TextFieldWidget intervalField;
    private TextFieldWidget pulseDurationField;
    private TextFieldWidget strengthField;
    private final List<TextFieldWidget> cmdFields = new ArrayList<>();
    private final List<TextFieldWidget> delayFields = new ArrayList<>();
    private final List<TextFieldWidget> fbCmdFields = new ArrayList<>();
    private final List<TextFieldWidget> fbDelayFields = new ArrayList<>();

    // ── 「+添加」后自动滚动到新增行 ──
    /** 待显示行的索引（-1 表示无需显示） */
    private int pendingRevealRow = -1;
    /** 待显示行属于兜底列表 */
    private boolean pendingRevealFallback;
    /** 待显示行的内容 Y，构建布局时解析得到 */
    private int revealTargetY = Integer.MIN_VALUE;

    // ═══════════════════════════════════════════════
    // 命令补全状态
    // ═══════════════════════════════════════════════
    private static final int MAX_SUGGESTION_VISIBLE = 8;
    private static final int SUGGESTION_ROW_H = 14;
    private static final int SUGGESTION_LIST_W = 260;

    /**
     * 当前补全候选。保存 Brigadier 的 {@link Suggestion} 而非纯文本，
     * 以便按服务端给出的 {@code Range} 精确替换，避免误删相邻参数。
     */
    private List<Suggestion> currentSuggestions = Collections.emptyList();
    private int selectedSuggestionIndex = -1;
    private int suggestionScrollOffset = 0;
    private TextFieldWidget suggestionTarget = null;
    /** Brigadier 的索引基于「补全请求所用字符串」，需减去该偏移才能映射到输入框文本 */
    private int suggestionRangeOffset;
    /** 补全请求代次：rebuild / 清空后递增，用于丢弃在途的过期回包 */
    private int suggestionGeneration;

    private final PlayerDetectorScreenHandler handler;

    public PlayerDetectorScreen(PlayerDetectorScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.handler = handler;
        loadConfig(handler.getConfigData());
    }

    // ═══════════════════════════════════════════════
    // 生命周期
    // ═══════════════════════════════════════════════

    @Override
    protected void init() {
        super.init();
        clearChildren();
        // clearChildren() 不会清空 AbstractParentElement.focused，必须显式清除，
        // 否则重建后 getFocused() 仍指向已被丢弃的旧控件，键盘输入会被静默丢弃
        setFocused(null);

        fills.clear();
        labels.clear();
        scrollItems.clear();
        footerWidgets.clear();
        cmdFields.clear();
        delayFields.clear();
        fbCmdFields.clear();
        fbDelayFields.clear();

        computeGeometry();
        buildFooter();
        buildContent();
        applyScroll();
    }

    /** 结构性变更（增删 / 排序指令、切换模式）后重建控件 */
    private void rebuild() {
        clearSuggestions();
        init();
    }

    @Override
    public void resize(MinecraftClient client, int width, int height) {
        // resize 会用模型重建全部控件：先提交当前输入，避免刚输入的内容被旧值覆盖
        commitWidgets();
        // 旧输入框即将被移除，清掉补全状态，避免列表继续绑定到已失效的控件
        clearSuggestions();
        super.resize(client, width, height);
    }

    private void computeGeometry() {
        int availH = this.height - 12;
        panelW = Math.min(this.width - 16, PANEL_MAX_W);
        panelH = MathHelper.clamp(availH, Math.min(PANEL_MIN_H, availH), PANEL_MAX_H);

        this.backgroundWidth = panelW;
        this.backgroundHeight = panelH;
        this.x = (this.width - panelW) / 2;
        this.y = Math.max(2, (this.height - panelH) / 2);

        vpTop = TITLE_H + 1;
        vpBottom = panelH - FOOTER_H;
        contentTop = vpTop + CONTENT_PAD;
    }

    private int left() {
        return CONTENT_INSET;
    }

    private int right() {
        return panelW - CONTENT_INSET;
    }

    /** 面板相对 X → 屏幕绝对 X */
    private int absX(int panelX) {
        return this.x + panelX;
    }

    /** 内容相对 Y → 屏幕绝对 Y */
    private int absY(int contentY) {
        return this.y + contentTop + contentY - scrollOffset;
    }

    private int viewportH() {
        return Math.max(1, vpBottom - vpTop);
    }

    /** 内容底部刚好对齐视口底部时的滚动量 */
    private int maxScroll() {
        return Math.max(0, contentTop + contentHeight - vpBottom);
    }

    // ═══════════════════════════════════════════════
    // 内容构建
    // ═══════════════════════════════════════════════

    private void buildContent() {
        cursor = 0;

        buildDetectionSection();
        buildMatchSection();
        buildCommandBlock(Text.translatable("advplayerdetector.gui.commands"), commands, false);
        buildInterruptSection();
        buildExecuteSection();

        contentHeight = cursor + CONTENT_PAD;
    }

    // ── 检测设置 ──
    private void buildDetectionSection() {
        addSectionHeader(Text.translatable("advplayerdetector.gui.detection_settings"));
        addHint("advplayerdetector.gui.detection_settings.hint");

        int rowY = cursor;
        addLabel(Text.translatable("advplayerdetector.gui.mode"), left(), rowY + 4, LABEL_COLOR);
        ButtonWidget modeBtn = ButtonWidget.builder(getDetectionModeText(), btn -> {
            commitWidgets();
            detectionMode = (detectionMode + 1) % 2;
            rebuild();
        }).dimensions(absX(left() + 34), absY(rowY), GBtn, CTRL_H).build();
        addScrolling(tip(modeBtn, "advplayerdetector.gui.mode.tip"), rowY);

        int intervalX = right() - INTERVAL_FIELD_W;
        addLabelRight(Text.translatable("advplayerdetector.gui.interval"), intervalX - 4, rowY + 4, LABEL_COLOR);

        intervalField = new TextFieldWidget(textRenderer, absX(intervalX), absY(rowY),
                INTERVAL_FIELD_W, CTRL_H, Text.literal(""));
        intervalField.setMaxLength(6);
        intervalField.setText(String.valueOf(interval));
        addScrolling(tip(intervalField, "advplayerdetector.gui.interval.tip"), rowY);
        cursor += ROW_STEP;

        // P1 必填；P2 仅在「区域」模式下出现
        addCoordRow(Text.translatable("advplayerdetector.gui.p1"), true);
        if (detectionMode == 1) {
            addCoordRow(Text.translatable("advplayerdetector.gui.p2"), false);
        } else {
            p2xField = null;
            p2yField = null;
            p2zField = null;
        }
        cursor += 2;
    }

    /** 生成一行「P1/P2 标签 + X/Y/Z 轴标题 + 三个坐标输入框」 */
    private void addCoordRow(Text label, boolean primary) {
        int headerY = cursor;
        int fieldY = cursor + HINT_LINE_H;
        int x0 = left() + 22;

        addLabel(label, left(), fieldY + 4, LABEL_COLOR);
        addLabel(Text.literal("X"), x0 + 2, headerY, AXIS_COLOR);
        addLabel(Text.literal("Y"), x0 + COORD_FIELD_W + 6, headerY, AXIS_COLOR);
        addLabel(Text.literal("Z"), x0 + (COORD_FIELD_W + 4) * 2 + 2, headerY, AXIS_COLOR);

        TextFieldWidget fx = createCoordField(x0, fieldY, primary ? p1x : p2x);
        TextFieldWidget fy = createCoordField(x0 + COORD_FIELD_W + 4, fieldY, primary ? p1y : p2y);
        TextFieldWidget fz = createCoordField(x0 + (COORD_FIELD_W + 4) * 2, fieldY, primary ? p1z : p2z);
        String tipKey = primary ? "advplayerdetector.gui.coord.p1.tip" : "advplayerdetector.gui.coord.p2.tip";
        addScrolling(tip(fx, tipKey), fieldY);
        addScrolling(tip(fy, tipKey), fieldY);
        addScrolling(tip(fz, tipKey), fieldY);

        if (primary) {
            p1xField = fx;
            p1yField = fy;
            p1zField = fz;
        } else {
            p2xField = fx;
            p2yField = fy;
            p2zField = fz;
        }
        cursor = fieldY + CTRL_H + 4;
    }

    // ── 匹配与冲突 ──
    private void buildMatchSection() {
        addSeparator();
        cursor += 6;

        int rowY = cursor;
        addLabel(Text.translatable("advplayerdetector.gui.match"), left(), rowY + 4, LABEL_COLOR);
        ButtonWidget matchBtn = ButtonWidget.builder(getMatchModeText(), btn -> {
            matchMode = (matchMode + 1) % 3;
            btn.setMessage(getMatchModeText());
        }).dimensions(absX(left() + 34), absY(rowY), GBtn, CTRL_H).build();
        addScrolling(tip(matchBtn, "advplayerdetector.gui.match.tip"), rowY);

        int conflictX = right() - GBtn;
        addLabelRight(Text.translatable("advplayerdetector.gui.conflict"), conflictX - 4, rowY + 4, LABEL_COLOR);
        ButtonWidget conflictBtn = ButtonWidget.builder(getConflictText(), btn -> {
            conflictStrategy = (conflictStrategy + 1) % 3;
            btn.setMessage(getConflictText());
        }).dimensions(absX(conflictX), absY(rowY), GBtn, CTRL_H).build();
        addScrolling(tip(conflictBtn, "advplayerdetector.gui.conflict.tip"), rowY);

        cursor += ROW_STEP;

        // 进入方向：仅当玩家朝该方向进入检测范围时才触发
        int dirY = cursor;
        addLabel(Text.translatable("advplayerdetector.gui.entry_direction"), left(), dirY + 4, LABEL_COLOR);
        ButtonWidget dirBtn = ButtonWidget.builder(getEntryDirectionText(), btn -> {
            entryDirection = (entryDirection + 1) % PlayerDetectorBlockEntity.DIRECTION_COUNT;
            btn.setMessage(getEntryDirectionText());
        }).dimensions(absX(left() + 52), absY(dirY), 76, CTRL_H).build();
        addScrolling(tip(dirBtn, "advplayerdetector.gui.entry_direction.tip"), dirY);
        cursor += ROW_STEP;

        addHint("advplayerdetector.gui.match.hint");
        addHint("advplayerdetector.gui.entry_direction.hint");
        cursor += 2;
    }

    /**
     * 构建一个指令列表区块：节标题 + 「+添加」按钮 + 若干指令行 + 说明。
     *
     * @param title    区块标题
     * @param entries  数据源
     * @param fallback 是否为兜底指令列表
     */
    private void buildCommandBlock(Text title, List<CommandEntry> entries, boolean fallback) {
        addSeparator();
        cursor += 6;
        addSectionHeader(title);

        int addY = cursor - SECTION_H - 6 + 1;
        boolean canAdd = entries.size() < MAX_COMMANDS_PER_LIST;
        ButtonWidget addBtn = ButtonWidget.builder(Text.translatable("advplayerdetector.gui.add"), btn -> {
            if (entries.size() >= MAX_COMMANDS_PER_LIST) {
                return;
            }
            commitWidgets();
            entries.add(new CommandEntry("", 20));
            pendingRevealRow = entries.size() - 1;
            pendingRevealFallback = fallback;
            rebuild();
        }).dimensions(absX(right() - ADD_BTN_W), absY(addY), ADD_BTN_W, ADD_BTN_H).build();
        addBtn.active = canAdd;
        addScrolling(tip(addBtn, canAdd ? "advplayerdetector.gui.add.tip" : "advplayerdetector.gui.add.limit"), addY);

        // 条数计数放在节标题行，让条数上限对用户可见
        String counter = entries.size() + " / " + MAX_COMMANDS_PER_LIST;
        addLabelRight(Text.literal(counter), right() - ADD_BTN_W - 6, addY + 4, LABEL_COLOR);

        addHint(fallback ? "advplayerdetector.gui.fallback_cmds.hint" : "advplayerdetector.gui.commands.hint");

        for (int i = 0; i < entries.size(); i++) {
            if (i == pendingRevealRow && fallback == pendingRevealFallback) {
                revealTargetY = cursor;
                pendingRevealRow = -1;
            }
            buildCommandRow(i, entries.get(i), cursor, fallback, entries);
            cursor += CMD_ROW_H;
        }

        cursor += 4;
    }

    /** 构建单条指令行：序号 | 指令输入框 | %P | 延迟 | s→t | ▲ | ▼ | ✕ */
    private void buildCommandRow(int index, CommandEntry entry, int rowY, boolean fallback,
            List<CommandEntry> list) {
        List<TextFieldWidget> cmdList = fallback ? fbCmdFields : cmdFields;
        List<TextFieldWidget> delayList = fallback ? fbDelayFields : delayFields;

        addLabel(Text.literal(String.valueOf(index + 1)), left(), rowY + 4, LABEL_COLOR);

        int delX = right() - 16;
        int downX = delX - 18;
        int upX = downX - 14;
        int s2tX = upX - 24;
        int delayX = s2tX - (DELAY_FIELD_W + 2);
        int pX = delayX - 20;
        int cmdX = left() + 22;
        int cmdW = Math.max(48, pX - 4 - cmdX);

        TextFieldWidget cmdField = new TextFieldWidget(textRenderer, absX(cmdX), absY(rowY),
                cmdW, CTRL_H, Text.translatable("advplayerdetector.gui.cmd_hint"));
        cmdField.setMaxLength(1024);
        cmdField.setText(entry.command());
        cmdField.setPlaceholder(Text.translatable("advplayerdetector.gui.cmd_hint"));
        cmdField.setChangedListener(s -> clearSuggestions());
        addScrolling(tip(cmdField, "advplayerdetector.gui.cmd.tip"), rowY);
        cmdList.add(cmdField);

        final TextFieldWidget targetField = cmdField;
        ButtonWidget pBtn = ButtonWidget.builder(Text.literal("%P"), btn -> {
            String current = targetField.getText();
            int pos = MathHelper.clamp(targetField.getCursor(), 0, current.length());
            targetField.setText(current.substring(0, pos) + "%player%" + current.substring(pos));
            targetField.setCursor(Math.min(pos + 8, targetField.getText().length()), false);
        }).dimensions(absX(pX), absY(rowY), 18, CTRL_H).build();
        addScrolling(tip(pBtn, "advplayerdetector.gui.player_placeholder.tip"), rowY);

        TextFieldWidget delayField = new TextFieldWidget(textRenderer, absX(delayX), absY(rowY),
                DELAY_FIELD_W, CTRL_H, Text.translatable("advplayerdetector.gui.delay_hint"));
        delayField.setMaxLength(6);
        delayField.setText(String.valueOf(entry.delayTicks()));
        delayField.setPlaceholder(Text.translatable("advplayerdetector.gui.delay_hint"));
        addScrolling(tip(delayField, "advplayerdetector.gui.delay.tip"), rowY);
        delayList.add(delayField);

        final TextFieldWidget delayTarget = delayField;
        ButtonWidget s2tBtn = ButtonWidget.builder(Text.literal("s\u2192t"), btn -> {
            Integer seconds = parseIntOrNull(delayTarget.getText());
            if (seconds != null) {
                // 与服务端校验保持一致：延迟按刻计，范围 0-12000，避免超长数值被输入框截断
                long ticks = Math.max(0L, seconds) * 20L;
                delayTarget.setText(String.valueOf(Math.min(ticks, MAX_DELAY_TICKS)));
            }
        }).dimensions(absX(s2tX), absY(rowY), 22, CTRL_H).build();
        addScrolling(tip(s2tBtn, "advplayerdetector.gui.seconds.tip"), rowY);

        if (index > 0) {
            ButtonWidget upBtn = ButtonWidget.builder(Text.literal("\u25B2"), btn -> {
                commitWidgets();
                swap(list, index, index - 1);
                scrollOffset = Math.max(0, scrollOffset - CMD_ROW_H);
                rebuild();
            }).dimensions(absX(upX), absY(rowY), 14, CTRL_H).build();
            addScrolling(tip(upBtn, "advplayerdetector.gui.move_up.tip"), rowY);
        }
        if (index < list.size() - 1) {
            ButtonWidget downBtn = ButtonWidget.builder(Text.literal("\u25BC"), btn -> {
                commitWidgets();
                swap(list, index, index + 1);
                scrollOffset = Math.min(maxScroll(), scrollOffset + CMD_ROW_H);
                rebuild();
            }).dimensions(absX(downX), absY(rowY), 14, CTRL_H).build();
            addScrolling(tip(downBtn, "advplayerdetector.gui.move_down.tip"), rowY);
        }

        ButtonWidget delBtn = ButtonWidget.builder(Text.literal("\u2715"), btn -> {
            commitWidgets();
            if (index < list.size()) {
                list.remove(index);
            }
            rebuild();
        }).dimensions(absX(delX), absY(rowY), 16, CTRL_H).build();
        addScrolling(tip(delBtn, "advplayerdetector.gui.remove.tip"), rowY);

        fills.add(new Fill(CONTENT_INSET, rowY + CMD_ROW_H - 1, panelW - CONTENT_INSET * 2, 1, ROW_LINE_COLOR));
    }

    private static void swap(List<CommandEntry> list, int a, int b) {
        if (a < 0 || b < 0 || a >= list.size() || b >= list.size()) {
            return;
        }
        CommandEntry temp = list.get(a);
        list.set(a, list.get(b));
        list.set(b, temp);
    }

    // ── 中断与兜底 ──
    private void buildInterruptSection() {
        addSeparator();
        cursor += 6;

        int rowY = cursor;
        addLabel(Text.translatable("advplayerdetector.gui.abort"), left(), rowY + 4, LABEL_COLOR);
        ButtonWidget abortBtn = ButtonWidget.builder(onOffText(abortOnLeave), btn -> {
            abortOnLeave = !abortOnLeave;
            btn.setMessage(onOffText(abortOnLeave));
        }).dimensions(absX(left() + 52), absY(rowY), 35, CTRL_H).build();
        addScrolling(tip(abortBtn, "advplayerdetector.gui.abort.tip"), rowY);

        int fallbackX = right() - 75;
        addLabelRight(Text.translatable("advplayerdetector.gui.fallback"), fallbackX - 4, rowY + 4, LABEL_COLOR);
        ButtonWidget fallbackBtn = ButtonWidget.builder(onOffText(fallbackEnabled), btn -> {
            commitWidgets();
            fallbackEnabled = !fallbackEnabled;
            rebuild();
        }).dimensions(absX(fallbackX), absY(rowY), 35, CTRL_H).build();
        addScrolling(tip(fallbackBtn, "advplayerdetector.gui.fallback.tip"), rowY);

        cursor += ROW_STEP;

        if (fallbackEnabled) {
            buildCommandBlock(Text.translatable("advplayerdetector.gui.fallback_cmds"), fallbackCommands, true);
        }
        cursor += 2;
    }

    // ── 执行与红石 ──
    private void buildExecuteSection() {
        addSeparator();
        cursor += 6;
        addSectionHeader(Text.translatable("advplayerdetector.gui.execute_section"));
        addHint("advplayerdetector.gui.execute.hint");

        int rowY = cursor;
        addLabel(Text.translatable("advplayerdetector.gui.execute"), left(), rowY + 4, LABEL_COLOR);
        ButtonWidget execBtn = ButtonWidget.builder(getExecuteText(), btn -> {
            executeAsConsole = !executeAsConsole;
            btn.setMessage(getExecuteText());
        }).dimensions(absX(left() + 52), absY(rowY), GBtn, CTRL_H).build();
        addScrolling(tip(execBtn, "advplayerdetector.gui.execute.tip"), rowY);

        int redstoneX = right() - GBtn;
        addLabelRight(Text.translatable("advplayerdetector.gui.redstone"), redstoneX - 4, rowY + 4, LABEL_COLOR);
        ButtonWidget redstoneBtn = ButtonWidget.builder(getRedstoneModeText(), btn -> {
            commitWidgets();
            redstoneMode = (redstoneMode + 1) % 2;
            rebuild();
        }).dimensions(absX(redstoneX), absY(rowY), GBtn, CTRL_H).build();
        addScrolling(tip(redstoneBtn, "advplayerdetector.gui.redstone.tip"), rowY);
        cursor += ROW_STEP;

        int row2Y = cursor;
        if (redstoneMode == 1) {
            int pulseX = left() + 22;
            pulseDurationField = new TextFieldWidget(textRenderer, absX(pulseX), absY(row2Y),
                    PULSE_FIELD_W, CTRL_H, Text.literal(""));
            pulseDurationField.setMaxLength(5);
            pulseDurationField.setText(String.valueOf(pulseDuration));
            addScrolling(tip(pulseDurationField, "advplayerdetector.gui.pulse_duration.tip"), row2Y);
            // 标签放在输入框右侧，避免与其重叠
            addLabel(Text.translatable("advplayerdetector.gui.pulse_duration"),
                    pulseX + PULSE_FIELD_W + 6, row2Y + 4, LABEL_COLOR);
        } else {
            pulseDurationField = null;
        }

        int strengthX = right() - STRENGTH_FIELD_W;
        addLabelRight(Text.translatable("advplayerdetector.gui.strength"), strengthX - 4, row2Y + 4, LABEL_COLOR);
        strengthField = new TextFieldWidget(textRenderer, absX(strengthX), absY(row2Y),
                STRENGTH_FIELD_W, CTRL_H, Text.literal(""));
        strengthField.setMaxLength(2);
        strengthField.setText(String.valueOf(redstoneStrength));
        addScrolling(tip(strengthField, "advplayerdetector.gui.strength.tip"), row2Y);
        cursor += ROW_STEP;
    }

    // ── 底部固定按钮栏 ──
    private void buildFooter() {
        int btnW = 76;
        int gap = 8;
        int startX = (panelW - (btnW * 2 + gap)) / 2;
        int btnY = panelH - FOOTER_H + 4;

        ButtonWidget saveBtn = ButtonWidget.builder(Text.translatable("advplayerdetector.gui.save"), btn -> {
            // 保存时空白坐标框按占位符语义视为 0
            commitWidgets(true);
            sendConfigToServer();
            close();
        }).dimensions(absX(startX), this.y + btnY, btnW, 18).build();
        addFooter(saveBtn);

        ButtonWidget cancelBtn = ButtonWidget.builder(Text.translatable("advplayerdetector.gui.cancel"),
                btn -> close()).dimensions(absX(startX + btnW + gap), this.y + btnY, btnW, 18).build();
        addFooter(cancelBtn);
    }

    private void addFooter(ClickableWidget widget) {
        addDrawableChild(widget);
        footerWidgets.add(widget);
    }

    // ═══════════════════════════════════════════════
    // 构建辅助
    // ═══════════════════════════════════════════════

    private <T extends ClickableWidget> T addScrolling(T widget, int contentY) {
        addDrawableChild(widget);
        scrollItems.add(new ScrollItem(widget, contentY));
        return widget;
    }

    /** 为控件附加悬停提示 */
    private <T extends ClickableWidget> T tip(T widget, String key) {
        widget.setTooltip(Tooltip.of(Text.translatable(key)));
        return widget;
    }

    private void addSectionHeader(Text title) {
        fills.add(new Fill(CONTENT_INSET - 4, cursor, panelW - (CONTENT_INSET - 4) * 2, SECTION_H, SECTION_BG));
        labels.add(new Label(title.asOrderedText(), left() + 2, cursor + 4, SECTION_COLOR));
        cursor += SECTION_H + 6;
    }

    private void addSeparator() {
        fills.add(new Fill(CONTENT_INSET - 4, cursor, panelW - (CONTENT_INSET - 4) * 2, 1, SEPARATOR_COLOR));
    }

    /** 添加一段自动换行的灰色说明文字，并推进游标 */
    private void addHint(String key) {
        Text text = Text.translatable(key);
        int maxWidth = panelW - CONTENT_INSET * 2 - 6;
        for (OrderedText line : textRenderer.wrapLines(text, maxWidth)) {
            labels.add(new Label(line, left(), cursor, HINT_COLOR));
            cursor += HINT_LINE_H;
        }
        cursor += 2;
    }

    private void addLabel(Text text, int x, int y, int color) {
        labels.add(new Label(text.asOrderedText(), x, y, color));
    }

    private void addLabelRight(Text text, int rightX, int y, int color) {
        labels.add(new Label(text.asOrderedText(), rightX - textRenderer.getWidth(text), y, color));
    }

    private TextFieldWidget createCoordField(int x, int contentY, double value) {
        TextFieldWidget field = new TextFieldWidget(textRenderer, absX(x), absY(contentY),
                COORD_FIELD_W, CTRL_H, Text.translatable("advplayerdetector.gui.coord_hint"));
        // 容纳 -30000000.000 这类合法极值（13 字符）
        field.setMaxLength(13);
        // 值为 0 时留空，由占位符提示默认值，避免每次打开都要先删掉预填的 0
        field.setText(value == 0 ? "" : formatCoord(value));
        field.setPlaceholder(Text.translatable("advplayerdetector.gui.coord_hint"));
        return field;
    }

    // ═══════════════════════════════════════════════
    // 滚动
    // ═══════════════════════════════════════════════

    private void applyScroll() {
        // 「+添加」后把新增行滚动到可见范围
        if (revealTargetY != Integer.MIN_VALUE) {
            int desired = contentTop + revealTargetY + CMD_ROW_H + CONTENT_PAD - vpBottom;
            if (desired > scrollOffset) {
                scrollOffset = desired;
            }
            revealTargetY = Integer.MIN_VALUE;
        }
        scrollOffset = MathHelper.clamp(scrollOffset, 0, maxScroll());

        for (ScrollItem item : scrollItems) {
            ClickableWidget widget = item.widget();
            int panelY = contentTop + item.contentY() - scrollOffset;
            widget.setY(absY(item.contentY()));

            boolean onScreen = panelY + widget.getHeight() > vpTop && panelY < vpBottom;
            widget.visible = onScreen;

            if (!onScreen) {
                if (widget.isFocused()) {
                    widget.setFocused(false);
                    setFocused(null);
                }
                if (widget == suggestionTarget) {
                    clearSuggestions();
                }
            }
        }
    }

    /**
     * 把输入框文本同步回模型；无法解析时保留原值，避免输入中途被覆盖。
     * 空坐标框在此视为「未填写」而保留原值，只有保存时才按占位符语义当作 0。
     */
    private void commitWidgets() {
        commitWidgets(false);
    }

    /** @param emptyCoordAsZero 仅保存时传 true：空坐标框视为 0 */
    private void commitWidgets(boolean emptyCoordAsZero) {
        Integer value;
        Double coord;

        if ((coord = parseCoordOrNull(p1xField, emptyCoordAsZero)) != null) p1x = clampCoordXZ(coord);
        if ((coord = parseCoordOrNull(p1yField, emptyCoordAsZero)) != null) p1y = clampCoordY(coord);
        if ((coord = parseCoordOrNull(p1zField, emptyCoordAsZero)) != null) p1z = clampCoordXZ(coord);
        if ((coord = parseCoordOrNull(p2xField, emptyCoordAsZero)) != null) p2x = clampCoordXZ(coord);
        if ((coord = parseCoordOrNull(p2yField, emptyCoordAsZero)) != null) p2y = clampCoordY(coord);
        if ((coord = parseCoordOrNull(p2zField, emptyCoordAsZero)) != null) p2z = clampCoordXZ(coord);
        if ((value = parseIntOrNull(intervalField)) != null) interval = Math.max(1, value);
        if ((value = parseIntOrNull(pulseDurationField)) != null) pulseDuration = Math.max(1, value);
        if ((value = parseIntOrNull(strengthField)) != null) redstoneStrength = MathHelper.clamp(value, 1, 15);

        for (int i = 0; i < cmdFields.size() && i < commands.size(); i++) {
            commands.set(i, new CommandEntry(cmdFields.get(i).getText(),
                    delayOrKeep(parseIntOrNull(delayFields.get(i)), commands.get(i).delayTicks())));
        }
        for (int i = 0; i < fbCmdFields.size() && i < fallbackCommands.size(); i++) {
            fallbackCommands.set(i, new CommandEntry(fbCmdFields.get(i).getText(),
                    delayOrKeep(parseIntOrNull(fbDelayFields.get(i)), fallbackCommands.get(i).delayTicks())));
        }
    }

    private static int delayOrKeep(Integer parsed, int fallback) {
        return parsed == null ? fallback : Math.max(0, parsed);
    }

    private static Integer parseIntOrNull(TextFieldWidget field) {
        return field == null ? null : parseIntOrNull(field.getText());
    }

    /**
     * 解析坐标输入框：支持小数，输入非法时返回 null 以保留原值。
     *
     * @param emptyAsZero 空框是否视为 0（保存时按占位符语义为 true，
     *                    其余交互为 false，避免把正在清空重填的框静默改成 0）
     */
    private static Double parseCoordOrNull(TextFieldWidget field, boolean emptyAsZero) {
        if (field == null) {
            return null;
        }
        String text = field.getText().trim();
        if (text.isEmpty()) {
            return emptyAsZero ? 0.0 : null;
        }
        try {
            double parsed = Double.parseDouble(text);
            return Double.isFinite(parsed) ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 水平坐标收敛到世界边界，与服务端校验保持一致 */
    private static double clampCoordXZ(double value) {
        return Math.max(-30000000.0, Math.min(30000000.0, value));
    }

    /** Y 坐标收敛到世界高度范围，与服务端校验保持一致 */
    private static double clampCoordY(double value) {
        return Math.max(-64.0, Math.min(320.0, value));
    }

    /** 坐标显示：整数不带小数位，小数最多保留 3 位且去掉末尾多余的 0 */
    private static String formatCoord(double value) {
        if (value == Math.rint(value) && Math.abs(value) < 1.0e15) {
            return Long.toString((long) value);
        }
        String text = String.format(java.util.Locale.ROOT, "%.3f", value);
        text = text.replaceAll("0+$", "");
        return text.endsWith(".") ? text.substring(0, text.length() - 1) : text;
    }

    private static Integer parseIntOrNull(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void loadConfig(NbtCompound nbt) {
        detectionMode = nbt.getInt("DetectionMode");
        // getDouble 兼容旧的 INT 标签，因此无需区分存档格式
        p1x = nbt.getDouble("P1X");
        p1y = nbt.getDouble("P1Y");
        p1z = nbt.getDouble("P1Z");
        p2x = nbt.getDouble("P2X");
        p2y = nbt.getDouble("P2Y");
        p2z = nbt.getDouble("P2Z");
        interval = nbt.getInt("DetectionInterval");
        matchMode = nbt.getInt("MatchMode");
        conflictStrategy = nbt.getInt("ConflictStrategy");
        entryDirection = Math.max(0,
                Math.min(PlayerDetectorBlockEntity.DIRECTION_COUNT - 1, nbt.getInt("EntryDirection")));
        abortOnLeave = nbt.getBoolean("AbortOnLeave");
        fallbackEnabled = nbt.getBoolean("FallbackEnabled");
        executeAsConsole = nbt.getBoolean("ExecuteAsConsole");
        redstoneMode = nbt.getInt("RedstoneMode");
        pulseDuration = nbt.getInt("PulseDuration");
        redstoneStrength = nbt.getInt("RedstoneStrength");
        commands.clear();
        commands.addAll(CommandEntry.readList(nbt, "Commands"));
        fallbackCommands.clear();
        fallbackCommands.addAll(CommandEntry.readList(nbt, "FallbackCommands"));
    }

    // ═══════════════════════════════════════════════
    // 渲染
    // ═══════════════════════════════════════════════

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = this.x;
        int y = this.y;

        context.fill(x, y, x + panelW, y + panelH, PANEL_BG);

        context.fill(x, y, x + panelW, y + 1, BORDER_COLOR);
        context.fill(x, y + panelH - 1, x + panelW, y + panelH, BORDER_COLOR);
        context.fill(x, y, x + 1, y + panelH, BORDER_COLOR);
        context.fill(x + panelW - 1, y, x + panelW, y + panelH, BORDER_COLOR);

        context.fill(x + 1, y + 1, x + panelW - 1, y + TITLE_H, BAR_BG);
        context.fill(x + 1, y + vpBottom, x + panelW - 1, y + panelH - 1, BAR_BG);
        context.drawText(textRenderer, Text.translatable("container.advplayerdetector.player_detector"),
                x + 8, y + 4, 0xFFFFFF, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // 背景 + 暗化（不裁剪、不滚动）
        renderBackground(context, mouseX, mouseY, delta);

        // ── 内容区：裁剪到视口，随滚动偏移 ──
        context.enableScissor(this.x, this.y + vpTop, this.x + panelW, this.y + vpBottom);

        for (Fill fill : fills) {
            int fy = absY(fill.y());
            context.fill(absX(fill.x()), fy, absX(fill.x() + fill.w()), fy + fill.h(), fill.color());
        }
        for (Label label : labels) {
            context.drawText(textRenderer, label.text(), absX(label.x()), absY(label.y()), label.color(), false);
        }
        // 鼠标不在视口内时传一个越界坐标，避免被裁剪的控件误触发悬停与提示
        int contentMouseY = inViewport(mouseY) ? mouseY : -100000;
        for (Element element : this.children()) {
            if (element instanceof ClickableWidget widget && !footerWidgets.contains(widget) && widget.visible) {
                widget.render(context, mouseX, contentMouseY, delta);
            }
        }

        context.disableScissor();

        // ── 滚动条（绘制在内容之上）──
        drawScrollbar(context);

        // ── 底部固定按钮 ──
        for (ClickableWidget widget : footerWidgets) {
            widget.render(context, mouseX, mouseY, delta);
        }

        renderSuggestions(context, mouseX, mouseY);
    }

    /** 滚动条滑块高度：按「可见比例」缩放，并保证最小可抓取高度 */
    private int thumbHeight(int trackH) {
        int scrollable = viewportH() + maxScroll();
        return MathHelper.clamp(trackH * viewportH() / Math.max(1, scrollable),
                Math.min(16, trackH), trackH);
    }

    private void drawScrollbar(DrawContext context) {
        int max = maxScroll();
        if (max <= 0) {
            return;
        }
        int trackX = this.x + panelW - SCROLLBAR_W - 2;
        int trackTop = this.y + vpTop;
        int trackH = viewportH();

        context.fill(trackX, trackTop, trackX + SCROLLBAR_W, trackTop + trackH, SCROLL_TRACK);
        int thumbH = thumbHeight(trackH);
        int thumbY = trackTop + (trackH - thumbH) * scrollOffset / max;
        context.fill(trackX, thumbY, trackX + SCROLLBAR_W, thumbY + thumbH, SCROLL_THUMB);
    }

    // ═══════════════════════════════════════════════
    // 命令补全建议列表
    // ═══════════════════════════════════════════════

    /** 建议列表位置由目标输入框实时推导，滚动时自动跟随 */
    private Rect suggestionRect() {
        if (currentSuggestions.isEmpty() || suggestionTarget == null || !suggestionTarget.visible) {
            return null;
        }
        int visibleRows = Math.min(currentSuggestions.size(), MAX_SUGGESTION_VISIBLE);
        int listH = visibleRows * SUGGESTION_ROW_H + 4;
        int listX = MathHelper.clamp(suggestionTarget.getX(), 2, Math.max(2, this.width - SUGGESTION_LIST_W - 2));
        int listY = suggestionTarget.getY() + suggestionTarget.getHeight() + 1;
        if (listY + listH > this.height) {
            listY = Math.max(2, suggestionTarget.getY() - listH - 1);
        }
        return new Rect(listX, listY, SUGGESTION_LIST_W, listH);
    }

    private void renderSuggestions(DrawContext context, int mouseX, int mouseY) {
        Rect rect = suggestionRect();
        if (rect == null) {
            return;
        }

        context.fill(rect.x(), rect.y(), rect.x() + rect.w(), rect.y() + rect.h(), SUGGESTION_BG);
        context.fill(rect.x(), rect.y(), rect.x() + rect.w(), rect.y() + 1, BORDER_COLOR);
        context.fill(rect.x(), rect.y(), rect.x() + 1, rect.y() + rect.h(), BORDER_COLOR);
        context.fill(rect.x() + rect.w() - 1, rect.y(), rect.x() + rect.w(), rect.y() + rect.h(), BORDER_COLOR);
        context.fill(rect.x(), rect.y() + rect.h() - 1, rect.x() + rect.w(), rect.y() + rect.h(), BORDER_COLOR);

        int visibleRows = Math.min(currentSuggestions.size(), MAX_SUGGESTION_VISIBLE);
        for (int i = 0; i < visibleRows; i++) {
            int index = suggestionScrollOffset + i;
            if (index >= currentSuggestions.size()) {
                break;
            }
            int rowY = rect.y() + 2 + i * SUGGESTION_ROW_H;
            boolean hovered = mouseX >= rect.x() && mouseX <= rect.x() + rect.w()
                    && mouseY >= rowY && mouseY < rowY + SUGGESTION_ROW_H;

            if (hovered || index == selectedSuggestionIndex) {
                context.fill(rect.x() + 1, rowY, rect.x() + rect.w() - 1, rowY + SUGGESTION_ROW_H, SUGGESTION_HOVER);
            }

            String text = currentSuggestions.get(index).getText();
            if (text.length() > 42) {
                text = text.substring(0, 41) + "\u2026";
            }
            context.drawText(textRenderer, text, rect.x() + 4, rowY + 3, 0xFFCCCCCC, false);
        }

        if (currentSuggestions.size() > visibleRows) {
            String indicator = (suggestionScrollOffset + 1) + "-"
                    + Math.min(suggestionScrollOffset + visibleRows, currentSuggestions.size())
                    + "/" + currentSuggestions.size();
            context.drawText(textRenderer, indicator, rect.x() + 4, rect.y() + rect.h() - 10, 0xFF888888, false);
        }
    }

    private void clearSuggestions() {
        suggestionGeneration++;
        currentSuggestions = Collections.emptyList();
        selectedSuggestionIndex = -1;
        suggestionScrollOffset = 0;
        suggestionTarget = null;
        suggestionRangeOffset = 0;
    }

    private void ensureSuggestionVisible() {
        if (selectedSuggestionIndex < suggestionScrollOffset) {
            suggestionScrollOffset = selectedSuggestionIndex;
        } else if (selectedSuggestionIndex >= suggestionScrollOffset + MAX_SUGGESTION_VISIBLE) {
            suggestionScrollOffset = selectedSuggestionIndex - MAX_SUGGESTION_VISIBLE + 1;
        }
        int maxOffset = Math.max(0, currentSuggestions.size() - MAX_SUGGESTION_VISIBLE);
        suggestionScrollOffset = MathHelper.clamp(suggestionScrollOffset, 0, maxOffset);
    }

    // ═══════════════════════════════════════════════
    // 输入处理
    // ═══════════════════════════════════════════════

    private boolean inViewport(double mouseY) {
        return mouseY >= this.y + vpTop && mouseY < this.y + vpBottom;
    }

    private boolean onScrollbar(double mouseX, double mouseY) {
        if (maxScroll() <= 0 || !inViewport(mouseY)) {
            return false;
        }
        int trackX = this.x + panelW - SCROLLBAR_W - 2;
        return mouseX >= trackX - 3 && mouseX <= trackX + SCROLLBAR_W + 3;
    }

    private void scrollToMouse(double mouseY) {
        int trackTop = this.y + vpTop;
        int trackH = viewportH();
        int thumbH = thumbHeight(trackH);
        double ratio = (mouseY - trackTop - thumbH / 2.0) / Math.max(1, trackH - thumbH);
        scrollOffset = MathHelper.clamp((int) Math.round(ratio * maxScroll()), 0, maxScroll());
        applyScroll();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // 1) 命令补全列表优先
        Rect rect = suggestionRect();
        if (rect != null && mouseX >= rect.x() && mouseX <= rect.x() + rect.w()
                && mouseY >= rect.y() && mouseY < rect.y() + rect.h()) {
            // 行号需剔除列表上下各 2px 内边距，避免命中未渲染的候选
            int clickedRow = (int) ((mouseY - rect.y() - 2) / SUGGESTION_ROW_H);
            int visibleRows = Math.min(currentSuggestions.size(), MAX_SUGGESTION_VISIBLE);
            int index = suggestionScrollOffset + clickedRow;
            if (mouseY >= rect.y() + 2 && clickedRow >= 0 && clickedRow < visibleRows
                    && index >= 0 && index < currentSuggestions.size()) {
                applySuggestion(index);
            } else {
                clearSuggestions();
            }
            return true;
        }

        // 2) 滚动条轨道点击 / 拖动
        if (button == 0 && onScrollbar(mouseX, mouseY)) {
            draggingScrollbar = true;
            scrollToMouse(mouseY);
            return true;
        }

        // 3) 点击其他任何位置都应关闭补全列表，否则列表会滞留
        if (rect != null) {
            clearSuggestions();
        }

        // 4) 标题栏与底部栏：只响应固定按钮，避免命中视口外的滚动控件
        if (mouseY < this.y + vpTop || mouseY >= this.y + vpBottom) {
            for (ClickableWidget widget : footerWidgets) {
                if (widget.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
            }
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingScrollbar) {
            scrollToMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingScrollbar) {
            draggingScrollbar = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        // 命令补全列表滚动优先
        Rect rect = suggestionRect();
        if (rect != null && mouseX >= rect.x() && mouseX <= rect.x() + rect.w()
                && mouseY >= rect.y() && mouseY < rect.y() + rect.h()) {
            int maxOffset = Math.max(0, currentSuggestions.size() - MAX_SUGGESTION_VISIBLE);
            suggestionScrollOffset = MathHelper.clamp(
                    suggestionScrollOffset - (int) Math.signum(verticalAmount), 0, maxOffset);
            return true;
        }

        if (maxScroll() > 0 && mouseX >= this.x && mouseX <= this.x + panelW && inViewport(mouseY)) {
            scrollOffset = MathHelper.clamp(
                    scrollOffset - (int) Math.signum(verticalAmount) * SCROLL_STEP, 0, maxScroll());
            applyScroll();
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    // ═══════════════════════════════════════════════
    // 按键处理 - Tab 命令补全
    // ═══════════════════════════════════════════════

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!currentSuggestions.isEmpty() && suggestionTarget != null) {
            int size = currentSuggestions.size();
            if (keyCode == 264) { // ↓
                selectedSuggestionIndex = (selectedSuggestionIndex + 1) % size;
                ensureSuggestionVisible();
                return true;
            }
            if (keyCode == 265) { // ↑
                selectedSuggestionIndex = (selectedSuggestionIndex - 1 + size) % size;
                ensureSuggestionVisible();
                return true;
            }
            if (keyCode == 257 || keyCode == 335) { // Enter
                if (selectedSuggestionIndex >= 0) {
                    applySuggestion(selectedSuggestionIndex);
                }
                return true;
            }
            if (keyCode == 258) { // Tab 循环
                selectedSuggestionIndex = (selectedSuggestionIndex + 1) % size;
                ensureSuggestionVisible();
                return true;
            }
            if (keyCode == 256) { // Escape
                clearSuggestions();
                return true;
            }
            clearSuggestions();
        }

        TextFieldWidget focused = findFocusedCommandField();
        if (focused != null) {
            if (focused.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            if (keyCode == 258) { // Tab → 触发补全
                requestCommandSuggestions(focused);
                return true;
            }
            if (this.client != null && this.client.options.inventoryKey.matchesKey(keyCode, scanCode)) {
                return true;
            }
            if (keyCode == 256) {
                close();
                return true;
            }
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private TextFieldWidget findFocusedCommandField() {
        for (TextFieldWidget field : cmdFields) {
            if (field.isFocused()) {
                return field;
            }
        }
        for (TextFieldWidget field : fbCmdFields) {
            if (field.isFocused()) {
                return field;
            }
        }
        return null;
    }

    private void requestCommandSuggestions(TextFieldWidget field) {
        String text = field.getText();
        if (text.isEmpty()) {
            return;
        }
        if (this.client == null || this.client.player == null || !this.client.player.hasPermissionLevel(2)) {
            return;
        }

        String commandText = text.startsWith("/") ? text : "/" + text;
        StringReader reader = new StringReader(commandText);
        if (reader.canRead() && reader.peek() == '/') {
            reader.skip();
        }
        // Brigadier 的 Range 以 commandText 为坐标系；若我们补过 "/"，映射回输入框时需减 1
        int rangeOffset = text.startsWith("/") ? 0 : 1;
        int cursorPos = field.getCursor() + rangeOffset;
        // parse 是从 "/" 之后（下标 1）开始的；光标落在 "/" 之前时 Brigadier 会抛
        // IllegalStateException("Can't find node before cursor")，原版同样在此拦截
        if (cursorPos < 1) {
            return;
        }
        int generation = suggestionGeneration;

        CompletableFuture<Suggestions> future = this.client.player.networkHandler
                .getCommandDispatcher()
                .getCompletionSuggestions(
                        this.client.player.networkHandler.getCommandDispatcher().parse(
                                reader, this.client.player.getCommandSource()),
                        cursorPos);
        future.thenAccept(s -> {
            if (s.getList().isEmpty()) {
                return;
            }
            // 保留 Suggestion 对象本身，applySuggestion 需要它的 Range 才能精确替换
            List<Suggestion> suggestions = new ArrayList<>(s.getList());
            if (this.client != null) {
                this.client.execute(() -> {
                    // 期间发生过 rebuild / 清空，或焦点已移走，丢弃过期回包，
                    // 避免把候选列表绑定到已被移除或已失焦的输入框
                    if (generation != suggestionGeneration || !field.isFocused()) {
                        return;
                    }
                    this.currentSuggestions = suggestions;
                    this.selectedSuggestionIndex = 0;
                    this.suggestionScrollOffset = 0;
                    this.suggestionTarget = field;
                    this.suggestionRangeOffset = rangeOffset;
                });
            }
        });
    }

    private void applySuggestion(int index) {
        if (suggestionTarget == null || index < 0 || index >= currentSuggestions.size()) {
            return;
        }
        // 必须先存成局部变量：setText() 会触发输入框的 changedListener（clearSuggestions），
        // 从而把 suggestionTarget 置为 null，之后再解引用就会 NPE
        TextFieldWidget target = suggestionTarget;
        Suggestion suggestion = currentSuggestions.get(index);
        String current = target.getText();

        // 使用 Brigadier 给出的替换范围，而不是自己按空格回退去找词首。
        // 自作主张的「词首到光标」替换会在补全新参数时把上一个参数一并删掉
        // （例如 setblock ~ ~ ~ stone 后再补全 destroy，会把 stone 删掉）。
        int start = MathHelper.clamp(suggestion.getRange().getStart() - suggestionRangeOffset, 0, current.length());
        int end = MathHelper.clamp(suggestion.getRange().getEnd() - suggestionRangeOffset, 0, current.length());
        if (end < start) {
            end = start;
        }

        String suggestionText = suggestion.getText();
        String newText = current.substring(0, start) + suggestionText + current.substring(end);
        target.setText(newText);
        // setText 可能按 maxLength 截断，光标需按实际文本长度收尾
        target.setCursor(Math.min(start + suggestionText.length(), target.getText().length()), false);
        clearSuggestions();
    }

    // ═══════════════════════════════════════════════
    // 发送配置到服务端
    // ═══════════════════════════════════════════════

    private void sendConfigToServer() {
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("DetectionMode", detectionMode);
        nbt.putDouble("P1X", p1x);
        nbt.putDouble("P1Y", p1y);
        nbt.putDouble("P1Z", p1z);
        nbt.putDouble("P2X", p2x);
        nbt.putDouble("P2Y", p2y);
        nbt.putDouble("P2Z", p2z);
        // 标记坐标已是「精确边界」格式，服务端据此跳过旧存档迁移
        nbt.putBoolean("CoordsExact", true);
        nbt.putInt("DetectionInterval", Math.max(1, interval));
        nbt.putInt("MatchMode", matchMode);
        nbt.putInt("EntryDirection", entryDirection);
        CommandEntry.writeList(nbt, "Commands", commands);
        nbt.putBoolean("AbortOnLeave", abortOnLeave);
        nbt.putBoolean("FallbackEnabled", fallbackEnabled);
        CommandEntry.writeList(nbt, "FallbackCommands", fallbackCommands);
        nbt.putInt("ConflictStrategy", conflictStrategy);
        nbt.putBoolean("ExecuteAsConsole", executeAsConsole);
        nbt.putInt("RedstoneMode", redstoneMode);
        nbt.putInt("PulseDuration", Math.max(1, pulseDuration));
        nbt.putInt("RedstoneStrength", MathHelper.clamp(redstoneStrength, 1, 15));

        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBlockPos(handler.getBlockPos());
        buf.writeNbt(nbt);
        ClientPlayNetworking.send(DetectorNetworkC2S.CONFIG_SYNC_PACKET, buf);
    }

    // ═══════════════════════════════════════════════
    // 模式文本
    // ═══════════════════════════════════════════════

    private Text getDetectionModeText() {
        return Text.translatable(
                detectionMode == 0 ? "advplayerdetector.gui.mode.single" : "advplayerdetector.gui.mode.aabb");
    }

    private Text getMatchModeText() {
        return switch (matchMode) {
            case 0 -> Text.translatable("advplayerdetector.gui.match.nearest");
            case 1 -> Text.translatable("advplayerdetector.gui.match.all");
            case 2 -> Text.translatable("advplayerdetector.gui.match.first_come");
            default -> Text.translatable("advplayerdetector.gui.match.nearest");
        };
    }

    private Text getEntryDirectionText() {
        return switch (entryDirection) {
            case PlayerDetectorBlockEntity.DIRECTION_EAST -> Text.translatable("advplayerdetector.gui.dir.east");
            case PlayerDetectorBlockEntity.DIRECTION_WEST -> Text.translatable("advplayerdetector.gui.dir.west");
            case PlayerDetectorBlockEntity.DIRECTION_SOUTH -> Text.translatable("advplayerdetector.gui.dir.south");
            case PlayerDetectorBlockEntity.DIRECTION_NORTH -> Text.translatable("advplayerdetector.gui.dir.north");
            case PlayerDetectorBlockEntity.DIRECTION_UP -> Text.translatable("advplayerdetector.gui.dir.up");
            case PlayerDetectorBlockEntity.DIRECTION_DOWN -> Text.translatable("advplayerdetector.gui.dir.down");
            default -> Text.translatable("advplayerdetector.gui.dir.any");
        };
    }

    private Text getConflictText() {
        return switch (conflictStrategy) {
            case 0 -> Text.translatable("advplayerdetector.gui.conflict.reset");
            case 1 -> Text.translatable("advplayerdetector.gui.conflict.parallel");
            case 2 -> Text.translatable("advplayerdetector.gui.conflict.ignore");
            default -> Text.translatable("advplayerdetector.gui.conflict.ignore");
        };
    }

    private Text getExecuteText() {
        return Text.translatable(
                executeAsConsole ? "advplayerdetector.gui.execute.console" : "advplayerdetector.gui.execute.player");
    }

    private Text getRedstoneModeText() {
        return Text.translatable(redstoneMode == 0 ? "advplayerdetector.gui.redstone.continuous"
                : "advplayerdetector.gui.redstone.pulse");
    }

    private Text onOffText(boolean value) {
        return Text.literal(value ? "ON" : "OFF");
    }

    // ═══════════════════════════════════════════════
    // 布局数据
    // ═══════════════════════════════════════════════

    private record Fill(int x, int y, int w, int h, int color) {
    }

    private record Label(OrderedText text, int x, int y, int color) {
    }

    private record Rect(int x, int y, int w, int h) {
    }

    private record ScrollItem(ClickableWidget widget, int contentY) {
    }
}
