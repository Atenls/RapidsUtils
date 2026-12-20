import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Run with java tools/GenerateVitalsPixels.java from the repository root. */
public class GenerateVitalsPixels {
    // Four-bit rows (five for M), top to bottom. Order: 0-9, decimal point, minus, K, M, B, E.
    private static final int[] GLYPHS = {
            0x69996, 0x26227, 0xE168F, 0xE161E, 0x99F11,
            0xF8E1E, 0x68E96, 0xF1244, 0x69696, 0x69716,
            0x00008, 0x00F00, 0x9ACA9, 0b10001_11011_10101_10001_10001, 0xE9E9E, 0xF8E8F
    };

    public static void main(String[] args) throws Exception {
        BufferedImage atlas = new BufferedImage(9 * 18, 9, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < GLYPHS.length; i++) {
            int width = GLYPHS[i] > 0xFFFFF ? 5 : 4;
            for (int y = 0; y < 5; y++) {
                for (int x = 0; x < width; x++) {
                    if ((GLYPHS[i] & (1 << ((5 - y) * width - 1 - x))) == 0) continue;
                    int px = i * 9 + x + 1;
                    int py = y + 2;
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            if (atlas.getRGB(px + dx, py + dy) == 0) {
                                atlas.setRGB(px + dx, py + dy, 0xFF21192B);
                            }
                        }
                    }
                    atlas.setRGB(px, py, 0xFFFFF9E8);
                }
            }
        }
        icon(atlas, 16, new int[]{0xFFFFB5A5, 0xFFFF5865, 0xFFCE2449, 0xFF852044},
                ".22.22.", "2122222", "2222222", ".23333.", "..333..", "...4...");
        icon(atlas, 17, new int[]{0xFFC2FBFF, 0xFF4BDAFF, 0xFF3097F7, 0xFF4054B9},
                "...2...", "..222..", "..122..", ".21233.", ".23333.", ".33334.", "..444..");
        ImageIO.write(atlas, "png", new File("src/main/resources/assets/rapidsutils/textures/font/vitals_pixel.png"));
    }

    private static void icon(BufferedImage image, int slot, int[] colors, String... rows) {
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                char c = rows[y].charAt(x);
                if (c != '.') image.setRGB(slot * 9 + x + 1, y + 1, colors[c - '1']);
            }
        }
    }
}
