import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

// The Cryogenic Distillation Column's air-intake toggle (12x12, the gas vents' button family): the bevelled steel frame,
// an arrow down into the dark intake slot (the gas vents' arrow turned round: air in, not gas out), cyan when on and
// grey when off.
// Run from the repo root: java tools/AirIntakeIconGen.java
public final class AirIntakeIconGen {
    private static final int LIGHT = 0xFF8C949D, FACE = 0xFF3A3F45, DARK = 0xFF16181B, SLOT = 0xFF22262B;
    private static final int ON = 0xFF5FD4C4, OFF = 0xFF6E757D;

    public static void main(String[] args) throws Exception {
        String dir = "src/main/resources/assets/arcforge/textures/gui/sprites/container/cryogenic_column/";
        ImageIO.write(icon(ON), "png", new File(dir + "air_on.png"));
        ImageIO.write(icon(OFF), "png", new File(dir + "air_off.png"));
    }

    private static BufferedImage icon(int glyph) {
        BufferedImage img = new BufferedImage(12, 12, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 12; y++) {
            for (int x = 0; x < 12; x++) {
                int c = FACE;
                if (y == 11 || x == 11) {
                    c = (x == 0 || y == 0) ? FACE : DARK;
                } else if (y == 0 || x == 0) {
                    c = LIGHT;
                }
                if (x == 11 && y == 0 || x == 0 && y == 11) {
                    c = FACE;
                }
                img.setRGB(x, y, c);
            }
        }
        // The arrow: its stem, then its head narrowing down to the slot.
        for (int y = 2; y <= 4; y++) {
            line(img, 5, 6, y, glyph);
        }
        line(img, 3, 8, 5, glyph);
        line(img, 4, 7, 6, glyph);
        line(img, 5, 6, 7, glyph);
        // The intake slot they run into.
        line(img, 2, 9, 9, SLOT);
        return img;
    }

    private static void line(BufferedImage img, int x0, int x1, int y, int c) {
        for (int x = x0; x <= x1; x++) {
            img.setRGB(x, y, c);
        }
    }
}
