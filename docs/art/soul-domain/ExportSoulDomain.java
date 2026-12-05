import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.security.MessageDigest;

/** Mechanical resampling only; run from the repository root with Java 17. */
class ExportSoulDomain {
    public static void main(String[] args) throws Exception {
        File directory = new File("docs/art/soul-domain");
        BufferedImage source = ImageIO.read(new File(directory, "generated-original.png"));
        for (int size : new int[]{7, 16}) {
            BufferedImage icon = boxResize(source, size);
            ImageIO.write(icon, "png", new File(directory, "soul-domain-" + size + ".png"));
            File path = new File("core/src/main/assets/interfaces/"
                    + (size == 7 ? "buffs.png" : "large_buffs.png"));
            BufferedImage originalAtlas = ImageIO.read(path);
            // Native atlases use indexed palettes: retain old pixels exactly while allowing
            // generated grayscale and coverage values in the new cell.
            BufferedImage atlas = new BufferedImage(originalAtlas.getWidth(), originalAtlas.getHeight(),
                    BufferedImage.TYPE_INT_ARGB);
            atlas.setRGB(0, 0, atlas.getWidth(), atlas.getHeight(), originalAtlas.getRGB(0, 0,
                    atlas.getWidth(), atlas.getHeight(), null, 0, atlas.getWidth()), 0, atlas.getWidth());
            int x = 86 % (atlas.getWidth() / size) * size;
            int y = 86 / (atlas.getWidth() / size) * size;
            System.out.println(path + " outside-slot-86 SHA-256: " + outsideDigest(atlas, x, y, size));
            for (int dy = 0; dy < size; dy++) {
                for (int dx = 0; dx < size; dx++) {
                    atlas.setRGB(x + dx, y + dy, icon.getRGB(dx, dy));
                }
            }
            ImageIO.write(atlas, "png", path);
            BufferedImage preview = new BufferedImage(size * 20, size * 20, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = preview.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            graphics.drawImage(icon, 0, 0, preview.getWidth(), preview.getHeight(), null);
            graphics.dispose();
            ImageIO.write(preview, "png", new File(directory, "preview-" + size + ".png"));
        }
    }

    // Integrate source-pixel coverage in premultiplied alpha so tiny ring segments survive.
    static BufferedImage boxResize(BufferedImage source, int size) {
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        double scaleX = source.getWidth() / (double)size;
        double scaleY = source.getHeight() / (double)size;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double left = x * scaleX, right = (x + 1) * scaleX;
                double top = y * scaleY, bottom = (y + 1) * scaleY;
                double alpha = 0, red = 0, green = 0, blue = 0;
                for (int sy = (int)top; sy < Math.ceil(bottom); sy++) {
                    for (int sx = (int)left; sx < Math.ceil(right); sx++) {
                        double coverage = (Math.min(right, sx + 1) - Math.max(left, sx))
                                * (Math.min(bottom, sy + 1) - Math.max(top, sy));
                        int pixel = source.getRGB(sx, sy);
                        double weight = coverage * (pixel >>> 24);
                        alpha += weight;
                        red += weight * (pixel >> 16 & 255);
                        green += weight * (pixel >> 8 & 255);
                        blue += weight * (pixel & 255);
                    }
                }
                int pixel = alpha == 0 ? 0 : ((int)Math.round(alpha / (scaleX * scaleY)) << 24)
                        | (int)Math.round(red / alpha) << 16
                        | (int)Math.round(green / alpha) << 8 | (int)Math.round(blue / alpha);
                result.setRGB(x, y, pixel);
            }
        }
        return result;
    }

    static String outsideDigest(BufferedImage atlas, int left, int top, int size) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        for (int y = 0; y < atlas.getHeight(); y++) {
            for (int x = 0; x < atlas.getWidth(); x++) {
                if (x >= left && x < left + size && y >= top && y < top + size) continue;
                int pixel = atlas.getRGB(x, y);
                digest.update((byte)(pixel >>> 24));
                digest.update((byte)(pixel >>> 16));
                digest.update((byte)(pixel >>> 8));
                digest.update((byte)pixel);
            }
        }
        StringBuilder result = new StringBuilder();
        for (byte value : digest.digest()) result.append(String.format("%02x", value & 255));
        return result.toString();
    }
}
