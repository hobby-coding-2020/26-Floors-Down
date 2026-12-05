/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SoulSoldiers;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulImprint;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SoulSpriteTexture;
import com.watabou.noosa.Group;
import com.watabou.utils.Reflection;

/** A scene decoration and inspection token. Never links to or schedules the held soldier. */
public final class ParkedSoul {
    public final SoulOrb orb;
    public final SoulImprint imprint;
    public ParkedSoul(SoulOrb orb, SoulImprint imprint) { this.orb = orb; this.imprint = imprint; }
    public static java.util.List<ParkedSoul> allCurrent() {
        java.util.List<ParkedSoul> result = new java.util.ArrayList<>();
        SoulOrb orb = SoulOrb.ownedAnchorOrb(Dungeon.hero);
        if (orb != null && Dungeon.level != null) for (SoulImprint imprint : orb.parkedImprints())
            if (imprint.parkedDepth() == Dungeon.depth && imprint.parkedBranch() == Dungeon.branch
                    && Dungeon.level.insideMap(imprint.parkedPos())) result.add(new ParkedSoul(orb, imprint));
        return result;
    }
    public static ParkedSoul current() {
        java.util.List<ParkedSoul> all = allCurrent();
        return all.isEmpty() ? null : all.get(0);
    }
    public String description() { return orb.parkedDescription(imprint); }
    public void addTo(Group group) {
        Class<? extends CharSprite> type = SoulSoldiers.prototypeSpriteClass(imprint.mobClass());
        if (type == null) return;
        final int pos = imprint.parkedPos();
        CharSprite sprite = Reflection.newInstance(type);
        SoulSpriteTexture.applySoulTexture(sprite);
        sprite.idle();
        sprite.place(pos);
        sprite.alpha(0.4f);
        group.add(sprite);
        // The projection remains decoration; scouting comes from the imprint's data.
        group.add(new com.watabou.noosa.Gizmo() {
            @Override public void update() {
                sprite.visible = Dungeon.level != null && Dungeon.level.heroFOV[pos];
            }
        });
        sprite.visible = Dungeon.level.heroFOV[pos];
    }
}
