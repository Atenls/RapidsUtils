package com.atenls.rapidsutils.client.render;

import com.atenls.rapidsutils.client.RapidsUtilsClient;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Inline key hints. Draw at y + 3 inside a 14-pixel row to align the key face with vanilla text. */
public final class Keycaps {
    public static final int HEIGHT = 14;
    public static final int BASELINE_OFFSET = 3;
    private static final StyleSpriteSource.Font NORMAL = font("keycaps");
    private static final StyleSpriteSource.Font PRESSED = font("keycaps_pressed");

    private Keycaps() {}

    private static StyleSpriteSource.Font font(String name) {
        return new StyleSpriteSource.Font(Identifier.of(RapidsUtilsClient.MOD_ID, name));
    }

    public static Text key(char key, boolean pressed) {
        return Text.literal(String.valueOf(Character.toUpperCase(key))).styled(style -> style
                .withFont(pressed ? PRESSED : NORMAL).withColor(0xFFFFFF).withShadowColor(0)
                .withBold(false).withItalic(false));
    }
}
