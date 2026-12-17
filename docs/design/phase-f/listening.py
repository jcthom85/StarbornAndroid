"""Generate matched listening samples from local game assets. Requires soundfile, numpy, scipy and pyloudnorm."""
from pathlib import Path
import numpy as np
import pyloudnorm as loudness
import soundfile as sf
from scipy.signal import resample_poly

ROOT = Path(__file__).resolve().parents[3]
OUT = ROOT / "build/phase-f-listening"
RATE = 22050
METER = loudness.Meter(RATE)


def load(cue, seconds=8):
    folder = "world_assets/src/main/assets/audio" if cue.startswith("music") else "app/src/main/res/raw"
    file = next((ROOT / folder).glob(cue + ".*"))
    with sf.SoundFile(file) as src:
        mono = src.read(int(seconds * src.samplerate), always_2d=True).mean(axis=1)
        return resample_poly(mono, RATE, src.samplerate)


def level(x, target):
    return x * 10 ** ((target - METER.integrated_loudness(x)) / 20)


def fade(x):
    n = min(len(x) // 2, RATE // 5)
    y = x.copy()
    y[:n] *= np.linspace(0, 1, n)
    y[-n:] *= np.linspace(1, 0, n)
    return y


def write(name, x):
    assert np.abs(x).max() < 1, name
    sf.write(OUT / (name + ".wav"), x, RATE)
    print(name, round(METER.integrated_loudness(x), 2), "LUFS")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    phrase = fade(load("music_nova_theme")[RATE * 2:RATE * 6])
    for room, score, effect in [
        ("bench", "music_w1_homestead_explore", "sfx_jed_bench_taps"),
        ("stair", "music_w6_source_explore", "sfx_left_boot"),
        ("diner", "music_epilogue", "sfx_w6_diner_saucer"),
    ]:
        bed = level(fade(load(score)), -26)
        fx = level(load(effect), -23)
        bed[RATE:RATE + len(fx)] += fx
        revised = bed.copy()
        echo = level(phrase, -33)
        if room == "stair":
            echo = fade(echo[:2 * RATE])
        start = 3 * RATE
        revised[start:start + len(echo)] += echo
        write(room + "-A", level(bed, -25))
        write(room + "-B", level(revised, -25))


if __name__ == "__main__":
    main()
