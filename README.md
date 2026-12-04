![The Soulcaster and her cyan Soul Soldiers posing for a group portrait / 영혼술사와 청록빛 영혼 병사들의 단체 사진](docs/art/soulcaster/soulcaster-splash.png)

# 26 Floors Down

26 Floors Down is a turn-based roguelike for Windows, built on Evan Debenham's **Shattered Pixel Dungeon**. It supports English and Korean, plays offline, and uses keyboard and mouse controls.

## What 26 Floors Down Adds

### The Soulcaster

A rat you defeat on the first floor can fight beside you on the next. When a monster leaves a **Soul Remnant**, harvest it with the Soul Orb. The orb keeps an imprint of the creature that you can summon as a **Soul Soldier**. Soldiers hit harder when they fight close to you, inside your **Soul Domain**.

- **Soulbinder** strengthens one soldier by gathering more souls of the same kind. Soul Fusion lets you borrow a creature's ability for 20 turns. Fuse with a prison guard and you can use its chain to pull an enemy within reach of your weapon.
- **Soul Commander** can field two soldiers at once and direct them to attack the same enemy. A wider Soul Domain gives the pair more room to maneuver.

### Hands-on tutorial

Search for a hidden door, cook a meal, and lure a rat into a doorway for a surprise attack. In the same practice dungeon, you can harvest the rat's remnant, summon it, and give it an order. Later rooms let you try both Soul Fusion and commanding two soldiers together.

### Original soundtrack

Eleven tracks were composed and synthesized for 26 Floors Down, from the opening theme to the final boss fight. The repository includes the scores, the synthesizer, and instructions for rendering the music. [Music sources](docs/art/music/README.md)

## Play on Windows

On Windows 10 or 11 (x64), open `26 Floors Down.exe` inside the game folder. Keep the whole folder together when copying it to another PC. It includes the Java runtime.

## Build from source

On a Windows x64 build machine, install a JDK 17 such as Eclipse Temurin and set `JAVA_HOME` to the JDK directory. Open PowerShell at the repository root and run the included Gradle wrapper. The first build downloads Gradle, the game libraries and the Temurin JDK 17.0.20.1 whose runtime ships with the game. [Runtime and library notices](docs/licenses/README.md)

```powershell
.\gradlew.bat :core:test :desktop:test :desktop:jpackageImage
```

This runs the shared game and desktop tests, then builds the self-contained game folder at `desktop\build\jpackage\26 Floors Down\`. Launch it from the same PowerShell window.

```powershell
& '.\desktop\build\jpackage\26 Floors Down\26 Floors Down.exe'
```

To package that folder for the Microsoft Store, follow [the Store packaging guide](packaging/microsoft/packaging.md). On macOS or Linux, `./gradlew :core:test :desktop:test :desktop:release` runs the tests and builds a single desktop JAR in `desktop/build/libs/`. Building the Windows executable requires Windows.

## Source and license

26 Floors Down is a modified version of [Shattered Pixel Dungeon](https://github.com/00-Evan/shattered-pixel-dungeon). It started from upstream v4.0.0 and continues to merge later upstream changes. The 26 Floors Down changes have been made since 2026, and each release tag, such as `windows-v1.0.0`, marks the exact source of that release.

The shared game rules and assets live in `core/`, the underlying engine in `SPD-classes/`, and the desktop launcher in `desktop/`. The repository also includes editable artwork and the tools used to prepare it. [Artwork sources](docs/art/README.md)

26 Floors Down is distributed under the GNU General Public License v3. When sharing a game build, make the corresponding source for that exact build available. From a Git checkout, the following command exports the current commit to `build/source/` and writes its SHA-256 checksum alongside the ZIP.

```powershell
.\scripts\SourceZip.ps1 -Revision HEAD
```

The bundled libraries and Java runtime carry their own notices. The Microsoft Store package includes `LICENSE.txt`, `licenses/` and `runtime/legal/`. [Game license](LICENSE.txt) · [Third-party notices and sources](docs/licenses/README.md)

## Credits

Evan Debenham created **Shattered Pixel Dungeon**, building on **Pixel Dungeon** by Oleg Dolya (Watabou). The in-game About screen credits the developers, artists, sound contributors, and translators whose work this fork shares. [Shattered Pixel Dungeon](https://shatteredpixel.com/shatteredpd/) · [Upstream source](https://github.com/00-Evan/shattered-pixel-dungeon) · [Pixel Dungeon source](https://github.com/00-Evan/pixel-dungeon-gradle) · [Translation credits](docs/upstream-translation-credits.txt)

You can support Evan's work on [Patreon](https://www.patreon.com/ShatteredPixel). For questions about 26 Floors Down, contact <hobby.coding.2020@gmail.com>.
