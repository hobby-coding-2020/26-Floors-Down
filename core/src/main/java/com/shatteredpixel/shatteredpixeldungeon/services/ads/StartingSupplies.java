/*
 * Shadow Pixel Dungeon
 * Copyright (C) 2026 Shadow Pixel Dungeon contributors
 * GPLv3 or later. See LICENSE.txt.
 */
package com.shatteredpixel.shatteredpixeldungeon.services.ads;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.FileUtils;
import java.io.IOException;
import java.io.UncheckedIOException;

import static com.shatteredpixel.shatteredpixeldungeon.services.ads.RunAdState.Choice.*;
import static com.shatteredpixel.shatteredpixeldungeon.services.ads.RewardedAdProvider.*;

/** Native starting offer. All provider callbacks are queued and revalidated at the paused scene boundary. */
public final class StartingSupplies {
    private static final AdEventQueue events = new AdEventQueue();
    private static RewardedAdController boundController;
    private static RunAdState bound;
    private static Request pending;
    private static String status = "";
    private static boolean saveError;
    private static InitialRun initialRun;
    private static boolean initializing, skipAfterInitialization;
    private static AdOfferWindow window;
    private static String windowKey;
    private static boolean offered;

    private StartingSupplies() { }

    public static void revoke() {
        if (boundController != null) boundController.cancel();
        boundController = null;
        bound = null;
        pending = null;
        events.clear();
        status = "";
        saveError = false;
        initialRun = null;
        initializing = skipAfterInitialization = false;
        offered = false;
        dismiss();
    }

    /** Only native new-run initialization grants this runtime capability; loading never does. */
    public static void initialized() {
        if (bound != null && bound.choice == OFFER && bound == Dungeon.adState
                && RewardedAds.activeSession() != null) initialRun = new InitialRun();
    }

    private static final class InitialRun {
        final RunAdState state = bound;
        final Hero hero = Dungeon.hero;
        final RewardedAds.Session session = RewardedAds.activeSession();
        final long tombstoneTime = FileUtils.isFileTombstone(GamesInProgress.gameFile(state.slot))
                ? FileUtils.getFileHandle(GamesInProgress.gameFile(state.slot)).lastModified() : -1;
        Level level;
        boolean originalTombstone = tombstoneTime >= 0;

        boolean current() {
            return state == bound && state == Dungeon.adState && hero == Dungeon.hero
                    && state.slot == GamesInProgress.curSlot && session == RewardedAds.activeSession()
                    && session.isActive() && state.choice == OFFER && state.transaction == 0
                    && state.requestId.isEmpty() && Dungeon.depth == 1 && Dungeon.branch == 0;
        }

        boolean originalTombstone() {
            String path = GamesInProgress.gameFile(state.slot);
            originalTombstone &= FileUtils.isFileTombstone(path)
                    && FileUtils.getFileHandle(path).lastModified() == tombstoneTime;
            return originalTombstone;
        }
    }

    public static void bind() {
        bound = Dungeon.adState;
        if (bound != null && bound.slot > 0) {
            boundController = RewardedAds.controller();
            boundController.beginRun(bound.runId, bound.slot);
        }
    }

    private static boolean current() {
        return bound != null && bound == Dungeon.adState && bound.slot == GamesInProgress.curSlot
                && Dungeon.hero != null && Dungeon.level != null && Dungeon.depth == 1 && Dungeon.branch == 0;
    }

    /** Actor processing is guarded independently of the modal and of Hero.ready. */
    public static boolean blocksGameplay() {
        if (!current() || bound.death != RunAdState.Death.NONE) return false;
        return bound.unsaved || bound.choice == EARNED || bound.choice == WATCHING
                || (bound.choice == OFFER && RewardedAds.activeSession() != null);
    }

    public static void beforeSave(int slot) throws IOException {
        if (initialRun != null) {
            if (!initialRun.current()) initialRun = null;
            else if (slot == bound.slot && Dungeon.level != null) {
                if (initialRun.level == null) initialRun.level = Dungeon.level;
                initialRun.originalTombstone();
            }
        }
        AdCheckpoint.recover(slot);
        if (Dungeon.adState != null && Dungeon.adState.slot == slot && Dungeon.adState.unsaved) {
            throw new IOException("Ad settlement has not been committed");
        }
    }

    /** Called before the scene can notify/start the actor thread, never from a provider callback. */
    public static void update() {
        if (bound != null && (bound != Dungeon.adState || bound.slot != GamesInProgress.curSlot)) {
            revoke();
            return;
        }
        if (!current() || bound.death != RunAdState.Death.NONE || Actor.processing()) return;
        events.drain();
        if (!saveError && (bound.choice == EARNED || (bound.choice == APPLIED && bound.unsaved))) settle();
        // Ads the platform keeps withholding open no offer; an offer already shown stays.
        if (bound.choice == OFFER && !saveError && (RewardedAds.activeSession() == null
                || (!offered && boundController != null && !boundController.offerable(Placement.START_SUPPLIES)))) skip();
        if (blocksGameplay()) Dungeon.hero.ready = false;
    }

    public static void showOffer() {
        if (!blocksGameplay() || !(com.watabou.noosa.Game.scene() instanceof GameScene)) {
            dismiss();
            return;
        }
        Readiness readiness = boundController.readiness(Placement.START_SUPPLIES);
        boolean earned = bound.choice == EARNED || bound.choice == APPLIED;
        boolean reload = !saveError && bound.choice == OFFER && boundController.canRetryLoad(readiness);
        String detail = saveError ? (earned ? "reward_save_error" : "save_error")
                : earned ? "saving" : AdOfferWindow.detail(readiness, status);
        String key = bound.runId + bound.choice + detail + readiness + bound.unsaved + reload;
        boolean mount = window == null || window.parent == null;
        if (!mount && key.equals(windowKey)) return;
        if (mount) window = new AdOfferWindow(Messages.get(StartingSupplies.class, "title"));
        offered = true;
        windowKey = key;
        Runnable action = null;
        if (saveError) action = StartingSupplies::retry;
        else if (reload) action = () -> {
            status = "";
            boundController.retryLoad(Placement.START_SUPPLIES);
        };
        else if (bound.choice == OFFER && readiness == Readiness.READY) action = StartingSupplies::watch;
        window.refresh(Messages.get(StartingSupplies.class, "desc") + "\n\n" + Messages.get(StartingSupplies.class, detail),
                Messages.get(StartingSupplies.class, saveError ? "retry" : reload ? "reload" : "watch"), action,
                Messages.get(StartingSupplies.class, "skip"), earned ? null : StartingSupplies::skip);
        if (mount) GameScene.show(window);
    }

    private static void dismiss() {
        if (window != null) window.hide();
        window = null;
        windowKey = null;
    }

    static void skip() {
        events.drain(); // Honor any reward already received before the fallback tap.
        if (!current() || (bound.choice != OFFER && bound.choice != WATCHING)) return;
        // Post-request OFFER may be ahead of disk after a failed close/failure checkpoint.
        // Only a pre-request offer needs the initial native anchor; persist reconciles later choices.
        if (bound.choice == OFFER && bound.transaction == 0 && bound.requestId.isEmpty()
                && !baseline(true)) return;
        if (boundController != null) boundController.cancel();
        pending = null;
        bound.choice = SKIPPED;
        RewardedAds.prepareForRun(bound);
        bound.unsaved = true;
        persist();
    }

    static void watch() {
        if (!current() || bound.choice != OFFER || bound.unsaved || pending != null) return;
        if (!baseline(false)) return;
        final RunAdState state = bound;
        final Hero hero = Dungeon.hero;
        final Level level = Dungeon.level;
        final int slot = GamesInProgress.curSlot;
        try {
            boundController.show(Placement.START_SUPPLIES, new Callback() {
                private void dispatch(Request request, Runnable action) {
                    events.add(() -> {
                        if (bound == state && Dungeon.adState == state && Dungeon.hero == hero
                                && Dungeon.level == level && GamesInProgress.curSlot == slot
                                && pending == request && state.requestId.equals(request.requestId)
                                && state.runId.equals(request.runId) && state.slot == request.slot) action.run();
                    });
                }
                @Override public void onReward(Request request) {
                    dispatch(request, () -> {
                        if (state.choice != WATCHING) return;
                        state.choice = EARNED;
                        RewardedAds.prepareForRun(state);
                        state.unsaved = true;
                        settle();
                    });
                }
                @Override public void onClosed(Request request) {
                    dispatch(request, () -> ended("cancelled"));
                }
                @Override public void onFailed(Request request, Failure failure) {
                    dispatch(request, () -> ended(failure == Failure.NO_INVENTORY ? "no_inventory"
                            : failure == Failure.NETWORK_UNAVAILABLE ? "network" : "show_failed"));
                }
            }, request -> {
                pending = request;
                state.requestId = request.requestId;
                state.choice = WATCHING;
                state.unsaved = true;
                try {
                    AdCheckpoint.save(state);
                    state.unsaved = false;
                    status = "watching";
                } catch (IOException failure) {
                    throw new UncheckedIOException(failure);
                }
            });
        } catch (UncheckedIOException failure) {
            pending = null;
            saveError = true;
        }
    }

    private static void ended(String message) {
        pending = null;
        // Closing a rewarded ad never cancels an outstanding durable settlement.
        if (bound.choice != WATCHING) return;
        bound.choice = OFFER;
        bound.unsaved = true;
        status = message;
        persist();
    }

    static void retry() {
        if (!current() || !saveError) return;
        bound.retryRewardSave();
        if (initializing) {
            boolean skip = skipAfterInitialization;
            if (baseline(skip) && skip) skip();
            return; // Watch always requires the explicit Watch selection after initialization.
        }
        saveError = false;
        if (bound.choice == EARNED || bound.choice == APPLIED) settle();
        else {
            if (bound.choice == WATCHING && pending == null) bound.choice = OFFER;
            persist();
        }
    }

    private static boolean baseline(boolean skip) {
        boolean fresh = initialRun != null && initialRun.current() && initialRun.level == Dungeon.level;
        try {
            AdCheckpoint.prepareInitial(bound, fresh, fresh && initialRun.originalTombstone());
            initialRun = null; // Never use initialization authority for WATCHING/EARNED/APPLIED recovery.
            initializing = skipAfterInitialization = false;
            bound.unsaved = false;
            saveError = false;
            return true;
        } catch (IOException failure) {
            initializing = true;
            skipAfterInitialization = skip;
            bound.unsaved = true;
            saveError = true;
            return false;
        }
    }

    private static void settle() {
        if (!current()) return;
        if (bound.choice == EARNED) {
            bound.unsaved = true;
            // Persist the pre-grant inventory/floor, even when the transport already closed.
            if (!persist()) return;
            bound.unsaved = true;
            grant(new PotionOfHealing().identify());
            grant(new Food().identify());
            bound.choice = APPLIED;
        }
        if (bound.choice == APPLIED && persist()) {
            GLog.newLine();
            GLog.i(Messages.get(StartingSupplies.class, "received"));
            GLog.newLine();
        }
    }

    private static void grant(Item item) {
        if (item.collect()) return;
        // Keep the exact arrival cell and existing heap contents, without triggering a trap/turn.
        Heap heap = Dungeon.level.heaps.get(Dungeon.hero.pos);
        if (heap == null) {
            heap = new Heap();
            heap.pos = Dungeon.hero.pos;
            heap.seen = true;
            Dungeon.level.heaps.put(heap.pos, heap);
            heap.drop(item);
            GameScene.add(heap);
        } else heap.drop(item);
        GLog.i(Messages.get(StartingSupplies.class, "overflow"));
    }

    private static boolean persist() {
        try {
            if (bound.choice == EARNED || bound.choice == APPLIED) {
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
}
