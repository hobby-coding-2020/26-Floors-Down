/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Portions adapted from the Splintered Pixel Dungeon web launcher, revision
 * d3299487af20373c63434be702b5e9d0bd6b43dc (GPLv3 or later):
 * https://github.com/0505co/splintered-pixel-dungeon
 *
 * 26 Floors Down
 * Modified by 26 Floors Down contributors, 2026.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package com.shatteredpixel.shatteredpixeldungeon.web;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.github.xpenatan.gdx.teavm.backends.web.*;
import com.github.xpenatan.gdx.teavm.backends.web.filesystem.MemoryFileStorage;
import com.shatteredpixel.shatteredpixeldungeon.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.*;
import com.shatteredpixel.shatteredpixeldungeon.services.ads.RewardedAds;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Scene;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.*;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Storage;
import java.io.IOException;

public class WebLauncher extends ShatteredPixelDungeon {
    static boolean tutorial;
    private boolean readyMarked, remainingSoundsQueued;
    private long nextCheckpoint;
    private float savedDuration = -1;
    private WndOptions exitPrompt;
    private static final String ID = "26-floors-down";

    private WebLauncher() { super(new WebPlatformSupport()); }

    public static void main(String[] args) {
        version = args[0];
        versionCode = Integer.parseInt(args[1]);
        tutorial = consumeRoute("TUTORIAL");
        FileUtils.setDefaultFileProperties(Files.FileType.Local, "game/");
        WebApplicationConfiguration config = new WebApplicationConfiguration("canvas");
        config.width = config.height = 0;
        config.usePhysicalPixels = true;
        config.storagePrefix = ID;
        config.localStoragePrefix = ID + "-runtime";
        new WebApplication(new WebLauncher(), new BrowserFiles.Startup(), config) {
            // The host has already loaded gdx, FreeType and Howler alongside game.js.
            @Override protected void initGdxLibrary() {}
            @Override protected void initAudio() { Gdx.audio = new BrowserMusic.Audio(); }
        };
    }

    @Override public void create() {
        if (tutorial) {
            Preferences parent = Gdx.app.getPreferences(GameSettings.DEFAULT_PREFS_FILE);
            WebFiles files = (WebFiles) Gdx.files;
            MemoryFileStorage temporary = files.localStorage;
            Preferences preferences = new WebPreferences(Storage.getSessionStorage(), "26fd-tutorial", false) {
                @Override public void flush() {} // Changes live only in this tutorial VM.
            };
            PracticePreferences.apply(preferences, parent.get());
            GameSettings.set(preferences);
            PracticeSession.installWebTutorial(() -> files.localStorage == temporary, result -> {
                route(result == PracticeSession.Result.RETRY ? "TUTORIAL" : result.name());
            });
            switchScene(PracticeStartScene.class);
        } else {
            WebApplicationConfiguration config = ((WebApplication) Gdx.app).getConfig();
            GameSettings.set(new WebPreferences(Storage.getLocalStorage(),
                    config.storagePrefix + ":" + GameSettings.DEFAULT_PREFS_FILE, config.shouldEncodePreference) {
                @Override public void flush() {
                    if (!currentWindow()) return;
                    super.flush();
                    prefsChanged();
                }
            });
            if (consumeRoute("FINISHED")) SPDSettings.put(TutorialProgress.KEY, TutorialProgress.State.COMPLETE.name());
            consumeRoute("EXITED");
            if (TossRewardedAds.supported()) RewardedAds.installOrdinary(new TossRewardedAds(), () -> true);
        }
        if (!SPDSettings.contains(SPDSettings.KEY_LANG))
            SPDSettings.language(korean() ? Languages.KOREAN : Languages.ENGLISH);
        super.create();
        StartupFrames.finishWarmup((WebGraphics) Gdx.graphics);
        engineInitialized();
    }

    @Override public void pause() {
        Music.INSTANCE.pause();
        super.pause();
    }

    @Override public void resume() {
        super.resume();
        if (!TossRewardedAds.presenting()) Music.INSTANCE.resume();
    }

    @Override protected void queueSoundEffects() {
        Sample.INSTANCE.load(new String[]{Assets.Sounds.CLICK, Assets.Sounds.BADGE});
    }

    @JSBody(script = "return window.tossGame.playLoaded();")
    private static native boolean playLoaded();

    @Override public void render() {
        if (consumeBackPresses()) {
            // Toss reports Android back through its bridge rather than as a key.
            KeyEvent.addKeyEvent(new KeyEvent(Input.Keys.BACK, true));
            KeyEvent.addKeyEvent(new KeyEvent(Input.Keys.BACK, false));
        }
        if (TossRewardedAds.takeMusicResume()) Music.INSTANCE.resume();
        if (!remainingSoundsQueued && playLoaded()) {
            remainingSoundsQueued = true;
            super.queueSoundEffects();
        }
        super.render();
        if (!tutorial && scene() instanceof GameScene && !switchingScene() && Dungeon.hero != null
                && Dungeon.hero.ready && Dungeon.hero.isAlive() && realTime >= nextCheckpoint
                && savedDuration != elapsedTurns()) {
            nextCheckpoint = realTime + 1000;
            try {
                Dungeon.saveAll();
                savedDuration = elapsedTurns();
            } catch (IOException error) { reportException(error); }
        }
    }

    @Override protected void draw() {
        super.draw();
        if (switchingScene()) return;
        if (!readyMarked && (scene() instanceof WelcomeScene || scene() instanceof TitleScene
                || scene() instanceof InterlevelScene && ((InterlevelScene) scene()).waitingForContinue()
                || scene() instanceof GameScene && Dungeon.hero != null && Dungeon.hero.ready)) {
            readyMarked = true;
            markReady();
        }
    }

    /** Leaving from a title or welcome screen asks first, then closes the Toss view. */
    @Override public void finish() {
        Scene current = scene();
        if (!tossControls() || current == null || exitPrompt != null && exitPrompt.parent != null) return;
        exitPrompt = new WndOptions(Icons.get(Icons.EXIT), Messages.get(WebLauncher.class, "exit_title"),
                Messages.get(WebLauncher.class, "exit_body"), Messages.get(WebLauncher.class, "exit_confirm"),
                Messages.get(WebLauncher.class, "exit_cancel")) {
            @Override protected void onSelect(int index) {
                if (index == 0) closeView();
            }
        };
        current.addToFront(exitPrompt);
    }

    private static float elapsedTurns() {
        return Statistics.duration + Actor.now();
    }

    @JSBody(script = "return /^ko(?:-|$)/i.test(navigator.language);")
    private static native boolean korean();
    @JSBody(script = "return !!window.tossGame && window.tossGame.iPhone;")
    static native boolean tossIPhone();
    /** Toss's native Storage keeps a copy of the preferences beside the save files. */
    @JSBody(script = "var b = window.tossGame && window.tossGame.backup; if (b) b.prefsChanged();")
    private static native void prefsChanged();
    @JSBody(script = "var game = window.tossGame; if (!game || !game.backPresses) return false;"
            + "game.backPresses = 0; return true;")
    private static native boolean consumeBackPresses();
    @JSBody(script = "return !!window.tossGame && !!window.tossGame.nativeControls;")
    private static native boolean tossControls();
    @JSBody(script = "window.tossGame.close();")
    private static native void closeView();
    @JSBody(script = "return window.gameSession.current();")
    private static native boolean currentWindow();
    @JSBody(params = "name", script = "if(sessionStorage.getItem('26fd-route') !== name) return false;"
            + "sessionStorage.removeItem('26fd-route'); return true;")
    private static native boolean consumeRoute(String name);
    @JSBody(params = "name", script = "if (window.gameSession.current()) { sessionStorage.setItem('26fd-route',name); location.reload(); }")
    static native void route(String name);
    @JSBody(script = "performance.mark('26fd-engine-initialized');")
    private static native void engineInitialized();
    @JSBody(script = "window.tossGame.ready();")
    private static native void markReady();
}
