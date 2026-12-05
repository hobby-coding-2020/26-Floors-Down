# Music for 26 Floors Down

The eleven tracks in this edition were composed and synthesized for 26 Floors Down. The score, synthesizer and resulting music are distributed under the project’s GPLv3 license. The melodies and harmony are in `score/tracks.txt`, `overture.py` and `tension.py`. The arrangements and oscillator-based renderer use no external samples or soundfonts.

The Apps in Toss build uses the opening MP3 and the ten stereo AAC-LC tracks from `core/src/main/assets/music/`. To edit and render the score, install Python 3.10+, a C++17 compiler available as `c++`, and FFmpeg with its native AAC, Vorbis and libmp3lame encoders. From the repository root run

```sh
python3 docs/art/music/score/album.py --aac-dir core/src/main/assets/music \
  sewers_1 city_2 sewers_tense theme_finale sewers_boss prison_boss \
  caves_boss city_boss halls_boss halls_boss_finale
```

To replace the opening theme as well, run `python3 docs/art/music/score/album.py theme_1` and copy `docs/art/music/shadow-overture.mp3` to `core/src/main/assets/music/theme_1.mp3`.

The full score preserves the original track numbers in the encoded metadata. The installed `halls_boss` still carries its former title, 눈꺼풀 없는 신, in that metadata; a new render takes the title from `tracks.txt`. Encoder versions can affect the resulting file bytes.
