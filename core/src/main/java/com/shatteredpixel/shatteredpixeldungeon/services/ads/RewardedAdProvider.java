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
package com.shatteredpixel.shatteredpixeldungeon.services.ads;

/** SDK-free transport. Providers echo the exact request capability in every callback. */
public interface RewardedAdProvider {

	enum Placement { START_SUPPLIES, REVIVE }

	enum Readiness { DISABLED, LOADING, NO_INVENTORY, NETWORK_UNAVAILABLE, ERROR, READY }

	enum Failure { NO_INVENTORY, NETWORK_UNAVAILABLE, SHOW_FAILED }

	/** Hints for providers with placement-specific preloading. Readiness is always a pure query. */
	default void setNeeded(boolean supplies, boolean revive) { }
	default boolean supportsLoadRetry() { return false; }
	default void retryLoad(Placement placement) { }
	/** True while repeated failures suggest the platform withholds this placement; no new offer opens. */
	default boolean unavailable(Placement placement) { return false; }

	Readiness readiness( Placement placement );

	/** May callback synchronously or later, on any thread. Reward precedes close. */
	void show( Request request, Callback callback );

	/** Best effort dismissal; the controller invalidates the request before calling this. */
	void cancel( Request request );

	interface Callback {
		void onReward( Request request );
		void onClosed( Request request );
		void onFailed( Request request, Failure failure );
	}

	/** Immutable identity only. It is not a receipt or proof that gameplay rewards were saved. */
	final class Request {
		public final String runId;
		public final String requestId;
		public final int slot;
		public final Placement placement;

		Request( String runId, String requestId, int slot, Placement placement ) {
			this.runId = runId;
			this.requestId = requestId;
			this.slot = slot;
			this.placement = placement;
		}
	}
}
