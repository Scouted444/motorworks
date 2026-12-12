#!/usr/bin/env python3
"""
Regenerates the procedural assets of the Motorworks mod:
  - textures/entity/palette.png   (16x16 colour palette every car face samples from)
  - sounds/car_horn.ogg, sounds/car_engine.ogg

Run from the project root:  python3 tools/gen_assets.py
Needs: pillow, numpy, soundfile
"""
import os

import numpy as np
import soundfile as sf
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "motorworks")
os.makedirs(os.path.join(ROOT, "textures", "entity"), exist_ok=True)
os.makedirs(os.path.join(ROOT, "textures", "item"), exist_ok=True)
os.makedirs(os.path.join(ROOT, "sounds"), exist_ok=True)

# Keep in sync with Palette.java (index == vanilla DyeColor id)
PAINT = [
    0xECEEF0, 0xE8781E, 0xB43296, 0x5AAAE1, 0xF5C828, 0x78BE32, 0xEB8CAA, 0x5A5F64,
    0xAAAFB4, 0x1E96A0, 0x643CA0, 0x1E50BE, 0x6E462D, 0x236E3C, 0xC81E23, 0x1C1C20,
]


def rgb(v):
    return (v >> 16) & 255, (v >> 8) & 255, v & 255


# ----------------------------------------------------------------- palette
# Row 1 columns must match Gfx.java: GLASS=16 ... STEER=31
MATERIALS = [
    (128, 176, 205, 125),  # 16 GLASS
    (26, 26, 29, 255),     # 17 TIRE
    (208, 212, 218, 255),  # 18 RIM
    (255, 248, 205, 255),  # 19 HEADLIGHT
    (205, 24, 24, 255),    # 20 TAILLIGHT
    (34, 34, 38, 255),     # 21 TRIM
    (196, 201, 208, 255),  # 22 CHROME
    (58, 58, 64, 255),     # 23 INTERIOR
    (78, 66, 60, 255),     # 24 SEAT
    (255, 150, 20, 255),   # 25 AMBER
    (232, 232, 226, 255),  # 26 PLATE
    (92, 92, 98, 255),     # 27 EXHAUST
    (14, 14, 16, 255),     # 28 UNDER
    (52, 46, 42, 255),     # 29 LINER
    (82, 84, 92, 255),     # 30 DASH
    (22, 22, 24, 255),     # 31 STEER
]

# Row 4 (codes 64..79): interior materials, lighter than the old ones so cabins read well in dark light
INTERIOR2 = [
    (176, 172, 162, 255),  # 64 HEADLINER
    (74, 74, 80, 255),     # 65 CARPET
    (104, 100, 96, 255),   # 66 DOORCARD
    (132, 108, 86, 255),   # 67 LEATHER
    (58, 58, 64, 255),     # 68 DASHPAD
    (118, 82, 52, 255),    # 69 WOOD
    (172, 177, 184, 255),  # 70 SILVER
    (26, 32, 44, 255),     # 71 GAUGE
]

# Row 5 (codes 80..95): detail materials for the high-detail models (Gfx.CALIPER ... Gfx.MESH)
DETAIL5 = [
    (196, 36, 36, 255),    # 80 CALIPER
    (222, 228, 234, 255),  # 81 LENS (clear lamp housing)
    (244, 250, 255, 255),  # 82 DRL
    (38, 39, 42, 255),     # 83 CARBON
    (40, 40, 44, 255),     # 84 SIDEWALL
    (16, 16, 18, 255),     # 85 GRILLE
    (112, 14, 18, 255),    # 86 TAIL_DARK
    (236, 236, 236, 255),  # 87 REVERSE
    (10, 10, 12, 255),     # 88 GLOSS_BLACK
    (212, 216, 222, 255),  # 89 BADGE
    (152, 172, 192, 255),  # 90 MIRROR
    (40, 52, 96, 255),     # 91 PLATE_TEXT
    (150, 152, 156, 255),  # 92 DISC
    (176, 22, 26, 255),    # 93 RED_LENS (glows only when braking)
    (22, 22, 24, 255),     # 94 WIPER
    (32, 32, 36, 255),     # 95 MESH
]

pal = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
for i, c in enumerate(PAINT):
    r, g, b = rgb(c)
    pal.putpixel((i, 0), (r, g, b, 255))
    pal.putpixel((i, 2), (int(r * 0.62), int(g * 0.62), int(b * 0.62), 255))
    pal.putpixel((i, 3), (min(255, int(r * 1.18 + 12)), min(255, int(g * 1.18 + 12)), min(255, int(b * 1.18 + 12)), 255))
for i, m in enumerate(MATERIALS):
    pal.putpixel((i, 1), m)
for i, m in enumerate(INTERIOR2):
    pal.putpixel((i, 4), m)
for i, m in enumerate(DETAIL5):
    pal.putpixel((i, 5), m)
pal.save(os.path.join(ROOT, "textures", "entity", "palette.png"))

# Item icons are drawn by tools/gen_icons.py.

# ------------------------------------------------------------------ sounds
SR = 44100


def write_ogg(name, data):
    data = np.clip(data, -1.0, 1.0).astype(np.float32)
    sf.write(os.path.join(ROOT, "sounds", name), data, SR, format="OGG", subtype="VORBIS")


# Horn: two notes a major third apart, buzzy odd harmonics, short attack/release.
dur = 0.75
t = np.arange(int(SR * dur)) / SR
horn = np.zeros_like(t)
for f0, amp in ((415.0, 1.0), (523.0, 0.9)):
    for h in (1, 3, 5, 7, 9):
        horn += amp * np.sin(2 * np.pi * f0 * h * t) / h
horn *= 0.30
env = np.minimum(1.0, t / 0.012) * np.minimum(1.0, (dur - t) / 0.09)
write_ogg("car_horn.ogg", horn * env)

# Engine: seamless 1 s loop. 90 Hz fundamental with harmonics, firing-pulse AM and circular-filtered noise.
rng = np.random.default_rng(7)
n = SR
t = np.arange(n) / SR
eng = np.zeros(n)
for k in range(1, 15):
    amp = (1.0 / k) * (1.6 if k in (2, 4) else 1.0)
    eng += amp * np.sin(2 * np.pi * 90.0 * k * t + k * 0.7)
eng *= 0.55 + 0.45 * np.sin(2 * np.pi * 45.0 * t) ** 2          # cylinder pulses (45 whole cycles per second)
noise = rng.standard_normal(n)
spec = np.fft.rfft(noise)
freqs = np.fft.rfftfreq(n, 1 / SR)
spec *= 1.0 / (1.0 + (freqs / 300.0) ** 2)                      # low-pass; circular so it loops cleanly
noise = np.fft.irfft(spec, n)
noise /= np.max(np.abs(noise))
eng = eng / np.max(np.abs(eng)) * 0.55 + noise * 0.12
eng /= np.max(np.abs(eng))
write_ogg("car_engine.ogg", eng * 0.5)

print("assets written to", os.path.abspath(ROOT))
