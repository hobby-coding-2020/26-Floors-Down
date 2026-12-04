/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.services.ads.RewardedAds;
import com.shatteredpixel.shatteredpixeldungeon.services.ads.RewardedRevival;
import com.shatteredpixel.shatteredpixeldungeon.services.ads.StartingSupplies;
import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;
import com.watabou.utils.PlatformSupport.PracticeMode;

/** One transient test action; all death, protection, Ankh and reward rules remain native. */
public final class PracticeDeathTest {
    private final PracticeSession.Session session;
    private final Hero hero;
    private final Level level;
    private final Scene scene;
    private final int slot, depth, branch;
    private boolean submitted;
    private PracticeDeathTest(PracticeSession.Session session) {
        this.session = session; hero = Dungeon.hero; level = Dungeon.level; scene = Game.scene();
        slot = GamesInProgress.curSlot; depth = Dungeon.depth; branch = Dungeon.branch;
    }
    public static PracticeDeathTest capture() {
        PracticeSession.Session session = PracticeSession.capture();
        if (session == null || session.mode != PracticeMode.ADS_TEST) return null;
        PracticeDeathTest tool = new PracticeDeathTest(session);
        return tool.available() ? tool : null;
    }
    private boolean ready() {
        return PracticeSession.live(session) && session.mode == PracticeMode.ADS_TEST
                && RewardedAds.isolatedSession() != null
                && Dungeon.hero == hero && hero != null && hero.isAlive() && hero.ready
                && hero.curAction == null && hero.paralysed == 0
                && Dungeon.level == level && level != null && Game.scene() == scene && scene instanceof GameScene
                && !Game.switchingScene() && GamesInProgress.curSlot == slot
                && Dungeon.depth == depth && Dungeon.branch == branch
                && !StartingSupplies.blocksGameplay() && !RewardedRevival.blocksGameplay();
    }
    public boolean available() { return !submitted && ready(); }
    public boolean submit() {
        synchronized (PracticeSession.class) {
            if (!available()) return false;
            submitted = true;
            hero.curAction = new Action(this);
            hero.next();
            return true;
        }
    }
    public static final class Action extends HeroAction {
        private final PracticeDeathTest tool;
        private boolean used;
        private Action(PracticeDeathTest tool) { this.tool = tool; }
        /** Hero.act alone dispatches; submitting or reopening the menu causes no damage. */
        public boolean execute(Hero actor) {
            synchronized (PracticeSession.class) {
                if (used || actor.curAction != this) return false;
                used = true; actor.curAction = null;
                if (actor != tool.hero || !tool.ready()) return false;
                actor.busy();
                actor.spendConstant(Actor.TICK);
            }
            // Native damage may dispatch presentation/lifecycle work: do not retain the session monitor.
            actor.damage(10000, new Poison());
            return true;
        }
    }
}
