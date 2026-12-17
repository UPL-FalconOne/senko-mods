"""Writes the pixel-exact font definitions the Market home draws with (Dec 17).

Each face/size comes in oversample 1, 2 and 3: drawn at 1x, 2x or 3x screen pixels,
one font texel always lands on one screen pixel, so text is never resampled.
"skip" carries the marker U+E5E0: TrueTypeLightHintMixin gives these fonts light hinting (like the browser).
Run from market-screens/:  python3 tools/make_px_fonts.py
"""
import json, os

OUT = "src/main/resources/assets/senkouimarket/font/px"
FACES = {
    "kode": "senkouimarket:kodemono.ttf",
    "tekm": "senkouimarket:tektur_medium.ttf",
    "tekb": "senkouimarket:tektur_bold.ttf",
    "ryo": "senkouimarket:plexjp_ryo_sb.ttf",
}
# id -> (face, size). The 両 face is the fallback for every size, so the currency symbol always renders.
FONTS = {
    "k14": ("kode", 14), "k15": ("kode", 15), "k17": ("kode", 17),
    "t13": ("tekm", 13), "t16": ("tekm", 16), "t38": ("tekb", 38),
    "r32": ("ryo", 32),
}

os.makedirs(OUT, exist_ok=True)
for name, (face, size) in FONTS.items():
    for k in (1, 2, 3):
        providers = [{"type": "ttf", "file": FACES[face], "size": size, "oversample": k, "shift": [0, 0], "skip": "\uE5E0"}]
        if face != "ryo":
            providers.append({"type": "ttf", "file": FACES["ryo"], "size": size, "oversample": k, "shift": [0, 0], "skip": "\uE5E0"})
        else:
            providers.append({"type": "ttf", "file": FACES["kode"], "size": size, "oversample": k, "shift": [0, 0], "skip": "\uE5E0"})
        providers.append({"type": "reference", "id": "minecraft:include/unifont"})
        with open(f"{OUT}/{name}_{k}.json", "w") as f:
            json.dump({"providers": providers}, f, indent=2)
print("ok")
