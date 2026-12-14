# Senkō Paths tree builder. Usage: python3 build_path.py <tree.py> <outdir>
# Same layout, tooltip format and rules as Deepcore (deepcore/design/build.py, in this folder).
import json, sys, os
PA = "puffish_attributes:"; MC = "minecraft:"
# Deepcore skeleton: (branch, tier, slot) -> (ranks, frame, parent key)
SKEL = {}
def _s(b, rows):
    for tier, slot, n, frame, parent in rows: SKEL[(b, tier, slot)] = (n, frame, (b,)+parent if parent else None)
_s('C', [(1,0,3,'task',None),(2,0,2,'task',(1,0)),(2,1,3,'task',(1,0)),(3,0,2,'task',(2,0)),(3,1,3,'task',(2,1)),
         (4,0,1,'task',(3,0)),(4,1,1,'task',(3,1)),(5,0,3,'task',(4,0)),(6,1,2,'task',(5,0)),(7,0,3,'goal',(5,0)),
         (8,0,3,'task',(7,0)),(8,1,3,'task',(7,0)),(9,0,3,'goal',(7,0)),(10,0,2,'task',(9,0)),(10,1,2,'task',(9,0)),(11,0,1,'challenge',(10,0))])
_s('R', [(1,0,3,'task',None),(2,0,2,'task',(1,0)),(2,1,1,'task',(1,0)),(3,0,3,'task',(2,0)),(3,1,2,'task',(2,1)),
         (4,0,2,'task',(3,0)),(4,1,2,'task',(3,1)),(5,0,3,'task',(4,0)),(5,1,2,'task',(3,1)),(6,0,2,'task',(5,0)),
         (7,1,3,'goal',(6,0)),(8,0,2,'task',(7,1)),(8,1,2,'task',(7,1)),(9,1,2,'goal',(5,1)),(10,0,2,'task',(9,1)),
         (10,1,2,'task',(9,1)),(11,0,1,'challenge',(10,0))])
_s('L', [(1,0,3,'task',None),(2,0,2,'task',(1,0)),(2,1,1,'task',(1,0)),(3,0,2,'task',(2,0)),(3,1,2,'task',(2,1)),
         (4,0,2,'task',(3,0)),(5,0,3,'task',(4,0)),(5,1,3,'task',(3,1)),(6,0,2,'task',(5,0)),(6,1,2,'task',(5,1)),
         (7,1,2,'goal',(6,0)),(8,0,2,'task',(7,1)),(8,1,2,'task',(7,1)),(9,0,2,'goal',(8,0)),(9,1,2,'task',(8,0)),
         (10,0,2,'task',(9,0)),(10,1,2,'task',(9,0)),(11,0,1,'challenge',(10,1))])

def fmt(kind, v):
    v = round(v, 4)
    if kind == 'pct': s = f"{abs(v)*100:g}%"; return s
    if kind == 'hp':
        h = v/2
        return 'half a heart' if h == .5 else f"{h:g} heart" + ('' if h == 1 else 's')
    if kind == 'blk': return f"{v:g} block" + ('' if v == 1 else 's')
    return f"{abs(v):g}"

class Tree:
    def __init__(s): s.S = {}
    def add(s, key, id_, name, icon, attr, op, per, kind, eff, lore, disp=None):
        n = SKEL[key][0]
        if attr == 'TAG': vals = per; assert len(per) == n, (id_, n)
        elif attr == 'MULTI': vals = [per]; assert n == 1
        else: vals = [per]*n
        if disp is None: disp = [fmt(kind, per*(i+1)) for i in range(n)]
        s.S[key] = dict(id=id_, name=name, icon=icon, attr=attr, op=op, vals=vals, disp=disp, eff=eff, lore=lore)

WH, Y, R, G, LG = 'white', '#FFD100', '#FF2020', 'gray', '#888888'
ROMAN = ['I','II','III','IV','V']
BC = {'L':-260, 'C':0, 'R':260}
def seg(t, c, it=False): return {"text":t, "color":c, "italic":it}
def rewards(attr, op, v):
    if attr == 'TAG': return [{"type":"puffish_skills:tag","data":{"tag":v}}]
    if attr == 'MULTI': return [{"type":"puffish_skills:attribute","data":{"attribute":a,"value":x,"operation":o}} for a,o,x in v]
    return [{"type":"puffish_skills:attribute","data":{"attribute":attr,"value":v,"operation":op}}]

def build(M, out):
    t = M.TREE; PATH = M.PATH
    assert set(t.S) == set(SKEL), set(SKEL) ^ set(t.S)
    ids = [v['id'] for v in t.S.values()]; assert len(ids) == len(set(ids))
    def nid(k, i): v = t.S[k]; return v['id'] if len(v['vals']) == 1 else f"{v['id']}_{i+1}"
    bps = [t.S[(b,11,0)] for b in 'LCR']
    RID = getattr(M, 'ROOT_ID', 'root')
    skills = {RID: {"x":-68, "y":0, "definition":RID, "root":True}}
    rt = M.ROOT
    defs = {RID: {"title":rt['name'], "description":[seg("Rank 1/1",WH), seg("\n"+rt['eff'],Y), seg(f"\n\n\"{rt['lore']}\"",G,True)],
        "icon":{"type":"item","data":{"item":"minecraft:"+rt['icon']}}, "frame":{"type":"advancement","data":{"frame":"goal"}},
        "rewards":rewards(*rt['reward']), "cost":1}}
    conns = []
    for key, v in sorted(t.S.items(), key=lambda kv: (kv[0][1], 'LCR'.index(kv[0][0]), kv[0][2])):
        b, tier, slot = key; n = len(v['vals']); parent = SKEL[key][2]
        for i in range(n):
            k = nid(key, i)
            skills[k] = {"x": BC[b]+(-100 if slot == 0 else 8)+i*32, "y": -tier*48, "definition": k}
            L = [seg(f"Rank {i+1}/{n}", WH)]
            if tier > 1: L.append(seg(f"\nRequires {5*(tier-1)} points in {PATH}", R))
            if i == 0 and parent:
                p = t.S[parent]; pn = len(p['vals'])
                L.append(seg(f"\nRequires {pn} point{'s' if pn > 1 else ''} in {p['name']}", R))
            L.append(seg("\n"+v['eff'].format(v['disp'][i]), Y))
            if i < n-1: L += [seg("\n\nNext rank:", WH), seg("\n"+v['eff'].format(v['disp'][i+1]), Y)]
            L.append(seg(f"\n\n\"{v['lore']}\"", G, True))
            if tier == 11:
                o = [x['name'] for x in bps if x is not v]
                lk = getattr(M, 'LOCK', {}).get(v['id'], f"{o[0]} and {o[1]}")
                L.append(seg(f"\n\nBlack Protocol: locks out {lk}.", LG))
            d = {"title": v['name']+('' if n == 1 else ' '+ROMAN[i]), "description": L,
                 "icon": {"type":"item","data":{"item":"minecraft:"+v['icon']}},
                 "frame": {"type":"advancement","data":{"frame":SKEL[key][1]}},
                 "rewards": rewards(v['attr'], v['op'], v['vals'][i]), "cost": 1}
            if tier > 1: d["required_spent_points"] = 5*(tier-1)
            defs[k] = d
            if i > 0: conns.append([nid(key, i-1), k])
        conns.append([nid(parent, len(t.S[parent]['vals'])-1) if parent else RID, nid(key, 0)])
    bpids = [x['id'] for x in bps]
    excl = getattr(M, 'EXCLUSIVE', [[bpids[0], bpids[1]], [bpids[0], bpids[2]], [bpids[1], bpids[2]]])
    os.makedirs(out, exist_ok=True)
    J = lambda n, o: json.dump(o, open(os.path.join(out, n), 'w', encoding='utf-8'), indent='\t', ensure_ascii=False)
    J('skills.json', skills); J('definitions.json', defs)
    J('connections.json', {"normal":{"bidirectional":conns}, "exclusive":{"bidirectional":excl}})
    J('category.json', M.CATEGORY); J('experience.json', M.EXPERIENCE)
    assert all(a in skills and b in skills for a, b in conns+excl)
    # balance audit: total of every stat if a player could take the whole tree
    tot = {}
    def acc(spec, attr, op, val):
        if attr == 'TAG': return
        if attr == 'MULTI':
            for a, o, x in val: acc(spec, a, o, x)
            return
        tot.setdefault((attr.split(':')[1], op), {}).setdefault(spec, 0)
        tot[(attr.split(':')[1], op)][spec] += val
    acc('root', *rt['reward'])
    for (b, _, _), v in t.S.items():
        for x in v['vals']: acc(M.SPECS[b], v['attr'], v['op'], x)
    lines = [f"# {PATH}: {len(skills)} nodes, {sum(d['cost'] for d in defs.values())} ranks (65 points available)"]
    for (a, o), sp in sorted(tot.items()):
        lines.append(f"{a:28s} {o:13s} total {sum(sp.values()):+.3g}   " + ", ".join(f"{s} {x:+.3g}" for s, x in sp.items()))
    open(os.path.join(out, 'audit.txt'), 'w').write("\n".join(lines)+"\n")
    print("\n".join(lines))

if __name__ == '__main__':
    import importlib.util
    spec = importlib.util.spec_from_file_location("tree", sys.argv[1]); M = importlib.util.module_from_spec(spec)
    sys.modules['build_path'] = sys.modules[__name__]; spec.loader.exec_module(M)
    build(M, sys.argv[2])
