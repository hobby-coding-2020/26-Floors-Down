/* Shadow Pixel Dungeon, GPLv3 or later. See LICENSE.txt. */
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Deterministic mechanical resampling; run from repository root with Java 17. */
class ExportSoulcasterSkills {
    static final Path ROOT = Path.of("docs/art/soulcaster-skills");
    static final Path ATLASES = Path.of("core/src/main/assets/interfaces");

    public static void main(String[] args) throws Exception {
        boolean check = args.length == 1 && args[0].equals("--check");
        boolean baseline = args.length == 1 && args[0].equals("--baseline");
        Map<String, BufferedImage> atlases = new HashMap<>();
        Map<String, List<int[]>> cells = new HashMap<>();
        List<String[]> entries = new ArrayList<>();
        for (String line : Files.readAllLines(ROOT.resolve("exports.csv"))) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] entry = line.split(",");
            entries.add(entry);
            String name = entry[1];
            int slot = Integer.parseInt(entry[2]), size = Integer.parseInt(entry[3]);
            if (!atlases.containsKey(name)) atlases.put(name, rgba(ImageIO.read(ATLASES.resolve(name + ".png").toFile())));
            BufferedImage atlas = atlases.get(name);
            int left = slot % (atlas.getWidth() / size) * size;
            int top = slot / (atlas.getWidth() / size) * size;
            cells.computeIfAbsent(name, k -> new ArrayList<>()).add(new int[]{left, top, size});
            if (baseline) {
                for (int y = top; y < top + size; y++) for (int x = left; x < left + size; x++) {
                    if ((atlas.getRGB(x, y) >>> 24) != 0) throw new AssertionError("Reserved slot occupied: " + line);
                }
                continue;
            }
            BufferedImage source = ImageIO.read(ROOT.resolve("sources/" + entry[0] + ".png").toFile());
            BufferedImage icon = resize(source, size, entry[4]);
            Path export = ROOT.resolve("native/" + entry[0] + "-" + size + ".png");
            if (check) {
                equal(icon, ImageIO.read(export.toFile()), "source/export " + line);
                for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
                    if (icon.getRGB(x, y) != atlas.getRGB(left + x, top + y)) throw new AssertionError("Atlas mismatch: " + line);
                }
            } else {
                Files.createDirectories(export.getParent());
                ImageIO.write(icon, "png", export.toFile());
                for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) atlas.setRGB(left + x, top + y, icon.getRGB(x, y));
            }
        }
        for (String name : List.of("talent_icons", "hero_icons", "buffs", "large_buffs")) {
            BufferedImage atlas = atlases.get(name);
            System.out.println(name + " " + atlas.getWidth() + "x" + atlas.getHeight() + " protected ARGB SHA-256 " + digest(atlas, cells.get(name)));
            if (!check && !baseline) ImageIO.write(atlas, "png", ATLASES.resolve(name + ".png").toFile());
        }
        if (check) System.out.println("Verified " + entries.size() + " source/export/atlas cells.");
    }

    static BufferedImage rgba(BufferedImage source) {
        BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0, 0, source.getWidth(), source.getHeight(), source.getRGB(0, 0, source.getWidth(), source.getHeight(), null, 0, source.getWidth()), 0, source.getWidth());
        return result;
    }

    static BufferedImage resize(BufferedImage source, int size, String method) {
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        double scaleX = source.getWidth() / (double) size, scaleY = source.getHeight() / (double) size;
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            if (method.equals("nearest")) {
                result.setRGB(x, y, source.getRGB((int)((x + 0.5) * scaleX), (int)((y + 0.5) * scaleY)));
            } else if (method.equals("area")) {
                double left = x * scaleX, right = (x + 1) * scaleX, top = y * scaleY, bottom = (y + 1) * scaleY;
                double alpha = 0, red = 0, green = 0, blue = 0;
                for (int sy = (int)top; sy < Math.ceil(bottom); sy++) for (int sx = (int)left; sx < Math.ceil(right); sx++) {
                    double coverage = (Math.min(right, sx + 1) - Math.max(left, sx)) * (Math.min(bottom, sy + 1) - Math.max(top, sy));
                    int pixel = source.getRGB(sx, sy);
                    double weight = coverage * (pixel >>> 24);
                    alpha += weight; red += weight * (pixel >> 16 & 255); green += weight * (pixel >> 8 & 255); blue += weight * (pixel & 255);
                }
                result.setRGB(x, y, alpha == 0 ? 0 : ((int)Math.round(alpha / (scaleX * scaleY)) << 24)
                        | (int)Math.round(red / alpha) << 16 | (int)Math.round(green / alpha) << 8 | (int)Math.round(blue / alpha));
            } else throw new IllegalArgumentException(method);
        }
        return result;
    }

    static void equal(BufferedImage expected, BufferedImage actual, String message) {
        if (expected.getWidth() != actual.getWidth() || expected.getHeight() != actual.getHeight()) throw new AssertionError(message);
        for (int y = 0; y < expected.getHeight(); y++) for (int x = 0; x < expected.getWidth(); x++) {
            if (expected.getRGB(x, y) != actual.getRGB(x, y)) throw new AssertionError(message + " at " + x + "," + y);
        }
    }

    static String digest(BufferedImage image, List<int[]> excluded) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        for (int y = 0; y < image.getHeight(); y++) pixels: for (int x = 0; x < image.getWidth(); x++) {
            for (int[] cell : excluded) if (x >= cell[0] && x < cell[0] + cell[2] && y >= cell[1] && y < cell[1] + cell[2]) continue pixels;
            int pixel = image.getRGB(x, y);
            digest.update((byte)(pixel >>> 24)); digest.update((byte)(pixel >>> 16)); digest.update((byte)(pixel >>> 8)); digest.update((byte)pixel);
        }
        return java.util.HexFormat.of().formatHex(digest.digest());
    }
}
