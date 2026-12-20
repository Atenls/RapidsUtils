import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;

/** Run with java -Dfile.encoding=UTF-8 tools/GenerateKeycaps.java from the repository root. */
public final class GenerateKeycaps {
    private static final Path ROOT = Path.of("src/main/resources/assets/rapidsutils");
    private static final int CELL = 37, HEIGHT = 14;
    private static final String KEYS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ←↑↓→⎇⌃⇧↕␣⎋⇥↵";
    private static final String[] LABELS = {"ALT", "CTRL", "SHIFT", "↕", "SPACE", "ESC", "TAB", "↵"};
    // Five bits per row, seven rows per key. The cut zero distinguishes it from O.
    private static final int[][] INK = {
            {14,17,19,21,25,17,14}, {4,12,4,4,4,4,14}, {14,17,1,2,4,8,31},
            {30,1,1,14,1,1,30}, {2,6,10,18,31,2,2}, {31,16,16,30,1,1,30},
            {6,8,16,30,17,17,14}, {31,1,2,4,8,8,8}, {14,17,17,14,17,17,14},
            {14,17,17,15,1,2,12},
            {14,17,17,31,17,17,17}, // A
            {30,17,17,30,17,17,30},
            {14,17,16,16,16,17,14},
            {30,17,17,17,17,17,30},
            {31,16,16,30,16,16,31},
            {31,16,16,30,16,16,16},
            {14,17,16,23,17,17,15},
            {17,17,17,31,17,17,17},
            {14,4,4,4,4,4,14},
            {7,2,2,2,2,18,12},
            {17,18,20,24,20,18,17},
            {16,16,16,16,16,16,31},
            {17,27,21,21,17,17,17},
            {17,25,25,21,19,19,17},
            {14,17,17,17,17,17,14},
            {30,17,17,30,16,16,16},
            {14,17,17,17,21,18,13},
            {30,17,17,30,20,18,17},
            {15,16,16,14,1,1,30},
            {31,4,4,4,4,4,4},
            {17,17,17,17,17,17,14},
            {17,17,17,17,17,10,4},
            {17,17,17,21,21,27,17},
            {17,17,10,4,10,17,17},
            {17,17,10,4,4,4,4},
            {31,1,2,4,8,16,31}, // Z
            {0,4,8,31,8,4,0}, {0,4,14,21,4,4,0},
            {0,4,4,21,14,4,0}, {0,4,2,31,2,4,0},
            {4,14,21,4,21,14,4}, {0,1,5,9,31,8,4}
    };

    public static void main(String[] args) throws Exception {
        String rows = java.util.stream.IntStream.range(0, KEYS.length() / 8)
                .mapToObj(i -> "\"" + KEYS.substring(i * 8, i * 8 + 8) + "\"")
                .collect(Collectors.joining(",\n        "));
        for (boolean down : new boolean[]{false, true}) {
            String name = down ? "keycaps_pressed" : "keycaps";
            var image = new BufferedImage(CELL * 8, HEIGHT * KEYS.length() / 8, BufferedImage.TYPE_INT_ARGB);
            for (int i = 0; i < KEYS.length(); i++) {
                String label = i < 40 ? KEYS.substring(i, i + 1) : LABELS[i - 40];
                draw(image, i % 8 * CELL, i / 8 * HEIGHT, label, down);
            }
            ImageIO.write(image, "png", ROOT.resolve("textures/font/" + name + ".png").toFile());
            Files.writeString(ROOT.resolve("font/" + name + ".json"), """
                    {
                      "providers": [
                        {
                          "type": "bitmap",
                          "file": "rapidsutils:font/%s.png",
                          "height": %d,
                          "ascent": 11,
                          "chars": [
                            %s
                          ]
                        },
                        {"type": "space", "advances": {" ": 4}}
                      ]
                    }
                    """.formatted(name, HEIGHT, rows));
        }
    }

    private static void draw(BufferedImage image, int x, int y, String label, boolean down) {
        int width = 7 + label.length() * 6;
        int top = down ? 2 : 0;
        for (int row = top; row < HEIGHT; row++) {
            int inset = row == top || row == 13 ? 2 : row == top + 1 || row == 12 ? 1 : 0;
            for (int col = inset; col < width - inset; col++) {
                int edge = Math.min(col, width - 1 - col);
                int rgb;
                if (edge == inset || row == top || row == 13) rgb = 0x091020;
                else if (row >= top + 11) rgb = 0x536981;
                else if (row == top + 1) rgb = down ? 0xFFF3BD : 0xF6FBFF;
                else if (row == top + 10 || edge == 1) rgb = down ? 0xDD8E30 : 0x91A7BC;
                else if (row < top + 6) rgb = down ? 0xFFDE83 : 0xDEECF7;
                else rgb = down ? 0xFFC35D : 0xC4D7E9;
                image.setRGB(x + col, y + row, 0xFF000000 | rgb);
            }
        }
        for (int i = 0; i < label.length(); i++) {
            int[] rows = INK["0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ←↑↓→↕↵".indexOf(label.charAt(i))];
            for (int r = 0; r < rows.length; r++) {
                for (int c = 0; c < 5; c++) {
                    if ((rows[r] & (16 >> c)) != 0) {
                        image.setRGB(x + 4 + i * 6 + c, y + top + 2 + r, down ? 0xFF492815 : 0xFF17283E);
                    }
                }
            }
        }
    }
}
