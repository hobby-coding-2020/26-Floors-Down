/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.services.ads;

import com.shatteredpixel.shatteredpixeldungeon.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import static com.shatteredpixel.shatteredpixeldungeon.services.ads.RunAdState.Death.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.ads.RewardedAdProvider.*;

/** Pauses before native death removal. Provider events only mutate at a quiescent scene boundary. */
public final class RewardedRevival {
    private static RunAdState bound;
    private static RewardedAdController controller;
    private static Request request;
    private static final AdEventQueue events = new AdEventQueue();
    private static boolean saveError, freshCapture, cleanedInMemory, finalizing;
    private static Hero capturedHero;
    private static Level capturedFloor;
    private static int capturedDepth, capturedBranch;
    private static String status = "";
    private static AdOfferWindow window;
    private static String windowKey;
    private RewardedRevival() { }

    public static void revoke() {
        if (controller != null) controller.cancel();
        controller = null;
        bound = null;
        request = null;
        events.clear();
        saveError = freshCapture = cleanedInMemory = finalizing = false;
        capturedHero = null; capturedFloor = null;
        status = "";
        dismiss();
    }
    public static void bind() {
        bound = Dungeon.adState;
        if (bound == null || bound.slot < 1) {
            RewardedAds.prepareForRun(null);
            return;
        }
        controller = RewardedAds.controller();
        controller.beginRun(bound.runId, bound.slot);
        if (bound.death == WATCHING) bound.death = OFFER;
        RewardedAds.prepareForRun(bound);
    }
    private static boolean current() {
        return bound != null && bound.slot > 0 && bound == Dungeon.adState && bound.slot == GamesInProgress.curSlot;
    }
    public static boolean blocksGameplay() {
        return current() && (bound.unsaved || (bound.death != NONE && bound.death != APPLIED && bound.death != ANKH_APPLIED));
    }
    public static boolean finalizing() { return finalizing; }

    public static boolean capture(Hero hero, Object cause) {
        if (!current() || hero != Dungeon.hero) return false;
        if (blocksGameplay() && bound.death != NONE) return true;
        // Ads the platform keeps withholding open no offer; the native Ankh or death follows.
        if (bound.reviveUsed || RewardedAds.activeSession() == null
                || controller == null || !controller.offerable(Placement.REVIVE)
                || (bound.choice != RunAdState.Choice.APPLIED && bound.choice != RunAdState.Choice.SKIPPED)) return false;
        status = "";
        bound.upgrade();
        bound.death = OFFER;
        bound.deathCause = cause instanceof Class ? (Class) cause : cause == null ? Hero.class : cause.getClass();
        bound.deathBadges.clear();
        bound.bones = null;
        bound.unsaved = true;
        freshCapture = true;
        capturedHero = hero; capturedFloor = Dungeon.level;
        capturedDepth = Dungeon.depth; capturedBranch = Dungeon.branch;
        hero.interrupt();
        hero.ready = false;
        // Execute original Doom once while its instance-specific source values are still available.
        // All irreversible effects are intercepted below; no dead object is retained or serialized.
        if (cause instanceof Hero.Doom) ((Hero.Doom)cause).onDeath();
        return true;
    }
    public static boolean captureFailure(Object cause) {
        if (!current() || bound.death == NONE || bound.death == APPLIED || bound.death == ANKH_APPLIED) return false;
        if (bound.death == OFFER || bound.death == WATCHING) {
            bound.deathCause = cause instanceof Class ? (Class)cause : cause == null ? Hero.class : cause.getClass();
            bound.unsaved = true;
        }
        return true;
    }
    public static boolean captureBadge(Badges.Badge badge) {
        if (!current() || bound.death == NONE || bound.death == APPLIED || bound.death == ANKH_APPLIED) return false;
        if (bound.deathBadges.add(badge.name())) bound.unsaved = true;
        return true;
    }
    public static void prepareBones() { bound.bones = Bones.prepareRewarded(); }

    public static void update() {
        if (bound != null && !current()) { revoke(); return; }
        if (!current() || Dungeon.level == null || Dungeon.hero == null || Actor.processing()) return;
        events.drain();
        if (saveError) return;
        if (bound.death == OFFER && bound.unsaved) persist();
        else if (bound.death == EARNED || (bound.death == APPLIED && bound.unsaved)) settle();
        else if (bound.death == ANKH || (bound.death == ANKH_APPLIED && bound.unsaved)) settleAnkh();
        else if (bound.death == ENDING || bound.death == CLEANED) finish();
        if (blocksGameplay()) Dungeon.hero.ready = false;
    }
    static void watch() {
        if (!current() || bound.death != OFFER || bound.unsaved || request != null) return;
        final RunAdState state = bound;
        final Hero hero = Dungeon.hero;
        final Level floor = Dungeon.level;
        try {
            controller.show(Placement.REVIVE, new Callback() {
                private void dispatch(Request incoming, Runnable action) {
                    events.add(() -> {
                        if (current() && bound == state && Dungeon.hero == hero && Dungeon.level == floor
                                && request == incoming && incoming.placement == Placement.REVIVE
                                && incoming.runId.equals(state.runId) && incoming.slot == state.slot
                                && incoming.requestId.equals(state.reviveRequest)) action.run();
                    });
                }
                public void onReward(Request incoming) {
                    dispatch(incoming, () -> {
                        if (state.death != WATCHING) return;
                        state.death = EARNED;
                        RewardedAds.prepareForRun(state);
                        state.unsaved = true;
                        settle();
                    });
                }
                public void onClosed(Request incoming) { dispatch(incoming, () -> ended("cancelled")); }
                public void onFailed(Request incoming, Failure failure) {
                    dispatch(incoming, () -> ended(failure == Failure.NO_INVENTORY ? "no_inventory"
                            : failure == Failure.NETWORK_UNAVAILABLE ? "network" : "show_failed"));
                }
            }, incoming -> {
                request = incoming;
                state.reviveRequest = incoming.requestId;
                state.death = WATCHING;
                state.unsaved = true;
                if (!persist()) throw new UncheckedIOException(new IOException("Revival request not durable"));
                status = "watching";
            });
        } catch (UncheckedIOException failure) { request = null; saveError = true; }
    }
    private static void ended(String message) {
        request = null;
        if (bound.death != WATCHING) return;
        bound.death = OFFER;
        bound.unsaved = true;
        status = message;
        persist();
    }
    private static void settle() {
        if (bound.death == EARNED) {
            if (!persist()) return; // Earned receipt precedes all HP/buff mutation.
            bound.unsaved = true;
            Dungeon.hero.HP = Dungeon.hero.HT / 4;
            // A scene rebuilt during the ad may have locked this sprite in its death animation.
            if (Dungeon.hero.sprite instanceof HeroSprite) ((HeroSprite) Dungeon.hero.sprite).updateArmor();
            if (Dungeon.hero.sprite != null) Dungeon.hero.sprite.visible = true;
            PotionOfHealing.cure(Dungeon.hero);
            Buff.prolong(Dungeon.hero, Invulnerability.class, Invulnerability.DURATION);
            bound.reviveUsed = true;
            bound.death = APPLIED;
            bound.deathBadges.clear();
            bound.bones = null;
        }
        if (bound.death == APPLIED && persist()) {
            request = null;
            Dungeon.hero.ready = true;
            dismiss();
        }
    }
    static void end() {
        events.drain(); // Honor any reward already received before the fallback tap.
        if (!current() || (bound.death != OFFER && bound.death != WATCHING) || bound.unsaved) return;
        controller.cancel();
        request = null;
        bound.death = Dungeon.hero.revivalAnkh() == null ? ENDING : ANKH;
        RewardedAds.prepareForRun(bound);
        bound.unsaved = true;
        if (persist()) {
            if (bound.death == ANKH) settleAnkh(); else finish();
        }
    }
    private static void settleAnkh() {
        if (bound.death == ANKH) {
            if (!persist()) return; // Durable choice precedes any native item/stat mutation.
            Ankh ankh = Dungeon.hero.revivalAnkh();
            if (ankh == null) { // A checkpoint must retain its chosen native item.
                saveError = true;
                bound.unsaved = true;
                return;
            }
            // Doom ran at capture; ordinary Ankh keeps its native death badges, blessed discards them.
            Dungeon.hero.useAnkh(ankh, null, true);
            if (ankh.isBlessed()) {
                if (Dungeon.hero.sprite instanceof HeroSprite) ((HeroSprite) Dungeon.hero.sprite).updateArmor();
                if (Dungeon.hero.sprite != null) Dungeon.hero.sprite.visible = true;
            }
            if (!ankh.isBlessed()) Badges.applyDeathCandidates(bound.deathBadges);
            bound.deathBadges.clear();
            bound.bones = null;
            bound.death = ANKH_APPLIED;
            bound.unsaved = true;
        }
        try {
            // Death badges for an ordinary Ankh are native global effects and are idempotent.
            if (Dungeon.hero.HP <= 0) Badges.saveGlobalChecked();
        } catch (IOException failure) { saveError = true; bound.unsaved = true; return; }
        if (bound.death == ANKH_APPLIED && persist()) {
            dismiss();
            if (Dungeon.hero.HP > 0) Dungeon.hero.ready = true;
            else Dungeon.hero.showAnkhResurrection(Dungeon.hero.revivalAnkh());
        }
    }
    private static void finish() {
        if (bound.death == ENDING) {
            if (!persist()) return; // Native cleanup can only follow a durable End choice.
            if (!cleanedInMemory) {
                finalizing = true;
                try { Dungeon.hero.finishRewardedDeath(); }
                finally { finalizing = false; }
                cleanedInMemory = true;
            }
            bound.death = CLEANED;
            bound.unsaved = true;
        }
        if (bound.death != CLEANED || !persist()) return;
        try {
            Bones.writeRewarded(bound.bones);
            Badges.applyDeathCandidates(bound.deathBadges);
            Badges.saveGlobalChecked();
            Dungeon.updateLevelExplored();
            Statistics.gameWon = false;
            Rankings.INSTANCE.submitRewarded(bound.runId, bound.slot, bound.deathCause);
            Dungeon.deleteRewardedGame(bound.slot);
            dismiss();
            revoke();
            GameScene.gameOver();
            com.watabou.noosa.audio.Sample.INSTANCE.play(Assets.Sounds.DEATH);
        } catch (IOException failure) { saveError = true; bound.unsaved = true; }
    }
    static void retry() {
        if (!current() || !saveError) return;
        bound.retryRewardSave();
        saveError = false;
        if (bound.death == WATCHING && request == null) bound.death = OFFER;
        if (bound.death == EARNED || bound.death == APPLIED) settle();
        else if (bound.death == ANKH || bound.death == ANKH_APPLIED) settleAnkh();
        else if (bound.death == ENDING || bound.death == CLEANED) finish();
        else persist();
    }
    private static boolean persist() {
        try {
            if (freshCapture) {
                AdCheckpoint.prepareDeath(bound, capturedHero, capturedFloor, capturedDepth, capturedBranch);
                freshCapture = false;
                capturedHero = null; capturedFloor = null;
            }
            if (bound.death == EARNED || bound.death == APPLIED) {
                if (!AdCheckpoint.saveReward(bound)) return false;
            } else AdCheckpoint.save(bound);
            bound.unsaved = false;
            saveError = false;
            GamesInProgress.setUnknown(bound.slot);
            return true;
        } catch (IOException failure) {
            bound.unsaved = true;
            saveError = true;
            return false;
        }
    }
    private static void dismiss() {
        if (window != null) window.hide();
        window = null;
        windowKey = null;
    }
    public static void showOffer() {
        if (!blocksGameplay() || bound.death == NONE
                || !(com.watabou.noosa.Game.scene() instanceof GameScene)) { dismiss(); return; }
        // Capture may still be finishing on the actor thread during this frame.
        if (bound.death == OFFER && bound.unsaved && !saveError) return;
        Readiness readiness = controller.readiness(Placement.REVIVE);
        boolean earned = bound.death == EARNED || bound.death == APPLIED;
        boolean applyingAnkh = bound.death == ANKH || bound.death == ANKH_APPLIED;
        boolean hasAnkh = Dungeon.hero.revivalAnkh() != null;
        boolean reload = !saveError && bound.death == OFFER && controller.canRetryLoad(readiness);
        String detail = saveError ? (earned ? "reward_save_error" : "save_error")
                : earned ? "saving" : AdOfferWindow.detail(readiness, status);
        if (hasAnkh && !saveError && !earned) detail += "_ankh";
        String key = bound.runId + bound.death + detail + readiness + hasAnkh + bound.unsaved + reload;
        boolean mount = window == null || window.parent == null;
        if (!mount && key.equals(windowKey)) return;
        if (mount) window = new AdOfferWindow(Messages.get(RewardedRevival.class, "title"));
        windowKey = key;
        Runnable action = null;
        if (saveError) action = RewardedRevival::retry;
        else if (reload) action = () -> {
            status = "";
            controller.retryLoad(Placement.REVIVE);
        };
        else if (bound.death == OFFER && !bound.unsaved && readiness == Readiness.READY) action = RewardedRevival::watch;
        boolean fallback = !bound.unsaved && (bound.death == OFFER || bound.death == WATCHING);
        window.refresh((applyingAnkh ? "" : Messages.get(RewardedRevival.class, "desc") + "\n\n")
                        + Messages.get(RewardedRevival.class, detail),
                Messages.get(RewardedRevival.class, saveError || applyingAnkh ? "retry" : reload ? "reload" : "watch"), action,
                applyingAnkh ? null : Messages.get(RewardedRevival.class, hasAnkh ? "ankh" : "end"),
                fallback ? RewardedRevival::end : null);
        if (mount) GameScene.show(window);
    }
}
