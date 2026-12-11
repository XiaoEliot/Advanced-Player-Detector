package com.advplayerdetector.compat;

//? if <26.4 {
import com.advplayerdetector.AdvPlayerDetectorMod;
import com.advplayerdetector.platform.GuiRenderer;
import com.advplayerdetector.platform.GuiWidgets;
import com.advplayerdetector.platform.TextCompat;
//? if >=1.20 {
import com.advplayerdetector.platform.DrawContextGuiRenderer;
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import com.advplayerdetector.platform.MatrixStackGuiRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
*///?}
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Mod Menu 集成 - 提供全局设置入口。
 * 当前为占位实现，未来可添加全局默认配置。
 */
public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new GlobalSettingsScreen(parent);
    }

    /**
     * 全局设置界面（占位）
     */
    private static class GlobalSettingsScreen extends Screen {
        private final Screen parent;

        public GlobalSettingsScreen(Screen parent) {
            super(TextCompat.translatable("container.advplayerdetector.player_detector"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            // 返回按钮
            addRenderableWidget(GuiWidgets.button(width / 2 - 50, height - 30, 100, 20,
                    TextCompat.literal("Done"), btn -> minecraft.setScreen(parent)));
        }

        //? if >=1.20 {
        @Override
        public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
            //? if >=1.20.2 {
            renderBackground(context, mouseX, mouseY, delta);
            //?} else {
            /*renderBackground(context);
            *///?}
            super.render(context, mouseX, mouseY, delta);
            renderText(new DrawContextGuiRenderer(context));
        }
        //?} else {
        /*@Override
        public void render(PoseStack pose, int mouseX, int mouseY, float delta) {
            renderBackground(pose);
            super.render(pose, mouseX, mouseY, delta);
            renderText(new MatrixStackGuiRenderer(pose));
        }
        *///?}

        private void renderText(GuiRenderer renderer) {
            // 标题
            renderer.drawCenteredString(font, title, width / 2, 15, 0xFFFFFF);

            // 说明文字
            renderer.drawCenteredString(font,
                    TextCompat.literal("Advanced Player Detector v1.0.0"),
                    width / 2, 40, 0xAAAAAA);

            renderer.drawCenteredString(font,
                    TextCompat.translatable("advplayerdetector.modmenu.info"),
                    width / 2, 60, 0x888888);
        }
    }
}
//?}
