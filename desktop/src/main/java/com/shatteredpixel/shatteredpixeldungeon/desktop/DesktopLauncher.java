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

package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.shatteredpixel.shatteredpixeldungeon.PracticeSession;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3FileHandle;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;
import com.badlogic.gdx.utils.Architecture;
import com.badlogic.gdx.utils.Os;
import com.badlogic.gdx.utils.SharedLibraryLoader;
import com.shatteredpixel.shatteredpixeldungeon.IsolatedTestMode;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.services.ads.RewardedAds;
import com.shatteredpixel.shatteredpixeldungeon.services.news.News;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.Updates;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import com.watabou.utils.Point;
import com.watabou.utils.PlatformSupport.PracticeMode;

import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Locale;
import java.util.Properties;

public class DesktopLauncher {

	enum LaunchMode {
		PRODUCTION,
		ISOLATED_TEST,
		PRACTICE
	}

	public static void main (String[] args) {

		// Reserved child dispatch must precede the normal launcher and every production read.
		if (DesktopPractice.dispatch(args, DesktopLauncher::launchPractice)) return;

		if (!DesktopLaunchValidator.verifyValidJVMState(args, DesktopLauncher.class)){
			return;
		}
		launch(LaunchMode.PRODUCTION, null);
	}

	static void launchIsolated( File isolatedRoot ) {
		if (!IsolatedTestMode.menuAvailable()) {
			throw new IllegalStateException("isolated desktop launch requires a live test capability");
		}
		launch(LaunchMode.ISOLATED_TEST, isolatedRoot);
	}

	/** Separate capability: ordinary character creation, without the developer preset menus. */
	static void launchIsolatedAds( File isolatedRoot ) {
		launchIsolatedAds(isolatedRoot, null);
	}

	static void launchIsolatedAds( File isolatedRoot, Runnable onFrame ) {
		if (!RewardedAds.isolatedAt(isolatedRoot) || IsolatedTestMode.menuAvailable()) {
			throw new IllegalStateException("isolated ads launch requires its exact persistence session");
		}
		launch(LaunchMode.ISOLATED_TEST, isolatedRoot, onFrame);
	}

	static void launchPractice(File root, Runnable onFrame) {
		PracticeSession.Session session = PracticeSession.capture();
		if (!PracticeSession.live(session) || !PracticeMode.availableFromTitle(session.mode, true)
				|| IsolatedTestMode.menuAvailable()
				|| !DesktopPractice.isolatedAt(root)) {
			throw new IllegalStateException("Practice launch requires its exact isolated tutorial session");
		}
		launch(LaunchMode.PRACTICE, root, onFrame);
	}

	private static void launch( LaunchMode mode, File isolatedRoot ) {
		launch(mode, isolatedRoot, null);
	}

	private static void launch( LaunchMode mode, File isolatedRoot, Runnable onFrame ) {

		//detection for FreeBSD (which is equivalent to linux for us)
		//TODO might want to merge request this to libGDX
		if (System.getProperty("os.name").contains("FreeBSD")) {
			SharedLibraryLoader.os = Os.Linux;
			//this overrides incorrect values set in SharedLibraryLoader's static initializer
			if (System.getProperty("os.arch").contains("64") || System.getProperty("os.arch").startsWith("armv8")){
				SharedLibraryLoader.bitness = Architecture.Bitness._64;
			}
		}
		
		LaunchIdentity identity = resolveIdentity(
				DesktopLauncher.class.getPackage(), System.getProperties());
		final String title = identity.title;
		
		Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
			@Override
			public void uncaughtException(Thread thread, Throwable throwable) {
				Game.reportException(throwable);
				StringWriter sw = new StringWriter();
				PrintWriter pw = new PrintWriter(sw);
				throwable.printStackTrace(pw);
				pw.flush();
				String exceptionMsg = sw.toString();

				//shorten/simplify exception message to make it easier to fit into a message box
				exceptionMsg = exceptionMsg.replaceAll("\\(.*:([0-9]*)\\)", "($1)");
				exceptionMsg = exceptionMsg.replace("com.shatteredpixel.shatteredpixeldungeon.", "");
				exceptionMsg = exceptionMsg.replace("com.watabou.", "");
				exceptionMsg = exceptionMsg.replace("com.badlogic.gdx.", "");
				exceptionMsg = exceptionMsg.replace("\t", "  "); //shortens length of tabs

				//replace ' and " with similar equivalents as tinyfd hates them for some reason
				exceptionMsg = exceptionMsg.replace('\'', '’');
				exceptionMsg = exceptionMsg.replace('"', '”');

				if (exceptionMsg.length() > 1000){
					exceptionMsg = exceptionMsg.substring(0, 1000) + "...";
				}

				if (exceptionMsg.contains("Couldn’t create window")){
					TinyFileDialogs.tinyfd_messageBox(title + " Has Crashed!",
							title + " was not able to initialize its graphics display, sorry about that!\n\n" +
									"This usually happens when your graphics card has misconfigured drivers or does not support openGL 2.0+.\n\n" +
									"version: " + Game.version + "\n" +
									exceptionMsg,
							"ok", "error", false);
				} else {
					TinyFileDialogs.tinyfd_messageBox(title + " Has Crashed!",
							title + " has run into an error it cannot recover from and has crashed, sorry about that!\n\n" +
									"version: " + Game.version + "\n" +
									exceptionMsg,
							"ok", "error", false);
				}
				System.exit(1);
			}
		});
		
		Game.version = identity.version;
		Game.versionCode = identity.versionCode;

		initializeServices();

		Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();

		config.setTitle( title );
		final Preferences[] normalPreferences = new Preferences[1];
		configurePersistence(mode, isolatedRoot, config,
				() -> normalPreferences[0] = configureProductionPersistence(config, productionPersistencePath(
						SharedLibraryLoader.os, System.getProperty("os.name"),
						System.getProperty("user.home"), System.getenv("XDG_DATA_HOME"),
						identity.packageName)));

		config.setWindowSizeLimits( 720, 400, -1, -1 );
		Point p = SPDSettings.windowResolution();
		config.setWindowedMode( p.x, p.y );

		config.setMaximized(SPDSettings.windowMaximized());

		//going fullscreen on launch is a bit buggy
		// so game always starts windowed and then switches in DesktopPlatformSupport.updateSystemUI
		//config.setFullscreenMode(Lwjgl3ApplicationConfiguration.getDisplayMode());

		//records whether window is maximized or not for settings
		DesktopPractice practice = mode == LaunchMode.PRODUCTION ? new DesktopPractice(normalPreferences[0], (directory, token, practiceMode) ->
				new ProcessBuilder(DesktopPractice.command(System.getProperty("java.home"),
						System.getProperty("jpackage.app-path"), System.getProperty("java.class.path"),
						SharedLibraryLoader.os, identity, directory, token, ProcessHandle.current().pid(), practiceMode))
						.redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start()) : null;
		DesktopWindowListener listener = new DesktopWindowListener();
		config.setWindowListener( listener );

		config.setWindowIcon("icons/icon_16.png", "icons/icon_32.png", "icons/icon_48.png",
				"icons/icon_64.png", "icons/icon_128.png", "icons/icon_256.png");

		new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(practice)) {
			@Override protected void switchScene() {
				super.switchScene();
				Gdx.graphics.setTitle(Messages.get("desktop.window_title"));
			}
			@Override public void render() {
				if (practice != null) {
					practice.poll();
					DesktopPracticeSuspend.sync(practice.active());
					DesktopPracticeSuspend.idleWhileHidden();
				}
				super.render();
				// Runs before the backend can change the current window/input/GL context.
				if (onFrame != null) onFrame.run();
			}
			@Override public void dispose() {
				if (practice != null) practice.close();
				if (mode == LaunchMode.PRACTICE) com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.endActorThread();
				super.dispose();
			}
		}, config);
	}

	/** No upstream providers are installed in desktop launch modes. */
	static void initializeServices() {
		Updates.service = null;
		Updates.clearUpdate();
		News.service = null;
		News.clearArticles();
	}

	static void runProductionOnly( LaunchMode mode, Runnable action ) {
		if (mode == LaunchMode.PRODUCTION) action.run();
	}

	static void configurePersistence( LaunchMode mode, File isolatedRoot,
			Lwjgl3ApplicationConfiguration config, Runnable productionConfigurer ) {
		if (mode != LaunchMode.PRODUCTION) {
			if (isolatedRoot == null || !isolatedRoot.isAbsolute() || !isolatedRoot.isDirectory()) {
				throw new IllegalStateException("isolated desktop launch requires an existing absolute root");
			}
			config.setPreferencesConfig(isolatedRoot.getPath() + File.separator, Files.FileType.Absolute);
		} else {
			productionConfigurer.run();
		}
	}

	static final class LaunchIdentity {
		final String title;
		final String packageName;
		final String version;
		final int versionCode;

		LaunchIdentity( String title, String packageName, String version, int versionCode ) {
			this.title = title;
			this.packageName = packageName;
			this.version = version;
			this.versionCode = versionCode;
		}
	}

	static LaunchIdentity resolveIdentity( Package metadata, Properties properties ) {
		String title = metadata == null ? null : metadata.getSpecificationTitle();
		String packageName = metadata == null ? null : metadata.getImplementationTitle();
		String version = metadata == null ? null : metadata.getSpecificationVersion();
		int versionCode;
		try {
			versionCode = Integer.parseInt(metadata == null ? null : metadata.getImplementationVersion());
		} catch (NumberFormatException e) {
			versionCode = Integer.parseInt(properties.getProperty("Implementation-Version"));
		}
		return new LaunchIdentity(
				title == null ? properties.getProperty("Specification-Title") : title,
				packageName == null ? properties.getProperty("Implementation-Title") : packageName,
				version == null ? properties.getProperty("Specification-Version") : version,
				versionCode);
	}

	static final class PersistencePath {
		final String path;
		final Files.FileType type;

		PersistencePath( String path, Files.FileType type ) {
			this.path = path;
			this.type = type;
		}
	}

	static PersistencePath productionPersistencePath( Os os, String osName, String userHome,
			String xdgDataHome, String packageName ) {
		// This directory is part of the save identity, independent of the display name.
		String directory = "Shadow Pixel Dungeon";
		String vendor = packageName.split("\\.")[1];

		String basePath = "";
		Files.FileType baseFileType = null;
		if (os == Os.Windows) {
			if (osName.equals("Windows XP")) {
				basePath = "Application Data/." + vendor + "/" + directory + "/";
			} else {
				basePath = "AppData/Roaming/." + vendor + "/" + directory + "/";
			}
			baseFileType = Files.FileType.External;
		} else if (os == Os.MacOsX) {
			basePath = "Library/Application Support/" + directory + "/";
			baseFileType = Files.FileType.External;
		} else if (os == Os.Linux) {
			String XDGHome = xdgDataHome;
			if (XDGHome == null) XDGHome = userHome + "/.local/share";

			String titleLinux = directory.toLowerCase(Locale.ROOT).replace(" ", "-");
			basePath = XDGHome + "/." + vendor + "/" + titleLinux + "/";

			baseFileType = Files.FileType.Absolute;
		}
		return new PersistencePath(basePath, baseFileType);
	}

	static Preferences configureProductionPersistence( Lwjgl3ApplicationConfiguration config,
			PersistencePath persistence ) {
		config.setPreferencesConfig( persistence.path, persistence.type );
		Preferences settings = new Lwjgl3Preferences(new Lwjgl3FileHandle(
				persistence.path + SPDSettings.DEFAULT_PREFS_FILE, persistence.type));
		SPDSettings.set(settings);
		FileUtils.setDefaultFileProperties( persistence.type, persistence.path );
		return settings;
	}
}
