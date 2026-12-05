/*
 * Shadow Pixel Dungeon
 * Copyright (C) 2026 Shadow Pixel Dungeon contributors
 * GPLv3 or later. See LICENSE.txt.
 */
package com.shatteredpixel.shatteredpixeldungeon.services.ads;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import java.io.IOException;

/** Ad-only write-ahead composite snapshot. Canonical game.dat is the commit marker. */
public final class AdCheckpoint {
    /** Narrow IO seam also permits faults at actual transaction boundaries in tests. */
    interface Store {
        long length(String path);
        boolean deleted(String path);
        Bundle read(String path) throws IOException;
        void write(String path, Bundle bundle) throws IOException;
        void delete(String path);
        void recoverTemps(String folder);
    }
    private static final Store FILES = new Store() {
        public long length(String p) { return FileUtils.fileLength(p); }
        public boolean deleted(String p) { return FileUtils.isFileTombstone(p); }
        public Bundle read(String p) throws IOException { return FileUtils.bundleFromFile(p); }
        public void write(String p, Bundle b) throws IOException {
            if (!p.endsWith("/ad-checkpoint.dat")) {
                FileUtils.bundleToFile(p, b);
                return;
            }
            // The very first WAL must also be atomic: never expose an incomplete receipt.
            com.badlogic.gdx.files.FileHandle temp = FileUtils.getFileHandle(p + ".spdtmp");
            try (java.io.OutputStream output = temp.write(false)) {
                if (!Bundle.write(b, output)) throw new IOException("Cannot write ad checkpoint");
            } catch (com.badlogic.gdx.utils.GdxRuntimeException failure) {
                throw new IOException(failure);
            }
            try {
                temp.moveTo(FileUtils.getFileHandle(p));
            } catch (com.badlogic.gdx.utils.GdxRuntimeException failure) {
                throw new IOException(failure);
            }
        }
        public void delete(String p) { FileUtils.deleteFile(p); }
        public void recoverTemps(String p) { FileUtils.cleanTempFiles(p); }
    };
    private final Store store;
    AdCheckpoint(Store store) { this.store = store; }
    private static final AdCheckpoint DISK = new AdCheckpoint(FILES);
    static String path(int slot) { return GamesInProgress.gameFolder(slot) + "/ad-checkpoint.dat"; }

    public static boolean pending(int slot) {
        return FILES.length(path(slot)) > 0 || FILES.length(path(slot) + ".spdtmp") > 0;
    }

    public static void recover(int slot) throws IOException { DISK.reconcile(slot); }

    /** No resurrection from a missing, corrupt, replaced, or deliberately deleted canonical run. */
    synchronized void reconcile(int slot) throws IOException {
        try {
            reconcileChecked(slot);
        } catch (RuntimeException malformed) {
            throw new IOException("Malformed ad checkpoint", malformed);
        }
    }

    private void reconcileChecked(int slot) throws IOException {
        String gamePath = GamesInProgress.gameFile(slot);
        if (store.deleted(gamePath)) {
            // A native deletion tombstone dominates both the WAL and native temporary saves.
            store.delete(gamePath + ".spdtmp");
            store.delete(path(slot));
            store.delete(path(slot) + ".spdtmp");
            return;
        }
        store.recoverTemps(GamesInProgress.gameFolder(slot));
        if (store.length(path(slot)) == 0) return;
        Bundle wal = store.read(path(slot));
        Bundle game = wal.getBundle("game");
        Bundle level = wal.getBundle("floor");
        RunAdState state = game.isNull() ? null : RunAdState.restore(game.getBundle(RunAdState.KEY), slot);
        if (wal.getInt("schema") != 1 || wal.getInt("slot") != slot || state == null
                || !state.runId.equals(wal.getString("run"))
                || state.transaction != wal.getLong("transaction") || state.transaction <= 0
                || wal.getInt("depth") != game.getInt("depth")
                || wal.getInt("branch") != game.getInt("branch")
                || !game.contains("hero") || !level.contains("level")
                || !state.runId.equals(level.getString("ad_run"))
                || state.transaction != level.getLong("ad_transaction")) {
            throw new IOException("Invalid ad checkpoint");
        }
        if (store.length(gamePath) == 0) throw new IOException("Ad checkpoint has no canonical run");
        Bundle canonical = store.read(gamePath);
        RunAdState current = RunAdState.restore(canonical.getBundle(RunAdState.KEY), slot);
        if (current == null) throw new IOException("Ad checkpoint canonical identity is invalid");
        if (!current.runId.equals(state.runId) || current.transaction >= state.transaction) {
            store.delete(path(slot)); // Failure to remove stale WAL must never rewind canonical progress.
            return;
        }
        store.write(GamesInProgress.depthFile(slot, wal.getInt("depth"), wal.getInt("branch")), level);
        store.write(gamePath, game);
        store.delete(path(slot));
        GamesInProgress.setUnknown(slot);
    }

    /** Checked atomic first-write path for the ad finalization's external outputs. */
    public static void writeChecked(String path, Bundle bundle) throws IOException {
        com.badlogic.gdx.files.FileHandle temp = FileUtils.getFileHandle(path + ".spdtmp");
        try (java.io.OutputStream output = temp.write(false)) {
            if (!Bundle.write(bundle, output)) throw new IOException("Cannot write ad output");
        } catch (com.badlogic.gdx.utils.GdxRuntimeException failure) { throw new IOException(failure); }
        try { temp.moveTo(FileUtils.getFileHandle(path)); }
        catch (com.badlogic.gdx.utils.GdxRuntimeException failure) { throw new IOException(failure); }
    }

    public static void save(RunAdState state) throws IOException {
        DISK.commit(state, Dungeon.gameBundle(), Dungeon.levelBundle(), Dungeon.depth, Dungeon.branch);
    }

    /** Wait for the earned receipt before applying, then for the applied checkpoint before unpausing. */
    static boolean saveReward(RunAdState state) throws IOException {
        state.unsaved = true;
        if (state.writing == null) {
            save(state);
            state.writing = com.watabou.noosa.Game.platform.confirmRewardSave();
        }
        if (state.writing != null) {
            if (state.writing.pending()) return false;
            if (!state.writing.saved()) throw new IOException("Reward checkpoint did not commit");
            state.writing = null;
        }
        return true;
    }

    /** Runtime lethal-capture capability only: repair an interrupted native arrival floor save.
     * A loaded run never calls this method. No missing/corrupt game or foreign floor is rebuilt. */
    static void prepareDeath(RunAdState state,
            com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero,
            com.shatteredpixel.shatteredpixeldungeon.levels.Level floor, int depth, int branch) throws IOException {
        if (state != Dungeon.adState || hero != Dungeon.hero || floor != Dungeon.level
                || depth != Dungeon.depth || branch != Dungeon.branch || state.slot != GamesInProgress.curSlot)
            throw new IOException("Death capture ownership changed");
        DISK.reconcile(state.slot);
        Bundle canonical = FILES.read(GamesInProgress.gameFile(state.slot));
        RunAdState current = RunAdState.restore(canonical.getBundle(RunAdState.KEY), state.slot);
        if (current == null || !current.runId.equals(state.runId))
            throw new IOException("Death anchor identity changed");
        String floorPath = GamesInProgress.depthFile(state.slot, Dungeon.depth, Dungeon.branch);
        if (FILES.length(floorPath) == 0) FILES.write(floorPath, Dungeon.levelBundle());
    }

    /** Establish only the pre-choice native anchor, under the exact live initialization capability. */
    static void prepareInitial(RunAdState state, boolean fresh, boolean originalTombstone) throws IOException {
        DISK.prepareInitialChecked(state, fresh, originalTombstone);
    }

    private synchronized void prepareInitialChecked(RunAdState state, boolean fresh,
                                                     boolean originalTombstone) throws IOException {
        if (state.choice != RunAdState.Choice.OFFER) throw new IOException("Initial offer required");
        String gamePath = GamesInProgress.gameFile(state.slot);
        reconcile(state.slot);
        if (store.deleted(gamePath) && !(fresh && originalTombstone))
            throw new IOException("Deleted initial run");
        Bundle canonical = null;
        try { canonical = store.read(gamePath); }
        catch (IOException unreadable) { if (!fresh) throw unreadable; }
        RunAdState current = canonical == null ? null
                : RunAdState.restore(canonical.getBundle(RunAdState.KEY), state.slot);
        if (canonical != null && (current == null || !current.runId.equals(state.runId)
                || current.transaction != state.transaction || !canonical.contains("hero")
                || canonical.getInt("depth") != 1 || canonical.getInt("branch") != 0
                || (fresh && (current.choice != RunAdState.Choice.OFFER || !current.requestId.isEmpty()))))
            throw new IOException("Initial run canonical identity changed");
        Bundle floor = null;
        try { floor = store.read(GamesInProgress.depthFile(state.slot, 1, 0)); }
        catch (IOException unreadable) { if (!fresh) throw unreadable; }
        if (current != null && floor != null && floor.contains("level")
                && state.runId.equals(floor.getString("ad_run"))
                && current.transaction == floor.getLong("ad_transaction")) return;
        if (!fresh || state.transaction != 0 || !state.requestId.isEmpty())
            throw new IOException("Initial native baseline is incomplete");
        // This is still OFFER, with no request or reward. The normal native anchor can be retried
        // independently; no WAL may recreate a missing canonical after ad settlement has started.
        store.write(gamePath, Dungeon.gameBundle());
        store.write(GamesInProgress.depthFile(state.slot, 1, 0), Dungeon.levelBundle());
        prepareInitialChecked(state, false, false); // Verify both files before any choice/provider show.
    }

    synchronized void commit(RunAdState state, Bundle game, Bundle level, int depth, int branch) throws IOException {
        reconcile(state.slot);
        Bundle canonical = store.read(GamesInProgress.gameFile(state.slot));
        RunAdState current = RunAdState.restore(canonical.getBundle(RunAdState.KEY), state.slot);
        Bundle canonicalLevel = store.read(GamesInProgress.depthFile(state.slot, depth, branch));
        if (current == null || !current.runId.equals(state.runId)
                || !canonicalLevel.contains("level") || !state.runId.equals(canonicalLevel.getString("ad_run"))) {
            throw new IOException("Ad settlement requires the matching native floor save");
        }
        long next = Math.max(state.transaction, current.transaction) + 1;
        if (next <= 0) throw new IOException("Ad transaction exhausted");
        state.transaction = next;
        game.put(RunAdState.KEY, state.bundle());
        level.put("ad_run", state.runId);
        level.put("ad_transaction", next);
        Bundle wal = new Bundle();
        wal.put("schema", 1);
        wal.put("slot", state.slot);
        wal.put("run", state.runId);
        wal.put("transaction", next);
        wal.put("depth", depth);
        wal.put("branch", branch);
        wal.put("game", game);
        wal.put("floor", level);
        store.write(path(state.slot), wal); // EARNED snapshot always precedes any item mutation.
        reconcile(state.slot);             // floor first, commit marker last
    }
}
