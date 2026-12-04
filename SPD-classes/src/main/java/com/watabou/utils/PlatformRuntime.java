/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.watabou.utils;

import com.badlogic.gdx.utils.Os;
import com.badlogic.gdx.utils.SharedLibraryLoader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** The web backend supplies these two JVM services at compile time. */
public final class PlatformRuntime {
    private PlatformRuntime() {}
    static Os os() { return SharedLibraryLoader.os; }

    public static String sha256(String text) throws IOException {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(64);
            for (byte b : bytes) {
                result.append(Character.forDigit((b & 255) >>> 4, 16));
                result.append(Character.forDigit(b & 15, 16));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException e) { throw new IOException(e); }
    }
}
