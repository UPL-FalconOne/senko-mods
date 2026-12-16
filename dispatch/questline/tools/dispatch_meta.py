"""Adds Senko UI: Dispatch's optional "senko" block (giver, difficulty) to every generated quest file.
Theseus ignores the block; Dispatch shows it in the journal. Run after gen.py:
  python3 -I dispatch_meta.py <config dir that holds theseus/quests>
gen.py also calls it at the end."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from spec import MAIN, SIDE, NPCS  # noqa: E402

# NPC sheet names (questline.md) + what they run
GIVER = {"dockmaster": "Dockmaster Hamada · Pier Nine", "broker": "Broker Shiomi · Salt Market",
         "captain": "Captain Kuroda · The Last Watch", "foreman": "Foreman Ishizaki · Deep Survey",
         "archivist": "Archivist Fumi · Sealed Archive", "gardener": "Midori of the Rooftops · Rooftop Gardens",
         "engineer": "Engineer Hikaru · Grid Works"}
ACT_DIFF = {"act1": "easy", "act2": "fair", "act3": "hard", "act4": "deadly"}
RANK_DIFF = {"signed": "trivial", "apprentice": "easy", "journeyman": "fair", "expert": "hard", "master": "deadly"}


def meta():
    out = {}
    for _, _, _, _, quests in MAIN:
        for qid, *_rest in quests:
            tasks = _rest[3]
            m = {"difficulty": ACT_DIFF["act" + qid[1]]}
            talk = [t[1] for t in tasks if t[0] == "talk"]
            if talk: m["giver"] = GIVER[talk[0]]
            out[qid] = m
    for chap, pre, cname, unlock, giver, epic, quests in SIDE:
        for i, (title, icon, tasks, pay) in enumerate(quests):
            if chap == "Hard Contracts": d = "hard" if i == 0 else "deadly"
            else: d = "easy" if pay <= 500 else "fair"
            out[f"{pre}_{i+1}"] = {"giver": GIVER[giver], "difficulty": d}
    return out


def apply(config):
    qdir = os.path.join(config, "theseus", "quests")
    M = meta()
    n = 0
    for folder in sorted(os.listdir(qdir)):
        for f in sorted(os.listdir(os.path.join(qdir, folder))):
            if not f.endswith(".json"): continue
            p = os.path.join(qdir, folder, f); qid = f[:-5]
            m = dict(M.get(qid, {}))
            if not m:
                if folder in ACT_DIFF: m["difficulty"] = ACT_DIFF[folder]
                rank = qid.split("_", 1)[-1]
                if rank in RANK_DIFF: m["difficulty"] = RANK_DIFF[rank]
            if not m: continue
            q = json.load(open(p, encoding="utf-8"))
            q["senko"] = m
            json.dump(q, open(p, "w", encoding="utf-8"), indent=2, ensure_ascii=False); open(p, "a").write("\n")
            n += 1
    print(f"dispatch_meta: tagged {n} quests")


if __name__ == "__main__":
    apply(sys.argv[1])
