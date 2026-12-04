/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ProgressBackup;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;

import java.io.IOException;
import java.io.InputStream;

public class WndProgressBackup extends WndOptions {
	public WndProgressBackup() {
		this(ProgressBackup.storage().folder());
	}

	private WndProgressBackup(String folder) {
		super(msg("title"), folder == null ? msg("choose_hint") : Messages.get(WndProgressBackup.class, "folder", folder),
				folder == null ? new String[]{msg("choose")} : new String[]{msg("choose"), msg("backup"), msg("restore")});
	}

	private static String msg(String key) { return Messages.get(WndProgressBackup.class, key); }

	private static void show(Window window) {
		if (Game.scene() instanceof TitleScene) Game.scene().addToFront(window);
	}

	private static void menu() { show(new WndProgressBackup()); }

	private static void result(String key) {
		show(new WndOptions(msg("title"), msg(key), msg("ok")));
	}

	@FunctionalInterface
	private interface Action { void run() throws IOException; }

	private static void attempt(String error, Action action) {
		try {
			action.run();
		} catch (IOException | RuntimeException failure) {
			Game.reportException(failure);
			result(error);
		}
	}

	private static void confirm(String prompt, String button, Runnable action) {
		show(new WndOptions(msg("title"), msg(prompt), msg(button), msg("cancel")) {
			@Override protected void onSelect(int choice) {
				if (choice == 0) action.run();
				else menu();
			}
		});
	}

	@Override protected void onSelect(int choice) {
		ProgressBackup.Storage storage = ProgressBackup.storage();
		if (choice == 0) {
			storage.chooseFolder(WndProgressBackup::menu, () -> result("folder_error"));
		} else if (choice == 1) {
			attempt("write_error", () -> {
				boolean replace = storage.hasBackup();
				Runnable write = () -> attempt("write_error", () -> {
					storage.write(ProgressBackup.capture(), replace);
					result("saved");
				});
				if (replace) confirm("replace_prompt", "replace", write);
				else write.run();
			});
		} else if (choice == 2) {
			attempt("file_error", () -> {
				ProgressBackup backup;
				try (InputStream in = storage.open()) { backup = ProgressBackup.read(in); }
				confirm("restore_prompt", "restore", () -> restore(storage, backup));
			});
		}
	}

	private static void restore(ProgressBackup.Storage storage, ProgressBackup backup) {
		String outcome;
		try {
			storage.install(backup);
			ProgressBackup.reload();
			outcome = "restored";
		} catch (IOException | RuntimeException failure) {
			Game.reportException(failure);
			outcome = "restore_error";
		}
		final String message = outcome;
		ShatteredPixelDungeon.switchScene(TitleScene.class, new Game.SceneChangeCallback() {
			@Override public void beforeCreate() { }
			@Override public void afterCreate() { result(message); }
		});
	}
}
