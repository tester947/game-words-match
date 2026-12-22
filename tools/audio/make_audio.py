"""Synthesises every sound in the game, so there are no third-party audio licences to track.

Usage: python3 tools/audio/make_audio.py   (needs numpy and ffmpeg)
"""
import pathlib
import subprocess

import numpy as np

RATE = 44100
OUT = pathlib.Path(__file__).parents[2] / "app/src/main/res/raw"


def hz(midi):
    return 440 * 2 ** ((midi - 69) / 12)


def tone(midi, seconds, decay=6.0, harmonics=(1, 0.35, 0.12)):
    t = np.arange(int(RATE * seconds)) / RATE
    wave = sum(a * np.sin(2 * np.pi * hz(midi) * (i + 1) * t) for i, a in enumerate(harmonics))
    return wave * np.exp(-decay * t) * np.minimum(1, t / 0.004)


def mix(length, notes):
    out = np.zeros(int(RATE * length))
    for start, wave, gain in notes:
        i = int(RATE * start)
        wave = wave[: len(out) - i]
        out[i : i + len(wave)] += wave * gain
    return out


def save(name, wave, peak):
    wave = wave / np.abs(wave).max() * peak
    pcm = (wave * 32767).astype("<i2").tobytes()
    cmd = ["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(RATE), "-ac", "1", "-i", "-"]
    subprocess.run(cmd + ["-c:a", "libvorbis", "-q:a", "2", str(OUT / f"{name}.ogg")], input=pcm, check=True)


def music():
    """A quiet 32-second loop. Notes that ring past the end wrap round to the start."""
    beat, chords = 0.5, [(60, 64, 67, 71), (57, 60, 64, 67), (53, 57, 60, 64), (55, 59, 62, 65)] * 4
    length = 32.0
    out = np.zeros(int(RATE * length))
    rng = np.random.default_rng(7)

    def add(start, wave, gain):
        idx = (int(RATE * start) + np.arange(len(wave))) % len(out)
        np.add.at(out, idx, wave * gain)

    for bar, chord in enumerate(chords):
        start = bar * 4 * beat
        add(start, tone(chord[0] - 12, 2.4, 1.2, (1, 0.2)), 0.5)
        for i, step in enumerate((0, 2, 1, 3)):
            add(start + i * beat, tone(chord[step], 1.6, 2.5), 0.28)
        if bar % 2:
            add(start + rng.choice([0, 1, 2]) * beat, tone(chord[2] + 12, 1.8, 2.2, (1, 0.1)), 0.2)
    return out


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    save("sfx_tap", tone(84, 0.08, 45), 0.35)
    save("sfx_found", mix(0.5, [(0, tone(72, 0.4), 1), (0.09, tone(79, 0.4), 1)]), 0.6)
    save("sfx_miss", tone(50, 0.18, 22, (1, 0.1)), 0.3)
    save("sfx_hint", mix(0.7, [(0, tone(76, 0.5), 1), (0.12, tone(83, 0.5), 0.8), (0.24, tone(88, 0.45), 0.6)]), 0.45)
    save("sfx_complete", mix(1.6, [(i * 0.13, tone(n, 1.0, 4), 1) for i, n in enumerate((60, 64, 67, 72, 76))]), 0.65)
    save("music_calm", music(), 0.5)
