/* 26 Floors Down. Copyright (C) 2026 contributors. GPLv3 or later. */
package com.shatteredpixel.shatteredpixeldungeon.web;

import com.github.xpenatan.gdx.teavm.backends.shared.config.AssetFileHandle;
import com.github.xpenatan.gdx.teavm.backends.shared.config.compiler.TeaCompiler;
import com.github.xpenatan.gdx.teavm.backends.shared.config.reflection.DefaultReflectionListener;
import com.github.xpenatan.gdx.teavm.backends.web.config.backend.WebBackend;
import org.teavm.vm.TeaVMOptimizationLevel;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.I18NBundle;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.Modifier;

public class BuildWeb {
    public static void main(String[] args) throws IOException {
        AssetFileHandle fonts = new AssetFileHandle("desktop/src/main/assets/fonts");
        fonts.assetsChildDir = "fonts";
        new TeaCompiler(new WebBackend().setHtmlTitle("26 Floors Down").setMainClassArgs("[\"" + args[0] + "\",\"" + args[1] + "\"]"))
                .addAssets(new AssetFileHandle("core/src/main/assets"))
                .addAssets(fonts)
                .setMainClass(WebLauncher.class.getName())
                .setOutputName("game")
                .setOptimizationLevel(TeaVMOptimizationLevel.SIMPLE)
                .setObfuscated(false)
                .setReflectionListener(new GameReflection())
                .build(new File("web/build/dist"));
        writeMessageCatalogs(Path.of("web/build/dist"));
        fixReflectedClassInitialization(new File("web/build/dist/webapp/game.js").toPath());
    }

    // Resolve localized overrides and English fallback with the same libGDX reader
    // and bundle order used by the native game. keys() excludes inherited keys.
    private static void writeMessageCatalogs(Path dist) throws IOException {
        Path output = Files.createDirectories(dist.resolve("messages"));
        for (Languages language : Languages.values()) {
            Map<String, String> catalog = new HashMap<>();
            for (String name : Assets.Messages.BUNDLES) {
                FileHandle file = new FileHandle(dist.resolve("webapp/assets").resolve(name).toFile());
                I18NBundle root = I18NBundle.createBundle(file, Locale.ROOT);
                I18NBundle selected = language == Languages.ENGLISH ? root
                        : I18NBundle.createBundle(file, new Locale(language.code()));
                HashSet<String> keys = new HashSet<>(root.keys());
                keys.addAll(selected.keys());
                for (String key : keys) catalog.putIfAbsent(key, selected.get(key));
            }
            Files.writeString(output.resolve(language.code() + ".json"), new JSONObject(catalog).toString());
        }
    }

    // TeaVM 0.14.0 keeps two references to a class initializer. A normal access
    // clears only the direct one. Enum.valueOf() then initializes the class again,
    // replacing its singleton values while a running dungeon still holds the old ones.
    private static void fixReflectedClassInitialization(Path script) throws IOException {
        String js = Files.readString(script);
        String original = "$rt_eraseClinit = target => target.$clinit = () =>";
        if (js.indexOf(original) < 0 || js.indexOf(original) != js.lastIndexOf(original)) {
            throw new IOException("Review the TeaVM class initialization fix for this compiler");
        }
        Files.writeString(script, js.replace(original,
                "$rt_eraseClinit = target => target[$rt_meta].clinit = target.$clinit = () =>"));
    }

    private static class GameReflection extends DefaultReflectionListener {
        @Override public boolean shouldEnableReflection(String name) {
            if (!(name.startsWith("com.shatteredpixel.shatteredpixeldungeon.")
                    || name.startsWith("com.watabou."))) return super.shouldEnableReflection(name);
            try {
                Class<?> type = Class.forName(name, false, BuildWeb.class.getClassLoader());
                return !type.isEnum() && !Modifier.isAbstract(type.getModifiers())
                        && !Modifier.isPrivate(type.getDeclaredConstructor().getModifiers());
            } catch (ReflectiveOperationException e) {
                return false;
            }
        }
    }
}
