import json, os, sys, shutil, re
sys.path.insert(0, os.path.dirname(__file__))
from spec import *
OUT = sys.argv[1]; DUET = sys.argv[2]; CMDS = sys.argv[3]
Q = os.path.join(OUT, "config/theseus/quests"); DP = os.path.join(OUT, "dp")
shutil.rmtree(OUT, ignore_errors=True)
shutil.copytree(os.path.join(DUET, "config"), os.path.join(OUT, "config"))
shutil.copytree(os.path.join(DUET, "dp"), DP)
F = os.path.join(DP, "data/senko_quests/function"); A = os.path.join(DP, "data/senko_quests/advancement")
def w(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True); open(path, "w", encoding="utf-8", newline="\n").write(text)
def wj(path, obj): w(path, json.dumps(obj, indent=2, ensure_ascii=False) + "\n")
def nice(i): return i.split(":")[-1].replace("_", " ")
MASS = {"wheat","glass","lapis lazuli","gunpowder","rotten flesh","obsidian","glowstone","bone meal","cod","salmon","deepslate","stone bricks","logs","firework rocket"}
def plural(name, n):
    SP = {"baked potato": "baked potatoes", "bookshelf": "bookshelves", "magma cream": "magma cream", "totem of undying": "totems of undying", "ender eye": "eyes of ender"}
    if n != 1 and name in SP: return SP[name]
    if n == 1 or name in MASS or name.endswith("s"): return name
    return name[:-1] + "ies" if name.endswith("y") and not name.endswith("ey") else name + "s"
def item(i): return i if ":" in i else "minecraft:" + i
groups = []; gset = {}
def group(name, icon):
    if name not in groups: groups.append(name); gset[name] = {"icon": icon, "iconEnabled": True, "background": "", "backgroundOpacity": 100}
def task(t):
    k = t[0]
    if k in ("hold", "turnin"):
        it = t[1]; ic = "minecraft:oak_log" if it.startswith("#") else it
        return {"type": "theseus:item", "title": ("Hand in " if k == "turnin" else "Have ") + f"{t[2]} {plural(nice(it).replace('#',''), t[2])}", "item": it, "amount": t[2],
                "collection": "consume" if k == "turnin" else "automatic", "icon": {"type": "theseus:item", "item": ic}}
    if k == "kill":
        pl = {"enderman": "endermen", "drowned": "drowned", "wither": "the Wither", "warden": "the Warden", "elder_guardian": "elder guardians"}
        b = t[1].split(":")[-1]; name = pl.get(b, nice(t[1]) + "s")
        return {"type": "theseus:kill_entity", "title": ("Kill " + name) if t[2] == 1 else f"Kill {t[2]} {name}", "entity": t[1], "amount": t[2]}
    if k == "find": return {"type": "theseus:structure", "title": "Find a " + nice(t[1]).replace("#", ""), "structures": t[1]}
    if k == "adv": return {"type": "theseus:advancement", "title": t[2] if len(t) > 2 else "Advancement: " + nice(t[1]), "advancement": t[1]}
    if k == "stat":
        n = t[2]; lbl = {"minecraft:traded_with_villager": f"Trade {n} times", "minecraft:fish_caught": f"Catch {n} fish",
          "minecraft:boat_one_cm": f"Travel {n//100000} km by boat", "minecraft:horse_one_cm": f"Ride {n//100000} km on a horse",
          "minecraft:animals_bred": f"Breed {n} animals"}[t[1]]
        return {"type": "theseus:stat", "title": lbl, "stat": t[1], "target": n}
    if k == "dim": return {"type": "theseus:changed_dimension", "title": "Enter " + nice(t[1]).replace("the ", "the "), "to": t[1]}
    if k == "below": return {"type": "theseus:location", "title": f"Reach Y {t[1]} or lower", "predicate": {"dimension": "minecraft:overworld", "position": {"y": {"max": t[1]}}}}
    if k == "talk": return {"type": "theseus:advancement", "title": "Talk to " + NPCS[t[1]][1], "advancement": f"senko_quests:talk/{t[2]}"}
    raise ValueError(t)
TALKS = []
def quest(qid, grp, folder, title, icon, desc, tasks, deps, pay, items, pos, bg, extra_fn=None, auto=False):
    tk = {}
    tasks = [(t[0], t[1], qid) if t[0] == "talk" else t for t in tasks]
    for t in tasks:
        if t[0] == "talk": TALKS.append((qid, t[1]))
        key = t[0] + ("_" + re.sub(r"[^a-z0-9]+", "_", str(t[1]).split(":")[-1]) if len(t) > 1 else "")
        tk[key] = task(t)
    rw = {}
    lines = []
    if pay: lines.append(f"scoreboard players add @s senko.q.owed {pay}")
    if extra_fn: lines += extra_fn
    if lines:
        rw["pay"] = {"type": "theseus:command", "title": (f"{pay:,} Ryō" if pay else "Reward"), "command": f"function senko_quests:reward/{qid}"}
        w(f"{F}/reward/{qid}.mcfunction", "\n".join(lines) + "\n")
    for i, (it, n) in enumerate(items):
        rw[f"item{i}"] = {"type": "theseus:item", "title": f"{n} {plural(nice(it), n)}", "item": {"id": it, "count": n}}
    talk = any(t[0] == "talk" for t in tasks)
    if talk: desc = desc + ["Starts with a quest giver."]
    q = {"display": {"icon": {"type": "theseus:item", "item": icon}, "icon_background": f"theseus:textures/gui/quest_backgrounds/{bg}.png",
         "title": title, "description": desc, "groups": {grp: {"position": list(pos)}}},
         "dependencies": deps, "tasks": tk, "rewards": rw,
         "settings": {"individual_progress": True, "showDependencyArrow": True, "unlockNotification": talk, "autoClaimRewards": auto}}
    wj(f"{Q}/{folder}/{qid}.json", q)
# epic give lines
cmd = open(CMDS, encoding="utf-8").read().splitlines()
EPIC = {}
for k, name in EPIC_LINES.items():
    i = cmd.index("# " + name); g = cmd[i + 1]; assert g.startswith("give UPL_FalconOne ") and 'text:"Epic"' in g, name
    EPIC[k] = "give @s " + g[len("give UPL_FalconOne "):]
# main acts
for gname, gicon, prev, bg, quests in MAIN:
    group(gname, gicon); folder = "act" + gname.split(":")[0].split()[-1]
    for i, (qid, title, icon, desc, tasks, pay, items) in enumerate(quests):
        extra = [EPIC[FINALE_EPIC]] if qid == "a4_restore_the_grid" else None
        quest(qid, gname, folder, title, icon, desc, tasks, [prev], pay, items, ((i % 6) * 70, (i // 6) * 70), bg, extra)
        prev = qid
# side chains
for row_by in ({}, ):
    pass
rows = {}
for chap, pre, cname, unlock, giver, epic, quests in SIDE:
    group(chap, "minecraft:map" if chap == "Side Jobs" else "minecraft:netherite_sword")
    r = rows.get(chap, 0); rows[chap] = r + 1
    prev = unlock; folder = "side" if chap == "Side Jobs" else "hard"
    for i, (title, icon, tasks, pay) in enumerate(quests):
        qid = f"{pre}_{i+1}"
        t = ([("talk", giver)] if i == 0 else []) + tasks
        last = i == len(quests) - 1
        desc = [f"{cname}, part {i+1} of {len(quests)}."] + (["Final reward: " + EPIC_LINES[epic] + " (Epic)."] if last and epic else [])
        quest(qid, chap, folder, title, icon, desc, t, [prev], pay, [], (i * 70, r * 60), "pentagons" if folder == "side" else "diamonds",
              [EPIC[epic]] if last and epic else None)
        prev = qid
# guilds (new 4)
RANKS = [("apprentice", 10, 500, "Apprentice"), ("journeyman", 30, 2500, "Journeyman"), ("expert", 51, 2500, "Expert"), ("master", 65, 10000, "Master")]
gate_advs = []  # (adv id, tag)
for pid, key, gname, cat, gicon, turnins in GUILDS:
    group(gname, gicon); P = gname.split()[0]
    sid = f"{key}_signed"
    wj(f"{A}/signed/{cat}.json", {"criteria": {"check": {"trigger": "minecraft:location", "conditions": {"player": {"type": "minecraft:entity_scores", "entity": "this", "scores": {"senko.path": {"min": pid, "max": pid}}}}}}, "sends_telemetry_event": False})
    gate_advs.append((f"senko_quests:signed/{cat}", f"senko.q.{key}0"))
    quest(sid, gname, cat, f"{P} Badge", gicon, [f"You signed on with {P}. The guild ranks you by your path level.", f"Ticks off on its own if {P} is your path."],
          [("adv", f"senko_quests:signed/{cat}", f"Be on the {P} path")], ["a1_registrar"], 0, [], (0, 0), "hexagons", [f"tag @s add senko.q.{key}0"], auto=True)
    prev = sid
    for i, ((rk, lvl, pay, rname), (it, n)) in enumerate(zip(RANKS, turnins)):
        qid = f"{key}_{rk}"
        wj(f"{A}/{cat}/{rk}.json", {"criteria": {"check": {"trigger": "minecraft:location", "conditions": {"player": {"type": "minecraft:entity_scores", "entity": "this", "scores": {"senko.path": {"min": pid, "max": pid}, "senko.q.lvl": {"min": lvl}}}}}}, "sends_telemetry_event": False})
        gate_advs.append((f"senko_quests:{cat}/{rk}", f"senko.q.{key}{i+1}"))
        it = item(it) if not it.startswith("#") else it
        quest(qid, gname, cat, f"{P} {rname}", it if not it.startswith("#") else "minecraft:oak_log", [f"Reach {P} level {lvl}, then hand the guild {n} {plural(nice(it).replace('#',''), n)}.", "The items are taken when you submit them."],
              [("adv", f"senko_quests:{cat}/{rk}", f"Reach {P} level {lvl}"), ("turnin", it, n)], [prev], pay, [], ((i + 1) * 70, 0), "hexagons", [f"tag @s add senko.q.{key}{i+1}"])
        prev = qid
# deepcore: convert old advancements to shared level score, rewrite old rewards
for rk, lvl, pay, _ in RANKS:
    wj(f"{A}/deepcore/{rk}.json", {"criteria": {"check": {"trigger": "minecraft:location", "conditions": {"player": {"type": "minecraft:entity_scores", "entity": "this", "scores": {"senko.path": {"min": 1, "max": 1}, "senko.q.lvl": {"min": lvl}}}}}}, "sends_telemetry_event": False})
for f, lines in {"a1_registrar": ["tag @s add senko.q.a1", "scoreboard players add @s senko.q.owed 100"], "dc_signed": ["tag @s add senko.q.dc0"],
                 "dc_apprentice": ["tag @s add senko.q.dc1", "scoreboard players add @s senko.q.owed 500"], "dc_journeyman": ["tag @s add senko.q.dc2", "scoreboard players add @s senko.q.owed 2500"],
                 "dc_expert": ["tag @s add senko.q.dc3", "scoreboard players add @s senko.q.owed 2500"], "dc_master": ["tag @s add senko.q.dc4", "scoreboard players add @s senko.q.owed 10000"]}.items():
    w(f"{F}/reward/{f}.mcfunction", "\n".join(lines) + "\n")
gate_advs = [("senko_quests:signed/any", "senko.q.a1"), ("senko_quests:signed/deepcore", "senko.q.dc0")] + [(f"senko_quests:deepcore/{r[0]}", f"senko.q.dc{i+1}") for i, r in enumerate(RANKS)] + gate_advs
# talk advancements + handlers: one per quest, so a giver only starts the quest you picked
os.makedirs(f"{A}/talk", exist_ok=True); os.makedirs(f"{F}/talk", exist_ok=True)
for f in os.listdir(f"{A}/talk"): os.remove(f"{A}/talk/{f}")
for f in os.listdir(f"{F}/talk"): os.remove(f"{F}/talk/{f}")
TALK_N = {}; seen = {}
for qid, npc in TALKS:
    n0 = NPCS[npc][0]; seen[npc] = seen.get(npc, 0) + 1
    TALK_N[qid] = n0 * 10 + seen[npc]
    wj(f"{A}/talk/{qid}.json", {"criteria": {"talked": {"trigger": "minecraft:impossible"}}, "sends_telemetry_event": False})
    w(f"{F}/talk/{qid}.mcfunction", f"advancement revoke @s only senko_quests:talk/{qid}\nadvancement grant @s only senko_quests:talk/{qid}\nscoreboard players reset @s senko.talk\n")
json.dump(TALK_N, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "talk_numbers.json"), "w"), indent=1)
# pay
for f in os.listdir(f"{F}/pay"): os.remove(f"{F}/pay/{f}")
DEN = [10000, 5000, 2500, 1000, 500, 250, 100, 50]
pay = []
for d in DEN:
    w(f"{F}/pay/{d}.mcfunction", f"eco addmoney @a[scores={{senko.q.owed={d}..}}] {d}\nscoreboard players remove @a[scores={{senko.q.owed={d}..}}] senko.q.owed {d}\n")
    pay.append(f"execute if entity @a[scores={{senko.q.owed={d}..}}] run function senko_quests:pay/{d}")
w(f"{F}/load.mcfunction", "# Senko_Quests: objectives used by the quest bridge\nscoreboard objectives add senko.q.lvl dummy\nscoreboard objectives add senko.q.owed dummy\nscoreboard objectives add senko.q.clock dummy\nscoreboard objectives add senko.talk dummy\n")
w(f"{F}/tick.mcfunction", "# NPC talk checks run every tick; the rest every 40 ticks (2 seconds)\n" + "\n".join(f"execute as @a[scores={{senko.talk={n}}}] run function senko_quests:talk/{q}" for q, n in TALK_N.items()) +
  "\nscoreboard players add #clock senko.q.clock 1\nexecute if score #clock senko.q.clock matches 40.. run function senko_quests:slow\n")
cats = {1: "miner", 2: "ronin", 3: "tidewalker", 4: "greenline", 5: "reclamation"}
slow = ["scoreboard players set #clock senko.q.clock 0", "# Copy each player's path level into senko.q.lvl"]
slow += [f"execute as @a[scores={{senko.path={p}}}] store result score @s senko.q.lvl run puffish_skills level get @s puffish_skills:{c}" for p, c in cats.items()]
slow += ["# Re-arm the hidden checks until the matching quest has paid out,", "# so Theseus still sees them if they were earned before the quest unlocked"]
slow += [f"advancement revoke @a[tag=!{tag},advancements={{{adv}=true}}] only {adv}" for adv, tag in gate_advs]
slow += ["# Ryō payouts run as the server so non-op players get paid (largest first; big rewards pay over a few cycles)"] + pay
w(f"{F}/slow.mcfunction", "\n".join(slow) + "\n")
for old in ["senko.q.dc"]: pass
groups_order = ["Arrival in Senkō Bay", "Act 2: Salt and Steel", "Act 3: Ghosts of the Old Net", "Act 4: Lights Out", "Deepcore Guild"] + [g[2] for g in GUILDS] + ["Side Jobs", "Hard Contracts"]
old = json.load(open(f"{OUT}/config/theseus/group_settings.json", encoding="utf-8")); old.update(gset)
w(f"{OUT}/config/theseus/groups.txt", "\n".join(groups_order) + "\n")
wj(f"{OUT}/config/theseus/group_settings.json", {g: old[g] for g in groups_order})
print("quests:", sum(len(fs) for _, _, fs in os.walk(Q)), "functions:", sum(len(fs) for _, _, fs in os.walk(F)), "advancements:", sum(len(fs) for _, _, fs in os.walk(A)))
# Senko UI: Dispatch metadata (giver, difficulty) on every quest
import subprocess as _sp
_sp.run([sys.executable, "-I", os.path.join(os.path.dirname(os.path.abspath(__file__)), "dispatch_meta.py"), f"{OUT}/config"], check=True)
