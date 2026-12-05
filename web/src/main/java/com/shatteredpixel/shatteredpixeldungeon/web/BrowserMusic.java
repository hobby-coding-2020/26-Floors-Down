/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.web;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.files.FileHandle;
import com.github.xpenatan.gdx.teavm.backends.web.webaudio.howler.Howl;
import com.github.xpenatan.gdx.teavm.backends.web.webaudio.howler.HowlTeaAudio;
import org.teavm.jso.JSBody;
import org.teavm.jso.dom.html.HTMLDocument;

/** Fetch the current soundtrack by URL so title input never waits for music bytes. */
final class BrowserMusic implements Music {
    static final class Audio extends HowlTeaAudio {
        Audio() {
            // WebKit may only allow play() inside the original input event.
            HTMLDocument document = HTMLDocument.current();
            for (String event : new String[]{"touchend", "click", "keydown"}) {
                document.addEventListener(event, ignored -> retryBlockedTrack(), true);
            }
        }

        @Override public Music newMusic(FileHandle file) { return new BrowserMusic(file.path()); }
    }
    private static BrowserMusic requested;
    private final Howl track;
    private boolean blocked;
    // Howler 2.2.4 queues a pause or stop made while an HTML5 play() is starting and never runs
    // it. On Android the tap that opens a rewarded ad also retries a track the gesture rule had
    // blocked, so the music played on under the ad. Such a request now waits for the start.
    private boolean starting, wanted, rewind;
    // Howler loops HTML5 audio by stopping and playing again from a timer. A phone WebView can
    // refuse or stall that untouched play(), so the idle title fell silent after one pass. The
    // audio element loops by itself instead, and Howler treats the track as a single play.
    private boolean looping;
    private OnCompletionListener completion;
    private BrowserMusic(String path) {
        track = open(path);
        track.on("play", () -> {
            starting = false;
            if (!wanted) halt();
        });
        track.on("playerror", () -> {
            starting = false;
            if (requested == this) blocked = true;
        });
        track.on("loaderror", () -> starting = false);
        track.on("end", () -> {
            starting = false;
            if (!isLooping()) cancelRetry();
            if (completion != null) completion.onCompletion(this);
        });
    }
    @JSBody(params = "path", script = "return new Howl({src:[window.tossGame.assetUrl(path)],html5:true});")
    private static native Howl open(String path);
    private static void retryBlockedTrack() {
        if (requested != null && requested.blocked) requested.play();
    }
    private void cancelRetry() {
        if (requested == this) requested = null;
        blocked = false;
    }
    public void play() {
        if (!com.watabou.noosa.audio.Music.INSTANCE.isEnabled()) {
            cancelRetry();
            return;
        }
        requested = this;
        blocked = false;
        wanted = true;
        if (!isPlaying()) {
            starting = true;
            track.play();
            loopNatively(track, looping);
        }
    }
    public void pause() { halt(false); }
    public void stop() { halt(true); }
    private void halt(boolean rewind) {
        cancelRetry();
        wanted = false;
        this.rewind = rewind;
        if (!starting) halt();
    }
    private void halt() {
        if (rewind) track.stop();
        else track.pause();
    }
    public boolean isPlaying() { return track.isPlaying(); }
    public void setLooping(boolean value) {
        looping = value;
        track.setLoop(false);
        loopNatively(track, value);
    }
    @JSBody(params = {"howl", "loop"}, script = "howl._sounds.forEach(function(s){ if (s._node) s._node.loop = loop; });")
    private static native void loopNatively(Howl howl, boolean loop);
    public boolean isLooping() { return looping; }
    public void setVolume(float value) { track.setVolume(value); }
    public float getVolume() { return track.getVolume(); }
    public void setPan(float pan, float volume) { track.setStereo(pan); track.setVolume(volume); }
    public void setPosition(float value) { track.setSeek(value); }
    public float getPosition() { return track.getSeek(); }
    public void setOnCompletionListener(OnCompletionListener listener) { completion = listener; }
    public void dispose() { cancelRetry(); completion = null; track.unload(); }
}
