/*
 * 26 Floors Down
 * Copyright (C) 2026 26 Floors Down contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Packs the shared title wordmark using the same sampler, glow and flame previews as v2. */
class PackGameTitles extends TitleAtlasV2 {
    private static final Path WORDMARK = Path.of("docs/art/branding/26-floors-down-gold.png");
    private static final String WORDMARK_SHA256 = "4c449b48526ac8f363db226e67277a7b3eb0eeaab65d8e0422470c419639bb35";

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Expected a new output directory");
        Path output = Files.createDirectory(Path.of(args[0]));
        BufferedImage atlas = ImageIO.read(Path.of(ASSET).toFile());
        require(protectedDigest(atlas).equals("3096873303bf38a4f558e68470c57a24afba37ce116656a5960f9b9b21790d28"),
                "Unexpected non-title artwork in the banner atlas");
        byte[] bytes = Files.readAllBytes(WORDMARK);
        require(digest(bytes).equals(WORDMARK_SHA256), "Unexpected title source");
        BufferedImage source = ImageIO.read(new ByteArrayInputStream(bytes));
        for (int y = 0; y < source.getHeight(); y++) for (int x = 0; x < source.getWidth(); x++)
            if ((source.getRGB(x, y) >>> 24) < 16) source.setRGB(x, y, 0);
        BufferedImage portrait = blank(139, 100);
        BufferedImage landscape = blank(240, 57);
        BufferedImage number = cropWord(source, 0, 630);
        BufferedImage floors = cropWord(source, 630, 960);
        BufferedImage down = cropWord(source, 960, source.getHeight());
        placeCentered(portrait, atHeight(number, 46), 3);
        placeCentered(portrait, atHeight(floors, 17), 52);
        placeCentered(portrait, atHeight(down, 23), 73);

        BufferedImage bigNumber = atHeight(number, 44);
        BufferedImage top = atHeight(floors, 18);
        BufferedImage bottom = atHeight(down, 20);
        int gap = 6;
        int left = (landscape.getWidth() - bigNumber.getWidth() - gap - top.getWidth()) / 2;
        int right = left + bigNumber.getWidth() + gap;
        copy(bigNumber, landscape, left, 6);
        copy(top, landscape, right, 7);
        copy(bottom, landscape, right + (top.getWidth() - bottom.getWidth()) / 2, 30);

        for (boolean land : new boolean[]{false, true}) {
            BufferedImage title = land ? landscape : portrait;
            BufferedImage light = glow(title);
            int y = land ? 100 : 0;
            copy(title, atlas, 0, y);
            copy(light, atlas, title.getWidth(), y);
            BufferedImage flames = ImageIO.read(Path.of("core/src/main/assets/effects/fireball-"
                    + (land ? "tall" : "short") + ".png").toFile());
            BufferedImage composite = preview(title, light, flames, land ? 61 : 47);
            write(resize(composite, 3), output.resolve(land ? "landscape.png" : "portrait.png"));
        }
        write(atlas, output.resolve("banners.png"));
    }

    private static BufferedImage atHeight(BufferedImage word, int height) {
        return resize(word, (double)height / word.getHeight());
    }
}
