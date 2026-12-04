/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.soulcaster.SoulGuard;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.IsolatedSoldierPresets;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import java.util.ArrayList;
import java.util.List;

/** Authority belongs to the disposable session and its exact hero, never to an ordinary save. */
public final class FusionTestState {
    private static PracticeSession.Session owner;
    private static Hero ownedHero;
    private static long seed;
    private static FreshSoldiers permit;
    private static boolean guidePending;
    private FusionTestState() { }

    static boolean initializeFreshGame() {
        if (!PracticeSession.fusionTest()) return false;
        if (Dungeon.hero != null || GamesInProgress.curSlot != 1 || !GamesInProgress.slotPathUnused(1)
                || GamesInProgress.selectedClass != HeroClass.SOULCASTER) {
            throw new IllegalStateException("Fusion practice requires a fresh isolated slot");
        }
        Dungeon.init();
        Hero hero = Dungeon.hero;
        IsolatedTestState.applyTargetLevel(hero, 30);
        IsolatedTestState.prepareSoulcaster(hero, HeroSubClass.SOULBINDER, SoulGuard.class);
        ((ClassArmor)hero.belongings.armor).charge = 100;
        owner = PracticeSession.capture();
        ownedHero = hero;
        seed = Dungeon.seed;
        guidePending = true;
        SoulOrb orb = (SoulOrb)hero.belongings.artifact;
        permit = new FreshSoldiers(orb);
        try { orb.initializeFusionSoldiers(permit); }
        finally { permit = null; }
        return true;
    }

    public static boolean active(PracticeSession.Session session) {
        return session != null && session == owner && PracticeSession.fusionTest()
                && PracticeSession.live(owner) && Dungeon.hero == ownedHero
                && ownedHero != null && GamesInProgress.curSlot == 1;
    }

    /** One cue per fresh child, retained across scene and hero reconstruction. */
    public static boolean takeGuide() {
        if (!guidePending || !active(owner)
                || !(Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.FusionPracticeLevel)) return false;
        guidePending = false;
        return true;
    }

    static void restored(int slot) {
        Hero hero = Dungeon.hero;
        if (slot == 1 && GamesInProgress.curSlot == 1 && PracticeSession.live(owner)
                && PracticeSession.fusionTest() && Dungeon.seed == seed && hero != null
                && hero.heroClass == HeroClass.SOULCASTER && hero.subClass == HeroSubClass.SOULBINDER
                && hero.armorAbility instanceof SoulGuard) ownedHero = hero;
    }

    public static final class FreshSoldiers {
        private final SoulOrb orb;
        private boolean consumed;
        private FreshSoldiers(SoulOrb orb) { this.orb = orb; }
        public List<IsolatedSoldierPresets.Preset> consume(SoulOrb target) {
            if (this != permit || consumed || target != orb || !active(owner) || ownedHero.belongings.artifact != orb
                    || orb.storedSoulCount() != 0 || orb.level() != 10 || orb.currentCharge() != 10
                    || Dungeon.depth != 1 || !GamesInProgress.slotPathUnused(1)) {
                throw new IllegalStateException("Fusion soldier permit expired");
            }
            consumed = true;
            List<IsolatedSoldierPresets.Preset> result = new ArrayList<>();
            for (IsolatedSoldierPresets.Preset preset : IsolatedSoldierPresets.presets()) {
                if (preset.rank() == 0) result.add(preset);
            }
            return result;
        }
    }
}
