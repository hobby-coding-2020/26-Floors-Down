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

import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import static com.shatteredpixel.shatteredpixeldungeon.services.ads.RewardedAdProvider.*;

/**
 * Serializes one provider request, rejecting duplicate, terminal, cancelled and foreign events.
 * Listeners execute on the calling provider thread; gameplay clients must dispatch and revalidate
 * their own durable run/slot state before changing the game. This layer never grants rewards.
 */
public final class RewardedAdController implements AutoCloseable {

	private final RewardedAdProvider provider;
	private final BooleanSupplier sessionActive;
	private String runId;
	private int slot;
	private Request pending;
	private Callback listener;
	private boolean rewarded;
	private boolean closed;

	public RewardedAdController( RewardedAdProvider provider, BooleanSupplier sessionActive ) {
		this.provider = Objects.requireNonNull(provider);
		this.sessionActive = Objects.requireNonNull(sessionActive);
	}

	/** Call on every new/loaded run or slot change, including when the run ID is unchanged. */
	public synchronized void beginRun( String runId, int slot ) {
		if (runId == null || runId.trim().isEmpty() || slot < 1) {
			throw new IllegalArgumentException("a run ID and positive save slot are required");
		}
		cancel();
		this.runId = runId;
		this.slot = slot;
	}

	public synchronized void setNeeded(boolean supplies, boolean revive) {
		if (active()) provider.setNeeded(supplies, revive);
	}

	public synchronized boolean canRetryLoad(Readiness state) {
		return active() && pending == null && provider.supportsLoadRetry()
				&& (state == Readiness.ERROR || state == Readiness.NO_INVENTORY || state == Readiness.NETWORK_UNAVAILABLE);
	}

	public synchronized void retryLoad(Placement placement) {
		if (canRetryLoad(readiness(placement))) provider.retryLoad(placement);
	}

	/** Whether a new offer may open. An offer already open keeps following readiness. */
	public synchronized boolean offerable(Placement placement) {
		Objects.requireNonNull(placement);
		if (!active() || runId == null) return false;
		try {
			return !provider.unavailable(placement);
		} catch (RuntimeException failure) {
			return true;
		}
	}

	public synchronized Readiness readiness( Placement placement ) {
		Objects.requireNonNull(placement);
		if (!active() || runId == null) return Readiness.DISABLED;
		if (pending != null) return Readiness.LOADING;
		try {
			Readiness result = provider.readiness(placement);
			return result == null ? Readiness.ERROR : result;
		} catch (RuntimeException failure) {
			return Readiness.ERROR;
		}
	}

	/** Returns null when unavailable; no callback or provider show occurs in that case. */
	public synchronized Request show( Placement placement, Callback listener ) {
        return show(placement, listener, request -> { });
    }

    public synchronized Request show(Placement placement, Callback listener, Consumer<Request> beforeShow) {
        Objects.requireNonNull(listener);
        if (readiness(placement) != Readiness.READY) return null;
		Request request = new Request(runId, UUID.randomUUID().toString(), slot, placement);
		pending = request;
		this.listener = listener;
		rewarded = false;
        try {
            beforeShow.accept(request);
        } catch (RuntimeException failure) {
            pending = null;
            this.listener = null;
            throw failure;
        }
        try {
            provider.show(request, new Callback() {
				@Override public void onReward( Request event ) { reward(event); }
				@Override public void onClosed( Request event ) { finish(event, null); }
				@Override public void onFailed( Request event, Failure failure ) {
					finish(event, failure == null ? Failure.SHOW_FAILED : failure);
				}
			});
		} catch (RuntimeException failure) {
			finish(request, Failure.SHOW_FAILED);
		}
		return request;
	}

	private boolean active() { return !closed && sessionActive.getAsBoolean(); }

	private boolean accepts( Request request ) {
		return active() && request != null && pending == request;
	}

	private synchronized void reward( Request request ) {
		if (!accepts(request) || rewarded) return;
		rewarded = true;
		listener.onReward(request);
	}

	private synchronized void finish( Request request, Failure failure ) {
		if (!accepts(request)) return;
		Callback target = listener;
		pending = null;
		listener = null;
		if (failure == null) target.onClosed(request);
		else target.onFailed(request, failure);
	}

	public synchronized void cancel() {
		Request request = pending;
		pending = null;
		listener = null;
		if (request != null) {
			try { provider.cancel(request); } catch (RuntimeException ignored) { /* invalidated */ }
		}
	}

	@Override public synchronized void close() {
		closed = true;
		runId = null;
		cancel();
	}
}
