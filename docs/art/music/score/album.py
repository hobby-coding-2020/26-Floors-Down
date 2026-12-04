"""Render with Python 3, a C++17 compiler and ffmpeg. Run from any directory."""
import floor25
import overture
import tension
import argparse
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass
import hashlib
import math
from pathlib import Path
import random
import re
import subprocess
import tempfile

SCORE = Path(__file__).resolve().parent
ALBUM = SCORE.parent
RATE = 44100
SCALES = {
    "minor": (0, 2, 3, 5, 7, 8, 10),
    "major": (0, 2, 4, 5, 7, 9, 11),
    "dorian": (0, 2, 3, 5, 7, 9, 10),
    "phrygian": (0, 1, 3, 5, 7, 8, 10),
    "harmonic": (0, 2, 3, 5, 7, 8, 11),
    "lydian": (0, 2, 4, 6, 7, 9, 11),
    "pentminor": (0, 3, 5, 7, 10),
}

@dataclass
class Track:
    key: str
    title: str
    tonic: int
    mode: str
    bpm: int
    meter: float
    lead: str
    answer: str
    roots: list
    melody: list

def read_tracks():
    tracks = []
    for row in (SCORE / "tracks.txt").read_text().splitlines():
        if not row or row.startswith("#"):
            continue
        key,title,tonic,mode,bpm,meter,lead,answer,roots,*stanzas = row.split("|")
        melody = []
        for measure in "/".join(stanzas).split("/"):
            bar = []
            for token in measure.split():
                degree,_,weight = token.partition(":")
                bar.append((int(degree) if degree != "." else None, int(weight or 1)))
            melody.append(bar)
        tracks.append(Track(key,title,int(tonic),mode,int(bpm),float(meter),lead,answer,
                            list(map(int,roots.split())),melody))
    return tracks

# a/b state the lead sheet, A/B open the upper strings, x introduces the written reply.
FORMS = {
    "1":"acbxBA", "2":"aAbxcB", "3":"acxbB", "tense":"axAbxB",
    "boss":"aAbxBAxB", "boss_finale":"AxBABxAB", "theme_2":"acxbBA",
}

# Inner desk, answering desk, beats within each bar, relative scale degrees.
ENSEMBLES = {
    "sewers": ("winds","flute", (.12,.56), (2,4)),
    "prison": ("solo_cello","winds", (.0,.43,.72), (0,4,2)),
    "caves": ("cantabile","flute", (.04,.38,.72), (0,2,4)),
    "city": ("veiled_horn","cantabile", (.01,.52), (2,4)),
    "halls": ("choir","solo_cello", (.07,.64), (4,2)),
    "theme": ("cantabile","veiled_horn", (.03,.52), (2,4)),
}

def arrange_return_journey(track):
    """A three-stanza walking air for flute, bowed strings and a low pedal."""
    scale = SCALES[track.mode]
    bar_length = 60 * track.meter / track.bpm
    beat = bar_length / track.meter
    events = []

    def pitch(degree):
        octave, step = divmod(degree - 1, len(scale))
        return track.tonic + 12 * octave + scale[step]

    for bar, (root, phrase) in enumerate(zip(track.roots, track.melody, strict=True)):
        stanza, local = divmod(bar, 8)
        start = bar * bar_length
        def play(voice, when, beats, midi, level, pan):
            events.append((start + beat * when, beat * beats, voice, midi, level, pan))

        # The walking cello takes two unhurried strokes under each melodic line.
        bass = pitch(root) - 24
        if bass > 46:
            bass -= 12
        play("solo_cello", 0, 1.85, bass + 12, .145, -.42)
        play("solo_cello", 2, 1.82, bass + 7, .116, -.42)
        if local not in (3, 7):
            play("bass", .04, 3.75, bass, .093, -.04)

        voice = track.answer if stanza == 1 else track.lead
        position = 0
        for degree, beats in phrase:
            if degree is not None:
                play(voice, position, beats * .96, pitch(degree), .275, .08)
            position += beats

        if stanza == 1 or (stanza == 2 and local < 6):
            third = pitch(root + 2) - 12
            if root == 5:
                third += 1  # C-sharp pulls the dominant back towards D.
            play("cantabile", .08, 3.74, third, .083, .48)
        if stanza == 1 and local in (1, 3, 5):
            play("flute", 3.03, .84, pitch((5, 4, 8)[local // 2]), .082, .31)

    return events, round(len(track.melody) * bar_length * RATE)

def arrange(track):
    if track.key == "halls_tense":
        return arrange_return_journey(track)
    if track.key == "sewers_tense":
        return tension.arrange(track,SCALES[track.mode],RATE)
    if track.key in ("halls_boss","halls_boss_finale","theme_finale"):
        return floor25.arrange(track,SCALES[track.mode],RATE)
    region, role = track.key.split("_", 1)
    form = FORMS[track.key if region == "theme" else role]
    inner, echo, onsets, intervals = ENSEMBLES[region]
    scale = SCALES[track.mode]
    rng = random.Random(int.from_bytes(hashlib.sha256(track.key.encode()).digest()[:8],"big"))
    urgent = role.startswith("boss") or role == "tense"
    events = []
    clock = 0.

    def pitch(degree):
        octave, index = divmod(degree - 1, len(scale))
        return track.tonic + 12 * octave + scale[index]

    def near(midi, register):
        return midi + 12 * ((register - midi + 6) // 12)

    for stanza, section in enumerate(form):
        for bar in range(4):
            index = bar + (4 if section in "bB" else 0)
            chord = track.roots[index]
            phrase = track.melody[8+bar if section == "x" else index]
            duration = 60 * track.meter / track.bpm * (1.025 if bar == 3 else 1.)
            def play(voice, at, span, midi, volume, pan):
                time = max(0, clock + duration * at + rng.uniform(-.005,.005))
                events.append((time, duration * span, voice, midi,
                               volume * rng.uniform(.96,1.04), pan))

            quiet = section == "c" or (stanza == 0 and bar < 2 and not urgent)
            broad = section in "AB"
            base = near(pitch(chord), 38 if urgent else 43)
            third = near(pitch(chord+2), 55)
            fifth = near(pitch(chord+4), 61)
            play("bass", 0, .95, base, .134 if quiet else .162, -.07)
            voice = track.answer if section in "xc" else track.lead
            total = sum(weight for _,weight in phrase)
            pos = 0.
            for degree,weight in phrase:
                span = weight / total
                if degree is not None:
                    midi = pitch(degree)
                    if voice == "solo_cello" and track.tonic >= 60:
                        midi -= 12
                    play(voice, pos, span * .96, midi, .255 if quiet else .286, -.13)
                    if broad and weight >= 3 and midi >= 61:
                        play("cantabile", pos+.012, span*.91, midi-12, .068, .39)
                pos += span

            if section == "x":
                # Give the reply space, with a single held third below it.
                play("cantabile", .065, .88, third, .098, -.47)
            elif quiet:
                play(inner, .14, .75, third, .082, .42)
            else:
                # Phrase across beats. Keep the attacks apart and let the bows
                # carry the pulse even in meters grouped as 3+2 or 3+2+2.
                for j, at in enumerate(onsets):
                    until = onsets[j+1] if j+1 < len(onsets) else 1.
                    note = near(pitch(chord+intervals[j]), 52 if urgent else 58)
                    play(inner, at, (until-at)*.92, note, .117, -.49)
                if broad:
                    play("choir" if region in ("city","halls") else "cantabile",
                         .07, .87, fifth, .064, .58)
            if urgent and not quiet:
                # A different interval into the next downbeat replaces drum fills.
                next_index = (index+1)%len(track.roots)
                target = near(pitch(track.roots[next_index]), 50)
                play("solo_cello", .51, .25, near(pitch(chord+4),52), .117, .23)
                play("solo_cello", .78, .20, target+(2 if bar%2 else -2), .105, .23)
            elif bar%2 == 1 and section != "c":
                play(echo, .74, .24, near(pitch(chord+4),65), .071, .53)
            clock += duration
    return events, round(clock * RATE)

def run(*args, capture=False):
    return subprocess.run(args,check=True,stdout=subprocess.PIPE if capture else None,
                          stderr=subprocess.PIPE if capture else None)

def render(key, title, ordinal, folder, score, aac_dir=None):
    events,frames=score
    notes=folder/(key+".txt")
    raw=folder/(key+".f32")
    with notes.open("w") as file:
        for e in events:
            print(*e,file=file)
    run(str(folder/"synth"),str(notes),str(raw),str(frames))
    input_args=["ffmpeg","-nostdin","-hide_banner","-nostats","-f","f32le","-ar",str(RATE),"-ac","2","-i",str(raw)]
    stats=run(*input_args,"-af","ebur128=peak=true","-f","null","-",capture=True).stderr.decode()
    summary=stats.rsplit("Summary:",1)[1]
    loud=float(re.search(r"I:\s*(-?[\d.]+) LUFS",summary)[1])
    peak=float(re.search(r"Peak:\s*(-?[\d.]+) dBFS",summary)[1])
    target=-18.0 if "boss" in key or key.startswith("theme") else -19.6 if "tense" in key else -21.
    gain=min(target-loud,-2.0-peak)
    tags=["-metadata","title="+title,"-metadata","album=26 Floors Down","-metadata",f"track={ordinal}/31"]
    def destination(ext):
        if key == "theme_1":
            return str(ALBUM / ("shadow-overture." + ext))
        return str(ALBUM / ext / (key + "." + ext))
    if aac_dir:
        run(*input_args,"-loglevel","error","-y","-af",f"volume={gain:.2f}dB",*tags,
            "-c:a","aac","-b:a","64k","-movflags","+faststart",str(aac_dir/(key+".m4a")))
    else:
        run(*input_args,"-loglevel","error","-y","-filter_complex",f"[0:a]volume={gain:.2f}dB,asplit[a][b]",
            "-map","[a]",*tags,"-c:a","vorbis","-strict","experimental","-b:a","224k",destination("ogg"),
            "-map","[b]",*tags,"-c:a","libmp3lame","-q:a","2",destination("mp3"))
    raw.unlink()
    print(f"{ordinal:02} {key}  {frames/RATE:.1f}s  {len(events)} notes",flush=True)

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--aac-dir",type=Path,help="write stereo AAC-LC copies for mobile and web")
    parser.add_argument("keys",nargs="*")
    args=parser.parse_args()
    tracks=read_tracks()
    if set(args.keys)-{"theme_1"}-{t.key for t in tracks}: parser.error("unknown track")
    if args.aac_dir:
        args.aac_dir.mkdir(parents=True,exist_ok=True)
    else:
        for ext in ("ogg","mp3"): (ALBUM/ext).mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        folder=Path(tmp)
        run("c++","-std=c++17","-O2",str(SCORE/"render.cpp"),"-o",str(folder/"synth"))
        with ThreadPoolExecutor(max_workers=3) as pool:
            jobs=[]
            if not args.keys or "theme_1" in args.keys:
                jobs.append(pool.submit(render,"theme_1","그림자 군단의 서곡",1,folder,overture.arrange(RATE),args.aac_dir))
            for n,t in enumerate(tracks,2):
                if not args.keys or t.key in args.keys:
                    jobs.append(pool.submit(render,t.key,t.title,n,folder,arrange(t),args.aac_dir))
            for job in jobs: job.result()

if __name__=="__main__":
    main()
