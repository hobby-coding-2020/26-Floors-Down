/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon;

import com.watabou.utils.PersistenceIsolation;

/**
 * Capability installed only by the dedicated isolated desktop bootstrap.
 * A development version string is deliberately insufficient to enable test UI.
 */
public final class IsolatedTestMode {

	public static final String CHECKOUT_IDENTITY_PROPERTY =
			"shadowpd.isolatedTest.checkout";
	private static final String UNKNOWN_CHECKOUT = "unknown";
	private static final int MAX_CHECKOUT_IDENTITY_LENGTH = 96;

	private static final Object LOCK = new Object();

	private static Session activeSession;

	private IsolatedTestMode() {
	}

	public static Session install( PersistenceIsolation.Scope persistenceScope ) {
		if (persistenceScope == null) {
			throw new NullPointerException("persistence scope must not be null");
		}
		synchronized (LOCK) {
			if (activeSession != null && activeSession.isActiveLocked()) {
				throw new IllegalStateException("isolated test mode is already active");
			}
			if (!persistenceScope.isActive()) {
				throw new IllegalStateException("isolated test mode requires active persistence isolation");
			}
			if (activeSession != null) {
				activeSession.closed = true;
				IsolatedTestState.discard(activeSession);
			}
			activeSession = new Session(persistenceScope, checkoutIdentityFromProperty());
			return activeSession;
		}
	}

	public static boolean menuAvailable() {
		synchronized (LOCK) {
			return activeSession != null && activeSession.isActiveLocked();
		}
	}

	/** Returns an opaque snapshot of the current capability for exact-session callback checks. */
	public static Session captureSession() {
		synchronized (LOCK) {
			return activeSession != null && activeSession.isActiveLocked()
					? activeSession
					: null;
		}
	}

	public static boolean sessionActive( Session session ) {
		if (session == null) return false;
		synchronized (LOCK) {
			return session.isActiveLocked();
		}
	}

	/**
	 * Revalidates the capability at action time so a stale button cannot open test UI.
	 */
	public static boolean runMenuAction( Runnable action ) {
		if (action == null) throw new NullPointerException("test menu action must not be null");
		synchronized (LOCK) {
			if (activeSession == null || !activeSession.isActiveLocked()) return false;
			action.run();
			return true;
		}
	}

	public static boolean runSessionAction( Session session, Runnable action ) {
		if (session == null) throw new NullPointerException("test session must not be null");
		if (action == null) throw new NullPointerException("test session action must not be null");
		synchronized (LOCK) {
			if (!session.isActiveLocked()) return false;
			action.run();
			return true;
		}
	}

	public static String checkoutIdentity( Session session ) {
		if (session == null) throw new NullPointerException("test session must not be null");
		synchronized (LOCK) {
			if (!session.isActiveLocked()) {
				throw new IllegalStateException(
						"checkout identity requires the live isolated test session");
			}
			return session.checkoutIdentity;
		}
	}

	private static String checkoutIdentityFromProperty() {
		String declared;
		try {
			declared = System.getProperty(CHECKOUT_IDENTITY_PROPERTY);
		} catch (SecurityException ignored) {
			return UNKNOWN_CHECKOUT;
		}
		if (declared == null) return UNKNOWN_CHECKOUT;

		StringBuilder sanitized = new StringBuilder();
		for (int i = 0; i < declared.length(); i++) {
			char c = declared.charAt(i);
			if (!Character.isISOControl(c)) {
				if (sanitized.length() == MAX_CHECKOUT_IDENTITY_LENGTH) {
					return UNKNOWN_CHECKOUT;
				}
				sanitized.append(c);
			}
		}
		String result = sanitized.toString().trim();
		return result.isEmpty() ? UNKNOWN_CHECKOUT : result;
	}

	public static final class Session implements AutoCloseable {

		private final PersistenceIsolation.Scope persistenceScope;
		private final String checkoutIdentity;
		private boolean closed;

		private Session( PersistenceIsolation.Scope persistenceScope,
				String checkoutIdentity ) {
			this.persistenceScope = persistenceScope;
			this.checkoutIdentity = checkoutIdentity;
		}

		private boolean isActiveLocked() {
			return !closed && activeSession == this && persistenceScope.isActive();
		}

		@Override
		public void close() {
			synchronized (LOCK) {
				if (closed) return;
				closed = true;
				IsolatedTestState.discard(this);
				if (activeSession == this) activeSession = null;
			}
		}
	}
}
