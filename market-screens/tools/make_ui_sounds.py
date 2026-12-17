"""Placeholder Senko UI sounds (Dec 17): short synth tones, written as mono .ogg for Minecraft.
Run from market-screens/: python3 tools/make_ui_sounds.py   (needs numpy + ffmpeg)
Swap these for designed sounds later; keep the file names."""
import numpy as np, subprocess, os, wave
SR = 44100
OUT = "src/main/resources/assets/senkouimarket/sounds/ui"
os.makedirs(OUT, exist_ok=True)

def tone(f0, f1, dur, shape, vol, attack=0.004):
    n = int(SR * dur); t = np.arange(n) / SR
    f = f0 * (f1 / f0) ** (t / dur)                 # exponential sweep
    ph = 2 * np.pi * np.cumsum(f) / SR
    w = {"sine": np.sin(ph), "tri": 2 / np.pi * np.arcsin(np.sin(ph)),
         "square": np.sign(np.sin(ph)) * 0.6, "saw": 2 * ((ph / (2 * np.pi)) % 1) - 1}[shape]
    env = np.minimum(1, t / attack) * np.exp(-t / (dur / 4))
    return w * env * vol

SOUNDS = {
    "open":    lambda: tone(220, 660, .28, "sine", .5) + tone(440, 1320, .28, "sine", .18),
    "hover":   lambda: tone(2200, 2000, .03, "tri", .22),
    "confirm": lambda: np.concatenate([tone(880, 880, .05, "tri", .4), tone(1320, 1320, .09, "tri", .4)]),
    "coin":    lambda: np.concatenate([tone(1200, 1200, .05, "tri", .35), tone(1800, 1800, .12, "tri", .35)]),
    "error":   lambda: tone(200, 110, .2, "saw", .25),
    "close":   lambda: tone(660, 220, .16, "sine", .4),
}
for name, fn in SOUNDS.items():
    a = np.clip(fn(), -1, 1)
    pcm = (a * 32767).astype(np.int16).tobytes()
    tmp = f"/tmp/{name}.wav"
    with wave.open(tmp, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(pcm)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp, "-c:a", "libvorbis", "-q:a", "4", f"{OUT}/{name}.ogg"], check=True)
print("ok")
