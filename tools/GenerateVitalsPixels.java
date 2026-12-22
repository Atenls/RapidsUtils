import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Run with java tools/GenerateVitalsPixels.java from the repository root. */
public class GenerateVitalsPixels {
    // Five-bit rows. Units sit on the same baseline as the digits.
    private static final int[][] GLYPHS = {
            {14, 17, 17, 17, 17, 17, 14}, // 0
            {4, 12, 4, 4, 4, 4, 14},
            {14, 17, 1, 2, 4, 8, 31},
            {30, 1, 1, 14, 1, 1, 30},
            {2, 6, 10, 18, 31, 2, 2},
            {31, 16, 16, 30, 1, 1, 30},
            {6, 8, 16, 30, 17, 17, 14},
            {31, 1, 2, 4, 8, 8, 8},
            {14, 17, 17, 14, 17, 17, 14},
            {14, 17, 17, 15, 1, 2, 12},
            {24}, // .
            {0, 0, 0, 31, 0, 0, 0}, // -
            {18, 20, 24, 20, 18}, // K
            {17, 27, 21, 17, 17}, // M
            {28, 18, 28, 18, 28}, // B
            {30, 16, 28, 16, 30}  // E
    };

    public static void main(String[] args) throws Exception {
        BufferedImage atlas = new BufferedImage(9 * 18, 18, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < GLYPHS.length; i++) {
            glyph(atlas, i, 0, 0xFF481528, 0xFFFFF6E7);
            glyph(atlas, i, 9, 0xFF10274D, 0xFFF1FBFF);
        }
        icon(atlas, 16, new int[]{0xFFFFB5A5, 0xFFFF5865, 0xFFCE2449, 0xFF852044},
                ".22.22.", "2122222", "2222222", ".23333.", "..333..", "...4...");
        icon(atlas, 17, new int[]{0xFFF2FFFF, 0xFF83EEFF, 0xFF40BFFF, 0xFF5684FF, 0xFF957AFF},
                "....2....",
                "....2....",
                "...223...",
                "..22133..",
                "322111344",
                "..32144..",
                "...344...",
                "....4....",
                "....5....");
        ImageIO.write(atlas, "png", new File("src/main/resources/assets/rapidsutils/textures/font/vitals_pixel.png"));
    }

    private static void glyph(BufferedImage atlas, int slot, int top, int outline, int ink) {
        int[] rows = GLYPHS[slot];
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < 5; x++) {
                if ((rows[y] & (16 >> x)) == 0) continue;
                int px = slot * 9 + x + 1;
                int py = top + 8 - rows.length + y;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        if (atlas.getRGB(px + dx, py + dy) == 0) {
                            atlas.setRGB(px + dx, py + dy, outline);
                        }
                    }
                }
                atlas.setRGB(px, py, ink);
            }
        }
    }

    private static void icon(BufferedImage image, int slot, int[] colors, String... rows) {
        int left = slot * 9 + (9 - rows[0].length()) / 2;
        int top = (9 - rows.length) / 2;
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                char c = rows[y].charAt(x);
                if (c != '.') image.setRGB(left + x, top + y, colors[c - '1']);
            }
        }
    }
}
