"""Synthesises Beyonder's combat sounds (all original) and writes them as mono Ogg Vorbis.

Run from the repo root:  python3 tools/gen_sounds.py      (needs numpy and ffmpeg)

  * swings: filtered noise whose pitch rises and falls as the blade passes, light / medium / heavy
  * parry: a bright clash of steel (inharmonic partials of a struck bar, a scrape, a ringing tail)
  * block: a duller knock of steel on steel
  * guard break: a hard clash that cracks and drops away
Every sound is seeded, so running it again writes the same files.
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "beyonder")
OUT = os.path.join(ROOT, "sounds", "combat")
RATE = 44100


def bandpass(x, centre, q):
    """A band-pass biquad whose centre frequency moves with time (centre is per sample)."""
    y = np.zeros_like(x)
    x1 = x2 = y1 = y2 = 0.0
    for i in range(len(x)):
        w = 2 * np.pi * centre[i] / RATE
        alpha = np.sin(w) / (2 * q)
        b0, b2 = alpha, -alpha
        a0, a1, a2 = 1 + alpha, -2 * np.cos(w), 1 - alpha
        v = (b0 * x[i] + b2 * x2 - a1 * y1 - a2 * y2) / a0
        x2, x1 = x1, x[i]
        y2, y1 = y1, v
        y[i] = v
    return y


def envelope(n, peak, attack=2.0, release=2.5):
    t = np.linspace(0, 1, n)
    up = np.clip(t / peak, 0, 1) ** attack
    down = np.clip((1 - t) / (1 - peak), 0, 1) ** release
    return np.minimum(up, down)


def swish(seed, seconds, lo, hi, q, peak=0.45, rumble=0.0):
    rnd = np.random.default_rng(seed)
    n = int(RATE * seconds)
    t = np.linspace(0, 1, n)
    noise = rnd.standard_normal(n)
    # the blade's pitch: rises to the moment it passes, falls after
    centre = lo + (hi - lo) * np.exp(-((t - peak) / 0.22) ** 2)
    s = bandpass(noise, centre, q) * envelope(n, peak)
    s += 0.5 * bandpass(noise, centre * 1.9, q * 1.4) * envelope(n, peak + 0.03, 3.0, 3.0)
    if rumble:
        s += rumble * bandpass(rnd.standard_normal(n), np.full(n, 160.0), 1.2) * envelope(n, peak, 1.5, 1.5)
    return s


def struck_bar(seed, seconds, f0, ratios, decays, scrape=0.0, ring=1.0, drop=0.0):
    rnd = np.random.default_rng(seed)
    n = int(RATE * seconds)
    t = np.arange(n) / RATE
    s = np.zeros(n)
    for r, d in zip(ratios, decays):
        f = f0 * r * (1 + rnd.uniform(-0.004, 0.004))
        bend = 1 - drop * np.minimum(t / seconds, 1) if drop else 1
        phase = 2 * np.pi * np.cumsum(f * bend) / RATE
        beat = 1 + 0.15 * np.sin(2 * np.pi * rnd.uniform(3, 9) * t)
        s += np.sin(phase) * np.exp(-t * d) * beat * (ring if r > 2 else 1.0) / r ** 0.35
    # the strike: a short click of noise
    click = rnd.standard_normal(n) * np.exp(-t * 180)
    s += 1.6 * bandpass(click, np.full(n, 4200.0), 0.9)
    if scrape:
        m = int(RATE * 0.12)
        sc = rnd.standard_normal(m) * envelope(m, 0.2, 1.0, 1.5)
        sc = bandpass(sc, np.linspace(5200, 2600, m), 3.0)
        s[:m] += scrape * sc
    return s


def write(name, s):
    s = s / (np.max(np.abs(s)) + 1e-9) * 0.89
    fade = min(len(s), int(RATE * 0.01))
    s[-fade:] *= np.linspace(1, 0, fade)
    pcm = (s * 32767).astype(np.int16)
    os.makedirs(OUT, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        path = tmp.name
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(pcm.tobytes())
    out = os.path.join(OUT, name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", path, "-ac", "1", "-c:a", "libvorbis", "-q:a", "4",
                    "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", out], check=True)
    os.remove(path)


BAR = [1.0, 2.756, 5.404, 8.933, 13.34]


def main():
    for i in range(3):
        write(f"swing_light{i + 1}", swish(10 + i, 0.2 + 0.02 * i, 1400, 3600 + 300 * i, 2.2, peak=0.4))
        write(f"swing{i + 1}", swish(20 + i, 0.32 + 0.02 * i, 700, 1900 + 200 * i, 1.8))
        write(f"swing_heavy{i + 1}", swish(30 + i, 0.5 + 0.03 * i, 260, 900 + 80 * i, 1.4, peak=0.5, rumble=0.7))
    for i in range(2):
        write(f"parry{i + 1}", struck_bar(40 + i, 1.2, 640 + 70 * i, BAR, [3.0, 4.0, 6.0, 9.0, 14.0], scrape=1.0))
        write(f"block{i + 1}", struck_bar(50 + i, 0.45, 300 + 40 * i, BAR[:4], [16.0, 24.0, 38.0, 60.0], ring=0.4))
    gb = struck_bar(60, 0.8, 420, BAR, [9.0, 12.0, 18.0, 26.0, 34.0], scrape=0.8, drop=0.35)
    rnd = np.random.default_rng(61)
    n = len(gb)
    crack = rnd.standard_normal(n) * envelope(n, 0.05, 1.0, 4.0)
    gb += 1.4 * bandpass(crack, np.linspace(1800, 400, n), 0.8)
    write("guard_break1", gb)

    # sounds.json
    def entry(name, count, subtitle):
        return {"subtitle": "subtitles.beyonder.combat." + subtitle,
                "sounds": [{"name": f"beyonder:combat/{name}{i + 1}", "volume": 1.0} for i in range(count)]}
    sounds = {
        "combat.swing_light": entry("swing_light", 3, "swing_light"),
        "combat.swing": entry("swing", 3, "swing"),
        "combat.swing_heavy": entry("swing_heavy", 3, "swing_heavy"),
        "combat.parry": entry("parry", 2, "parry"),
        "combat.block": entry("block", 2, "block"),
        "combat.guard_break": entry("guard_break", 1, "guard_break"),
    }
    with open(os.path.join(ROOT, "sounds.json"), "w") as f:
        json.dump(sounds, f, indent=2)
        f.write("\n")
    print("sounds written")


if __name__ == "__main__":
    main()
