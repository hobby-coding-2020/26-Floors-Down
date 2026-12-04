/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon;

/** Parent-only installation progress, separate from legacy intro and child progression. */
public final class TutorialProgress {
    public enum State { NOT_STARTED, INCOMPLETE, COMPLETE, EXISTING }
    public static final String KEY = "tutorial_state";
    private TutorialProgress() { }
    public static void initialize(int previousVersion) {
        if (SPDSettings.getString(KEY, "").isEmpty()) SPDSettings.put(KEY,
                (previousVersion == 0 ? State.NOT_STARTED : State.EXISTING).name());
    }
    public static State state() {
        try { return State.valueOf(SPDSettings.getString(KEY, State.EXISTING.name())); }
        catch (IllegalArgumentException invalid) { return State.EXISTING; }
    }
    /** Persist before asking the platform to launch: interruption never causes another automatic entry. */
    public static boolean scheduleInitialEntry() {
        if (state() != State.NOT_STARTED) return false;
        SPDSettings.put(KEY, State.INCOMPLETE.name());
        return true;
    }
}
