#!/usr/bin/env python3
"""Draws Biomod's original 32x32 pixel art. Needs numpy and Pillow; output is committed."""
import zlib
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/biomod/textures"
S = 32
Y, X = np.mgrid[0:S, 0:S] + 0.5


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)], float)


class Art:
    def __init__(self, name, base=None, noise=8):
        self.name = name
        self.rng = np.random.default_rng(zlib.crc32(name.encode()))
        self.px = np.zeros((S, S, 4))
        if base:
            self.px[..., :3] = rgb(base)
            self.px[..., 3] = 255
            self.grain(noise)

    def grain(self, amount):
        coarse = np.kron(self.rng.normal(0, amount, (S // 4, S // 4)), np.ones((4, 4)))
        self.px[..., :3] += (coarse + self.rng.normal(0, amount / 2, (S, S)))[..., None]
        return self

    def paint(self, mask, color, alpha=1.0, opaque=True):
        self.px[mask, :3] = self.px[mask, :3] * (1 - alpha) + rgb(color) * alpha
        if opaque:
            self.px[mask, 3] = 255
        return self

    def blob(self, cx, cy, rx, ry, color, edge=None, alpha=1.0, angle=0):
        a = np.deg2rad(angle)
        dx, dy = X - cx, Y - cy
        u, v = dx * np.cos(a) + dy * np.sin(a), -dx * np.sin(a) + dy * np.cos(a)
        d = np.sqrt((u / rx) ** 2 + (v / ry) ** 2)
        self.paint(d <= 1, color, alpha)
        if edge:
            self.paint((d <= 1) & (d > 1 - 1.3 / min(rx, ry)), edge, alpha)
        self.paint((d < .55) & (u < 0) & (v < 0), "#ffffff", .14, False)
        return self

    def dots(self, n, color, r=1.2, lo=3, hi=29, alpha=1.0):
        for _ in range(n):
            cx, cy = self.rng.uniform(lo, hi, 2)
            self.paint((X - cx) ** 2 + (Y - cy) ** 2 <= r * r, color, alpha)
        return self

    def border(self, outer, inner=None, width=1):
        d = np.minimum(np.minimum(X, S - X), np.minimum(Y, S - Y))
        self.paint(d < width, outer)
        if inner:
            self.paint((d >= width) & (d < width + 1), inner)
        return self

    def save(self, folder):
        path = OUT / folder / f"{self.name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        Image.fromarray(np.clip(self.px, 0, 255).astype("uint8"), "RGBA").save(path, optimize=True)


def wave(freq, amp, phase=0, axis=X):
    return amp * np.sin(axis / S * 2 * np.pi * freq + phase)


# ---------------------------------------------------------------- living cells
def blocks():
    for active, base, rim in ((False, "#7d1420", "#4f0b14"), (True, "#d8232c", "#8f1219")):
        a = Art("red_blood_cell" + ("_active" if active else ""), base, 6)
        d = np.hypot(X - 16, Y - 16)
        a.paint(d < 9, rim, .35).paint(d < 5, rim, .35).paint((d > 11) & (d < 13), "#ffffff", .14)
        a.save("block")
    # Three-lobed nucleus and fine granules.
    for active in (False, True):
        a = Art("neutrophil" + ("_active" if active else ""), "#e9d8e4", 6).dots(46, "#c58fb4", .8)
        for cx, cy in ((10, 11), (17, 18), (23, 11)):
            a.blob(cx, cy, 5.2, 4.6, "#6a3d8f", "#47256b")
        a.paint((abs(Y - 14 - wave(1, 3, 1)) < 1) & (X > 10) & (X < 23), "#6a3d8f").border("#b78aa8").save("block")
    for active in (False, True):
        a = Art("macrophage" + ("_active" if active else ""), "#d9cbe3", 7)
        a.blob(13, 14, 8, 6.5, "#73529c", "#4f3376", angle=25).blob(17, 11, 4, 3, "#d9cbe3")  # kidney shape
        for cx, cy in ((25, 9), (24, 23), (9, 26), (17, 25)):
            a.blob(cx, cy, 2.6, 2.6, "#f3ecf7", "#a58abd")
        a.border("#a088b5")
        if active:  # antigen presented at the surface
            for i in range(3, 30, 5):
                a.paint((abs(X - i) < 1) & (Y < 4), "#4fd06a").paint((abs(Y - i) < 1) & (X > 28), "#4fd06a")
        a.save("block")
    for kind, nucleus, edge, mark in (("helper_t_cell", "#3f6fb5", "#274a80", "#ffd24a"), ("b_cell", "#4d8f86", "#2d5f58", "#f28c3a")):
        a = Art(kind, "#d5e3ee", 6).blob(16, 16, 11.5, 11.5, nucleus, edge).dots(12, edge, 1.4, 9, 23, .6).border("#9fb6c9")
        for i in range(4, 30, 7):
            a.paint((abs(X - i) < 1) & (Y < 3), mark)
        a.save("block")
        a = Art(kind + "_active", "#d5e3ee", 6)
        if kind == "b_cell":  # plasma cell: pushed-aside "clock face" nucleus, cytoplasm full of ER
            for r in (15, 18, 21):
                a.paint(abs(np.hypot(X - 9, Y - 10) - r) < 1, "#6fb3c9")
            a.blob(10, 11, 7, 7, nucleus, edge)
            for t in np.arange(0, 6.28, 1.05):
                a.blob(10 + 4.4 * np.cos(t), 11 + 4.4 * np.sin(t), 1.4, 1.4, edge)
            for cx, cy in ((26, 6), (27, 18), (20, 27), (6, 27)):  # Y-shaped antibodies
                a.paint((abs(X - cx) < 1) & (Y > cy) & (Y < cy + 4), mark)
                a.paint((abs(abs(X - cx) - (cy - Y)) < 1) & (Y <= cy) & (Y > cy - 3), mark)
        else:
            a.blob(16, 16, 11.5, 11.5, nucleus, edge).dots(16, "#ffe9a0", 1.2, 9, 23, .8)
        a.border(mark).save("block")
    Art("platelet", "#dcc7a0", 9).dots(16, "#9a6fa8", 1.3).border("#b2986c").save("block")
    a = Art("endothelial_cell", "#d98a83", 6)
    a.paint(abs((X + wave(1, 2.5, 0, Y)) % 16 - 8) < .8, "#a9544f")
    a.blob(9, 16, 2.6, 6, "#7b3a5e", "#56243f").blob(24, 8, 2.6, 5, "#7b3a5e", "#56243f").blob(24, 26, 2.6, 5, "#7b3a5e", "#56243f").save("block")
    a = Art("enterocyte_side", "#e0a59a", 6)
    for x0 in (0, 16):
        a.paint(abs(X - x0 - .5) < .8, "#a9655c").blob(x0 + 8, 23, 4, 5, "#7c3f6b", "#57284a")
    a.paint(Y < 6, "#f1cabf").paint((Y < 6) & (X.astype(int) % 2 == 0), "#c97f72").dots(8, "#c98b45", 1.2, 9, 17).save("block")
    a = Art("enterocyte_top", "#f1cabf", 5)
    a.paint((X.astype(int) % 3 == 0) & (Y.astype(int) % 3 == 0), "#b86f62").border("#cf9184").save("block")
    for active in (False, True):
        a = Art("gastric_parietal_cell" + ("_active" if active else ""), "#e58f9c", 6).dots(24, "#c25a3e", 1.4)
        a.blob(16, 20, 5.5, 5.5, "#7a3563", "#532144").border("#b35c6b")
        a.paint(abs(X - 16 - wave(2, 2.5, 0, Y)) < (2.4 if active else 1.2), "#e9e26a" if active else "#f6d0d3", 1).paint(Y > 14, "#000000", 0)
        a.save("block")
    a = Art("hepatocyte", "#a85a45", 7).dots(26, "#d08a4a", 1.1).blob(11, 13, 5.5, 5.5, "#6d3560", "#4a2042").blob(22, 21, 5, 5, "#6d3560", "#4a2042")
    a.border("#74382a").save("block")
    for active in (False, True):  # striations move closer together when sarcomeres shorten
        a = Art("muscle_fiber" + ("_active" if active else ""), "#c04a45", 6)
        step = 4 if active else 8
        a.paint(X % step < step * .45, "#8d2b2b").paint(abs(X % step - step * .72) < .6, "#e08a7d")
        a.paint((Y % 8) < 1, "#6f1f22").save("block")
    for active in (False, True):
        a = Art("neuron" + ("_active" if active else ""), "#4a4468" if active else "#3a3a52", 5)
        c = "#ffe45c" if active else "#d9b98a"
        for t in np.arange(.3, 6.3, .9):
            u = (X - 16) * np.cos(t) + (Y - 16) * np.sin(t)
            v = -(X - 16) * np.sin(t) + (Y - 16) * np.cos(t)
            a.paint((u > 0) & (abs(v + np.sin(u / 2.5) * 1.3) < np.maximum(2.4 - u / 10, .8)), c)
        a.blob(16, 16, 6, 6, c, "#f3dcb8" if not active else "#fff7c2").blob(16, 16, 2.8, 2.8, "#7a4f86").save("block")
    a = Art("adipocyte", "#f3dd8e", 4).blob(16, 16, 14, 14, "#f8ebb4", "#dcb95a").blob(28, 27, 3, 2, "#7c5a86").border("#cfae5a").save("block")
    Art("stem_cell", "#cfe6e2", 5).blob(16, 16, 10.5, 10.5, "#6f9fc0", "#467594").blob(19, 13, 3, 3, "#3b5f7d").dots(10, "#e7a85a", 1.1).border("#8fbab4").save("block")
    a = Art("plant_cell", "#a9d98a", 5).blob(17, 16, 8.5, 9.5, "#d4eef0", "#8fc4c9")
    for t in np.arange(0, 6.28, .7):
        a.blob(16 + 11 * np.cos(t), 16 + 11.4 * np.sin(t), 2.8, 1.9, "#3f9a3c", "#25702a", angle=np.degrees(t) + 90)
    a.blob(7, 8, 3, 3, "#7f5a94", "#5a3b6d").border("#5d8a3a", "#86b45a", 2).save("block")
    a = Art("yeast_cell", "#ead9a8", 6).blob(14, 18, 10, 10, "#f2e6c2", "#b99a55").blob(25, 8, 5, 5, "#f2e6c2", "#b99a55").blob(12, 20, 4, 4, "#a8794f").save("block")
    for active in (False, True):
        a = Art("bacterium" + ("_active" if active else ""), "#5fae5a", 7)
        a.paint(abs(Y - 16 - wave(3, 2.2)) < 1, "#c9f0a8").paint(abs(Y - 19 - wave(3, 2.2, 2)) < 1, "#c9f0a8").dots(22, "#3d7f3d", .9)
        if active:
            for i in range(3, 32, 6):
                a.paint((abs(X - i) < 1.2) & (abs(Y - 16) > 2.5), "#ffb13d").paint((abs(X - i) < 2.4) & (abs(abs(Y - 16) - 6) < .9), "#ffb13d")
        a.save("block")
    a = Art("mitochondrion", "#e8904a", 5).border("#a8501f", "#f6c08a", 2)
    for i in range(5, 30, 6):
        a.paint((abs(X - i - wave(1, 1, i, Y)) < 1.2) & ((Y < 22) if (i // 6) % 2 else (Y > 10)), "#a8501f")
    a.save("block")
    a = Art("chloroplast", "#4faa45", 5).border("#2a6e2c", "#8fd07c", 1)
    for cx, cy in ((8, 9), (22, 8), (12, 21), (25, 22)):  # grana
        for k in range(4):
            a.paint((abs(X - cx) < 4) & (abs(Y - (cy - 4 + 2.6 * k)) < .9), "#1f5c24")
    a.save("block")
    Art("lysosome", "#8a9e4a", 6).dots(20, "#d7e07a", 1.5).dots(9, "#4c5a22", 1.8).border("#5d6e2c", "#b9c96a").save("block")

    # ------------------------------------------------------------ structural
    a = Art("phospholipid_membrane")  # heads outside, two tails each, seen edge on
    a.px[..., :3] = rgb("#f2d98a")
    a.px[..., 3] = 120
    for row in (0, 16):
        for x0 in range(0, 32, 4):
            for t in (x0 + 1, x0 + 3):
                a.paint((abs(X - t + wave(2, .5, 0, Y)) < .6) & (Y > row + 3) & (Y < row + 13), "#c99f3e")
            a.paint(np.hypot(X - x0 - 2, Y - row - 2) < 1.9, "#e4673e").paint(np.hypot(X - x0 - 2, Y - row - 14) < 1.9, "#e4673e")
    heads = a.px[..., 1] < 130
    a.px[..., 3] = np.where(heads, 215, np.where(a.px[..., 2] < 90, 130, 55))  # see-through between the tails
    a.save("block")
    a = Art("cytoplasm", "#a8d4d6", 5).dots(18, "#6d9fa8", .8)
    a.paint(abs((X + Y) % 17 - 8) < .5, "#d7eeee", .7).paint(abs((X * .6 - Y) % 19 - 9) < .5, "#7fb3ba", .7).save("block")
    a = Art("nuclear_envelope", "#8a63ad", 5)
    for cx, cy in ((8, 8), (24, 8), (8, 24), (24, 24), (16, 16)):  # pores
        a.blob(cx, cy, 3.4, 3.4, "#c9a9e0").blob(cx, cy, 1.7, 1.7, "#3a2152")
    a.save("block")
    a = Art("chromatin", "#5b2f6e", 5)
    for i in range(5):  # beads on a string
        y0 = 3.5 + i * 6.4
        a.paint(abs(Y - y0 - wave(2, 1.6, i)) < .6, "#e59ad6")
        for x0 in range(2, 32, 6):
            a.blob(x0 + i % 2 * 3, y0 + 1.6 * np.sin((x0 + i % 2 * 3) / S * 4 * np.pi + i), 1.9, 1.9, "#b85fb0", "#8a3d86")
    a.save("block")
    a = Art("rough_er", "#74b7c4", 5)
    for k in range(4):
        line = Y - (4 + 8 * k) - wave(1, 1.8, k)
        a.paint(abs(line) < 1.6, "#3f8496").paint(abs(line) < .5, "#b9e3ea")
        a.paint((abs(abs(line) - 2.4) < .8) & (X.astype(int) % 4 < 2), "#27324f")
    a.save("block")
    a = Art("golgi_apparatus", "#efc27a", 5)
    for k in range(5):
        a.paint(abs(Y - (4 + 5.6 * k) - 3 * np.sin(X / S * np.pi)) < 1.4, "#c67a2e")
    a.dots(9, "#fbe6b4", 1.6).save("block")
    a = Art("cellulose_wall", "#b9cf86", 5)
    a.paint((X + Y) % 6 < 1.4, "#8aa655").paint((X - Y) % 6 < 1.4, "#d5e5ac").save("block")
    a = Art("collagen_matrix", "#ecd9cd", 4)
    for k in range(6):
        a.paint(abs((Y + wave(1, 2.5, k, X)) % 32 - (2.5 + 5.4 * k)) < 1.3, "#d3b3a4").paint((abs((Y + wave(1, 2.5, k, X)) % 32 - (2.5 + 5.4 * k)) < 1.3) & (X % 6 < 1.2), "#b48c7c")
    a.save("block")
    a = Art("bone_matrix", "#e6dcc0", 5)  # osteon: rings around a canal, with osteocyte lacunae
    d = np.hypot(X - 16, Y - 16)
    a.paint(d % 4 < 1, "#c7b88f").paint(d < 3, "#8b3b3b")
    for t in np.arange(0, 6.28, .8):
        a.blob(16 + 9.5 * np.cos(t), 16 + 9.5 * np.sin(t), 1.6, .9, "#6b5a3a", angle=np.degrees(t) + 90)
    a.save("block")
    a = Art("myelin", "#f4ecd4", 4)
    d = np.hypot(X - 16, Y - 16) + np.arctan2(Y - 16, X - 16) * .48
    a.paint(d % 3 < 1, "#cdb98a").paint(np.hypot(X - 16, Y - 16) < 3.4, "#9a7bb5").save("block")
    a = Art("fibrin_clot", "#7c1f22", 7)
    for k in range(7):
        t = a.rng.uniform(0, np.pi)
        a.paint(abs((X - a.rng.uniform(4, 28)) * np.sin(t) - (Y - a.rng.uniform(4, 28)) * np.cos(t)) < .7, "#e8cfa8")
    a.save("block")
    # ------------------------------------------------------------ machines
    for running in (False, True):
        a = Art("bioreactor_side" + ("_on" if running else ""), "#9aa4ad", 4).border("#5b646d", "#c9d1d8")
        glass = (abs(X - 16) < 9) & (abs(Y - 15) < 10)
        a.paint(glass, "#26343a").paint(glass & (Y > 10), "#5fc77d" if running else "#3f7a55")
        if running:
            a.dots(14, "#c9f7d6", 1.1, 9, 23)
        a.paint((abs(X - 16) < .8) & (Y > 4) & (Y < 21), "#d5dce2").paint((abs(X - 16) < 5) & (abs(Y - 20) < 1), "#d5dce2").paint((Y > 27) & (abs(X - 16) < 9) & (X % 4 < 2), "#e9b44c").save("block")
    a = Art("bioreactor_top", "#9aa4ad", 4).border("#5b646d", "#c9d1d8").blob(16, 16, 8, 8, "#6d7780", "#4b545c").blob(16, 16, 3, 3, "#d5dce2")
    a.blob(6, 6, 2, 2, "#c9443f").blob(26, 6, 2, 2, "#4a7fd0").save("block")
    Art("microscope", "#3c434c", 5).paint(Y < 8, "#c9a24a").paint(abs(Y - 20) < 2, "#aeb8c2").save("block")


# ---------------------------------------------------------------- items
def molecule(name, atoms, bonds=()):
    """atoms: (x, y, radius, colour). Colours follow the usual CPK scheme."""
    a = Art(name)
    for i, j in bonds:
        (x0, y0), (x1, y1) = atoms[i][:2], atoms[j][:2]
        n = np.hypot(x1 - x0, y1 - y0)
        u = ((X - x0) * (x1 - x0) + (Y - y0) * (y1 - y0)) / n
        a.paint((u > 0) & (u < n) & (abs((X - x0) * (y1 - y0) - (Y - y0) * (x1 - x0)) / n < 1.1), "#d7d7de")
    for x, y, r, c in atoms:
        a.blob(x, y, r, r, c, "#1c1c24")
    a.save("item")


C, O, N, P, H, CL, NA = "#4a4a52", "#dd3b33", "#3f63d8", "#f08a2a", "#f2f2f2", "#4fc04a", "#a86ad8"


def items():
    ring = [(16 + 8 * np.cos(t), 16 + 8 * np.sin(t)) for t in np.arange(.5, 6.7, np.pi / 3)][:6]
    ring_bonds = [(i, (i + 1) % 6) for i in range(6)]
    molecule("glucose", [(x, y, 3.2, O if i == 5 else C) for i, (x, y) in enumerate(ring)] + [(28, 16, 2.4, O), (4, 26, 2.4, O), (5, 6, 2.4, O)], ring_bonds)
    a = Art("starch")
    for i in range(6):
        a.blob(5 + 4.4 * i, 22 - 9 * np.sin(i * .62), 3.6, 3.6, "#f1ead2", "#a89a6a")
    a.save("item")
    a = Art("cellulose")
    for r in range(3):
        for i in range(5):
            a.blob(5 + 5.5 * i, 8 + 8 * r, 2.9, 2.9, "#b7d38a", "#5f7c35")
    a.save("item")
    molecule("pyruvate", [(7, 20, 4, C), (16, 14, 4, C), (25, 20, 4, C), (16, 6, 3.4, O), (28, 27, 3, O), (29, 12, 3, O)], [(0, 1), (1, 2), (1, 3), (2, 4), (2, 5)])
    molecule("lactate", [(7, 20, 4, C), (16, 14, 4, C), (25, 20, 4, C), (16, 6, 3.4, O), (28, 27, 3, O), (29, 12, 3, O), (13, 5, 1.8, H)], [(0, 1), (1, 2), (1, 3), (2, 4), (2, 5)])
    molecule("ethanol", [(8, 19, 4.4, C), (17, 13, 4.4, C), (25, 19, 4, O), (29, 25, 2.2, H), (4, 26, 2.2, H), (5, 12, 2.2, H)], [(0, 1), (1, 2), (2, 3), (0, 4), (0, 5)])
    molecule("glycerol", [(7, 20, 3.6, C), (16, 15, 3.6, C), (25, 20, 3.6, C), (6, 10, 3, O), (16, 6, 3, O), (26, 10, 3, O)], [(0, 1), (1, 2), (0, 3), (1, 4), (2, 5)])
    molecule("amino_acid", [(6, 13, 4, N), (15, 18, 4, C), (24, 13, 4, C), (15, 27, 3.4, C), (25, 5, 3, O), (30, 19, 2.8, O)], [(0, 1), (1, 2), (1, 3), (2, 4), (2, 5)])
    molecule("ammonia", [(16, 13, 6, N), (7, 21, 3.4, H), (16, 25, 3.4, H), (25, 21, 3.4, H)], [(0, 1), (0, 2), (0, 3)])
    molecule("urea", [(16, 17, 4.4, C), (16, 7, 4, O), (7, 24, 4, N), (25, 24, 4, N)], [(0, 1), (0, 2), (0, 3)])
    molecule("carbon_dioxide", [(16, 16, 5, C), (6, 16, 4.6, O), (26, 16, 4.6, O)], [(0, 1), (0, 2)])
    molecule("hydrochloric_acid", [(19, 17, 7.5, CL), (8, 11, 3.6, H)], [(0, 1)])
    molecule("phosphate", [(16, 16, 5, P), (16, 6, 3.6, O), (7, 22, 3.6, O), (25, 22, 3.6, O), (22, 12, 3, O)], [(0, 1), (0, 2), (0, 3), (0, 4)])
    a = Art("salt")
    for i in range(3):
        for j in range(3):
            a.blob(8 + 8 * i, 8 + 8 * j, 3.8, 3.8, CL if (i + j) % 2 else NA, "#1c1c24")
    a.save("item")
    for name, heads in (("fatty_acid", 1), ("triglyceride", 3), ("phospholipid", 2)):
        a = Art(name)
        xs = {1: (16,), 2: (12, 20), 3: (8, 16, 24)}[heads]
        for x in xs:
            a.paint((abs(X - x - 1.3 * np.sign(np.sin(Y * 1.1))) < 1.2) & (Y > 9) & (Y < 30), "#d9b03c")
        if name == "phospholipid":
            a.blob(16, 6, 6, 5, "#e4673e", "#8f3315")
        elif name == "triglyceride":
            a.paint((abs(Y - 7) < 2.4) & (X > 5) & (X < 27), C)
        else:
            a.blob(16, 6, 3.6, 3.6, O, "#1c1c24")
        a.save("item")
    a = Art("protein")
    for k, t in enumerate(np.linspace(0, 1, 13)):  # folded chain of residues
        a.blob(5 + 22 * t, 16 + 8 * np.sin(t * 13), 3, 3, ("#d86a9a", "#5aa0d8", "#e8b54a", "#6cc07a")[k % 4], "#2a2430")
    a.save("item")
    a = Art("nucleotide")
    a.blob(6, 9, 4, 4, P, "#1c1c24").blob(15, 15, 4.6, 4.6, "#e8b54a", "#1c1c24").paint((abs(X - 24) < 5) & (abs(Y - 22) < 5), "#4f9ad8").save("item")
    for name, metal in (("protoporphyrin", None), ("heme", "#ff7a2a")):
        a = Art(name)
        a.paint(abs(np.hypot(X - 16, Y - 16) - 9) < 1.6, "#8f2436")
        for t in range(4):
            cx, cy = 16 + 9 * np.cos(t * np.pi / 2 + .78), 16 + 9 * np.sin(t * np.pi / 2 + .78)
            a.blob(cx, cy, 4.4, 4.4, "#c23a50", "#6b1424").blob(16 + 5 * np.cos(t * np.pi / 2 + .78), 16 + 5 * np.sin(t * np.pi / 2 + .78), 1.9, 1.9, N)
        if metal:
            a.blob(16, 16, 3, 3, metal, "#8a3508")
        a.save("item")
    a = Art("hemoglobin")
    for (x, y), c in zip(((10, 10), (22, 10), (10, 22), (22, 22)), ("#c8313c", "#a01f4a", "#a01f4a", "#c8313c")):
        a.blob(x, y, 7, 7, c, "#55101c").blob(x, y, 2.2, 2.2, "#ff9a4a", "#7a2a10")
    a.save("item")
    Art("growth_factor").blob(16, 16, 9, 7, "#7ad0b0", "#2f7a62", angle=30).paint((abs(X - Y) < 1.2) & (abs(X - 16) < 6), "#ffe45c").save("item")
    for name, liquid in (("amylase", "#e8d27a"), ("lipase", "#f0a83a"), ("trypsin", "#7ab0e8"), ("pepsin", "#c8d84a"), ("cellulase", "#7ac05a"),
                         ("collagenase", "#d8a8c8"), ("nuclease", "#b06ad8"), ("lysozyme", "#7ae0d0"), ("acid_applicator", "#f05a4a")):
        a = Art(name)  # dropper bottle
        a.paint((abs(X - 16) < 8) & (Y > 12) & (Y < 30), "#dfe9ee").paint((abs(X - 16) < 6.6) & (Y > 17) & (Y < 28.6), liquid)
        a.paint((abs(X - 16) < 4) & (Y > 8) & (Y <= 12), "#4a525a").paint((abs(X - 16) < 2.4) & (Y > 1) & (Y <= 8), "#b84a4a")
        a.paint((abs(X - 11.5) < .8) & (Y > 14) & (Y < 27), "#ffffff").save("item")
    a = Art("micropipette")
    u, v = (X + (32 - Y)) / 2, (X - (32 - Y)) / 2
    a.paint((abs(v) < 3) & (u > 18) & (u < 30), "#4a7fd0").paint((abs(v) < 1.8) & (u > 9) & (u <= 18), "#dfe9ee").paint((abs(v) < .9) & (u > 2) & (u <= 9), "#a8c4d0").save("item")
    a = Art("metabolic_probe").paint((abs(X - 16) < 9) & (Y > 3) & (Y < 25), "#4a525a").paint((abs(X - 16) < 7) & (Y > 5) & (Y < 15), "#1f3a2c")
    a.paint((abs(Y - 10 - wave(3, 3)) < .9) & (abs(X - 16) < 7), "#6bff8a").paint((abs(X - 16) < 1) & (Y >= 25), "#d5dce2").blob(12, 20, 1.6, 1.6, "#d8443f").blob(20, 20, 1.6, 1.6, "#e9b44c").save("item")
    for name, c in (("blood_plasma", "#e8c85a"), ("gastric_juice", "#b6c94a"), ("cytosol", "#8fd6dc")):
        a = Art(name + "_bucket")
        w = 9 - (Y - 10) * .16
        a.paint((abs(X - 16) < w) & (Y > 10) & (Y < 29), "#b8bfc6").paint((abs(X - 16) < w) & (abs(X - 16) > w - 1.4) & (Y > 10) & (Y < 29), "#5f676e")
        a.blob(16, 11, 9.4, 3.6, c, "#5f676e").paint((abs(np.hypot(X - 16, Y - 11) - 9.4) < .8) & (Y < 10), "#8a9299").save("item")


if __name__ == "__main__":
    blocks()
    items()
    print(len(list(OUT.rglob("*.png"))), "textures")
