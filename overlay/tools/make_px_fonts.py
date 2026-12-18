"""Pixel-exact HUD fonts (Overlay 2.2.0-a.2, Dec 18), same idea as market-screens/tools/make_px_fonts.py.

The HUD is laid out in design px; on screen one design px is G/3 real pixels (G = GUI scale), so a design size S
is drawn at S*G/3 px: always a whole number of thirds. Every font here is one face at one such size, oversample 1,
drawn with 1 font unit = 1 screen pixel, so glyphs are rasterized at their real size and never resampled.
"skip" carries U+E5E0: TrueTypeLightHintMixin gives these fonts light hinting (like the browser mockup).
File names: font/px/<face>_<size in thirds>.json. PxFont.java falls back to the nearest size (scaled) if one is missing.
Run from overlay/:  python3 tools/make_px_fonts.py
"""
import json, os, glob

OUT = "src/main/resources/assets/senkoui/font/px"
FACES = {"kode": "senkoui:kodemono.ttf", "tekm": "senkoui:tektur_medium.ttf", "tekb": "senkoui:tektur_bold.ttf"}
RYO = "senkoui:plexjp_ryo_sb.ttf"
# design sizes used by the HUD (keep in step with the Draw.text calls)
SIZES = {
    "kode": list(range(9, 23)) + [24, 26, 30],
    "tekm": list(range(12, 23)) + [24, 26],
    "tekb": list(range(12, 23)) + [24, 26, 28, 30, 34, 40, 51, 104],
}
os.makedirs(OUT, exist_ok=True)
for f in glob.glob(OUT + "/*.json"): os.remove(f)
n = 0
for face, sizes in SIZES.items():
    thirds = sorted({s * G for s in sizes for G in range(1, 7)})
    for t in thirds:
        em = t / 3
        if em < 4 or em > 120: continue
        prov = [{"type": "ttf", "file": FACES[face], "size": round(em, 4), "oversample": 1, "shift": [0, 0], "skip": "\uE5E0"},
                {"type": "ttf", "file": RYO, "size": round(em, 4), "oversample": 1, "shift": [0, 0], "skip": "\uE5E0"},
                {"type": "reference", "id": "minecraft:include/unifont"}]
        with open(f"{OUT}/{face}_{t}.json", "w") as fh:
            json.dump({"providers": prov}, fh, indent=1)
        n += 1
print(n, "fonts")
