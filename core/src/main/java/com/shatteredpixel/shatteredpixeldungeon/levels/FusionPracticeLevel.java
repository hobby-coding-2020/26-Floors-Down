/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.entrance.EntranceRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.FusionPracticeTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import java.util.ArrayList;
import java.util.Arrays;

/** Fixed, initially empty arena. Its traps never occupy any spawn destination. */
public class FusionPracticeLevel extends SewerLevel {
    private boolean heroPress;
    @Override protected boolean build() {
        buildSummoningRoom(17);
        return true;
    }
    protected void buildSummoningRoom(int floorWidth) {
        setSize(floorWidth, 13);
        Arrays.fill(map, Terrain.WALL);
        roomEntrance = new EntranceRoom();
        roomEntrance.set(1, 1, 15, 11);
        Painter.fill(this, roomEntrance, 1, Terrain.EMPTY);
        rooms = new ArrayList<>();
        rooms.add(roomEntrance);
        roomExit = null;
        itemsToSpawn.clear();
        for (int kind = 0; kind < 3; kind++) {
            placeVisibleTrap(5 + kind * 3, 8, new FusionPracticeTrap(kind));
        }
    }
    protected void placeVisibleTrap(int x, int y, Trap trap) {
        int cell = x + y * width();
        map[cell] = Terrain.TRAP;
        setTrap(trap, cell).visible = true;
    }
    @Override protected void createMobs() { }
    @Override protected void createItems() { }
    @Override public int entrance() { return 8 + 9 * width(); }
    @Override public Actor addRespawner() { return null; }
    @Override public boolean spawnMob(int distanceLimit) { return false; }
    @Override public void occupyCell(Char ch) {
        boolean previous = heroPress;
        heroPress = ch == Dungeon.hero && Dungeon.hero.takingStep();
        try { super.occupyCell(ch); }
        finally { heroPress = previous; }
    }
    public boolean heroPress(int cell) { return heroPress && Dungeon.hero != null && Dungeon.hero.pos == cell; }
    public int[] spawnCells(int kind) {
        if (kind == 0) return new int[]{5 + 6 * width()};
        if (kind == 1) return new int[]{8 + 3 * width()};
        return new int[]{10 + 6 * width(), 11 + 6 * width(), 12 + 6 * width()};
    }
}
