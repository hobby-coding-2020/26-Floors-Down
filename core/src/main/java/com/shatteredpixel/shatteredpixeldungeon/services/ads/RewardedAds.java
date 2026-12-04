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

import com.watabou.utils.PersistenceIsolation;

import java.io.File;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/** One platform-owned ordinary session, or an exact isolated test session. No provider is the default. */
public final class RewardedAds {

	private static volatile Session session;
	private static final RewardedAdController DISABLED = new RewardedAdController(
			new RewardedAdProvider() {
				@Override public Readiness readiness( Placement placement ) { return Readiness.DISABLED; }
				@Override public void show( Request request, Callback callback ) { }
				@Override public void cancel( Request request ) { }
			}, () -> false);

	private RewardedAds() { }

	public static RewardedAdController controller() {
		Session current = session;
		return current != null && current.isActive() ? current.controller : DISABLED;
	}

	/** Called at ordinary run binding and when a placement is consumed or declined. */
	static void prepareForRun(RunAdState state) {
		boolean eligible = state != null && state.slot > 0 && state.choice != RunAdState.Choice.INELIGIBLE;
		boolean supplies = eligible && state.choice == RunAdState.Choice.OFFER;
		boolean revive = eligible && !state.reviveUsed && (state.death == RunAdState.Death.NONE
				|| state.death == RunAdState.Death.OFFER || state.death == RunAdState.Death.ANKH
				|| state.death == RunAdState.Death.ANKH_APPLIED);
		controller().setNeeded(supplies, revive);
	}

	public static Session activeSession() {
        Session current = session;
        return current != null && current.isActive() ? current : null;
    }

    public static Session isolatedSession() {
        Session current = activeSession();
        return current != null && current.scope != null ? current : null;
    }

    /** Android owns this lifetime independently of network readiness or user consent. */
    public static synchronized Session installOrdinary(RewardedAdProvider provider, BooleanSupplier lifetime) {
        Objects.requireNonNull(provider);
        Objects.requireNonNull(lifetime);
        if (!lifetime.getAsBoolean()) throw new IllegalStateException("active platform lifetime required");
        if (activeSession() != null) throw new IllegalStateException("rewarded ads session already active");
        session = new Session(null, provider, lifetime);
        return session;
    }

	public static synchronized Session installIsolated( PersistenceIsolation.Scope scope,
			RewardedAdProvider provider ) {
		Objects.requireNonNull(scope);
		Objects.requireNonNull(provider);
		if (!scope.isActive()) throw new IllegalStateException("active persistence isolation required");
		if (session != null && session.isActive()) {
			throw new IllegalStateException("rewarded ads isolated session already active");
		}
		session = new Session(scope, provider, scope::isActive);
		return session;
	}

	public static boolean isolatedAt( File root ) {
		Session current = session;
		return current != null && current.isActive() && current.scope != null && current.scope.rootDirectory().equals(root);
	}

	public static final class Session implements AutoCloseable {
		private final PersistenceIsolation.Scope scope;
		private final RewardedAdController controller;
        private final BooleanSupplier lifetime;
		private volatile boolean closed;

		private Session( PersistenceIsolation.Scope scope, RewardedAdProvider provider, BooleanSupplier lifetime ) {
			this.scope = scope;
            this.lifetime = lifetime;
			controller = new RewardedAdController(provider, this::isActive);
		}

		public boolean isActive() { return !closed && session == this && lifetime.getAsBoolean(); }

		@Override public void close() {
			closed = true;
			controller.close();
		}
	}
}
