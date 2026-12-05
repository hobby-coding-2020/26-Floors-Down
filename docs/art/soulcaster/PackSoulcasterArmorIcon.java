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
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Packs the native Soulcaster heroic-armor icon into its reserved item cell. */
public final class PackSoulcasterArmorIcon {

	private static final int ATLAS_WIDTH = 256;
	private static final int ATLAS_HEIGHT = 512;
	private static final int CELL_SIZE = 16;
	private static final int CELL_X = 11 * CELL_SIZE;
	private static final int CELL_Y = 11 * CELL_SIZE;

	private static final String[] PIXELS = new String[]{
			"................",
			"................",
			"......TCT.......",
			"...DDONPNODD....",
			"..DONNTTNNNOD...",
			".DONNNNDNNNNOD..",
			".DONNNNDNNNNOD..",
			"..ONNNNDNNNNO...",
			"...ONNNDNNNO....",
			"...ONNNDNNNO....",
			"..ONNNNDNNNNO...",
			"..ONNNNTTNNNNO..",
			".ONNNNO.ONNNNO..",
			".OOOOO...OOOOO..",
			"................",
			"................"
	};

	private PackSoulcasterArmorIcon() {
	}

	public static void main( String[] args ) throws IOException {
		if (args.length != 2) {
			throw new IllegalArgumentException("usage: PackSoulcasterArmorIcon "
					+ "<input-items.png> <output-items.png>");
		}

		Path input = Path.of(args[0]);
		Path output = Path.of(args[1]);
		BufferedImage atlas = ImageIO.read(input.toFile());
		if (atlas == null) throw new IOException("unsupported image: " + input);
		if (atlas.getWidth() != ATLAS_WIDTH || atlas.getHeight() != ATLAS_HEIGHT) {
			throw new IllegalArgumentException("item atlas must be 256x512");
		}

		String outsideBefore = digestOutsideCell(atlas);
		for (int y = 0; y < CELL_SIZE; y++) {
			if (PIXELS[y].length() != CELL_SIZE) {
				throw new IllegalStateException("icon row " + y + " is not 16 pixels wide");
			}
			for (int x = 0; x < CELL_SIZE; x++) {
				atlas.setRGB(CELL_X + x, CELL_Y + y, color(PIXELS[y].charAt(x)));
			}
		}

		if (!outsideBefore.equals(digestOutsideCell(atlas))) {
			throw new IllegalStateException("packing changed pixels outside the reserved cell");
		}
		if (!ImageIO.write(atlas, "png", output.toFile())) {
			throw new IOException("no PNG writer available for " + output);
		}

		System.out.println("item atlas ARGB sha256 " + digest(atlas));
		System.out.println("pixels outside Soulcaster armor cell sha256 "
				+ digestOutsideCell(atlas));
	}

	private static int color( char pixel ) {
		switch (pixel) {
			case '.': return 0x00000000;
			case 'O': return 0xFF101827;
			case 'D': return 0xFF17253A;
			case 'N': return 0xFF243957;
			case 'T': return 0xFF2F8F91;
			case 'C': return 0xFF69D4CE;
			case 'P': return 0xFFC6FBF6;
			default: throw new IllegalArgumentException("unknown pixel: " + pixel);
		}
	}

	private static String digest( BufferedImage image ) {
		return digestPixels(image, false);
	}

	private static String digestOutsideCell( BufferedImage image ) {
		return digestPixels(image, true);
	}

	private static String digestPixels( BufferedImage image, boolean skipCell ) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			for (int y = 0; y < image.getHeight(); y++) {
				for (int x = 0; x < image.getWidth(); x++) {
					if (skipCell && x >= CELL_X && x < CELL_X + CELL_SIZE
							&& y >= CELL_Y && y < CELL_Y + CELL_SIZE) continue;
					int argb = image.getRGB(x, y);
					digest.update((byte)(argb >>> 24));
					digest.update((byte)(argb >>> 16));
					digest.update((byte)(argb >>> 8));
					digest.update((byte)argb);
				}
			}
			return hex(digest.digest());
		} catch (NoSuchAlgorithmException exception) {
			throw new AssertionError(exception);
		}
	}

	private static String hex( byte[] bytes ) {
		StringBuilder result = new StringBuilder();
		for (byte value : bytes) result.append(String.format("%02x", value & 0xFF));
		return result.toString();
	}
}
