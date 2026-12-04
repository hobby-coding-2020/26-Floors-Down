/* Shadow Pixel Dungeon. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon;

/** Main-thread wait for a disposable child to die before another can be launched. */
public final class PracticeExitWait {
    public interface ProcessProbe {
        /** null means unknown; only false establishes that the child is gone. */
        Boolean alive(int pid);
    }
    public interface Scheduler {
        void postDelayed(Runnable task, long delayMillis);
        void remove(Runnable task);
    }
    private final ProcessProbe probe;
    private final Scheduler scheduler;
    private final PracticeSession.Exit exit;
    private final Runnable poll = this::poll;
    private int pid = -1, polls;
    private boolean retry, closed;

    public PracticeExitWait(ProcessProbe probe, Scheduler scheduler, PracticeSession.Exit exit) {
        this.probe = probe;
        this.scheduler = scheduler;
        this.exit = exit;
    }

    public void await(int pid, boolean retry) {
        if (closed || this.pid > 0) return;
        if (pid <= 0) throw new IllegalArgumentException("Child PID required");
        this.pid = pid;
        this.retry = retry;
        polls = 0;
        poll();
    }

    private void poll() {
        if (closed || pid <= 0) return;
        if (Boolean.FALSE.equals(probe.alive(pid))) {
            pid = -1;
            exit.leave(retry);
        } else {
            // Slow or temporarily unobservable exits remain pending, with a bounded poll rate.
            if (polls < 100) polls++;
            scheduler.postDelayed(poll, polls < 100 ? 50 : 1000);
        }
    }

    public void close() {
        closed = true;
        pid = -1;
        scheduler.remove(poll);
    }
}
