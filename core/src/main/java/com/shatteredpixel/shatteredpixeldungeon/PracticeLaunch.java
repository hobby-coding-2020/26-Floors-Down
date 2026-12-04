/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/** One-use launch permits survive process death only to reject replay of the old Activity intent. */
public final class PracticeLaunch {
    private PracticeLaunch() { }
    public static String issue(File noBackupDirectory) throws IOException {
        File directory = directory(noBackupDirectory);
        String token = UUID.randomUUID().toString();
        if (!new File(directory, token).createNewFile()) throw new IOException("Cannot issue practice permit");
        return token;
    }
    public static File consume(File noBackupDirectory, String token, boolean recreated) throws IOException {
        if (recreated || token == null || !token.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
            throw new IOException("Practice launch cannot be resumed");
        }
        File directory = directory(noBackupDirectory);
        // delete is the atomic one-use claim across processes. Never accept an old intent twice.
        if (!new File(directory, token).delete()) throw new IOException("Practice launch already consumed");
        File root = new File(directory, "session-" + UUID.randomUUID());
        if (!root.mkdir()) throw new IOException("Cannot create fresh practice root");
        return root.getCanonicalFile();
    }
    private static File directory(File noBackupDirectory) throws IOException {
        File directory = new File(noBackupDirectory.getCanonicalFile(), "practice");
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Cannot create practice directory");
        if (!directory.getAbsoluteFile().equals(directory.getCanonicalFile())) throw new IOException("Practice directory alias");
        return directory;
    }
}
