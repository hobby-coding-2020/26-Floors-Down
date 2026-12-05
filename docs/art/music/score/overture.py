"""Title overture in D minor, scored for winds, bowed strings and choir."""
import random

# Each degree is a MIDI note. Each row has bass and three upper chord tones.
harmony = [
 (38,53,57,62),(34,53,58,62),(43,55,58,62),(33,52,57,61),
 (38,53,57,62),(34,53,58,62),(41,53,57,60),(36,52,55,60),
 (43,55,58,62),(38,53,57,62),(34,53,58,62),(33,52,55,61),
 (38,53,57,62),(36,52,55,60),(34,53,58,62),(33,52,57,61),
 (41,53,57,60),(36,52,55,60),(38,53,57,62),(34,53,58,62),
 (43,55,58,62),(34,53,58,62),(33,52,57,62),(33,52,55,61),
 (38,53,57,62),(34,53,58,62),(41,53,57,60),(36,52,55,60),
 (43,55,58,62),(34,53,58,62),(33,52,55,61),(38,53,57,62)]
# Each tuple is a pitch followed by its length in eighths. Zero marks a breath.
melody = [
 [(0,1),(50,3),(57,2)],[(58,4),(57,1),(53,1)],[(55,3),(50,2),(52,1)],[(52,4),(0,2)],
 [(62,3),(0,0.5),(57,1.5),(65,1)],[(65,2),(64,1),(62,3)],[(60,3),(57,1),(60,1),(65,1)],[(67,4),(64,2)],
 [(67,2),(65,1),(62,2),(58,1)],[(65,3),(64,1),(62,2)],[(58,2),(62,1),(65,3)],[(64,4),(61,2)],
 [(62,3),(57,2),(53,1)],[(55,2),(60,1),(64,3)],[(65,3),(62,2),(58,1)],[(61,4),(0,2)],
 [(69,4),(67,1),(65,1)],[(67,3),(64,2),(60,1)],[(65,2),(69,1),(74,3)],[(70,4),(69,1),(65,1)],
 [(67,3),(62,2),(58,1)],[(65,2),(67,1),(70,3)],[(69,3),(64,2),(62,1)],[(61,3),(64,2),(69,1)],
 [(74,3),(0,0.5),(69,1.5),(77,1)],[(77,2),(76,1),(74,3)],[(72,3),(69,1),(72,1),(77,1)],[(79,4),(76,2)],
 [(79,2),(77,1),(74,2),(70,1)],[(77,3),(74,2),(70,1)],[(73,2),(76,1),(69,3)],[(74,6)]]

def arrange(rate):
    rng = random.Random(730)
    out = []
    seconds = 0.12
    for i, (bass, a, b, c) in enumerate(harmony):
        eighth = 60 / (66 if i<4 else 73 if i<16 else 69 if i<22 else 74 if i<30 else 62 if i==30 else 54) / 3
        full = 4<=i<16 or i>=22
        peak = i>=24
        def note(voice, start, length, pitch, amp, pan, spread=0.008):
            t = max(0,seconds + start*eighth + rng.uniform(-spread,spread))
            out.append((t, length*eighth,voice,pitch,amp*rng.uniform(.95,1.03),pan))
        accent = .85 if i<4 else 1.0 if full else .77
        note('bass',0,5.93,bass,.29*accent,-.1)
        for k, pitch in enumerate([a,b,c]):
            note('bow',.04*k,5.9-.04*k,pitch,.075*accent,[-.70,.50,-.40][k])
            if i>=16:
                note('choir',.1,5.84,pitch+12,.065 if peak else .047, [.54,-.17,.18][k])
        pos = 0
        for p,d in melody[i]:
            if p:
                note('horn' if i<16 or peak else 'bow',pos,d*.97,p-12 if peak else p,.26 if full else .22,-.14)
                if peak or 16<=i<=23:
                    note('bow' if peak else 'winds',pos+.02,d*.96,p,.17 if peak else .088,.28)
            pos += d

        # The low line moves in two long strokes. At phrase endings, an upper
        # neighbour resolves into the first note of the following harmony.
        if full and i != 31:
            note('solo_cello', 0, 2.7, bass+12, .15, -.44)
            note('solo_cello', 3, 2.65, b-12, .128, -.44)
        if i in (3, 11, 15, 23, 29):
            target = harmony[i+1][1]
            note('cantabile', 2.8, 1.5, target+2, .112, .47)
            note('cantabile', 4.4, 1.55, target, .134, .47)
        if 16 <= i < 24:
            note('flute', 1.4, 2.3, b+12, .078, .39)
            note('flute', 4, 1.8, a+12, .071, .39)
        if i in (4, 12, 24, 28, 31):
            note('veiled_horn', .05, 5.7, a, .12, -.51)
        seconds += 6*eighth
    return out, round(rate * 59.115)
