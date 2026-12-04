/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

/**
 * Bakes the Soul Soldier treatment into a runtime copy of a monster's own sprite sheet.
 *
 * A Soul Soldier must reuse the sheet of the monster it was harvested from, so no new art may be
 * added for it. A uniform runtime tint satisfies that but shifts every pixel by the same amount,
 * which collapses the silhouette edge and the eyes into the body. Deriving a second texture once,
 * per pixel, keeps both readable while the source sheet is only ever read — which matters because
 * several sheets are shared between monster variants, the rat's between the ordinary, albino and
 * fetid rat among them. Every constant below was measured on that rat sheet; the treatment itself
 * is per pixel and makes no assumption about which monster a sheet belongs to.
 */
public final class SoulSpriteTexture {

	/** Cyan identity shared by every Soul surface; the body is pushed toward this. */
	public static final int SOUL_COLOR = 0x00D8D8;

	/**
	 * How far a body pixel travels toward {@link #SOUL_COLOR}. 0.75 reproduces exactly what the
	 * removed runtime tint produced, so the body reads as it already did and the only visible
	 * changes are the outline and the eyes.
	 */
	public static final float BODY_TINT_STRENGTH = 0.75f;

	/**
	 * The eye colour on the shared rat sheet. It occurs 22 times, two pixels in each of the eleven
	 * living frames, and never in the four death frames, so death frames simply grow no soul eyes.
	 * A sheet which does not use this exact tone simply grows no soul eyes either, and reads as an
	 * ordinary cyan silhouette.
	 */
	public static final int EYE_SOURCE_COLOR = 0xFF674C;

	/**
	 * The identity cyan at full value, lifted halfway to white. Two pixels have to read as eyes
	 * against a body that tints to roughly 0x22B8B4, so they need value rather than more hue.
	 */
	public static final int EYE_COLOR = 0x80FFFF;

	/**
	 * An opaque source pixel this dark or darker is silhouette edge or contact shadow rather than
	 * body. On the rat sheet the outline is 0x523C26 at luminance 64 and the darkest interior tones
	 * are far below it, while the lightest body shading is 0x554839 at luminance 74.
	 */
	public static final int OUTLINE_MAX_LUMINANCE = 70;

	/**
	 * The fraction of the tinted colour an outline pixel keeps. Low enough that a one pixel edge
	 * separates the shadow from the body, high enough that the edge stays cyan instead of black.
	 */
	public static final float OUTLINE_DARKEN = 0.45f;

	private static final String TEXTURE_KEY_PREFIX = "soul_soldier:";

	private SoulSpriteTexture() {
	}

	/**
	 * Swaps a live sprite onto the soul treated copy of whatever sheet it is currently drawing from,
	 * deriving that copy on the first sprite of its kind and reusing it afterwards.
	 *
	 * <p>A Soul Soldier is the real monster, so it keeps the real monster's sprite class and its
	 * animations; only the pixels those frames point at change. The derived sheet is keyed by sprite
	 * class rather than by sheet path, so it cannot drift from what the sprite actually loaded, and
	 * variants which share one sheet still each read that shared sheet without writing to it. The
	 * assignment is deliberately not {@code Image.texture(...)}, which would reset the current frame
	 * to the whole sheet; the derived sheet is the same size, so every frame stays valid.
	 *
	 * <p>Returns {@code false}, leaving the sprite untouched, when there is nothing to derive from —
	 * a headless test, or a sheet which failed to load — so a Soul Soldier still renders as the
	 * plain monster rather than not at all.
	 */
	public static synchronized boolean applySoulTexture( Image sprite ) {

		if (sprite == null) {
			return false;
		}

		try {
			SmartTexture source = sprite.texture;
			if (source == null) {
				return false;
			}

			String key = TEXTURE_KEY_PREFIX + sprite.getClass().getName();
			if (TextureCache.contains( key )) {
				sprite.texture = TextureCache.get( key );
				return true;
			}

			// read only: this pixmap backs the shared sheet and must survive untouched
			Pixmap sourcePixels = source.bitmap;
			if (sourcePixels == null) {
				return false;
			}

			int width = sourcePixels.getWidth();
			int height = sourcePixels.getHeight();

			SmartTexture derived = TextureCache.create( key, width, height );
			// TextureCache.create hands back a linearly filtered texture, sprite sheets are not
			derived.filter( Texture.NEAREST, Texture.NEAREST );
			derived.wrap( Texture.CLAMP, Texture.CLAMP );

			try {
				copySoulPixels( sourcePixels, derived.bitmap, width, height );
			} catch (Exception e) {
				// never leave a half written sheet cached under the key
				TextureCache.remove( key );
				throw e;
			}

			sprite.texture = derived;
			return true;

		} catch (Exception e) {
			Game.reportException( e );
			return false;
		}
	}

	private static void copySoulPixels( Pixmap source, Pixmap target, int width, int height ) {

		int[] pixels = new int[width * height];
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				pixels[y * width + x] = source.getPixel( x, y );
			}
		}

		int[] soul = soulPixels( pixels );

		target.setBlending( Pixmap.Blending.None );
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				target.drawPixel( x, y, soul[y * width + x] );
			}
		}
	}

	/**
	 * The soul treatment applied to a whole sheet. The argument is only read; the treated pixels
	 * are returned in a new array so the source sheet cannot be altered in place.
	 */
	public static int[] soulPixels( int[] source ) {
		int[] result = new int[source.length];
		for (int i = 0; i < source.length; i++) {
			result[i] = soulPixel( source[i] );
		}
		return result;
	}

	/** The soul treatment applied to one RGBA8888 pixel, as {@link Pixmap} stores them. */
	public static int soulPixel( int rgba8888 ) {

		int alpha = rgba8888 & 0xFF;
		if (alpha == 0) {
			// a fully transparent pixel is outside the silhouette and stays exactly as it was
			return rgba8888;
		}

		int rgb = (rgba8888 >>> 8) & 0xFFFFFF;
		if (rgb == EYE_SOURCE_COLOR) {
			return (EYE_COLOR << 8) | alpha;
		}

		int red = (rgb >> 16) & 0xFF;
		int green = (rgb >> 8) & 0xFF;
		int blue = rgb & 0xFF;

		float scale = luminance( red, green, blue ) <= OUTLINE_MAX_LUMINANCE ? OUTLINE_DARKEN : 1f;

		return (soulChannel( red, (SOUL_COLOR >> 16) & 0xFF, scale ) << 24)
				| (soulChannel( green, (SOUL_COLOR >> 8) & 0xFF, scale ) << 16)
				| (soulChannel( blue, SOUL_COLOR & 0xFF, scale ) << 8)
				| alpha;
	}

	private static int soulChannel( int source, int soul, float scale ) {
		float tinted = source * (1f - BODY_TINT_STRENGTH) + soul * BODY_TINT_STRENGTH;
		return Math.max( 0, Math.min( 0xFF, Math.round( tinted * scale ) ) );
	}

	private static int luminance( int red, int green, int blue ) {
		return (red * 299 + green * 587 + blue * 114) / 1000;
	}
}
