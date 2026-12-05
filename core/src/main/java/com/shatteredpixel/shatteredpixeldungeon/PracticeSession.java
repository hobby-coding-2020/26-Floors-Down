/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon;

import java.util.function.BooleanSupplier;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.utils.PersistenceIsolation;
import com.watabou.utils.PlatformSupport.PracticeMode;

/** One disposable process/run. Closing the capability never removes the persistence guard. */
public final class PracticeSession {
    public enum ExchangeGround { FLOOR, PIT, TRAP }
    public enum Result { FINISHED, EXITED, RETRY }
    public interface Exit { void leave(boolean retry); }
    public interface ResultExit { void leave(Result result); }
    private static Session current;
    private PracticeSession() { }

    public static synchronized Session install(PersistenceIsolation.Scope scope, PracticeMode mode, Exit exit) {
        if (exit == null) throw new IllegalStateException("Practice exit required");
        return installResult(scope, mode, result -> exit.leave(result == Result.RETRY));
    }
    public static synchronized Session installResult(PersistenceIsolation.Scope scope, PracticeMode mode, ResultExit exit) {
        if (scope == null || !scope.isActive() || exit == null) throw new IllegalStateException("Practice requires isolation");
        if (!PracticeMode.availableFromTitle(mode, true) && (mode != PracticeMode.ADS_TEST
                || !com.shatteredpixel.shatteredpixeldungeon.services.ads.RewardedAds.isolatedAt(scope.rootDirectory()))) {
            throw new IllegalArgumentException("Practice mode unavailable");
        }
        if (active()) throw new IllegalStateException("Practice already active");
        return current = new Session(scope::isActive, mode, exit);
    }
    /** A fresh browser VM owns a disposable in-memory filesystem until navigation. */
    public static synchronized void installWebTutorial(BooleanSupplier isolated, ResultExit exit) {
        if (!com.watabou.utils.DeviceCompat.isWeb() || !isolated.getAsBoolean() || exit == null || active()) {
            throw new IllegalStateException("Tutorial requires an isolated browser runtime");
        }
        current = new Session(isolated, PracticeMode.TUTORIAL, exit);
    }
    public static synchronized boolean selectingBuild(Session session) {
        return live(session) && session.mode == PracticeMode.BUILD_TEST && !session.started;
    }
    public static synchronized boolean buildTest() {
        return live(current) && current.mode == PracticeMode.BUILD_TEST;
    }
    public static synchronized boolean fusionTest() {
        return live(current) && current.mode == PracticeMode.FUSION_TEST;
    }
    public static synchronized boolean exchangeTest() {
        return live(current) && current.mode == PracticeMode.EXCHANGE_TEST;
    }
    public static synchronized boolean prepareExchange(Session session, ExchangeGround ground) {
        if (!live(session) || session.mode != PracticeMode.EXCHANGE_TEST || session.started || ground == null) return false;
        session.exchangeGround = ground;
        return prepare(session);
    }
    public static synchronized boolean deathTest() {
        return live(current) && current.mode == PracticeMode.DEATH_TEST;
    }
    public static synchronized boolean tutorial() {
        return live(current) && current.mode == PracticeMode.TUTORIAL;
    }
    /** Includes late callbacks between pressing Finish and closing the isolated runtime. */
    public static synchronized boolean blocksUnlocks() {
        return tutorialRuntime();
    }
    /** The whole tutorial runtime, including late callbacks after Finish. */
    public static synchronized boolean tutorialRuntime() {
        return active() && current.mode == PracticeMode.TUTORIAL;
    }
    /** The live map's guide state, independent of the legacy stored intro preference. */
    public static synchronized boolean intro() {
        return tutorial() && Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.TutorialLevel
                && ((com.shatteredpixel.shatteredpixeldungeon.levels.TutorialLevel) Dungeon.level).guidePending();
    }
    public static synchronized Session capture() { return active() ? current : null; }
    public static synchronized boolean active() { return current != null && current.isolated.getAsBoolean(); }
    public static synchronized boolean live(Session session) {
        return session != null && current == session && session.isolated.getAsBoolean() && !session.exiting;
    }
    public static synchronized boolean prepare(Session session) {
        if (!live(session) || session.started
                || (session.mode == PracticeMode.EXCHANGE_TEST && session.exchangeGround == null)
                || (session.mode == PracticeMode.BUILD_TEST && !BuildTestState.queued(session))) return false;
        session.started = true;
        // Fresh process only: never choose a slot from normal progress or reuse cached records.
        Dungeon.hero = null;
        Dungeon.daily = Dungeon.dailyReplay = false;
        GamesInProgress.curSlot = 1;
        GamesInProgress.selectedClass = HeroClass.SOULCASTER;
        SPDSettings.challenges(0);
        SPDSettings.intro(session.mode == PracticeMode.TUTORIAL);
        Dungeon.initSeed();
        InterlevelScene.mode = InterlevelScene.Mode.DESCEND;
        return true;
    }
    public static synchronized boolean complete(Session session) {
        if (!live(session) || !session.started || session.completed || session.mode != PracticeMode.TUTORIAL
                || com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel.soulIntroLevel() == null
                || !com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel.soulIntroLevel().soulIntroComplete()) return false;
        session.completed = true;
        return true;
    }
    public static synchronized boolean completed(Session session) {
        return live(session) && session.completed;
    }
    public static boolean finish(Session session) {
        return completed(session) && leave(session, Result.FINISHED);
    }
    public static boolean leave(Session session, boolean retry) {
        return leave(session, retry ? Result.RETRY : Result.EXITED);
    }
    private static boolean leave(Session session, Result result) {
        ResultExit exit;
        synchronized (PracticeSession.class) {
            if (!live(session)) return false;
            session.exiting = true;
            exit = session.exit;
        }
        exit.leave(result);
        return true;
    }
    public static final class Session {
        private final BooleanSupplier isolated;
        public final PracticeMode mode;
        private ExchangeGround exchangeGround;
        public ExchangeGround exchangeGround() { return exchangeGround; }
        private final ResultExit exit;
        private boolean started, completed, exiting;
        private Session(BooleanSupplier isolated, PracticeMode mode, ResultExit exit) {
            this.isolated = isolated; this.mode = mode; this.exit = exit;
        }
    }
}
