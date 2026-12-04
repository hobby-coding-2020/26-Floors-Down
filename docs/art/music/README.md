# Music for 26 Floors Down

The eleven tracks in this edition were composed and synthesized for 26 Floors Down. The score, synthesizer and resulting music are distributed under the project’s GPLv3 license. The melodies and harmony are in `score/tracks.txt`, `overture.py` and `tension.py`. The arrangements and oscillator-based renderer use no external samples or soundfonts.

The desktop build uses the opening MP3 from `core/src/main/assets/music/` and the ten Vorbis tracks from `desktop/src/main/assets/music/`. To edit and render the score, install Python 3.10+, a C++17 compiler available as `c++`, and FFmpeg with its Vorbis and libmp3lame encoders. From the repository root run

```sh
python3 docs/art/music/score/album.py
cp docs/art/music/shadow-overture.mp3 core/src/main/assets/music/theme_1.mp3
cp docs/art/music/ogg/*.ogg desktop/src/main/assets/music/
```

The full score preserves the original track numbers in the encoded metadata. Encoder versions can affect the resulting file bytes.
