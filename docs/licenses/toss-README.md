# Apps in Toss edition notices

This bundle carries the game license as `LICENSE.txt` at its root and these notices under `licenses/`. The game itself, including its `SPD-classes`, `core`, `web` and `services` modules, is GPLv3 or later. Its corresponding source is published at https://github.com/hobby-coding-2020/26-Floors-Down, and each release tag, such as `toss-v1.0.0`, marks the exact source of that release. The original game's About screen credits the art, Freesound recordings, music contributors and translators. [Historical translation credits](https://github.com/hobby-coding-2020/26-Floors-Down/blob/toss/docs/upstream-translation-credits.txt)

The browser font handling, WebGL buffer handling and stable-turn saving of the web launcher are adapted from Splintered Pixel Dungeon at revision d3299487af20373c63434be702b5e9d0bd6b43dc (GPLv3 or later), which credits the web port glassesmonkey/shattered-pixel-dungeon-web at ce39efde1c4e9929103a1df684d94fab6aa84bed. https://github.com/0505co/splintered-pixel-dungeon/tree/d3299487af20373c63434be702b5e9d0bd6b43dc

The pixel font credits Watabou for the bitmaps, Evan Debenham for the TrueType conversion and Google for the Roboto glyphs and metrics. Droid Sans Fallback credits Ascender Corporation and Google Corporation, digitized data copyright 2006. Both fonts identify Apache License 2.0 in their embedded notices. At build time `fonts/startup.ttf` is cut from Droid Sans Fallback with HarfBuzz `hb-subset` so that it holds only the glyphs of the first screens; its outlines are otherwise unchanged, and it keeps every name record of the original, including the copyright, trademark and license notices. [Apache License](Apache-2.0.txt)

| Distributed component | License, notices and source |
| --- | --- |
| libGDX 1.14.2 and its FreeType extension | https://github.com/libgdx/libgdx/tree/1.14.2 · [Authors](libgdx-AUTHORS.txt) · [Apache License](Apache-2.0.txt) · [Creative Commons notice](libgdx-CC-LICENSE.txt) · [Third-party notices](libgdx-THIRDPARTY.txt) |
| gdx-teavm 1.5.5 web backend, FreeType and controller modules | https://github.com/xpenatan/gdx-teavm/tree/1.5.5 · [Apache License](Apache-2.0.txt). `WebWindow` in the `com.github.xpenatan.gdx.teavm.backends.web.dom.impl` package replaces the backend's class of that name and is modified by 26 Floors Down contributors. |
| gdx-controllers 2.2.4 | https://github.com/libgdx/gdx-controllers/tree/2.2.4 · [Apache License](Apache-2.0.txt) |
| TeaVM 0.14.0 Java class library and runtime | https://github.com/konsoletyper/teavm/tree/0.14.0 · [Apache License](Apache-2.0.txt) |
| FreeType, compiled into `scripts/freetype.js` | Portions copyright © 1996–2024 The FreeType Project. [FreeType Project License](FreeType.txt) |
| Emscripten runtime in `scripts/freetype.js` and `scripts/gdx.wasm.js` | https://github.com/emscripten-core/emscripten · [MIT and University of Illinois/NCSA licenses](Emscripten.txt) |
| howler.js 2.2.4 | https://github.com/goldfire/howler.js/tree/v2.2.4 · [MIT License](howler.js.txt) |
| JSON-java 20260719 | Public domain. https://github.com/stleary/JSON-java/tree/20260719 |
| Apps in Toss web framework, webview-bridge, semver, valibot and noble-hashes | The notice of each package is in this folder under its package name. |
