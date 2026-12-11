//? if >=1.20 {
package com.advplayerdetector.platform;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * 1.20+ 的 GuiGraphics 渲染实现。
 */
public final class DrawContextGuiRenderer implements GuiRenderer {

    private final GuiGraphics context;

    public DrawContextGuiRenderer(GuiGraphics context) {
        this.context = context;
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int color) {
        context.fill(x1, y1, x2, y2, color);
    }

    @Override
    public void drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        context.drawString(font, text, x, y, color, shadow);
    }

    @Override
    public void drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        context.drawString(font, text, x, y, color, shadow);
    }

    @Override
    public void drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        context.drawString(font, text, x, y, color, shadow);
    }

    @Override
    public void drawCenteredString(Font font, Component text, int x, int y, int color) {
        context.drawCenteredString(font, text, x, y, color);
    }

    @Override
    public void enableScissor(int x1, int y1, int x2, int y2) {
        context.enableScissor(x1, y1, x2, y2);
    }

    @Override
    public void disableScissor() {
        context.disableScissor();
    }
}
//?}
