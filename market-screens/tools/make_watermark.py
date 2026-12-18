"""Kanji watermark textures for the Market home (Dec 17): 市 in IBM Plex Sans JP SemiBold, Ghost cyan at 2.5%.
Baked in the colour so it blits as is. _1 = 360 px (1x screens), _2 = 720 px (4K).
Run from market-screens/: python3 tools/make_watermark.py <path to a Plex Sans JP 600 ttf with 市>"""
import sys
from PIL import Image, ImageDraw, ImageFont
for k in (1, 2):
    s = 360 * k
    f = ImageFont.truetype(sys.argv[1], s)
    im = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    m = Image.new("L", (s, s), 0)
    ImageDraw.Draw(m).text((s // 2, s // 2), "\u5e02", font=f, fill=255, anchor="mm")
    a = m.point(lambda v: round(v * 0.025))
    im.paste((0, 217, 242, 255), (0, 0), m)
    im.putalpha(a)
    im.save(f"src/main/resources/assets/senkouimarket/textures/gui/watermark_ichi_{k}.png")
print("ok")
# sheen_spot.png (parallax light): 512x512 white-cyan radial, peak alpha 14, made by the snippet in the Dec 17 commit.
