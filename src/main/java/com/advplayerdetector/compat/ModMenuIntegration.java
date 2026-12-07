package com.advplayerdetector.compat;

import com.advplayerdetector.AdvPlayerDetectorMod;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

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
            super(Text.translatable("container.advplayerdetector.player_detector"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            // 返回按钮
            addDrawableChild(ButtonWidget.builder(Text.literal("Done"), btn -> {
                client.setScreen(parent);
            }).dimensions(width / 2 - 50, height - 30, 100, 20).build());
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            renderBackground(context, mouseX, mouseY, delta);
            super.render(context, mouseX, mouseY, delta);

            // 标题
            context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 15, 0xFFFFFF);

            // 说明文字
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.literal("Advanced Player Detector v1.0.0"),
                    width / 2, 40, 0xAAAAAA);

            context.drawCenteredTextWithShadow(textRenderer,
                    Text.translatable("advplayerdetector.modmenu.info"),
                    width / 2, 60, 0x888888);
        }
    }
}
