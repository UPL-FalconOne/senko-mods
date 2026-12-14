import json,sys,os
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'design.py')).read())
out=sys.argv[1]
WH,Y,R,G,LG='white','#FFD100','#FF2020','gray','#888888'
ROMAN=['I','II','III','IV','V']
BC={'L':-260,'C':0,'R':260}
def pos(b,tier,slot,i): return BC[b]+(-100 if slot==0 else 8)+i*32, -tier*48
byid={r[3]:r for r in T}
def nid(r,i): return r[3] if len(r[9])==1 else f"{r[3]}_{i+1}"
skills={'contract':{"x":-68,"y":0,"definition":"contract","root":True}}
defs={}; conns=[]
defs['contract']={"title":"Excavation Permit","description":[
  {"text":"Rank 1/1","color":WH,"italic":False},{"text":"\nIncreases pickaxe speed by 5%.","color":Y,"italic":False},
  {"text":"\n\n\"Your Zaibatsu work badge. It opens the lift gates and not much else.\"","color":G,"italic":True}],
  "icon":{"type":"item","data":{"item":"minecraft:iron_pickaxe"}},"frame":{"type":"advancement","data":{"frame":"goal"}},
  "rewards":[{"type":"puffish_skills:attribute","data":{"attribute":PA+"pickaxe_speed","value":0.05,"operation":"multiply_base"}}],"cost":1}
def seg(t,c,it=False): return {"text":t,"color":c,"italic":it}
LOCK={'haste_of_the_deep':'Motherlode Protocol and Bedrock Plating','motherlode':'Blackout Drive and Bedrock Plating','stoneskin':'Blackout Drive and Motherlode Protocol'}
for r in T:
    b,tier,slot,id_,name,icon,frame,attr,op,vals,disp,eff,lore,parent=r
    n=len(vals)
    for i in range(n):
        k=nid(r,i); x,y=pos(b,tier,slot,i)
        skills[k]={"x":x,"y":y,"definition":k}
        title=name+('' if n==1 else ' '+ROMAN[i])
        L=[seg(f"Rank {i+1}/{n}",WH)]
        if tier>1: L.append(seg(f"\nRequires {5*(tier-1)} points in Deepcore",R))
        if i==0 and parent:
            p=byid[parent]; pn=len(p[9]); L.append(seg(f"\nRequires {pn} point{'s' if pn>1 else ''} in {p[4]}",R))
        L.append(seg("\n"+eff.format(disp[i]),Y))
        if i<n-1: L+= [seg("\n\nNext rank:",WH),seg("\n"+eff.format(disp[i+1]),Y)]
        L.append(seg(f"\n\n\"{lore}\"",G,True))
        if id_ in LOCK: L.append(seg(f"\n\nBlack Protocol: locks out {LOCK[id_]}.",LG))
        dfn={"title":title,"description":L,"icon":{"type":"item","data":{"item":"minecraft:"+icon}},
             "frame":{"type":"advancement","data":{"frame":frame}},
             "rewards":[{"type":"puffish_skills:tag","data":{"tag":vals[i]}}] if attr=='TAG' else [{"type":"puffish_skills:attribute","data":{"attribute":attr,"value":vals[i],"operation":op}}],"cost":1}
        if tier>1: dfn["required_spent_points"]=5*(tier-1)
        defs[k]=dfn
        if i>0: conns.append([nid(r,i-1),k])
    conns.append([nid(byid[parent],len(byid[parent][9])-1) if parent else 'contract', nid(r,0)])
excl=[[a,b] for a,b in (('haste_of_the_deep','motherlode'),('haste_of_the_deep','stoneskin'),('motherlode','stoneskin'))]
os.makedirs(out,exist_ok=True)
J=lambda n,o: json.dump(o,open(os.path.join(out,n),'w',encoding='utf-8'),indent='\t',ensure_ascii=False)
J('skills.json',skills); J('definitions.json',defs)
J('connections.json',{"normal":{"bidirectional":conns},"exclusive":{"bidirectional":excl}})
# sanity
assert all(a in skills and b in skills for a,b in conns+excl)
print(len(skills),'nodes', sum(d['cost'] for d in defs.values()),'points')
