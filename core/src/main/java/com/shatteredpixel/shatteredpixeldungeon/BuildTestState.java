/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.IsolatedSoldierPresets;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;

/** Transient authority for one new build in one disposable practice process; never saved to a hero. */
public final class BuildTestState {
    private static Request pending;
    private static PracticeSession.Session owner;
    private static Hero ownedHero;
    private static Request ownedRequest;
    private static long ownedSeed;
    private static FreshSoldiers freshSoldiers;
    private BuildTestState() { }

    /** Called only by the child's selector. Reused, stale and occupied selectors fail before mutation. */
    public static boolean start(PracticeSession.Session session, HeroSubClass subClass,
            Class<? extends ArmorAbility> ability, boolean maxed) {
        synchronized (PracticeSession.class) {
            if (!PracticeSession.selectingBuild(session) || Dungeon.hero != null
                    || IsolatedTestMode.menuAvailable() || !GamesInProgress.slotPathUnused(1)) return false;
            if (!IsolatedTestState.isProgressionPresetChoice(subClass, ability)) return false;
            pending = new Request(session, subClass, ability, maxed);
            if (!PracticeSession.prepare(session)) { pending = null; return false; }
            return true;
        }
    }

    static boolean queued(PracticeSession.Session session) {
        return pending != null && pending.session == session;
    }

    /** Runs at the same null-hero seam as ordinary initialization, before any floor is generated. */
    static boolean initializeFreshGame() {
        synchronized (PracticeSession.class) {
            if (!PracticeSession.buildTest()) { pending = null; return false; }
            Request request = pending;
            pending = null;
            if (request == null || !PracticeSession.live(request.session) || Dungeon.hero != null
                    || GamesInProgress.curSlot != 1 || !GamesInProgress.slotPathUnused(1)
                    || GamesInProgress.selectedClass != HeroClass.SOULCASTER
                    || IsolatedTestMode.menuAvailable()) {
                throw new IllegalStateException("Build test requires its exact fresh session and unused slot");
            }
            Dungeon.init();
            Hero hero = Dungeon.hero;
            IsolatedTestState.applyTargetLevel(hero, 30);
            IsolatedTestState.prepareSoulcaster(hero, request.subClass, request.ability);
            ((ClassArmor)hero.belongings.armor).charge = 100;
            owner = request.session;
            ownedHero = hero;
            ownedRequest = request;
            ownedSeed = Dungeon.seed;
            SoulOrb orb = (SoulOrb)hero.belongings.artifact;
            freshSoldiers = new FreshSoldiers(request, hero, orb);
            try { orb.initializeBuildSoldiers(freshSoldiers); }
            finally { freshSoldiers = null; }
            // Use native upgrade hooks, including passive effects, instead of writing talent maps.
            if (request.maxed) for (java.util.LinkedHashMap<Talent, Integer> tier : hero.talents) {
                for (Talent talent : tier.keySet()) {
                    while (hero.pointsInTalent(talent) < talent.maxPoints()) hero.upgradeTalent(talent);
                }
            }
            return true;
        }
    }

    /** Called only after native load from this guarded child's exact prepared slot. */
    static void restored(int slot) {
        synchronized (PracticeSession.class) {
            Hero hero = Dungeon.hero;
            if (slot == 1 && GamesInProgress.curSlot == 1 && ownedRequest != null
                    && PracticeSession.live(owner) && PracticeSession.buildTest()
                    && Dungeon.seed == ownedSeed && hero != null && hero.lvl == 30
                    && hero.heroClass == HeroClass.SOULCASTER && hero.subClass == ownedRequest.subClass
                    && hero.armorAbility != null && hero.armorAbility.getClass() == ownedRequest.ability) {
                ownedHero = hero;
            }
        }
    }

    /** -1 delegates to ordinary point rules. Only this live session's exact prepared hero qualifies. */
    public static int talentPool(Hero hero, int tier) {
        synchronized (PracticeSession.class) {
            if (hero == null || hero != ownedHero || hero != Dungeon.hero
                    || !PracticeSession.live(owner) || !PracticeSession.buildTest()
                    || GamesInProgress.curSlot != 1 || tier < 1 || tier > hero.talents.size()) return -1;
            int points = 0;
            for (Talent talent : hero.talents.get(tier - 1).keySet()) points += talent.maxPoints();
            return points;
        }
    }

    public static final class FreshSoldiers {
        private final Request request;
        private final Hero hero;
        private final SoulOrb orb;
        private boolean consumed;
        private FreshSoldiers(Request request, Hero hero, SoulOrb orb) {
            this.request = request; this.hero = hero; this.orb = orb;
        }
        public IsolatedSoldierPresets.Preset consume(SoulOrb target) {
            synchronized (PracticeSession.class) {
                if (this != freshSoldiers || consumed || target != orb || hero != ownedHero
                        || hero != Dungeon.hero || hero.belongings.artifact != orb
                        || !PracticeSession.live(request.session) || !PracticeSession.buildTest()
                        || Dungeon.depth != 1 || Dungeon.branch != 0 || !Dungeon.generatedLevels.isEmpty()
                        || GamesInProgress.curSlot != 1 || !GamesInProgress.slotPathUnused(1)
                        || orb.level() != 10 || orb.currentCharge() != 10 || orb.storedSoulCount() != 0
                        || orb.hasSoulAnchor()) throw new IllegalStateException("Build soldier permit expired");
                consumed = true;
                // Two ordinary identical species support both Commander summoning and Binder merging.
                return IsolatedSoldierPresets.require("rat-rank-0");
            }
        }
    }

    private static final class Request {
        final PracticeSession.Session session;
        final HeroSubClass subClass;
        final Class<? extends ArmorAbility> ability;
        final boolean maxed;
        Request(PracticeSession.Session session, HeroSubClass subClass,
                Class<? extends ArmorAbility> ability, boolean maxed) {
            this.session = session; this.subClass = subClass; this.ability = ability; this.maxed = maxed;
        }
    }
}
