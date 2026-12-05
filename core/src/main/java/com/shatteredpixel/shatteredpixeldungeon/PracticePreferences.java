/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon;

import com.badlogic.gdx.Preferences;
import java.util.LinkedHashMap;
import java.util.Map;

/** Explicit display/audio/control whitelist. Progress, unlocks, version and intro never cross. */
public final class PracticePreferences {
    private PracticePreferences() { }
    private static final String[] KEYS = {
        SPDSettings.KEY_LANG, SPDSettings.KEY_FULLSCREEN, SPDSettings.KEY_LANDSCAPE,
        SPDSettings.KEY_ZOOM, SPDSettings.KEY_BRIGHTNESS, SPDSettings.KEY_GRID,
        SPDSettings.KEY_CAMERA_FOLLOW, SPDSettings.KEY_SCREEN_SHAKE, SPDSettings.KEY_UI_SIZE,
        SPDSettings.KEY_SCALE, SPDSettings.KEY_QUICK_SWAP, SPDSettings.KEY_FLIPTOOLBAR,
        SPDSettings.KEY_FLIPTAGS, SPDSettings.KEY_BARMODE, SPDSettings.KEY_SLOTWATERSKIN,
        SPDSettings.KEY_SYSTEMFONT, SPDSettings.KEY_VIBRATION, SPDSettings.KEY_CONTROLLER_SENS,
        SPDSettings.KEY_MOVE_SENS, SPDSettings.KEY_MUSIC, SPDSettings.KEY_MUSIC_VOL,
        SPDSettings.KEY_SOUND_FX, SPDSettings.KEY_SFX_VOL, SPDSettings.KEY_IGNORE_SILENT,
        SPDSettings.KEY_MUSIC_BG
    };
    public static Map<String, Object> filter(Map<String, ?> values) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : KEYS) {
            Object value = values.get(key);
            if (value instanceof String || value instanceof Boolean || value instanceof Integer
                    || value instanceof Long || value instanceof Float) result.put(key, value);
        }
        return result;
    }
    public static void apply(Preferences target, Map<String, ?> values) {
        target.put(filter(values));
        target.flush();
    }
}
