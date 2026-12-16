import struct, gzip
# tag tuple: (type, value); compound value = list of (name,(type,val)); list value = (elemtype, [vals])
def rd(b):
    p=[0]
    def u(fmt):
        s=struct.calcsize(fmt); v=struct.unpack_from('>'+fmt,b,p[0]); p[0]+=s; return v[0]
    def st():
        n=u('H'); s=b[p[0]:p[0]+n].decode('utf-8','surrogatepass'); p[0]+=n; return s
    def pl(t):
        if t==1: return u('b')
        if t==2: return u('h')
        if t==3: return u('i')
        if t==4: return u('q')
        if t==5: return u('f')
        if t==6: return u('d')
        if t==7: n=u('i'); v=b[p[0]:p[0]+n]; p[0]+=n; return v
        if t==8: return st()
        if t==9:
            et=u('b'); n=u('i'); return (et,[pl(et) for _ in range(n)])
        if t==10:
            out=[]
            while True:
                tt=u('b')
                if tt==0: return out
                nm=st(); out.append((nm,(tt,pl(tt))))
        if t==11: n=u('i'); return [u('i') for _ in range(n)]
        if t==12: n=u('i'); return [u('q') for _ in range(n)]
        raise Exception(t)
    t=u('b'); nm=st(); return nm,(t,pl(t))
def wr(name,tag):
    o=bytearray()
    def ws(s): e=s.encode('utf-8'); o.extend(struct.pack('>H',len(e))); o.extend(e)
    def pl(t,v):
        f={1:'b',2:'h',3:'i',4:'q',5:'f',6:'d'}
        if t in f: o.extend(struct.pack('>'+f[t],v))
        elif t==7: o.extend(struct.pack('>i',len(v))); o.extend(v)
        elif t==8: ws(v)
        elif t==9:
            et,vals=v; o.extend(struct.pack('>bi',et,len(vals)))
            for x in vals: pl(et,x)
        elif t==10:
            for nm,(tt,vv) in v: o.extend(struct.pack('>b',tt)); ws(nm); pl(tt,vv)
            o.append(0)
        elif t==11: o.extend(struct.pack('>i',len(v))); [o.extend(struct.pack('>i',x)) for x in v]
        elif t==12: o.extend(struct.pack('>i',len(v))); [o.extend(struct.pack('>q',x)) for x in v]
    o.extend(struct.pack('>b',tag[0])); ws(name); pl(*tag); return bytes(o)
def dump(tag,ind=0):
    t,v=tag; pad='  '*ind
    if t==10:
        for nm,(tt,vv) in v:
            if tt in (9,10): print(f"{pad}{nm} [{tt}]"); dump((tt,vv),ind+1)
            else: print(f"{pad}{nm} [{tt}] = {vv!r}")
    elif t==9:
        et,vals=v
        for i,x in enumerate(vals):
            if et in (9,10): print(f"{pad}#{i}"); dump((et,x),ind+1)
            else: print(f"{pad}#{i} = {x!r}")
