# 26 Floors Down / 지하 26층

The title and welcome screens share one English wordmark in every language. The gold 26 has stairs cut into the 2. The ivory letters sit beneath the number in portrait and beside it in landscape. The Korean app label and menu text still use their Korean resources.

## Shared English wordmark

[Transparent source](26-floors-down-gold.png), SHA-256 `4c449b48526ac8f363db226e67277a7b3eb0eeaab65d8e0422470c419639bb35`. It holds the three lettering rows “26”, “FLOORS” and “DOWN” on a transparent background.

## Reproduce

Run with JDK 17 from the repository root. The packer crops the three generated rows, scales them for each orientation, and derives the glow from their alpha. It writes the four title frames into the existing banner atlas alongside the boss and game-over graphics. It also exports portrait and landscape previews with the flames sampled at phase zero.

```sh
work=$(mktemp -d)
javac -d "$work" scripts/art/TitleAtlasV2.java scripts/art/PackGameTitles.java
java -Djava.awt.headless=true -cp "$work" PackGameTitles "$work/packed"
cmp "$work/packed/banners.png" core/src/main/assets/interfaces/banners.png
```
