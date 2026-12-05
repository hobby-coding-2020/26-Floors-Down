![The Soulcaster and her cyan Soul Soldiers posing for a group portrait / 영혼술사와 청록빛 영혼 병사들의 단체 사진](docs/art/soulcaster/soulcaster-splash.png)

# 26 Floors Down

26 Floors Down (지하 26층) is a turn-based roguelike for Apps in Toss, built on Evan Debenham's **Shattered Pixel Dungeon**. It supports English and Korean, uses touch controls, and keeps your runs on the device.

## What 26 Floors Down Adds

### The Soulcaster

A rat you defeat on the first floor can fight beside you on the next. When a monster leaves a **Soul Remnant**, harvest it with the Soul Orb. The orb keeps an imprint of the creature that you can summon as a **Soul Soldier**. Soldiers hit harder when they fight close to you, inside your **Soul Domain**.

- **Soulbinder** strengthens one soldier by gathering more souls of the same kind. Soul Fusion lets you borrow a creature's ability for 20 turns. Fuse with a prison guard and you can use its chain to pull an enemy within reach of your weapon.
- **Soul Commander** can field two soldiers at once and direct them to attack the same enemy. A wider Soul Domain gives the pair more room to maneuver.

### Hands-on tutorial

Search for a hidden door, cook a meal, and lure a rat into a doorway for a surprise attack. In the same practice dungeon, you can harvest the rat's remnant, summon it, and give it an order. Later rooms let you try both Soul Fusion and commanding two soldiers together.

### Original soundtrack

Eleven tracks were composed and synthesized for 26 Floors Down, from the opening theme to the final boss fight. The repository includes the scores, the synthesizer, and instructions for rendering the music. [Music sources](docs/art/music/README.md)

## Play in Toss

Open 지하 26층 in the Toss app. The tutorial starts on the first visit and has no ads. Two rewarded ads are optional. You can watch one at the start of a run for a healing potion and a ration, and once per run you can watch one to revive where you fell. The game needs no account. Closing and reopening it continues the run saved on that device.

## Build from source

Install JDK 17, Node.js 24 with npm, and HarfBuzz so that `hb-subset` is on `PATH`. From the repository root, the included Gradle wrapper compiles the game to JavaScript and WebAssembly. npm then installs the locked Apps in Toss packages, runs the host tests and packages the mini app.

```sh
./gradlew :web:webBuild
npm --prefix web/toss ci
npm --prefix web/toss test
npm --prefix web/toss run build
```

The result is `web/toss/26-floors-down.ait`, and the same web files are in `web/toss/dist/`. This build shows the Apps in Toss rewarded test ad. To serve it in a browser, run `python3 -m http.server 8080 --bind 127.0.0.1 --directory web/toss/dist` and open `http://127.0.0.1:8080`. Outside Toss the game skips the ad offers.

The released package was built with `npm --prefix web/toss run build:production`. That command requires `TOSS_SUPPLIES_AD_GROUP` and `TOSS_REVIVE_AD_GROUP`, the starting-supplies and revival ad groups from an Apps in Toss console. Set them in the environment or in a Git-ignored `web/toss/.env.local`. The published package used the developer's own ad groups, which are not in this repository. Apart from those two values and the deployment ID that the Toss CLI generates for each build, a production build from the release tag contains the same files. [Web build notes](web/README.md)

## Source and license

26 Floors Down is a modified version of [Shattered Pixel Dungeon](https://github.com/00-Evan/shattered-pixel-dungeon). It started from upstream v4.0.0 and continues to merge later upstream changes. The 26 Floors Down changes have been made since 2026, and each release tag, such as `toss-v1.0.0`, marks the exact source of that release.

The shared game rules and assets live in `core/`, the underlying engine in `SPD-classes/`, the web launcher in `web/src/`, and the Toss host and packaging in `web/toss/`. The web font comes from `desktop/src/main/assets/fonts/`. The repository also includes editable artwork and the tools used to prepare it. [Artwork sources](docs/art/README.md)

26 Floors Down is distributed under the GNU General Public License v3. When sharing a game build, make the corresponding source for that exact build available. From a Git checkout, the following command exports the current commit as a ZIP and prints its SHA-256 checksum.

```sh
mkdir -p build/source && git archive --format=zip -o build/source/26-floors-down-source.zip HEAD && shasum -a 256 build/source/26-floors-down-source.zip
```

The game package includes `LICENSE.txt` and the notices of the bundled libraries under `licenses/`. [Game license](LICENSE.txt) · [Toss edition notices](docs/licenses/toss-README.md)

## Credits

Evan Debenham created **Shattered Pixel Dungeon**, building on **Pixel Dungeon** by Oleg Dolya (Watabou). The in-game About screen credits the developers, artists, sound contributors, and translators whose work this fork shares. The browser launcher adapts parts of [Splintered Pixel Dungeon](https://github.com/0505co/splintered-pixel-dungeon/tree/d3299487af20373c63434be702b5e9d0bd6b43dc)'s web port. [Shattered Pixel Dungeon](https://shatteredpixel.com/shatteredpd/) · [Upstream source](https://github.com/00-Evan/shattered-pixel-dungeon) · [Pixel Dungeon source](https://github.com/00-Evan/pixel-dungeon-gradle) · [Translation credits](docs/upstream-translation-credits.txt)

You can support Evan's work on [Patreon](https://www.patreon.com/ShatteredPixel). For questions about 26 Floors Down, contact <hobby.coding.2020@gmail.com>.
