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
import java.nio.file.Path;

/** Packs the Soul Orb into its 16-pixel item atlas cell. */
public final class PackSoulOrb {
	private static final int ITEM_SIZE = 16;
	private static final int ORB_MAX_SIZE = 14;
	private static final int ORB_X = 144;
	private static final int ORB_Y = 256;
	private static final int ALPHA_THRESHOLD = 128;

	public static void main( String[] args ) throws IOException {
		if (args.length != 3) {
			throw new IllegalArgumentException("Expected Orb source, item atlas and output PNG");
		}
		BufferedImage orb = packOrb(ImageIO.read(Path.of(args[0]).toFile()));
		BufferedImage atlas = copyImage(ImageIO.read(Path.of(args[1]).toFile()));
		writeCell(atlas, orb, ORB_X, ORB_Y);
		ImageIO.write(atlas, "png", Path.of(args[2]).toFile());
	}

	private static BufferedImage packOrb( BufferedImage source ) {
		Bounds bounds = alphaBounds(source);
		if (bounds.empty()) throw new IllegalArgumentException("orb source has no opaque pixels");
		double scale = Math.min((double)ORB_MAX_SIZE / bounds.width(),
				(double)ORB_MAX_SIZE / bounds.height());
		int width = Math.max(1, (int)Math.round(bounds.width() * scale));
		int height = Math.max(1, (int)Math.round(bounds.height() * scale));
		BufferedImage target = new BufferedImage(ITEM_SIZE, ITEM_SIZE, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = target.createGraphics();
		configureNearestNeighbor(graphics);
		int left = (ITEM_SIZE - width) / 2;
		int top = (ITEM_SIZE - height) / 2;
		graphics.drawImage(source, left, top, left + width, top + height,
				bounds.left, bounds.top, bounds.right, bounds.bottom, null);
		graphics.dispose();
		thresholdAlpha(target);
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

	private static void writeCell( BufferedImage target, BufferedImage cell, int left, int top ) {
		Graphics2D graphics = target.createGraphics();
		graphics.setComposite(AlphaComposite.Clear);
		graphics.fillRect(left, top, cell.getWidth(), cell.getHeight());
		graphics.setComposite(AlphaComposite.Src);
		graphics.drawImage(cell, left, top, null);
		graphics.dispose();
	}

	private static void configureNearestNeighbor( Graphics2D graphics ) {
		graphics.setComposite(AlphaComposite.Src);
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
				RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_OFF);
		graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
				RenderingHints.VALUE_RENDER_SPEED);
	}

	private static void thresholdAlpha( BufferedImage image ) {
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				int argb = image.getRGB(x, y);
				image.setRGB(x, y, (argb >>> 24) >= ALPHA_THRESHOLD
						? argb | 0xFF000000 : 0);
			}
		}
	}

	private static Bounds alphaBounds( BufferedImage image ) {
		int left = image.getWidth();
		int top = image.getHeight();
		int right = 0;
		int bottom = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if ((image.getRGB(x, y) >>> 24) >= ALPHA_THRESHOLD) {
					left = Math.min(left, x);
					top = Math.min(top, y);
					right = Math.max(right, x + 1);
					bottom = Math.max(bottom, y + 1);
				}
			}
		}
		return new Bounds(left, top, right, bottom);
	}

	private static final class Bounds {
		final int left;
		final int top;
		final int right;
		final int bottom;

		Bounds( int left, int top, int right, int bottom ) {
			this.left = left;
			this.top = top;
			this.right = right;
			this.bottom = bottom;
		}

		boolean empty() {
			return right <= left || bottom <= top;
		}

		int width() {
			return right - left;
		}

		int height() {
			return bottom - top;
		}

		@Override
		public String toString() {
			return empty() ? "empty" : left + "," + top + " " + width() + "x" + height();
		}
	}
}
