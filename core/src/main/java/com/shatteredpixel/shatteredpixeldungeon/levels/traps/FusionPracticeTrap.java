/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PracticeSession;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.levels.FusionPracticeLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/** Hero occupancy alone grants activation. Item presses and newly spawned mobs cannot chain it. */
public class FusionPracticeTrap extends Trap {
    private int kind;
    { color = TEAL; shape = WAVES; disarmedByActivation = false; canBeHidden = false; }
    public FusionPracticeTrap() { }
    public FusionPracticeTrap(int kind) { this.kind = kind; }
    @Override public void trigger() {
        if (allowed()) super.trigger();
    }
    private boolean allowed() {
        return (PracticeSession.fusionTest() || PracticeSession.deathTest()) && Dungeon.level instanceof FusionPracticeLevel
                && ((FusionPracticeLevel)Dungeon.level).heroPress(pos);
    }
    @Override public void activate() {
        if (!allowed()) return;
        FusionPracticeLevel level = (FusionPracticeLevel)Dungeon.level;
        int[] cells = level.spawnCells(kind);
        for (int cell : cells) {
            if (!level.passable[cell] || Actor.findChar(cell) != null || level.findMob(cell) != null
                    || level.traps.get(cell) != null) {
                GLog.w(Messages.get(this, "blocked"));
                return;
            }
        }
        for (int cell : cells) {
            Mob mob = kind == 1 ? new Warlock() : new Brute();
            mob.pos = cell;
            mob.state = mob.WANDERING;
            GameScene.add(mob, 1f);
        }
    }
    @Override public String name() { return Messages.get(this, "name_" + kind); }
    @Override public String desc() { return Messages.get(this, "desc_" + kind); }
    @Override public void storeInBundle(Bundle bundle) { super.storeInBundle(bundle); bundle.put("fusion_kind", kind); }
    @Override public void restoreFromBundle(Bundle bundle) { super.restoreFromBundle(bundle); kind = Math.max(0, Math.min(2, bundle.getInt("fusion_kind"))); }
}
