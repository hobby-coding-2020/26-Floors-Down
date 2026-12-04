/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PracticeSession;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SoulOrb;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.entrance.EntranceRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;

import java.util.ArrayList;
import java.util.Arrays;

/** The same sight line and safe neighbors for all three Soul Exchange landing cases. */
public class ExchangeTestLevel extends SewerLevel {
    public int batCell() { return 5 + 3 * width(); }
    @Override public int entrance() { return 5 + 6 * width(); }

    @Override protected boolean build() {
        setSize(11, 11);
        Arrays.fill(map, Terrain.WALL);
        roomEntrance = new EntranceRoom();
        roomEntrance.set(0, 0, 10, 10);
        Painter.fill(this, roomEntrance, 1, Terrain.EMPTY);
        rooms = new ArrayList<>();
        rooms.add(roomEntrance);
        roomExit = null;
        itemsToSpawn.clear();
        switch (PracticeSession.capture().exchangeGround()) {
            case PIT:
                map[batCell()] = Terrain.CHASM;
                break;
            case TRAP:
                map[batCell()] = Terrain.TRAP;
                setTrap(new WornDartTrap().reveal(), batCell());
                break;
            case FLOOR:
                break;
        }
        return true;
    }

    @Override protected void createMobs() {
        ((SoulOrb) Dungeon.hero.belongings.artifact).placeExchangeTestBat(this);
    }
    @Override protected void createItems() { }
    @Override public Actor addRespawner() { return null; }
    @Override public boolean spawnMob(int distanceLimit) { return false; }
}
