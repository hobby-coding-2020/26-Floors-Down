/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.services.exchange;

import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.services.ads.AdCheckpoint;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import java.io.IOException;
import com.watabou.utils.PlatformRuntime;
import com.watabou.utils.DeviceCompat;

/** Exchange-only composite receipt. Floor images precede the canonical game commit marker.
 * Each preflight baseline is itself committed before actors leave the source. Thus interruption
 * during destination loading restores that exact source, including all ordinary allies.
 */
public final class ExchangeCheckpoint {
    interface Store {
        Bundle read(String path) throws IOException;
        void write(String path, Bundle image) throws IOException;
        long length(String path);
        boolean deleted(String path);
        void delete(String path);
        void recover(String folder);
    }
    private static final Store FILES = new Store() {
        public Bundle read(String path) throws IOException { return FileUtils.bundleFromFile(path); }
        public void write(String path, Bundle image) throws IOException { AdCheckpoint.writeChecked(path, image); }
        public long length(String path) { return FileUtils.fileLength(path); }
        public boolean deleted(String path) { return FileUtils.isFileTombstone(path); }
        public void delete(String path) { FileUtils.deleteFile(path); }
        public void recover(String folder) { FileUtils.cleanTempFiles(folder); }
    };
    private static final ExchangeCheckpoint DISK = new ExchangeCheckpoint(FILES);
    private final Store files;
    ExchangeCheckpoint(Store files) { this.files = files; }
    static String path(int slot) { return GamesInProgress.gameFolder(slot) + "/exchange-checkpoint.dat"; }
    public static boolean pending(int slot) {
        return FILES.length(path(slot)) > 0 || FILES.length(path(slot) + ".spdtmp") > 0;
    }
    public static void recover(int slot) throws IOException { DISK.reconcile(slot); }
    public static void save(int slot, Bundle game, Bundle source, int sourceDepth, int sourceBranch,
                            Bundle destination, int destDepth, int destBranch) throws IOException {
        DISK.commit(slot, game, source, sourceDepth, sourceBranch, destination, destDepth, destBranch);
    }
    static String digest(Bundle bundle) throws IOException {
        // Native receipts predate the web port and keep their original digest where the JSON text
        // survives a save round trip. Desktop ships public-domain JSON-java, which reads decimals
        // back in a different spelling, so it compares numbers by value.
        if (DeviceCompat.isWeb()) return PlatformRuntime.sha256(bundle.canonicalString());
        if (DeviceCompat.isDesktop()) return PlatformRuntime.sha256(bundle.checkpointString());
        return PlatformRuntime.sha256(bundle.toString());
    }
    synchronized void commit(int slot, Bundle game, Bundle source, int sd, int sb,
                              Bundle destination, int dd, int db) throws IOException {
        reconcile(slot);
        Bundle before = files.read(GamesInProgress.gameFile(slot));
        if (!before.contains("hero") || before.getLong("seed") != game.getLong("seed")
                || before.contains("exchange_run") && !before.getString("exchange_run").equals(game.getString("exchange_run")))
            throw new IOException("Exchange canonical run changed");
        Bundle receipt = new Bundle();
        receipt.put("schema", 1); receipt.put("slot", slot);
        receipt.put("before", digest(before));
        receipt.put("game", game); receipt.put("source", source); receipt.put("destination", destination);
        receipt.put("game_hash", digest(game)); receipt.put("source_hash", digest(source));
        receipt.put("destination_hash", digest(destination));
        receipt.put("source_depth", sd); receipt.put("source_branch", sb);
        receipt.put("destination_depth", dd); receipt.put("destination_branch", db);
        receipt.put("run", game.getString("exchange_run"));
        receipt.put("sequence", game.getLong("exchange_sequence"));
        receipt.put("receipt_hash", signature(receipt));
        validate(receipt, slot);
        files.write(path(slot), receipt);
        reconcile(slot);
    }
    private static String signature(Bundle receipt) throws IOException {
        Bundle identity = new Bundle();
        for (String key : new String[]{"schema", "slot", "before", "game_hash", "source_hash", "destination_hash",
                "source_depth", "source_branch", "destination_depth", "destination_branch", "run", "sequence"})
            identity.put(key, receipt.getString(key));
        return digest(identity);
    }
    private void validate(Bundle receipt, int slot) throws IOException {
        Bundle game = receipt.getBundle("game"), source = receipt.getBundle("source"), dest = receipt.getBundle("destination");
        int sd = receipt.getInt("source_depth"), dd = receipt.getInt("destination_depth");
        if (!signature(receipt).equals(receipt.getString("receipt_hash"))
                || receipt.getInt("schema") != 1 || receipt.getInt("slot") != slot
                || sd < 1 || sd > 30 || dd < 1 || dd > 30
                || receipt.getInt("source_branch") < 0 || receipt.getInt("destination_branch") < 0
                || sd == dd && receipt.getInt("source_branch") == receipt.getInt("destination_branch")
                || !game.contains("hero") || !source.contains("level") || !dest.contains("level")
                || receipt.getString("run").isEmpty() || !receipt.getString("run").equals(game.getString("exchange_run"))
                || receipt.getLong("sequence") <= 0 || receipt.getLong("sequence") != game.getLong("exchange_sequence")
                || !digest(game).equals(receipt.getString("game_hash"))
                || !digest(source).equals(receipt.getString("source_hash"))
                || !digest(dest).equals(receipt.getString("destination_hash"))) throw new IOException("Invalid Exchange checkpoint");
    }
    synchronized void reconcile(int slot) throws IOException {
        try {
            String canonical = GamesInProgress.gameFile(slot);
            if (files.deleted(canonical)) { files.delete(path(slot)); files.delete(path(slot) + ".spdtmp"); return; }
            files.recover(GamesInProgress.gameFolder(slot));
            if (files.length(path(slot)) == 0) return;
            Bundle receipt = files.read(path(slot));
            validate(receipt, slot);
            if (files.length(canonical) == 0) throw new IOException("Exchange has no canonical run");
            Bundle game = files.read(canonical);
            if (!game.contains("hero")) throw new IOException("Exchange canonical run is corrupt");
            String hash = digest(game);
            if (hash.equals(receipt.getString("game_hash"))) { files.delete(path(slot)); return; }
            if (!hash.equals(receipt.getString("before"))) {
                // An advanced run or reused slot is never overwritten by a stale receipt.
                files.delete(path(slot)); return;
            }
            files.write(GamesInProgress.depthFile(slot, receipt.getInt("source_depth"), receipt.getInt("source_branch")), receipt.getBundle("source"));
            files.write(GamesInProgress.depthFile(slot, receipt.getInt("destination_depth"), receipt.getInt("destination_branch")), receipt.getBundle("destination"));
            files.write(canonical, receipt.getBundle("game"));
            files.delete(path(slot));
            GamesInProgress.setUnknown(slot);
        } catch (RuntimeException malformed) { throw new IOException("Malformed Exchange checkpoint", malformed); }
    }
}
