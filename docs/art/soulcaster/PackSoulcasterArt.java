/*
 * Shadow Pixel Dungeon
 * Copyright (C) 2026 Shadow Pixel Dungeon contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Rebuilds the Soulcaster as native pixels from the licensed Huntress pose masks.
 *
 * <p>The former ART-001 path divided and resampled an image-generator output. That
 * path could place unrelated source pixels in adjacent animation cells and is
 * intentionally unavailable here. This builder changes colors at native size;
 * it never scales, filters, or reads the retained image-generator files.</p>
 */
public final class PackSoulcasterArt {

	private static final int HERO_COLUMNS = 21;
	private static final int HERO_ROWS = 8;
	private static final int SOURCE_HERO_ROWS = 7;
	private static final int HERO_FRAME_WIDTH = 12;
	private static final int HERO_FRAME_HEIGHT = 15;
	private static final int HERO_SHEET_WIDTH = 256;
	private static final int HERO_SHEET_HEIGHT = 128;
	private static final int DEATH_FIRST_COLUMN = 8;
	private static final int DEATH_LAST_COLUMN = 12;

	private static final int AVATAR_WIDTH = 24;
	private static final int AVATAR_HEIGHT = 32;
	private static final int HUNTRESS_AVATAR_X = 3 * AVATAR_WIDTH;
	private static final int SOULCASTER_AVATAR_X = 6 * AVATAR_WIDTH;

	private PackSoulcasterArt() {
	}

	public static void main( String[] args ) throws IOException {
		if (args.length != 4) {
			throw new IllegalArgumentException("usage: PackSoulcasterArt <huntress.png> "
					+ "<avatars.png> <asset-output-dir> <preview-output-dir>");
		}

		Path huntressPath = Path.of(args[0]);
		Path avatarsPath = Path.of(args[1]);
		Path assetOutput = Path.of(args[2]);
		Path previewOutput = Path.of(args[3]);

		BufferedImage huntress = read(huntressPath);
		BufferedImage avatars = read(avatarsPath);
		assertDimensions(huntress, HERO_SHEET_WIDTH, HERO_SHEET_HEIGHT,
				"reference Huntress sheet");
		assertDimensions(avatars, HERO_SHEET_WIDTH, AVATAR_HEIGHT, "avatar atlas");

		BufferedImage hero = buildHero(huntress);
		BufferedImage avatar = buildAvatar(avatars);
		BufferedImage packedAvatars = packAvatar(avatars, avatar);

		Files.createDirectories(assetOutput);
		Files.createDirectories(previewOutput);
		write(hero, assetOutput.resolve("soulcaster.png"));
		write(packedAvatars, assetOutput.resolve("avatars.png"));
		write(scaleNearest(hero, 8), previewOutput.resolve("soulcaster-preview-8x.png"));
		write(scaleNearest(avatar, 8),
				previewOutput.resolve("soulcaster-avatar-preview-8x.png"));

		System.out.println("authored native hero from Huntress 12x15 pose masks; "
				+ "compatibility row 7 mirrors source row 6");
		System.out.println("hero sha256 " + digest(hero));
		System.out.println("avatar pixels outside Soulcaster cell sha256 "
				+ digestOutsideCell(packedAvatars, SOULCASTER_AVATAR_X, 0,
				AVATAR_WIDTH, AVATAR_HEIGHT));
	}

	private static BufferedImage read( Path path ) throws IOException {
		BufferedImage image = ImageIO.read(path.toFile());
		if (image == null) throw new IOException("unsupported image: " + path);
		return image;
	}

	private static void write( BufferedImage image, Path path ) throws IOException {
		if (!ImageIO.write(image, "png", path.toFile())) {
			throw new IOException("no PNG writer available for " + path);
		}
	}

	private static void assertDimensions( BufferedImage image, int width, int height,
			String name ) {
		if (image.getWidth() != width || image.getHeight() != height) {
			throw new IllegalArgumentException(name + " must be " + width + "x" + height);
		}
	}

	private static BufferedImage buildHero( BufferedImage source ) {
		BufferedImage target = new BufferedImage(HERO_SHEET_WIDTH, HERO_SHEET_HEIGHT,
				BufferedImage.TYPE_INT_ARGB);
		for (int targetRow = 0; targetRow < HERO_ROWS; targetRow++) {
			int sourceRow = Math.min(targetRow, SOURCE_HERO_ROWS - 1);
			for (int y = 0; y < HERO_FRAME_HEIGHT; y++) {
				for (int x = 0; x < HERO_COLUMNS * HERO_FRAME_WIDTH; x++) {
					int sourceArgb = source.getRGB(x, sourceRow * HERO_FRAME_HEIGHT + y);
					int column = x / HERO_FRAME_WIDTH;
					target.setRGB(x, targetRow * HERO_FRAME_HEIGHT + y,
							recolorHero(sourceArgb, targetRow, column));
				}
			}
		}
		return target;
	}

	private static int recolorHero( int argb, int armorRow, int column ) {
		if ((argb >>> 24) == 0) return 0;
		if (column >= DEATH_FIRST_COLUMN && column <= DEATH_LAST_COLUMN) return argb;

		int rgb = argb & 0xFFFFFF;
		int identity = identityColor(rgb);
		if (identity != rgb) return opaque(identity);

		// Rows 0 and 1 are the unarmored and starting-cloth appearances. Later
		// rows keep the native material palettes so found armor remains legible.
		if (armorRow == 0) {
			int cloth = defaultClothColor(rgb);
			if (cloth != rgb) return opaque(cloth);
		} else if (armorRow == 1) {
			int cloth = startingClothColor(rgb);
			if (cloth != rgb) return opaque(cloth);
		}

		int accent = blueAccentColor(rgb);
		return accent == rgb ? argb : opaque(accent);
	}

	/** Black bun/fringe, explicit warm face ramps, and dark readable eyes. */
	private static int identityColor( int rgb ) {
		switch (rgb) {
			case 0x9E791C: return 0x10131E;
			case 0xC8BA23: return 0x1A1F2D;
			case 0xE2DA5F: return 0x252D40;
			case 0xF9ED43: return 0x343F55;
			case 0xFCF683: return 0x46556A;
			case 0xF4FF80: return 0x46556A;

			case 0x855938: return 0x754338;
			case 0xBE7F59: return 0xAD654D;
			case 0xB89778: return 0xC87959;
			case 0xDCB497: return 0xE09A6D;
			case 0xFFDABF: return 0xFFC08C;
			case 0xFFBA8F: return 0xF0A775;
			case 0x000000: return 0x090B10;
			default: return rgb;
		}
	}

	/** The unarmored row carries the class navy and turquoise identity. */
	private static int defaultClothColor( int rgb ) {
		switch (rgb) {
			case 0xFFFFFF: return 0x58AAA6;
			case 0xCCCCCC: return 0x33777C;
			case 0xB3B3B3: return 0x274B5B;
			case 0xA3A3A3: return 0x1D3045;
			case 0x7E7E7E: return 0x111B2A;
			default: return rgb;
		}
	}

	private static int startingClothColor( int rgb ) {
		switch (rgb) {
			case 0xFBF2E7: return 0x536A79;
			case 0xF7E6D1: return 0x3E5365;
			case 0xC9C1B9: return 0x2D4054;
			case 0xA59F98: return 0x213145;
			case 0x9E9286: return 0x172638;
			default: return rgb;
		}
	}

	/** Blue equipment ramps become muted teal while other armor materials stay native. */
	private static int blueAccentColor( int rgb ) {
		switch (rgb) {
			case 0x00134D: return 0x111D31;
			case 0x001C6C: return 0x142A40;
			case 0x00468C: return 0x1C5260;
			case 0x0054A6: return 0x287878;
			case 0x3D689A: return 0x4A918D;
			case 0x648AAF: return 0x70B4A8;
			case 0x7DA3C6: return 0x8BCBC0;
			case 0xAFC2D3: return 0xC2E5D8;

			case 0x011E3D: return 0x0A0E17;
			case 0x013055: return 0x101623;
			case 0x014966: return 0x141B2A;
			case 0x0E577D: return 0x1C3443;
			case 0x106F93: return 0x1C293C;
			case 0x1288A1:
			case 0x1388A1: return 0x26384C;
			default: return rgb;
		}
	}

	private static BufferedImage buildAvatar( BufferedImage atlas ) {
		BufferedImage avatar = new BufferedImage(AVATAR_WIDTH, AVATAR_HEIGHT,
				BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < AVATAR_HEIGHT; y++) {
			for (int x = 0; x < AVATAR_WIDTH; x++) {
				if (x == 0 || x == AVATAR_WIDTH - 1) {
					avatar.setRGB(x, y, 0);
					continue;
				}
				int recolored = recolorAvatar(atlas.getRGB(HUNTRESS_AVATAR_X + x, y));
				avatar.setRGB(x, y, avatarTorsoColor(recolored, x, y));
			}
		}

		// The native Huntress silhouette already has an elevated hair cluster. Three
		// pixels turn its top shadow into the Soulcaster's small tied bun.
		avatar.setRGB(8, 0, opaque(0x10131E));
		avatar.setRGB(9, 0, opaque(0x1A1F2D));
		avatar.setRGB(10, 0, opaque(0x10131E));
		return avatar;
	}

	private static int recolorAvatar( int argb ) {
		int alpha = argb >>> 24;
		if (alpha == 0 || alpha < 128) return argb;
		int rgb = argb & 0xFFFFFF;
		switch (rgb) {
			case 0x0E2954: return opaque(0x10131E);
			case 0x13446E: return opaque(0x171D2B);
			case 0x175F87: return opaque(0x20283A);
			case 0x186E8F: return opaque(0x2A3448);
			case 0x1A7D98: return opaque(0x35445A);
			case 0xE2DA5F: return opaque(0x252D40);
			case 0xC9B055: return opaque(0x1A1F2D);
			case 0xFCF683: return opaque(0x46556A);

			case 0x5C4B3C: return opaque(0x754338);
			case 0x806853:
			case 0x937960: return opaque(0xAD654D);
			case 0x9C7F65:
			case 0xAE8E75:
			case 0xB89778: return opaque(0xC87959);
			case 0xCC8866:
			case 0xDCB497: return opaque(0xE09A6D);
			case 0xFFDABF: return opaque(0xFFC08C);
			case 0x000000: return opaque(0x090B10);
			default: return argb;
		}
	}

	/** Replaces the Huntress crop top with an authored navy robe and teal collar. */
	private static int avatarTorsoColor( int argb, int x, int y ) {
		if ((argb >>> 24) < 128) return argb;
		int left;
		int right;
		switch (y) {
			case 17:
			case 18:
			case 19:
			case 20:
			case 21:
			case 22:
			case 23:
				left = 7;
				right = 16;
				break;
			case 24:
				left = 8;
				right = 15;
				break;
			default:
				return argb;
		}
		if (x < left || x > right) return argb;
		if (y == 17) return opaque(x == left || x == right ? 0x296761 : 0x4A9C92);

		int red = (argb >>> 16) & 0xFF;
		int green = (argb >>> 8) & 0xFF;
		int blue = argb & 0xFF;
		int lightness = red + green + blue;
		if (lightness > 510) return opaque(0x34465A);
		if (lightness > 300) return opaque(0x26364B);
		return opaque(0x182437);
	}

	private static int opaque( int rgb ) {
		return 0xFF000000 | rgb;
	}

	private static BufferedImage packAvatar( BufferedImage source, BufferedImage avatar ) {
		BufferedImage target = copyImage(source);
		Graphics2D graphics = target.createGraphics();
		graphics.setComposite(AlphaComposite.Clear);
		graphics.fillRect(SOULCASTER_AVATAR_X, 0, AVATAR_WIDTH, AVATAR_HEIGHT);
		graphics.setComposite(AlphaComposite.Src);
		graphics.drawImage(avatar, SOULCASTER_AVATAR_X, 0, null);
		graphics.dispose();
		return target;
	}

	private static BufferedImage copyImage( BufferedImage source ) {
		BufferedImage target = new BufferedImage(source.getWidth(), source.getHeight(),
				BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = target.createGraphics();
		graphics.setComposite(AlphaComposite.Src);
		graphics.drawImage(source, 0, 0, null);
		graphics.dispose();
		return target;
	}

	private static BufferedImage scaleNearest( BufferedImage source, int scale ) {
		BufferedImage target = new BufferedImage(source.getWidth() * scale,
				source.getHeight() * scale, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = target.createGraphics();
		graphics.setComposite(AlphaComposite.Src);
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
				RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_OFF);
		graphics.drawImage(source, 0, 0, target.getWidth(), target.getHeight(), null);
		graphics.dispose();
		return target;
	}

	private static String digest( BufferedImage image ) {
		return digestOutsideCell(image, -1, -1, 0, 0);
	}

	private static String digestOutsideCell( BufferedImage image, int left, int top,
			int width, int height ) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			for (int y = 0; y < image.getHeight(); y++) {
				for (int x = 0; x < image.getWidth(); x++) {
					if (x >= left && x < left + width && y >= top && y < top + height) continue;
					int argb = image.getRGB(x, y);
					digest.update((byte)(argb >>> 24));
					digest.update((byte)(argb >>> 16));
					digest.update((byte)(argb >>> 8));
					digest.update((byte)argb);
				}
			}
			StringBuilder hex = new StringBuilder();
			for (byte value : digest.digest()) hex.append(String.format("%02x", value & 0xFF));
			return hex.toString();
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException(exception);
		}
	}
}
