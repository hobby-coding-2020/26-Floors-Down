"""The shared tension cue: a low string ostinato under a horn call that climbs and recedes.

The lead sheet in tracks.txt gives one chord number and one melody bar per bar,
in three eight-bar sections (horn call, violin theme, full climb) and a
four-bar cello return that cadences into the loop. Melody degrees follow D harmonic minor. Chord numbers name the
following triads, so the piece can lean on the flat second without changing
the melody's scale.
"""
import random

# Semitones above the tonic for root, third and fifth.
CHORDS = {
    1: (0, 3, 7),    # D minor
    2: (1, 5, 8),    # E-flat major, the Neapolitan
    3: (3, 7, 10),   # F major
    4: (5, 8, 12),   # G minor
    5: (7, 11, 14),  # A major
    6: (8, 12, 15),  # B-flat major
}
NATURAL_MINOR = (0, 2, 3, 5, 7, 8, 10)

def arrange(track, scale, rate):
    rng = random.Random(track.key + "-ostinato")
    beats = track.meter
    bar_length = 60 * beats / track.bpm
    eighth = bar_length / 8
    events = []

    def pitch(degree):
        octave, step = divmod(degree - 1, len(scale))
        return track.tonic + 12 * octave + scale[step]

    def near(midi, centre):
        return midi + 12 * ((centre - midi + 6) // 12)

    def upper_neighbour(midi):
        # The diatonic step above the chord's fifth, in D natural minor.
        for step in range(1, 3):
            if (midi + step - track.tonic) % 12 in NATURAL_MINOR:
                return midi + step
        return midi + 2

    clock = 0.
    for bar, (chord, phrase) in enumerate(zip(track.roots, track.melody, strict=True)):
        # The cello return keeps only the second half of its phrase, bars 5-8.
        section, local = divmod(bar, 8) if bar < 24 else (3, bar - 20)
        length = bar_length * (1.06 if bar == 23 else 1.)
        step = length / 8

        def play(voice, at, span, midi, volume, pan, jitter=.004):
            start = max(0., clock + at * step + rng.uniform(-jitter, jitter))
            events.append((start, span * step, voice, midi, volume * rng.uniform(.96, 1.04), pan))

        root, third, fifth = (track.tonic + offset for offset in CHORDS[chord])
        low = near(root, 41)
        # The arc rises through the first three sections and falls back for the loop.
        level = (.72 + .03 * local, .92 + .02 * local, 1.08 + .015 * local, .88 - .05 * (local - 4))[section]

        # Low strings: a bouncing eighth figure with a neighbour above the fifth.
        top = near(fifth, low + 7)
        figure = (low, low + 12, top, low + 12, low, low + 12, upper_neighbour(top), top)
        for j, midi in enumerate(figure):
            if section == 3 and local >= 6 and j % 2:
                continue  # Thin to quarter notes in the last two bars before the loop.
            accent = 1.25 if j in (0, 4) else .92
            play("solo_cello", j, .52, midi, .118 * accent * level, -.36)
        if section in (1, 2):
            # Violas double the figure an octave higher once the theme arrives.
            for j, midi in enumerate(figure):
                if j % 2:
                    play("cantabile", j + .02, .46, midi + 12, .056 * level, .3)

        # A sustained floor under the figure, low enough that G stays clear of the
        # hall's resonance near 98 Hz. It breathes before each new section.
        breath = local == 7 and section != 2
        play("bass", 0, 5.85 if breath else 7.85, near(root, 36), .14 * level, -.05)

        # Held harmony: thin fifths first, full strings later, choir at the climb.
        if section == 0 and local >= 4 or section == 3 and local < 6:
            play("cantabile", .1, 7.7, near(third, 57), .062 * level, .52)
        if section in (1, 2):
            play("cantabile", .08, 7.75, near(third, 60), .07 * level, .5)
            play("cantabile", .12, 7.7, near(fifth, 64), .06 * level, -.5)
        if section == 2:
            play("choir", .2, 7.6, near(root, 62), .062 * level, -.24)
            play("choir", .24, 7.55, near(third, 66), .055 * level, .28)
            # Bowed tremolo high above the choir keeps the climb unsettled.
            for k in range(16):
                play("cantabile", k * .5, .42, near(fifth, 78), (.024 + .0015 * local) * level, .44, .002)
        if section == 2 and local % 2 == 1:
            # Horn answers on beat three, pulling into the next harmony.
            play("veiled_horn", 4.05, 3.6, near(fifth, 57), .1 * level, -.46)

        # Melody: horn, violins, horn with violins above, then the cello.
        voice, shift, volume = (("veiled_horn", 0, .27), ("cantabile", 0, .25),
                                ("veiled_horn", 0, .27), ("solo_cello", 0, .29))[section]
        total = sum(weight for _, weight in phrase)
        position = 0
        for degree, weight in phrase:
            if degree is not None:
                span = 8 * weight / total
                midi = pitch(degree) + shift
                play(voice, position * 8 / total, span * .95, midi, volume * min(1.12, level), -.1)
                if section == 2:
                    octave = 12 if midi + 12 <= 86 else 0  # Stay below a shrill top D.
                    play("cantabile", position * 8 / total + .015, span * .93, midi + octave, .14 * level, .22)
            position += weight

        clock += length
    return events, round(rate * clock)
