/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Os;
import com.shatteredpixel.shatteredpixeldungeon.*;
import com.watabou.utils.FilePreferences;
import com.watabou.utils.FileUtils;
import com.watabou.utils.PersistenceIsolation;
import com.watabou.utils.PlatformSupport.PracticeMode;

import java.io.*;
import java.nio.file.Files;
import java.util.*;

/** Desktop-only process transport. All lessons and completion rules belong to PracticeSession. */
final class DesktopPractice implements AutoCloseable {
    static final String SWITCH = "--shadow-tutorial-child";
    static final String RECEIPT = "practice-return.properties";
    private static final String INPUT = "display.preferences", PERMIT = "permit";
    interface Spawner { Process start(File directory, String token, PracticeMode mode) throws IOException; }
    interface Starter { void start(File root, Runnable onFrame) throws Exception; }
    private static PersistenceIsolation.Scope childScope;
    static boolean isolatedAt(File root) {
        return childScope != null && childScope.isActive() && childScope.rootDirectory().equals(root);
    }
    private final Preferences preferences;
    private final Spawner spawner;
    private Process child;
    private File directory;
    private String token;
    private PracticeMode mode;
    private boolean closed;

    DesktopPractice(Preferences preferences, Spawner spawner) {
        this.preferences = preferences;
        this.spawner = spawner;
    }
    boolean active() { return child != null; }
    static boolean available(PracticeMode mode) {
        return PracticeMode.availableFromTitle(mode,
                com.watabou.noosa.Game.version != null && com.watabou.utils.DeviceCompat.isDebug());
    }
    void start() { start(PracticeMode.TUTORIAL); }
    void start(PracticeMode requestedMode) {
        if (closed || active()) return;
        if (!available(requestedMode)) return;
        mode = requestedMode;
        try {
            directory = Files.createTempDirectory("shadow-tutorial-").toFile().getCanonicalFile();
            token = UUID.randomUUID().toString();
            Files.write(new File(directory, PERMIT).toPath(), (token + "\n" + mode.name()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            PracticePreferences.apply(new FilePreferences(new FileHandle(new File(directory, INPUT))), preferences.get());
            child = spawner.start(directory, token, mode);
        } catch (IOException | RuntimeException failure) {
            System.err.println("Cannot start isolated tutorial: " + failure);
            child = null;
            discard();
        }
    }
    /** Called on the render thread. Never consume even a valid receipt while its writer lives. */
    void poll() {
        if (child == null || child.isAlive()) return;
        Process dead = child;
        PracticeSession.Result result = null;
        try {
            if (dead.waitFor() == 0) result = readReceipt(new File(directory, "run"), token, dead.pid(), mode);
        } catch (IOException | RuntimeException failure) {
            System.err.println("Tutorial return refused: " + failure);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        child = null;
        discard();
        if (closed) return;
        if (result == PracticeSession.Result.FINISHED && mode == PracticeMode.TUTORIAL) {
            preferences.putString(TutorialProgress.KEY, TutorialProgress.State.COMPLETE.name());
            preferences.flush();
        } else if (result == PracticeSession.Result.RETRY) start(mode);
    }
    @Override public void close() {
        closed = true;
        if (child != null) {
            child.destroyForcibly();
            // No receipt can be accepted after parent shutdown. Wait off the render thread to clean up.
            Process abandoned = child;
            File abandonedDirectory = directory;
            Thread cleanup = new Thread(() -> {
                try { abandoned.waitFor(); delete(abandonedDirectory); }
                catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
            }, "tutorial-shutdown");
            cleanup.setDaemon(true);
            cleanup.start();
            child = null; directory = null; token = null;
        } else discard();
    }
    private void discard() { delete(directory); directory = null; token = null; }
    private static void delete(File directory) {
        if (directory == null) return;
        try (java.util.stream.Stream<java.nio.file.Path> paths = Files.walk(directory.toPath())) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try { Files.deleteIfExists(path); } catch (IOException ignored) { path.toFile().deleteOnExit(); }
            });
        } catch (IOException ignored) { directory.deleteOnExit(); }
    }

    static boolean dispatch(String[] args, Starter starter) {
        if (args.length == 0 || !SWITCH.equals(args[0])) return false;
        try {
            bootstrap(args, starter);
        } catch (Exception refused) {
            throw new IllegalStateException("Tutorial bootstrap refused", refused);
        }
        return true;
    }
    static void bootstrap(String[] args, Starter starter) throws Exception {
        if ((args.length != 4 && args.length != 5) || !SWITCH.equals(args[0]) || !args[2].matches("[0-9a-f-]{36}")) {
            throw new IOException("Invalid tutorial request");
        }
        PracticeMode mode = args.length == 4 ? PracticeMode.TUTORIAL : PracticeMode.valueOf(args[4]);
        if (!PracticeMode.availableFromTitle(mode,
                DesktopLauncher.resolveIdentity(DesktopLauncher.class.getPackage(), System.getProperties()).version.contains("INDEV"))) {
            throw new IOException("Practice mode unavailable");
        }
        File directory = new File(args[1]);
        if (!directory.isAbsolute() || !directory.equals(directory.getCanonicalFile()) || !directory.isDirectory()) {
            throw new IOException("Invalid tutorial directory");
        }
        long parentPid = Long.parseLong(args[3]);
        ProcessHandle parent = ProcessHandle.of(parentPid).orElseThrow(() -> new IOException("Tutorial parent missing"));
        if (!parent.isAlive() || parentPid == ProcessHandle.current().pid()) throw new IOException("Invalid tutorial parent");
        File permit = new File(directory, PERMIT);
        if (!(args[2] + "\n" + mode.name()).equals(new String(Files.readAllBytes(permit.toPath()), java.nio.charset.StandardCharsets.UTF_8))
                || !permit.delete()) throw new IOException("Tutorial request consumed");
        File root = new File(directory, "run");
        if (!root.mkdir()) throw new IOException("Tutorial root must be fresh");
        Map<String, ?> incoming = new FilePreferences(new FileHandle(new File(directory, INPUT))).get();
        // Deliberately never close this scope: late native dispose/shutdown saves stay isolated.
        FilePreferences[] settings = new FilePreferences[1];
        PersistenceIsolation.Scope scope = PersistenceIsolation.install(root, file -> settings[0] = new FilePreferences(file));
        childScope = scope;
        PracticePreferences.apply(settings[0], incoming);
        PracticeSession.installResult(scope, mode, result -> {
            try { writeReceipt(args[2], result, mode); }
            catch (IOException failure) { System.err.println("Cannot return tutorial result: " + failure); }
            finally {
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.endActorThread();
                com.badlogic.gdx.Gdx.app.exit();
            }
        });
        starter.start(root, () -> {
            if (!parent.isAlive()) {
                // An orphan has no parent to accept Finish; dispose using the native application lifecycle.
                com.badlogic.gdx.Gdx.app.exit();
            }
        });
    }
    static void writeReceipt(String token, PracticeSession.Result result) throws IOException {
        writeReceipt(token, result, PracticeMode.TUTORIAL);
    }
    static void writeReceipt(String token, PracticeSession.Result result, PracticeMode mode) throws IOException {
        if (result == PracticeSession.Result.FINISHED && mode != PracticeMode.TUTORIAL) throw new IOException("Only tutorial can finish");
        Properties receipt = new Properties();
        receipt.setProperty("token", token);
        receipt.setProperty("mode", mode.name());
        receipt.setProperty("result", result.name());
        receipt.setProperty("pid", Long.toString(ProcessHandle.current().pid()));
        try (OutputStream output = FileUtils.getFileHandle(RECEIPT + ".tmp").write(false)) { receipt.store(output, null); }
        Files.move(FileUtils.getFileHandle(RECEIPT + ".tmp").file().toPath(),
                FileUtils.getFileHandle(RECEIPT).file().toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE);
    }
    static PracticeSession.Result readReceipt(File root, String token, long pid) throws IOException {
        return readReceipt(root, token, pid, PracticeMode.TUTORIAL);
    }
    static PracticeSession.Result readReceipt(File root, String token, long pid, PracticeMode mode) throws IOException {
        File file = new File(root, RECEIPT);
        if (!file.isFile() || !file.equals(file.getCanonicalFile()) || file.length() > 4096) return null;
        Properties receipt = new Properties();
        try (InputStream input = new FileInputStream(file)) { receipt.load(input); }
        if (!token.equals(receipt.getProperty("token")) || !mode.name().equals(receipt.getProperty("mode"))
                || !Long.toString(pid).equals(receipt.getProperty("pid"))) return null;
        try {
            PracticeSession.Result result = PracticeSession.Result.valueOf(receipt.getProperty("result", ""));
            return result == PracticeSession.Result.FINISHED && mode != PracticeMode.TUTORIAL ? null : result;
        }
        catch (IllegalArgumentException invalid) { return null; }
    }
    static List<String> command(String javaHome, String nativeLauncher, String classPath, Os os,
            DesktopLauncher.LaunchIdentity identity, File directory, String token, long parentPid) {
        return command(javaHome, nativeLauncher, classPath, os, identity, directory, token, parentPid, PracticeMode.TUTORIAL);
    }
    static List<String> command(String javaHome, String nativeLauncher, String classPath, Os os,
            DesktopLauncher.LaunchIdentity identity, File directory, String token, long parentPid, PracticeMode mode) {
        List<String> command = new ArrayList<>();
        if (nativeLauncher != null && !nativeLauncher.isEmpty()) {
            File executable = new File(nativeLauncher);
            if (!executable.isAbsolute() || !executable.isFile() || !executable.canExecute()) {
                throw new IllegalStateException("Packaged tutorial launcher unavailable");
            }
            command.add(executable.getAbsolutePath());
        } else {
            File java = new File(javaHome, "bin/" + (os == Os.Windows ? "java.exe" : "java"));
            if (!java.isFile()) throw new IllegalStateException("Tutorial Java launcher unavailable");
            command.add(java.getAbsolutePath());
            if (os == Os.MacOsX) command.add("-XstartOnFirstThread");
            command.add("-DSpecification-Title=" + identity.title);
            command.add("-DImplementation-Title=" + identity.packageName);
            command.add("-DSpecification-Version=" + identity.version);
            command.add("-DImplementation-Version=" + identity.versionCode);
            command.add("-cp"); command.add(classPath);
            command.add(DesktopLauncher.class.getName());
        }
        Collections.addAll(command, SWITCH, directory.getAbsolutePath(), token, Long.toString(parentPid));
        if (mode != PracticeMode.TUTORIAL) command.add(mode.name());
        return command;
    }
}
