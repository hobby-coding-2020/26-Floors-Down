/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SoulSpriteTexture;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Halo;

/** A quiet, sprite-owned marker for the duration of Soul Fusion. */
public class SoulFusionHalo extends Halo {
	private final CharSprite target;
	private float phase;

	public SoulFusionHalo(CharSprite target) {
		super(13f, SoulSpriteTexture.SOUL_COLOR, 0.24f);
		this.target = target;
		updatePosition();
	}

	@Override
	public void update() {
		super.update();
		if (!target.alive || target.parent == null || target.ch == null
				|| target.ch.sprite != target || !target.ch.isAlive()) {
			killAndErase();
			return;
		}
		phase = (phase + Game.elapsed * 2f) % ((float)Math.PI * 2f);
		updatePosition();
	}

	private void updatePosition() {
		float pulse = (float)Math.sin(phase);
		radius(13f + pulse * 0.6f);
		scale.y *= 0.75f;
		alpha((0.24f + pulse * 0.04f) * target.am);
		point(target.x + target.width() / 2f, target.y + target.height() * 0.7f);
		visible = target.visible;
	}

	@Override
	public void draw() {
		Blending.setLightMode();
		super.draw();
		Blending.setNormalMode();
	}
}
