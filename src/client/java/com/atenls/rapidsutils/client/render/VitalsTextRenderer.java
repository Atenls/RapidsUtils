package com.atenls.rapidsutils.client.render;

import com.atenls.rapidsutils.util.RoundingUtil;
import com.atenls.rapidsutils.util.VitalsFontMetrics;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

final class VitalsTextRenderer {
    private static final Identifier PIXELS = Identifier.of("rapidsutils", "textures/font/vitals_pixel.png");
    private static final String GLYPHS = "0123456789.-KMBE";
    private static final int CELL_SIZE = 9;
    private static final Identifier[] ATLASES = new Identifier[17];
    static {
        for (int i = 1; i <= 16; i++) {
            if (i <= 8 || i == 16) {
                ATLASES[i] = Identifier.of("rapidsutils", "textures/font/vitals_" + i + "x.png");
            }
        }
    }

    private VitalsTextRenderer() {}

    static void drawIcon(DrawContext context, int x, int y, boolean health) {
        drawSprite(context, health ? 16 : 17, 0, x, y, CELL_SIZE);
    }

    static void drawPixels(DrawContext context, BigDecimal value, int x, int y, int width, int height, boolean health) {
        String text = RoundingUtil.longFormat(value);
        // Protocol values can exceed the billion suffix by hundreds of digits.
        int length = pixelWidth(text);
        for (int precision = 3; length > width && precision > 0; precision--) {
            BigDecimal rounded = value.round(new MathContext(precision, RoundingMode.HALF_UP));
            int exponent = rounded.precision() - rounded.scale() - 1;
            text = rounded.movePointLeft(exponent).stripTrailingZeros().toPlainString() + "E" + exponent;
            length = pixelWidth(text);
        }
        int cursor = x + (width - length) / 2;
        int top = y + (height - CELL_SIZE) / 2;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int advance = pixelAdvance(c);
            drawSprite(context, GLYPHS.indexOf(c), health ? 0 : CELL_SIZE, cursor, top, advance + 1);
            cursor += advance;
        }
    }

    private static int pixelWidth(String text) {
        int width = 1; // Adjacent glyphs share an outline pixel.
        for (int i = 0; i < text.length(); i++) {
            width += pixelAdvance(text.charAt(i));
        }
        return width;
    }

    private static int pixelAdvance(char c) {
        return switch (c) {
            case '.' -> 3;
            case 'K', 'B', 'E' -> 5;
            default -> 6;
        };
    }

    private static void drawSprite(DrawContext context, int slot, int row, int x, int y, int width) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, PIXELS, x, y, slot * CELL_SIZE, row,
                width, CELL_SIZE, 18 * CELL_SIZE, 2 * CELL_SIZE);
    }

    static void drawSmooth(DrawContext context, String text, int x, int y, int width, int height, int color) {
        double guiScale = MinecraftClient.getInstance().getWindow().getScaleFactor();
        int density = VitalsFontMetrics.density(guiScale);
        int cell = VitalsFontMetrics.CELL;
        float cursor = x + (width - VitalsFontMetrics.width(text)) / 2.0F;
        float top = y + (height - VitalsFontMetrics.CAP_HEIGHT) / 2.0F;
        var matrices = context.getMatrices();
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            int slot = VitalsFontMetrics.glyphIndex(character);
            if (character != ' ') {
                matrices.pushMatrix();
                try {
                    // Snap origins to physical pixels, not whole GUI pixels.
                    matrices.translate((float) (Math.round(cursor * guiScale) / guiScale) - VitalsFontMetrics.PADDING,
                            (float) (Math.round(top * guiScale) / guiScale) - VitalsFontMetrics.PADDING);
                    context.drawTexture(RenderPipelines.GUI_TEXTURED, ATLASES[density], 0, 0,
                            slot % 16 * cell * density, slot / 16 * cell * density,
                            cell, cell, cell * density, cell * density,
                            16 * cell * density, 6 * cell * density, color);
                } finally {
                    matrices.popMatrix();
                }
            }
            cursor += VitalsFontMetrics.advance(character);
        }
    }
}
