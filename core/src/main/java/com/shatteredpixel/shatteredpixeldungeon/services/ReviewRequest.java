/*
 * Shadow Pixel Dungeon
 * Copyright (C) 2026 Shadow Pixel Dungeon contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * This program is distributed without any warranty. See <http://www.gnu.org/licenses/>.
 */
package com.shatteredpixel.shatteredpixeldungeon.services;

import com.shatteredpixel.shatteredpixeldungeon.PracticeSession;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.Game;
import com.watabou.utils.PlatformSupport;

/**
 * Asks the host for a rating when a chapter has just been won: on the first arrival in a run at
 * the floor after each of the first four bosses, and after a victory. The request comes as soon as
 * the new floor or ending has faded in and nothing else needs the player. Each moment is used at
 * most once per player and only one is used per launch. The host decides whether its sheet appears
 * and never says what the player chose, so nothing in the game depends on it.
 */
public final class ReviewRequest {

	private static final int[] FLOORS = {6, 11, 16, 21};
	static final int VICTORY = 1 << FLOORS.length;

	private static int pending;
	private static boolean pendingOnFloor;
	private static boolean askedThisLaunch;

	private ReviewRequest() { }

	/** The hero reached this main dungeon floor for the first time in the run. */
	public static void arrived( int depth ) {
		for (int i = 0; i < FLOORS.length; i++) {
			if (FLOORS[i] == depth) offer(1 << i, true);
		}
	}

	/** The run was won. The ranking or surface scene that follows asks. */
	public static void won() {
		offer(VICTORY, false);
	}

	private static void offer( int moment, boolean floor ) {
		PlatformSupport platform = Game.platform;
		if (askedThisLaunch || platform == null || !platform.canRequestReview()
				|| PracticeSession.active() || (SPDSettings.reviewMoments() & moment) != 0) return;
		pending = moment;
		pendingOnFloor = floor;
	}

	/** True while a moment waits for a floor scene, or for an ending scene. */
	public static boolean waiting( boolean floor ) {
		return pending != 0 && pendingOnFloor == floor;
	}

	/** The scene has faded in and nothing else needs the player. */
	public static void ask() {
		if (pending == 0) return;
		// Record first, so a host failure can never ask twice at the same moment.
		SPDSettings.reviewMoments(SPDSettings.reviewMoments() | pending);
		pending = 0;
		askedThisLaunch = true;
		Game.platform.requestReview();
	}

	/** A floor left before its moment came leaves nothing for the next one. */
	public static void leftFloor() {
		if (pendingOnFloor) pending = 0;
	}
}
