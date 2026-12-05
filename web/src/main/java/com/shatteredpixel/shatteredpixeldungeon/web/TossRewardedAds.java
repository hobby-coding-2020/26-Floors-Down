/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.web;

import com.shatteredpixel.shatteredpixeldungeon.services.ads.RewardedAdProvider;
import com.watabou.noosa.audio.Music;
import org.teavm.jso.*;

final class TossRewardedAds implements RewardedAdProvider {
    @JSFunctor interface Event extends JSObject { void accept(String type); }

    @JSBody(script = "return !!window.tossGame && !!window.tossGame.ads && window.tossGame.ads.supported();")
    static native boolean supported();
    @JSBody(params = {"supplies","revive"}, script = "window.tossGame.ads.setNeeded(supplies,revive);")
    private static native void demand(boolean supplies, boolean revive);
    @JSBody(params = "placement", script = "window.tossGame.ads.retry(placement);")
    private static native void retry(String placement);
    @JSBody(params = "placement", script = "return window.tossGame.ads.readiness(placement);")
    private static native String status(String placement);
    @JSBody(params = "placement", script = "return !!window.tossGame.ads.unavailable(placement);")
    private static native boolean withheld(String placement);
    @JSBody(params = {"placement","id","callback"}, script = "window.tossGame.ads.show(placement,id,callback);")
    private static native void present(String placement, String id, Event callback);
    @JSBody(params = "id", script = "window.tossGame.ads.cancel(id);")
    private static native void cancel(String id);

    public void setNeeded(boolean supplies, boolean revive) { demand(supplies, revive); }
    public boolean supportsLoadRetry() { return true; }
    public void retryLoad(Placement placement) { retry(placement.name()); }
    public Readiness readiness(Placement placement) { return Readiness.valueOf(status(placement.name())); }
    public boolean unavailable(Placement placement) { return withheld(placement.name()); }
    public void cancel(Request request) { cancel(request.requestId); finished(); }
    public void show(Request request, Callback callback) {
        // Toss draws the ad over the WebView, which can keep playing music underneath.
        presenting = true;
        Music.INSTANCE.pause();
        present(request.placement.name(), request.requestId, event -> {
            if (event.equals("reward")) { callback.onReward(request); return; }
            finished();
            if (event.equals("closed")) callback.onClosed(request);
            else callback.onFailed(request, Failure.valueOf(event));
        });
    }

    private static boolean presenting, resumeMusic;
    /** Ad callbacks arrive outside the render loop, so the next frame resumes the music. */
    private static void finished() {
        if (!presenting) return;
        presenting = false;
        resumeMusic = true;
    }
    static boolean presenting() { return presenting; }
    static boolean takeMusicResume() {
        boolean resume = resumeMusic;
        resumeMusic = false;
        return resume;
    }
}
