/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon;

import com.badlogic.gdx.Preferences;
import com.watabou.utils.PlatformSupport.PracticeMode;

/** Durable parent request. A receipt is consumed only after the matching child is known dead. */
public final class PracticeReturn {
    private static final String TOKEN = "practice_pending_token", MODE = "practice_pending_mode",
            RESULT = "practice_pending_result", PID = "practice_pending_pid";
    private final Preferences preferences;
    public PracticeReturn(Preferences preferences) { this.preferences = preferences; }
    public synchronized boolean pending() { return !preferences.getString(TOKEN, "").isEmpty(); }
    public synchronized void begin(String token, PracticeMode mode) {
        if (pending() || token == null || token.isEmpty() || mode == null) throw new IllegalStateException("Request already pending or invalid");
        preferences.putString(TOKEN, token).putString(MODE, mode.name()).remove(RESULT);
        preferences.remove(PID); preferences.flush();
    }
    public synchronized PracticeMode mode() {
        try { return PracticeMode.valueOf(preferences.getString(MODE, "")); }
        catch (IllegalArgumentException invalid) { return null; }
    }
    public synchronized int waitingPid() { return preferences.getInteger(PID, -1); }
    public synchronized boolean receive(String token, String mode, String result, int pid) {
        if (!pending() || waitingPid() > 0 || !preferences.getString(TOKEN, "").equals(token)
                || !preferences.getString(MODE, "").equals(mode) || pid <= 0) return false;
        PracticeSession.Result parsed;
        try { parsed = PracticeSession.Result.valueOf(result); }
        catch (IllegalArgumentException | NullPointerException invalid) { return false; }
        if (parsed == PracticeSession.Result.FINISHED && mode() != PracticeMode.TUTORIAL) return false;
        preferences.putString(RESULT, parsed.name()).putInteger(PID, pid); preferences.flush();
        return true;
    }
    public synchronized PracticeSession.Result confirmedDead(int pid) {
        if (!pending() || pid <= 0 || pid != waitingPid()) return null;
        PracticeSession.Result result;
        try { result = PracticeSession.Result.valueOf(preferences.getString(RESULT, "")); }
        catch (IllegalArgumentException invalid) { cancel(); return null; }
        if (result == PracticeSession.Result.FINISHED && mode() == PracticeMode.TUTORIAL) {
            preferences.putString(TutorialProgress.KEY, TutorialProgress.State.COMPLETE.name());
        }
        clear(); preferences.flush();
        return result;
    }
    public synchronized void cancel() { clear(); preferences.flush(); }
    private void clear() {
        preferences.remove(TOKEN); preferences.remove(MODE); preferences.remove(RESULT); preferences.remove(PID);
    }
}
