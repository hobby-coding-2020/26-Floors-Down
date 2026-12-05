/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.services.exchange;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Bundle;

/** Exchange lands only on the exact soldier cell, without displacement. */
public final class ExchangeLanding {
    private ExchangeLanding() {}
    public static int resolve(Level level, Hero hero, int point) {
        return resolve(level, hero, point, null);
    }

    public static int resolve(Level level, Hero hero, int point, Mob swapping) {
        if (level == null || hero == null || !level.insideMap(point)
                || !level.passable[point] || level.avoid[point] || level.pit[point]
                || level.traps.get(point) != null || level.plants.get(point) != null
                || level.invalidHeroPos(point)
                || Char.hasProp(hero, Char.Property.LARGE) && !level.openSpace[point]) return -1;
        for (Mob mob : level.mobs) if (mob != swapping && mob.pos == point) return -1;
        if (level == Dungeon.level) {
            if (hero.pos == point) return -1;
            for (Char actor : Actor.chars()) if (actor != swapping && actor.pos == point) return -1;
        }
        return point;
    }

    /** No Bundle.get()/actor constructors: raw destination inspection cannot disturb source actors. */
    public static int resolve(Bundle floor, Hero hero, int point) {
        if (floor == null || !floor.contains("level")) return -1;
        Bundle level = floor.getBundle("level");
        for (String key : new String[]{"width", "height", "map", "mobs", "traps", "plants"})
            if (!level.contains(key)) return -1;
        int width = level.getInt("width"), height = level.getInt("height");
        int[] map = level.getIntArray("map");
        if (hero == null || width < 3 || height < 3 || map == null || map.length != (long)width * height
                || point < width || point >= map.length - width || point % width == 0 || point % width == width - 1
                || map[point] < 0 || map[point] >= Terrain.flags.length) return -1;
        int flags = Terrain.flags[map[point]];
        if ((flags & Terrain.PASSABLE) == 0 || (flags & (Terrain.AVOID | Terrain.PIT)) != 0) return -1;
        for (String key : new String[]{"mobs", "traps", "plants"}) {
            Bundle[] objects = level.getBundleArray(key);
            if (objects == null) return -1;
            for (Bundle object : objects) {
                if (!object.contains("pos") || object.getInt("pos") == point) return -1;
            }
        }
        // Check base clearance here; the loaded level also knows about blobs and map-specific gates.
        if (Char.hasProp(hero, Char.Property.LARGE)) {
            for (int dy = -1; dy <= 1; dy += 2) for (int dx = -1; dx <= 1; dx += 2) {
                if (clearForLarge(map, width, point + dx) && clearForLarge(map, width, point + dy * width)
                        && clearForLarge(map, width, point + dy * width + dx)) return point;
            }
            return -1;
        }
        return point;
    }

    private static boolean clearForLarge(int[] map, int width, int cell) {
        if (cell < width || cell >= map.length - width || cell % width == 0 || cell % width == width - 1
                || map[cell] < 0 || map[cell] >= Terrain.flags.length) return false;
        int flags = Terrain.flags[map[cell]];
        return (flags & Terrain.SOLID) == 0 || (flags & Terrain.PASSABLE) != 0;
    }
}
