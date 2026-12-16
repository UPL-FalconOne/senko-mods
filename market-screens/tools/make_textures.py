"""Bakes the static parts of the Senko market skin into PNGs (run once at build time, never in game).

Textures are 640x480 px = 320x240 GUI units at 2 px per unit (GUI scale 2, Talon's setting).
Y positions of the dashed rules match the constants in HubSkin.java and ShopListSkin.java (GUI units).
"""
import math, os, sys
from PIL import Image, ImageDraw, ImageFilter

S = 2                       # px per GUI unit
W, H = 320 * S, 240 * S
CUT = 4 * S                 # cut corner size (top-right, bottom-left)
CYAN = (60, 235, 245)       # frame line colours from Senko UI's 'senko2' panel style
PINK = (255, 60, 170)
RULE = (46, 230, 230, 90)   # dashed rule, rgba(46,230,230,0.35)

OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/senkouimarket/textures/gui')

def chamfer_mask():
    m = Image.new('L', (W, H), 0)
    ImageDraw.Draw(m).polygon([(0, 0), (W - CUT, 0), (W, CUT), (W, H), (CUT, H), (0, H - CUT)], fill=255)
    return m

def background(rules):
    img = Image.new('RGBA', (W, H))
    # The glass itself is drawn live (Glass.java, the family frosted glass); the texture holds only the dashed rules.
    layer = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for y in rules:                      # dashed 1 px rules, 4 px dash / 3 px gap (blended onto the glass)
        yy = y * S
        for x in range(7 * S, W - 7 * S, 7):
            d.line([(x, yy), (min(x + 3, W - 7 * S), yy)], fill=RULE)
    img = Image.alpha_composite(img, layer)
    img.putalpha(Image.composite(img.getchannel('A'), Image.new('L', (W, H), 0), chamfer_mask()))
    return img

def overlay():
    img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # scanlines dropped with the glass rollout (Talon, Dec 14): the overlay is empty and no longer drawn
    img.putalpha(Image.composite(img.getchannel('A'), Image.new('L', (W, H), 0), chamfer_mask()))
    # frame lines + glow are drawn at run time (Edges.java, ported from Senko UI)
    return img

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    background([18, 61, 213]).save(os.path.join(OUT, 'hub_bg.png'), optimize=True)
    background([18, 172, 213]).save(os.path.join(OUT, 'list_bg.png'), optimize=True)
    background([18, 213]).save(os.path.join(OUT, 'plain_bg.png'), optimize=True)
    background([18]).save(os.path.join(OUT, 'blank_bg.png'), optimize=True)
    background([18, 213]).save(os.path.join(OUT, 'sell_bg.png'), optimize=True)
    print('wrote', OUT)
