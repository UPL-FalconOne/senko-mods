# Zips ../datapack into Senko_Paths-<VERSION>.zip (pack.mcmeta and data/ at the zip root).
# Usage: python3 pack.py [outdir]   (default: current folder)
import os, sys, zipfile
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.join(HERE, '..')
ver = open(os.path.join(ROOT, 'VERSION'), encoding='utf-8').read().strip()
src = os.path.join(ROOT, 'datapack'); out = os.path.join(sys.argv[1] if len(sys.argv) > 1 else '.', f'Senko_Paths-{ver}.zip')
with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as z:
    for root, _, files in os.walk(src):
        for f in files:
            p = os.path.join(root, f); z.write(p, os.path.relpath(p, src))
print(out)
