import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

// The Pipette's 16x16 item icon (textures/item/pipette.png). Run from the repo root:
// java tools/PipetteIconGen.java src/main/resources/assets/arcforge/textures/item/pipette.png [preview.png]
// The icon: a red rubber bulb at the top right, a steel collar, a glass tube down to the bottom
// left; 4-neighbour outline. Args: out.png [preview.png]
public final class PipetteIconGen {
    public static void main(String[] a) throws Exception {
        int OUT = 0xFF0C0D0F;
        int BULB_L = 0xFFB5463A, BULB_D = 0xFF7E2B24;
        int STEEL_L = 0xFF959DA6, STEEL_D = 0xFF5E646D;
        int GLASS_L = 0xFFDCE8EE, GLASS_D = 0xFFA9BCC6;
        int[][] px = new int[16][16];
        // Bulb, rounded 4x4 at x 11-14, y 1-4, lit on its top-left half.
        int[][] bulb = { {12, 1}, {13, 1}, {11, 2}, {12, 2}, {13, 2}, {14, 2}, {11, 3}, {12, 3}, {13, 3}, {14, 3}, {12, 4}, {13, 4} };
        for (int[] p : bulb) px[p[1]][p[0]] = (p[0] + p[1] <= 14) ? BULB_L : BULB_D;
        // The tube: a 2 px 45-degree band (x = 15 - y and 16 - y), the left pixel lit; the collar two rows of steel.
        for (int y = 5; y <= 13; y++) {
            int x = 15 - y;
            boolean collar = y <= 6;
            px[y][x] = collar ? STEEL_L : GLASS_L;
            px[y][x + 1] = collar ? STEEL_D : GLASS_D;
        }
        int[][] out = new int[16][16];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            if (px[y][x] != 0) { out[y][x] = px[y][x]; continue; }
            boolean edge = (y > 0 && px[y - 1][x] != 0) || (y < 15 && px[y + 1][x] != 0) || (x > 0 && px[y][x - 1] != 0) || (x < 15 && px[y][x + 1] != 0);
            if (edge) out[y][x] = OUT;
        }
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) img.setRGB(x, y, out[y][x]);
        ImageIO.write(img, "png", new File(a[0]));
        if (a.length > 1) {
            int s = 24;
            BufferedImage big = new BufferedImage(16 * s, 16 * s, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < 16 * s; y++) for (int x = 0; x < 16 * s; x++) {
                int c = out[y / s][x / s];
                big.setRGB(x, y, c == 0 ? (((x / s + y / s) & 1) == 0 ? 0x8A8F96 : 0x7A7F86) : c & 0xFFFFFF);
            }
            ImageIO.write(big, "png", new File(a[1]));
        }
    }
}
