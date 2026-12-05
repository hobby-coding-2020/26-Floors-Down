/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.services.exchange;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.PracticeSession;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;

/** Compare exact map types: boss, quest and practice maps can extend ordinary maps. */
public final class StationRules {
    private StationRules() {}

    public static boolean allowed(Level level, int depth, int branch) {
        return level != null && allowed(level.getClass().getName(), depth, branch);
    }

    static boolean allowed(String mapClass, int depth, int branch) {
        if (branch != 0) return false;
        if (depth == 20) {
            return CityBossLevel.class.getName().equals(mapClass)
                    && Badges.earnedThisRun(Badges.Badge.BOSS_SLAIN_4);
        }
        if (depth == 1 && ExchangeTestLevel.class.getName().equals(mapClass)) {
            return PracticeSession.exchangeTest();
        }
        if (depth < 1 || depth > 24 || depth % 5 == 0) return false;
        if (depth < 5) return SewerLevel.class.getName().equals(mapClass);
        if (depth < 10) return PrisonLevel.class.getName().equals(mapClass);
        if (depth < 15) return CavesLevel.class.getName().equals(mapClass);
        if (depth < 20) return CityLevel.class.getName().equals(mapClass);
        return HallsLevel.class.getName().equals(mapClass);
    }
}
