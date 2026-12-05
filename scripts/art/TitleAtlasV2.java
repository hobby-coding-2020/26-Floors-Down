/*
 * Shadow Pixel Dungeon
 * Copyright (C) 2026 Shadow Pixel Dungeon contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Mechanical integration only: no font drawing or generated replacement art.
 * Run from the repository root with JDK 17:
 * java -Djava.awt.headless=true scripts/art/TitleAtlasV2.java NEW_OUTPUT_DIRECTORY
 * Writes a candidate atlas and static previews; never overwrites production.
 */
class TitleAtlasV2 {
    static final String BASE_REVISION = "8c3125acf35befe0e01e887dcb5ade4c8ce3f1ff";
    static final String ASSET = "core/src/main/assets/interfaces/banners.png";
    static final Path SOURCE = Path.of("docs/art/branding/shadow-title-v2.png");
    static final String SOURCE_SHA256 = "326f92d9bf79deba23388abaa83f485062abcb827260a53003706abcf2d90958";
    static final String BASE_SHA256 = "e78742506245cf96170f3c1405a87b00aa966679a26c90d3f35dfe661d3b13d7";

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Expected a new output directory");
        Path output = Path.of(args[0]);
        require(!Files.exists(output), "Output already exists");
        byte[] sourceBytes = Files.readAllBytes(SOURCE);
        require(digest(sourceBytes).equals(SOURCE_SHA256), "Source digest changed");
        // Git is read-only and pins the source atlas independently of the current asset.
        Process git = new ProcessBuilder("git", "--no-pager", "show", BASE_REVISION + ":" + ASSET).start();
        byte[] baselineBytes = git.getInputStream().readAllBytes();
        require(git.waitFor() == 0, "Cannot read pinned baseline atlas");
        require(digest(baselineBytes).equals(BASE_SHA256), "Baseline digest changed");
        BufferedImage baseline = ImageIO.read(new ByteArrayInputStream(baselineBytes));
        BufferedImage source = ImageIO.read(new ByteArrayInputStream(sourceBytes));
        require(baseline.getWidth() == 512 && baseline.getHeight() == 256, "Baseline geometry");
        require(source.getWidth() == 1254 && source.getHeight() == 1254, "Source geometry");
        require(!baseline.isAlphaPremultiplied() && !source.isAlphaPremultiplied(), "Straight alpha required");
        // Generated alpha 1..15 includes almost invisible disconnected canvas speckles.
        // Remove only that fringe before cropping; keep the retained source file byte-exact.
        for (int y = 0; y < source.getHeight(); y++) for (int x = 0; x < source.getWidth(); x++)
            if ((source.getRGB(x, y) >>> 24) < 16) source.setRGB(x, y, 0);
        BufferedImage shadow = cropWord(source, 100, 450);
        BufferedImage pixel = cropWord(source, 480, 810);
        BufferedImage dungeon = cropWord(source, 850, 1200);
        BufferedImage portrait = blank(139, 100);
        double portraitScale = 125.0 / Math.max(shadow.getWidth(), dungeon.getWidth());
        // A 23px-high top word clears every retained spark in all 24 flame frames.
        placeCentered(portrait, resize(shadow, 109.0 / shadow.getWidth()), 3);
        placeCentered(portrait, resize(pixel, portraitScale), 36);
        placeCentered(portrait, resize(dungeon, portraitScale), 71);
        BufferedImage landscape = blank(240, 57);
        placeCentered(landscape, resize(shadow, 134.0 / shadow.getWidth()), 3);
        double lowerScale = 161.0 / (pixel.getWidth() + dungeon.getWidth());
        BufferedImage lowerPixel = resize(pixel, lowerScale);
        BufferedImage lowerDungeon = resize(dungeon, lowerScale);
        int lowerX = (240 - lowerPixel.getWidth() - 7 - lowerDungeon.getWidth()) / 2;
        copy(lowerPixel, landscape, lowerX, 34);
        copy(lowerDungeon, landscape, lowerX + lowerPixel.getWidth() + 7, 34);
        BufferedImage portraitGlow = glow(portrait);
        BufferedImage landscapeGlow = glow(landscape);
        BufferedImage atlas = blank(512, 256);
        copy(baseline, atlas, 0, 0);
        copy(portrait, atlas, 0, 0);
        copy(portraitGlow, atlas, 139, 0);
        copy(landscape, atlas, 0, 100);
        copy(landscapeGlow, atlas, 240, 100);
        for (int y = 0; y < 256; y++) for (int x = 0; x < 512; x++) {
            if (!editable(x, y)) require(atlas.getRGB(x, y) == baseline.getRGB(x, y),
                    "Protected RGBA changed at " + x + "," + y);
        }
        Files.createDirectory(output);
        write(atlas, output.resolve("banners.png"));
        write(portrait, output.resolve("portrait.png"));
        write(landscape, output.resolve("landscape.png"));
        write(portraitGlow, output.resolve("portrait-glow.png"));
        write(landscapeGlow, output.resolve("landscape-glow.png"));
        // Existing packed flames are composited without editing or rescaling them.
        // Static frame0 / mirrored frame12; pairs show glow off / maximum additive.
        for (boolean land : new boolean[]{false, true}) {
            String name = land ? "landscape" : "portrait";
            BufferedImage flame = ImageIO.read(Path.of("core/src/main/assets/effects/fireball-"
                    + (land ? "tall" : "short") + ".png").toFile());
            BufferedImage nativePreview = preview(land ? landscape : portrait,
                    land ? landscapeGlow : portraitGlow, flame, land ? 61 : 47);
            write(nativePreview, output.resolve(name + "-native-preview.png"));
            write(resize(nativePreview, 4), output.resolve(name + "-preview.png"));
        }
        System.out.println("Protected RGBA SHA256 " + protectedDigest(baseline));
        System.out.println("Atlas SHA256 " + digest(Files.readAllBytes(output.resolve("banners.png"))));
        System.out.println("PASS: exact protected RGBA, source unchanged, static previews in " + output);
    }

    static BufferedImage blank(int width, int height) {
        return new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    }

    static BufferedImage cropWord(BufferedImage source, int y0, int y1) {
        int left = source.getWidth(), right = -1, top = y1, bottom = -1;
        for (int y = y0; y < y1; y++) for (int x = 0; x < source.getWidth(); x++) {
            if ((source.getRGB(x, y) >>> 24) != 0) {
                left = Math.min(left, x); right = Math.max(right, x);
                top = Math.min(top, y); bottom = Math.max(bottom, y);
            }
        }
        require(right >= left && top > y0 && bottom < y1 - 1, "Word touches crop boundary");
        System.out.printf("Source word crop (%d,%d) %dx%d%n", left, top, right-left+1, bottom-top+1);
        return source.getSubimage(left, top, right-left+1, bottom-top+1);
    }

    static BufferedImage resize(BufferedImage source, double scale) {
        int width = (int)Math.round(source.getWidth() * scale);
        int height = (int)Math.round(source.getHeight() * scale);
        BufferedImage result = blank(width, height);
        // Pixel-center nearest-neighbor sampling; only integer rounding affects aspect ratio.
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++)
            result.setRGB(x, y, source.getRGB(
                    Math.min(source.getWidth()-1, (int)((x + .5) * source.getWidth() / width)),
                    Math.min(source.getHeight()-1, (int)((y + .5) * source.getHeight() / height))));
        return result;
    }

    static void placeCentered(BufferedImage target, BufferedImage word, int y) {
        copy(word, target, (target.getWidth() - word.getWidth()) / 2, y);
    }

    static void copy(BufferedImage source, BufferedImage target, int x0, int y0) {
        require(x0 >= 0 && y0 >= 0 && x0 + source.getWidth() <= target.getWidth()
                && y0 + source.getHeight() <= target.getHeight(), "Frame overflow");
        for (int y = 0; y < source.getHeight(); y++) for (int x = 0; x < source.getWidth(); x++)
            target.setRGB(x0+x, y0+y, source.getRGB(x, y));
    }

    static BufferedImage glow(BufferedImage title) {
        BufferedImage result = blank(title.getWidth(), title.getHeight());
        for (int y = 0; y < title.getHeight(); y++) for (int x = 0; x < title.getWidth(); x++) {
            int alpha = 0;
            for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) {
                int xx = x+dx, yy = y+dy, distance = Math.abs(dx) + Math.abs(dy);
                if (distance > 2 || xx < 0 || yy < 0 || xx >= title.getWidth() || yy >= title.getHeight()) continue;
                int strength = distance == 0 ? 40 : distance == 1 ? 24 : 10;
                alpha = Math.max(alpha, (title.getRGB(xx, yy) >>> 24) * strength / 255);
            }
            if (alpha != 0) result.setRGB(x, y, alpha << 24 | 0x9646c3);
        }
        return result;
    }

    static BufferedImage preview(BufferedImage title, BufferedImage glow,
                                 BufferedImage flames, int cell) {
        boolean land = cell == 61;
        int width = title.getWidth()+20, top = land ? 30 : 10;
        int height = title.getHeight()+(land ? 40 : 20);
        BufferedImage result = blank(width, height*2);
        for (int y = 0; y < result.getHeight(); y++) for (int x = 0; x < width; x++)
            result.setRGB(x, y, 0xff17121b);
        for (int state = 0; state < 2; state++) {
            for (int y = 0; y < title.getHeight(); y++) for (int x = 0; x < title.getWidth(); x++) {
                int rgba = title.getRGB(x, y), light = glow.getRGB(x, y);
                int output = over(rgba, 0xff17121b);
                if (state == 1) {
                    int additive = 0xff000000;
                    for (int shift : new int[]{16, 8, 0}) additive |= Math.min(255,
                            (output >>> shift & 255) + (light >>> shift & 255)*(light >>> 24)/255) << shift;
                    output = additive;
                }
                result.setRGB(x+10, y+top+state*height, output);
            }
            int anchorY = land ? 35 : 70, anchorX = land ? 30 : 16;
            for (int side = 0; side < 2; side++) {
                int frame = side == 0 ? 0 : 12, columns = flames.getWidth()/cell;
                int x0 = (int)Math.floor(10+(side == 0 ? anchorX : title.getWidth()-anchorX)-cell/2.0);
                int y0 = top+anchorY-cell+state*height;
                for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) {
                    int pixel = flames.getRGB(frame%columns*cell+(side == 0 ? x : cell-1-x), frame/columns*cell+y);
                    result.setRGB(x0+x, y0+y, over(pixel, result.getRGB(x0+x, y0+y)));
                }
            }
        }
        return result;
    }

    static int over(int pixel, int background) {
        int alpha = pixel >>> 24, result = 0xff000000;
        for (int shift : new int[]{16, 8, 0}) result |= (((pixel >>> shift & 255)*alpha
                + (background >>> shift & 255)*(255-alpha)+127)/255) << shift;
        return result;
    }

    static boolean editable(int x, int y) {
        return y < 100 ? x < 278 : y < 157 && x < 480;
    }

    static String protectedDigest(BufferedImage image) throws Exception {
        MessageDigest hash = MessageDigest.getInstance("SHA-256");
        for (int y = 0; y < 256; y++) for (int x = 0; x < 512; x++) if (!editable(x, y)) {
            int rgba = image.getRGB(x, y);
            for (int shift : new int[]{16, 8, 0, 24}) hash.update((byte)(rgba >>> shift));
        }
        return HexFormat.of().formatHex(hash.digest());
    }

    static String digest(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    static void write(BufferedImage image, Path path) throws Exception {
        require(ImageIO.write(image, "png", path.toFile()), "PNG encoder unavailable");
        BufferedImage decoded = ImageIO.read(path.toFile());
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++)
            require(image.getRGB(x, y) == decoded.getRGB(x, y), "PNG roundtrip changed raw RGBA");
        byte[] png = Files.readAllBytes(path);
        require(png[24] == 8 && png[25] == 6 && png[28] == 0, "Expected RGBA8 noninterlaced PNG");
    }

    static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
