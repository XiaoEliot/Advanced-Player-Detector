package com.advplayerdetector.platform;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * 26.4 的 GuiGraphicsExtractor 渲染实现。
 */
public final class DrawContextGuiRenderer implements GuiRenderer {

    private final GuiGraphicsExtractor extractor;

    public DrawContextGuiRenderer(GuiGraphicsExtractor extractor) {
        this.extractor = extractor;
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int color) {
        extractor.fill(x1, y1, x2, y2, color);
    }

    @Override
    public void drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        extractor.text(font, text, x, y, color, shadow);
    }

    @Override
    public void drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        extractor.text(font, text, x, y, color, shadow);
    }

    @Override
    public void drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        extractor.text(font, text, x, y, color, shadow);
    }

    @Override
    public void drawCenteredString(Font font, Component text, int x, int y, int color) {
        extractor.centeredText(font, text, x, y, color);
    }

    @Override
    public void enableScissor(int x1, int y1, int x2, int y2) {
        extractor.enableScissor(x1, y1, x2, y2);
    }

    @Override
    public void disableScissor() {
        extractor.disableScissor();
    }
}
