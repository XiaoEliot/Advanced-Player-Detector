package com.advplayerdetector.platform;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * GUI 渲染原语抽象：隔离 1.18/1.19 的 PoseStack 与 1.20+ 的 GuiGraphics。
 */
public interface GuiRenderer {

    void fill(int x1, int y1, int x2, int y2, int color);

    void drawString(Font font, Component text, int x, int y, int color, boolean shadow);

    void drawString(Font font, String text, int x, int y, int color, boolean shadow);

    void drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow);

    void drawCenteredString(Font font, Component text, int x, int y, int color);

    void enableScissor(int x1, int y1, int x2, int y2);

    void disableScissor();
}
