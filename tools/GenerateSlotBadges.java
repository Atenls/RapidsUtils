import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/** Run with java tools/GenerateSlotBadges.java. White digits are tinted at draw time. */
public final class GenerateSlotBadges {
    private static final String[] DIGITS = {
            "75557", "26227", "71747", "71717", "55711",
            "74717", "74757", "71122", "75757", "75717", "02720"
    };

    public static void main(String[] args) throws Exception {
        var image = new BufferedImage(33, 5, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < DIGITS.length; i++) {
            for (int y = 0; y < 5; y++) {
                for (int x = 0; x < 3; x++) {
                    if (((DIGITS[i].charAt(y) - '0') & (4 >> x)) != 0) {
                        image.setRGB(3 * i + x, y, 0xFFFFFFFF);
                    }
                }
            }
        }
        ImageIO.write(image, "png", new File("src/main/resources/assets/rapidsutils/textures/gui/enhancement.png"));
    }
}
