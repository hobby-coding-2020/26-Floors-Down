# Editing the Windows game assets

The Windows build packages shared images and audio from `core/src/main/assets/` and desktop fonts, icons and Vorbis recordings from `desktop/src/main/assets/`. To change an asset, edit its source below and regenerate the affected runtime file. The Java packers run with JDK 17 from the repository root.

| Asset | Editable source and tools |
| --- | --- |
| Gold title and glow | The wordmark source and the commands for reproducing the portrait and landscape banner atlas are in the [branding notes](branding/26-floors-down.md). |
| Purple title flames | The concept and 24-frame sheet are in `title-flame/`. Run `java scripts/art/TitleFlameAtlas.java NEW_DIRECTORY` to pack both runtime sheets. |
| Launcher icon | `branding/soul-orb-icon-v1.png` is the master. On macOS, `swift scripts/art/desktop-icons.swift NEW_DIRECTORY` reproduces the desktop icon sizes and Windows ICO. The Store shell PNGs use the same master converted to RGB. Pillow 12.3.0 resizes it with Lanczos to 44, 100 and 150 pixels. The splash centers a 420-pixel copy at (750, 330) on a black 1920×1080 canvas. |
| Soulcaster and ending avatar | `soulcaster/PackSoulcasterArt.java` defines the native palettes and uses the Huntress poses by the original game artists. Give it the shipping `sprites/huntress.png`, `sprites/avatars.png`, an asset output directory and a preview output directory. |
| Soul Orb and heroic armor | `soulcaster/soul-orb-imagegen.png` is the retained Orb master. `PackSoulOrb.java` takes the master, the shipping `sprites/items.png` and an output PNG. `PackSoulcasterArmorIcon.java` takes an item atlas and an output PNG. |
| Class selection splash | `soulcaster/soulcaster-splash.png` is the 1672×941 master, also shown at the top of the repository README. The Soul Soldiers around the Soulcaster follow the project's own guard, rat, skeleton, bat, shaman, crab, scorpio and slime sprites. The shipping JPEG uses Pillow 12.3.0, RGB, 800×450 Lanczos resize, quality 95, subsampling 0 and optimize enabled. |
| Soul Domain emblem | `soul-domain/generated-original.png` is the source. Run `java docs/art/soul-domain/ExportSoulDomain.java` to update the two buff atlases. |
| Skills and talents | `soulcaster-skills/sources/` contains the 26 masters, and `exports.csv` maps them to atlas slots. Run `java docs/art/soulcaster-skills/ExportSoulcasterSkills.java --check` to compare the resampled cells with the PNGs and runtime atlases. Omit `--check` to update them. |
| Soundtrack | The score, synthesizer, and commands for the eleven installed recordings are in the [music notes](music/README.md). |

The fork's generated wordmark, flames, launcher, Domain and skill glyphs retain their source images. Upstream poses and atlas cells retain their original credits. The project's GPL text and third-party notices accompany the source. [Game license](../../LICENSE.txt) · [Third-party credits](../licenses/README.md)
