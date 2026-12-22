package com.atenls.rapidsutils.client.render;

import com.atenls.rapidsutils.client.config.RapidsConfig.HotbarStyle;
import com.atenls.rapidsutils.util.VitalsLabel;
import net.minecraft.client.gui.DrawContext;

import java.math.BigDecimal;

public final class HotbarRenderer {
    private static final int DARK = 0xFF101720;
    private static final int STEEL = 0xFF8095A2;
    private static final int LIGHT = 0xFFC9D9DC;
    private static final int GOLD = 0xFFFFDA80;
    private static final int AMBER = 0xFFD18C35;
    private static final VitalsLabel LEVEL = new VitalsLabel(true);

    private HotbarRenderer() {}

    // Keep the vanilla three-pixel item inset and 20-pixel slot pitch.
    public static void panel(DrawContext c, int x, int y, int slots) {
        int right = x + slots * 20 + 2;
        c.fill(x + 1, y + 1, right - 1, y + 21, 0xCD101820);
        c.fill(x + 2, y + 1, right - 2, y + 2, 0x8054697B);
        c.fill(x + 1, y + 20, right - 1, y + 21, DARK);
        for (int i = 1; i < slots; i++) {
            int edge = x + i * 20;
            c.fill(edge, y + 2, edge + 1, y + 20, 0xD4080D12);
            c.fill(edge + 1, y + 3, edge + 2, y + 19, 0x536C879C);
        }
        frame(c, x, y, right, y + 22, STEEL, 0xFF425360);
    }

    private static void frame(DrawContext c, int x, int y, int right, int bottom, int top, int shade) {
        c.fill(x + 2, y, right - 2, y + 1, top);
        c.fill(x + 2, bottom - 1, right - 2, bottom, shade);
        for (int side = 0; side < 2; side++) {
            int edge = side == 0 ? x : right - 1;
            int corner = side == 0 ? x + 1 : right - 2;
            c.fill(edge, y + 2, edge + 1, bottom - 2, top);
            c.fill(corner, y + 1, corner + 1, y + 2, top);
            c.fill(corner, bottom - 2, corner + 1, bottom - 1, shade);
        }
    }

    public static void selection(DrawContext c, int x, int y) {
        c.fill(x + 1, y + 1, x + 21, y + 21, 0x3DEFA43C);
        frame(c, x, y, x + 22, y + 22, GOLD, AMBER);
        c.fill(x + 2, y + 1, x + 20, y + 2, AMBER);
        c.fill(x + 9, y - 1, x + 13, y + 1, GOLD);
        c.fill(x + 10, y - 2, x + 12, y + 2, 0xFFFFF4CC);
    }

    public static void experience(DrawContext c, HotbarStyle style, float progress) {
        int center = c.getScaledWindowWidth() / 2;
        int bottom = c.getScaledWindowHeight();
        float ratio = Math.clamp(progress, 0F, 1F);
        if (style == HotbarStyle.B) {
            track(c, center - 89, bottom - 2, 178, ratio, false, true);
        } else if (style == HotbarStyle.C) {
            track(c, center - 91, bottom - 28, 80, ratio, false, false);
            track(c, center + 11, bottom - 28, 80, ratio, true, false);
            for (int i = 0; i < 5; i++) {
                c.fill(center - 12 + i, bottom - 31 + i, center + 12 - i, bottom - 30 + i, AMBER);
                c.fill(center - 11 + i, bottom - 31 + i, center + 11 - i, bottom - 30 + i, DARK);
            }
            c.fill(center - 7, bottom - 26, center + 7, bottom - 25, GOLD);
            c.fill(center - 2, bottom - 29, center + 2, bottom - 27, GOLD);
            c.fill(center - 1, bottom - 30, center + 1, bottom - 27, 0xFFFFF4CC);
        } else {
            track(c, center - 91, bottom - 28, 182, ratio, false, false);
        }
    }

    private static void track(DrawContext c, int x, int y, int width, float ratio, boolean reverse, boolean inset) {
        int right = x + width;
        if (!inset) {
            c.fill(x, y, right, y + 4, DARK);
            c.fill(x, y, x + 1, y + 4, LIGHT);
            c.fill(right - 1, y, right, y + 4, LIGHT);
            x++;
            right--;
            y++;
        }
        c.fill(x, y, right, y + 2, 0xFF394551);
        int fill = Math.round((right - x) * ratio);
        if (fill == 0) return;
        if (reverse) x = right - fill;
        else right = x + fill;
        c.fill(x, y, right, y + 1, GOLD);
        c.fill(x, y + 1, right, y + 2, AMBER);
    }

    public static void level(DrawContext c, HotbarStyle style, int level) {
        int center = c.getScaledWindowWidth() / 2;
        int y = c.getScaledWindowHeight() - 41;
        boolean crest = style == HotbarStyle.C;
        int half = crest || level >= 1000 ? 16 : 13;
        c.fill(center - half + 1, y + 1, center + half - 1, y + 10, DARK);
        frame(c, center - half, y, center + half, y + 11, crest ? GOLD : STEEL, crest ? AMBER : STEEL);
        VitalsTextRenderer.drawPixels(c, LEVEL, BigDecimal.valueOf(level), center - half, y,
                half * 2, 11, false);
    }
}
