package com.advplayerdetector.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

// 1.19 的 PoseStack + GuiComponent 渲染实现。
public final class MatrixStackGuiRenderer implements GuiRenderer {

    private final PoseStack pose;

    public MatrixStackGuiRenderer(PoseStack pose) {
        this.pose = pose;
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int color) {
        GuiComponent.fill(pose, x1, y1, x2, y2, color);
    }

    @Override
    public void drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        if (shadow) {
            font.drawShadow(pose, text, x, y, color);
        } else {
            font.draw(pose, text, x, y, color);
        }
    }

    @Override
    public void drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        if (shadow) {
            font.drawShadow(pose, text, x, y, color);
        } else {
            font.draw(pose, text, x, y, color);
        }
    }

    @Override
    public void drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        if (shadow) {
            font.drawShadow(pose, text, x, y, color);
        } else {
            font.draw(pose, text, x, y, color);
        }
    }

    @Override
    public void drawCenteredString(Font font, Component text, int x, int y, int color) {
        font.drawShadow(pose, text, x - font.width(text) / 2, y, color);
    }

    @Override
    public void enableScissor(int x1, int y1, int x2, int y2) {
        com.mojang.blaze3d.systems.RenderSystem.enableScissor(x1, y1, x2, y2);
    }

    @Override
    public void disableScissor() {
        com.mojang.blaze3d.systems.RenderSystem.disableScissor();
    }
}
