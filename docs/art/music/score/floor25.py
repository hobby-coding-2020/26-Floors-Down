"""Three linked movements for Yog-Dzewa, built around the same four-note call."""
import random

def arrange(track, scale, rate):
    victory = track.key == "theme_finale"
    last_stand = track.key == "halls_boss_finale"
    rng = random.Random(track.key)
    events = []
    clock = 0.
    def pitch(degree):
        octave, step = divmod(degree-1,7)
        return track.tonic + 12*octave + scale[step]

    for bar, (root, phrase) in enumerate(zip(track.roots,track.melody,strict=True)):
        section,local = divmod(bar,8)
        # Four distinct tempo terraces, with a breath into each change of scoring.
        tempo = ([.96,1.,1.035,.94] if victory else [1.,1.04,.94,1.055])[section]
        duration = 60*track.meter/(track.bpm*tempo)
        if local==7:
            duration *= 1.10 if victory else 1.04
        swell = (.85,1.,.78,1.09)[section] * (1+.035*(local%4))
        fundamental = pitch(root)-24
        if fundamental>46: fundamental-=12
        third = pitch(root+2)
        if not victory and root==5: third+=1  # major dominant in D minor
        fifth = pitch(root+4)
        def close(midi,center):
            return midi+12*((center-midi+6)//12)
        def play(voice,at,length,midi,volume,pan):
            start=max(0,clock+at*duration+rng.uniform(-.008,.008))
            events.append((start,max(.045,length*duration),voice,midi,
                           volume*swell*rng.uniform(.97,1.035),pan))
        # Foreground. Put the same call in different hands as the battle unfolds.
        if victory:
            voice=("flute","solo_cello","cantabile","flute")[section]
        elif last_stand:
            voice=("veiled_horn","cantabile","solo_cello","veiled_horn")[section]
        else:
            voice=("solo_cello","veiled_horn","cantabile","veiled_horn")[section]
        pos=0
        weight=sum(w for _,w in phrase)
        for degree,w in phrase:
            span=w/weight
            if degree is not None:
                midi=pitch(degree)
                if voice=="solo_cello": midi-=12
                play(voice,pos,span*(.99 if victory else .935),midi,.30,-.12)
                if (last_stand and section==3 or victory and section==2) and w>=2:
                    play("cantabile" if last_stand else "flute",pos+.008,span*.95,
                         midi+(-12 if last_stand else 0),.077,.38)
            pos+=span
        # Sustain only one low foundation; no percussion transients in any part.
        play("bass",0,.96,fundamental,.17,-.02)
        if victory:
            if section<3 or local<6:
                arpeggio=(fundamental+12,close(fifth,57),close(third,63),close(pitch(root),67))
                for j,start in enumerate((.025,.33,.53,.72)):
                    if (section==0 or section==3) and j==2: continue
                    play("harp",start,.25,arpeggio[j],.118 if j==0 else .087,-.42)
            play("cantabile",.035,.94,close(third,55),.092,.45)
            if section in (1,2):
                play("choir",.075,.89,close(fifth,63),.072,-.54)
            if section==3 and local>=6:
                play("solo_cello",.21,.70,close(fifth,53),.10,.24)
        elif last_stand:
            # Six bowed eighths propel the charge; the bridge opens into long lines.
            line=(fundamental+12,close(fifth,57),close(third,60),
                  close(pitch(root),62),close(third,60),close(fifth,57))
            for j,midi in enumerate(line):
                if section==2 and local<6 and j not in (0,3): continue
                play("cantabile",j/6,.123 if section!=2 else .38,midi,.138 if j%3==0 else .10,-.48)
            play("choir",.045,.93,close(third,57),.106,.48)
            if section in (1,3) and local%2==0:
                play("veiled_horn",.33,.29,close(fifth,55),.112,.35)
                play("veiled_horn",.67,.28,close(third,56),.128,.35)
        else:
            # A repeated cello fifth leaves the first statement exposed; later voices
            # enter on the weak beats rather than doubling every melody note.
            for start,span,midi in ((.0,.30,fundamental+12),(.375,.12,close(fifth,51)),
                                     (.55,.26,close(third,54)),(.875,.11,close(fifth,51))):
                if section==2 and local<4 and start not in (.0,.55): continue
                play("solo_cello",start,span,midi,.112,-.48)
            if bar>=4: play("choir",.08,.85,close(fifth,60),.075,.48)
            if section in (1,3):
                play("cantabile",.02,.53,close(third,63),.112,.34)
                play("cantabile",.57,.40,close(fifth,65),.108,.34)
        clock+=duration
    return events,round(rate*clock)
