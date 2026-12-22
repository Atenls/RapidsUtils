package com.atenls.rapidsutils.client.config;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

final class GhostSettingsScreen extends Screen {
    private final Screen parent;
    private final RapidsConfig config;
    private final float[] values;
    private boolean enabled;

    GhostSettingsScreen(Screen parent, RapidsConfig config) {
        super(Text.literal("跨服玩家不透明度"));
        this.parent = parent;
        this.config = config;
        var s = config.ghostPlayers;
        enabled = s.enabled;
        values = new float[]{s.opacity, s.equipmentOpacity, s.heldItemOpacity, s.nameTagOpacity};
    }

    @Override
    protected void init() {
        int x = width / 2 - 120;
        int y = height / 2 - 66;
        addDrawableChild(ButtonWidget.builder(toggleText(), button -> {
            enabled = !enabled;
            button.setMessage(toggleText());
        }).dimensions(x, y, 240, 20).build());
        String[] names = {"身体及皮肤", "盔甲及披风", "手持物品", "名称"};
        for (int i = 0; i < names.length; i++) {
            int slot = i;
            addDrawableChild(new SliderWidget(x, y + 24 * (i + 1), 240, 20, Text.empty(),
                    (values[i] - 0.05D) / 0.95D) {
                { updateMessage(); }
                @Override protected void updateMessage() {
                    setMessage(Text.literal(names[slot] + "  " + Math.round(5 + value * 95) + "%"));
                }
                @Override protected void applyValue() {
                    values[slot] = Math.round(5 + value * 95) / 100F;
                }
            });
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("保存"), button -> {
            var s = config.ghostPlayers;
            s.enabled = enabled;
            s.opacity = values[0];
            s.equipmentOpacity = values[1];
            s.heldItemOpacity = values[2];
            s.nameTagOpacity = values[3];
            config.save();
            close();
        }).dimensions(x, y + 126, 116, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("取消"), button -> close())
                .dimensions(x + 124, y + 126, 116, 20).build());
    }

    private Text toggleText() {
        return Text.literal("跨服玩家半透明：" + (enabled ? "开" : "关"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 86, -1);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}