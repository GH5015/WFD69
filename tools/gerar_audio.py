#!/usr/bin/env python3
"""Gera os sons do jogo em assets/audio.

Tudo é sintetizado aqui, sem gravações de terceiros. Requer numpy e ffmpeg:

    python3 tools/gerar_audio.py
"""
import subprocess
from pathlib import Path

import numpy as np

RATE = 44100
OUT = Path(__file__).resolve().parent.parent / "assets" / "audio"
rng = np.random.default_rng(1969)

FORMANTS = {  # (frequência, largura, ganho) de cada vogal
    "a": [(730, 130, 1.0), (1150, 160, .7), (2500, 260, .25)],
    "o": [(480, 110, 1.0), (850, 130, .8), (2450, 260, .15)],
    "u": [(330, 90, 1.0), (720, 120, .5), (2300, 260, .08)],
}


def seconds(duration):
    return np.arange(int(duration * RATE)) / RATE


def shape(signal, vowel):
    """Aplica os formantes no domínio da frequência; o resultado é periódico."""
    freq = np.fft.rfftfreq(len(signal), 1 / RATE)
    gain = sum(g * np.exp(-.5 * ((freq - f) / w) ** 2) for f, w, g in FORMANTS[vowel])
    gain = gain + .02 * (freq > 150) * np.exp(-freq / 3000)
    return np.fft.irfft(np.fft.rfft(signal) * gain, len(signal))


def noise(size, low, high):
    freq = np.fft.rfftfreq(size, 1 / RATE)
    band = 1 / (1 + (low / np.maximum(freq, 1)) ** 4) / (1 + (freq / high) ** 4)
    phase = np.exp(2j * np.pi * rng.random(len(freq)))
    return unit(np.fft.irfft(band * phase, size))


def unit(signal):
    return signal / (np.sqrt(np.mean(signal ** 2)) + 1e-9)


def voice(t, pitch):
    """Pulso glotal simples (dente de serra suavizado) para um contorno de altura."""
    phase = np.cumsum(pitch) / RATE + rng.random()
    saw = 2 * (phase % 1) - 1
    return np.convolve(saw, np.ones(6) / 6, "same")


def random_pitch():
    return rng.uniform(105, 190) if rng.random() < .75 else rng.uniform(200, 310)


def periodic_wave(t, duration, cycles):
    return np.sin(2 * np.pi * (cycles * t / duration + rng.random()))


def crowd_loop(duration=12):
    """Murmúrio de arquibancada. Só usa componentes periódicos: a emenda não aparece."""
    t = seconds(duration)
    layers = {vowel: np.zeros(len(t)) for vowel in FORMANTS}
    for _ in range(170):
        cycles = max(1, round(random_pitch() * duration))
        wobble = .9 * periodic_wave(t, duration, rng.integers(6, 40))
        phase = cycles * t / duration + rng.random() + wobble
        saw = np.convolve(np.concatenate([2 * (phase % 1) - 1] * 2), np.ones(6) / 6, "same")[len(t) // 2:][:len(t)]
        saw = np.roll(saw, len(t) // 2)
        talk = np.clip(periodic_wave(t, duration, rng.integers(5, 26)) + rng.uniform(-.5, .4), 0, 1) ** 1.5
        layers[rng.choice(list(FORMANTS))] += saw * talk * rng.uniform(.3, 1)
    people = unit(sum(shape(layer, vowel) for vowel, layer in layers.items()))
    swell = 1 + .16 * periodic_wave(t, duration, 2) + .10 * periodic_wave(t, duration, 5)
    air = noise(len(t), 250, 1700)
    return (people + .75 * air) * swell


def shout(duration, vowel, people, pitch_curve, spread, envelope, air):
    """Muitas vozes entrando quase juntas na mesma vogal."""
    t = seconds(duration)
    total = np.zeros(len(t))
    for _ in range(people):
        late = rng.gamma(2, spread / 2)
        contour = random_pitch() * pitch_curve(np.maximum(t - late, 0)) * 1.25
        contour = contour * (1 + .012 * np.sin(2 * np.pi * rng.uniform(4, 7) * t + rng.random() * 6))
        attack = np.clip((t - late) / rng.uniform(.06, .2), 0, 1)
        total += voice(t, contour) * attack * rng.uniform(.3, 1)
    body = unit(shape(total, vowel)) + air * noise(len(t), 350, 2600)
    return body * envelope(t)


def goal():
    curve = lambda t: .85 + .35 * np.clip(t / .35, 0, 1) - .04 * t
    envelope = lambda t: np.clip(t / .18, 0, 1) * np.exp(-np.maximum(t - 1.8, 0) / 1.5) * np.clip((6 - t) / .8, 0, 1)
    return shout(6, "o", 260, curve, .22, envelope, .7)


def chance():
    curve = lambda t: .95 + .28 * np.sin(np.pi * np.clip(t / 1.3, 0, 1))
    envelope = lambda t: np.clip(t / .15, 0, 1) * np.exp(-np.maximum(t - .6, 0) / .45) * np.clip((2.2 - t) / .4, 0, 1)
    return shout(2.2, "u", 170, curve, .12, envelope, .45)


def groan():
    curve = lambda t: 1.05 - .28 * np.clip(t / 1.5, 0, 1)
    envelope = lambda t: np.clip(t / .3, 0, 1) * np.exp(-np.maximum(t - .8, 0) / .6) * np.clip((2.6 - t) / .5, 0, 1)
    return shout(2.6, "o", 150, curve, .22, envelope, .35)


def whistle(*blows):
    """Apito com bolinha: dois tons próximos, com o trinado da esfera."""
    parts = []
    for duration, pause in blows:
        t = seconds(duration)
        trill = np.sin(2 * np.pi * 31 * t + .4 * np.sin(2 * np.pi * 3 * t))
        base = 2880 * (1 - .06 * np.exp(-t / .025)) * (1 + .013 * trill)
        phase = 2 * np.pi * np.cumsum(base) / RATE
        tone = np.sin(phase) + .55 * np.sin(phase * 1.072) + .12 * np.sin(2 * phase)
        breath = .10 * noise(len(t), 2000, 6500)
        envelope = np.clip(t / .012, 0, 1) * np.clip((duration - t) / .05, 0, 1)
        parts += [(tone + breath) * (.72 + .28 * trill) * envelope, np.zeros(int(pause * RATE))]
    dry = np.concatenate(parts + [np.zeros(int(.45 * RATE))])
    wet = dry.copy()
    for delay, gain in ((.061, .22), (.113, .15), (.187, .10), (.29, .06)):  # eco do estádio
        shift = int(delay * RATE)
        wet[shift:] += gain * dry[:-shift]
    return wet


NOTES = {n: i for i, n in enumerate(["C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B"])}


def hertz(note):
    return 440 * 2 ** ((NOTES[note[:-1]] + 12 * (int(note[-1]) + 1) - 69) / 12)


def menu_music():
    """Bossa lenta em piano elétrico: 16 compassos que terminam onde começam."""
    beat = 60 / 88
    bars = [
        ("F2", "A3 C4 E4 G4"), ("F2", "A3 C4 E4 G4"), ("G2", "F3 A3 B3 E4"), ("G2", "F3 A3 B3 E4"),
        ("G2", "F3 Bb3 D4 A4"), ("C3", "E3 Bb3 D4 A4"), ("F2", "A3 C4 E4 G4"), ("Gb2", "Bb3 C4 E4 Ab4"),
        ("G2", "F3 Bb3 D4 A4"), ("C3", "E3 Bb3 D4 G4"), ("A2", "G3 C4 E4 B4"), ("D3", "Gb3 C4 F4 A4"),
        ("G2", "F3 Bb3 D4 A4"), ("C3", "E3 Bb3 Db4 G4"), ("F2", "A3 C4 E4 G4"), ("C3", "E3 Bb3 D4 G4"),
    ]
    melody = [  # compasso, tempo, nota, duração em tempos
        (0, 1, "C5", 1.5), (0, 2.5, "A4", 1), (1, .5, "G4", 2.5), (2, 1, "B4", 1.5), (2, 2.5, "A4", 1),
        (3, .5, "E4", 2.5), (4, 1, "D5", 1), (4, 2, "C5", 1), (4, 3, "Bb4", 1), (5, .5, "A4", 1.5),
        (5, 2, "G4", 1.5), (6, .5, "A4", 3), (8, 1, "F4", 1), (8, 2, "A4", 1), (8, 3, "C5", 1),
        (9, .5, "E5", 1.5), (9, 2, "D5", 1.5), (10, .5, "C5", 2), (10, 3, "B4", .9), (11, .5, "A4", 2.5),
        (12, 1, "Bb4", 1), (12, 2, "A4", 1), (12, 3, "G4", 1), (13, .5, "E4", 1.5), (13, 2, "G4", 1.5),
        (14, .5, "F4", 3),
    ]
    size = int(len(bars) * 4 * beat * RATE)
    track = np.zeros(size)

    def put(sound, start):
        # O fim de cada nota dá a volta e soa no começo: o laço não corta a cauda.
        np.add.at(track, (int(start * RATE) + np.arange(len(sound))) % size, sound)

    def piano(note, length, gain):
        t = seconds(length + .7)
        f = hertz(note)
        modulation = 1.1 * np.exp(-t * 5) * np.sin(2 * np.pi * f * t)
        tone = np.sin(2 * np.pi * f * t + modulation) + .10 * np.exp(-t * 9) * np.sin(2 * np.pi * 5.98 * f * t)
        release = np.clip((length + .7 - t) / .7, 0, 1)
        return gain * tone * np.clip(t / .006, 0, 1) * np.exp(-t * 1.1) * release

    def bass(note, length, gain):
        t = seconds(length + .1)
        f = hertz(note)
        tone = np.sin(2 * np.pi * f * t) + .28 * np.sin(4 * np.pi * f * t) + .10 * np.sin(6 * np.pi * f * t)
        return gain * tone * np.clip(t / .01, 0, 1) * np.exp(-t * 1.6) * np.clip((length + .1 - t) / .1, 0, 1)

    def shaker(gain):
        t = seconds(.07)
        return gain * noise(len(t), 5000, 11000) * np.clip(t / .015, 0, 1) * np.exp(-t * 60)

    for bar, (root, chord) in enumerate(bars):
        start = bar * 4 * beat
        put(bass(root, 1.4 * beat, .34), start)
        put(bass(root, .45 * beat, .20), start + 1.5 * beat)
        put(bass(root, 1.4 * beat, .30), start + 2 * beat)
        for moment, length in ((0, 1.2), (1.5, .8), (3, .9)):
            for index, note in enumerate(chord.split()):
                put(piano(note, length * beat, .075), start + moment * beat + index * .009)
        for eighth in range(8):
            put(shaker(.020 if eighth % 2 else .011), start + eighth * beat / 2)
    for bar, moment, note, length in melody:
        put(piano(note, length * beat, .15), (bar * 4 + moment) * beat)
    return track


def save(name, signal, peak, quality=4):
    signal = signal - signal.mean()
    # Achata só os picos, para o volume percebido não depender de um estalo.
    limit = 3.2 * np.sqrt(np.mean(signal[np.abs(signal) > 1e-4] ** 2))
    signal = np.tanh(signal / limit) * peak / np.max(np.abs(np.tanh(signal / limit)))
    pcm = (signal * 32767).astype("<i2").tobytes()
    OUT.mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-",
                    "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact",
                    "-c:a", "libvorbis", "-q:a", str(quality), str(OUT / name)], input=pcm, check=True)


if __name__ == "__main__":
    save("torcida.ogg", crowd_loop(), .70)
    save("gol.ogg", goal(), .92)
    save("lance.ogg", chance(), .80)
    save("lamento.ogg", groan(), .75)
    save("apito-inicio.ogg", whistle((.75, 0)), .55)
    save("apito-intervalo.ogg", whistle((.35, .16), (.95, 0)), .55)
    save("apito-final.ogg", whistle((.35, .16), (.35, .16), (1.3, 0)), .55)
    save("apito-falta.ogg", whistle((.28, 0)), .50)
    save("menu.ogg", menu_music(), .60)
    print("Sons gravados em", OUT)
