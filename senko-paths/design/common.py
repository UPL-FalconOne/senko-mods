# Shared bits for Senkō Paths trees: XP curve (same as Deepcore) and source helpers.
CURVE = {"type":"expression","data":{"expression":
    "(129 + 11.5 * (level + 1) ^ 1.15) * (1 + clamp(level - 59, 0, 1)) + 620 * max(1 - level, 0)"}}
def test(data): return {"type":"puffish_skills:test","data":data}
def op(t): return {"type":t}
def var(*ops): return {"operations":list(ops)}
def category(title, division, lore, icon, bg):
    return {"title":title,
            "description":[{"text":division,"color":"aqua"},{"text":"\n\n"},{"text":lore,"color":"gray","italic":True}],
            "icon":{"type":"item","data":{"item":"minecraft:"+icon}}, "background":bg,
            "unlocked_by_default":False, "starting_points":1, "exclusive_root":False}
# Hostile kill XP: zombie/skeleton/creeper 25, enderman 35, blaze 40, elder guardian 70, warden 265, wither 300, capped 500.
# Passive mobs (drop under 5 XP) and players give nothing. Per-chunk limit stops mob-farm grinding.
def kill_source(extra_vars=None, cond="", chunk_limit=10):
    v = {"dropped": var(op("get_dropped_experience")),
         "hp": var(op("get_killed_living_entity"), op("get_max_health")),
         "player": var(op("get_killed_living_entity"), op("as_entity"), test({"entity_type":"minecraft:player"}))}
    if extra_vars: v.update(extra_vars)
    return {"type":"puffish_skills:kill_entity","data":{"variables":v,
            "experience":[{"condition":"dropped >= 5 & !player"+cond,"expression":"min(dropped * 3 + hp / 2, 500)"}],
            "anti_farming":{"limit_per_chunk":chunk_limit,"reset_after_seconds":300}}}
def stat_source(stat, per_xp_cm):
    return {"type":"puffish_skills:increase_stat","data":{"variables":{
              "match": var(op("get_stat"), test({"stat":stat})), "amount": var(op("get_increase_amount"))},
            "experience":[{"condition":"match","expression":f"amount / {per_xp_cm}"}]}}
