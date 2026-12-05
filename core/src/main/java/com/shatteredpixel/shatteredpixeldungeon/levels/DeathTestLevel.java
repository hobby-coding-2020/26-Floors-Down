/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.EmptyRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrimTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap;

public class DeathTestLevel extends FusionPracticeLevel {
    @Override protected boolean build() {
        buildSummoningRoom(31);
        EmptyRoom trapRoom = new EmptyRoom();
        trapRoom.set(15, 1, 29, 11);
        rooms.add(trapRoom);
        Painter.fill(this, trapRoom, 1, Terrain.EMPTY);
        Painter.set(this, 15, 6, Terrain.DOOR);

        placeVisibleTrap(18, 4, new BurningTrap());
        placeVisibleTrap(21, 4, new ChillingTrap());
        placeVisibleTrap(24, 4, new PoisonDartTrap());
        placeVisibleTrap(27, 4, new ShockingTrap());
        placeVisibleTrap(18, 8, new GrippingTrap());
        placeVisibleTrap(21, 8, new ExplosiveTrap());
        placeVisibleTrap(24, 8, new GrimTrap());
        placeVisibleTrap(27, 8, new DisintegrationTrap());
        return true;
    }
}
