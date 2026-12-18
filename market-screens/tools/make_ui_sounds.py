"""Senko UI sounds (Dec 17). Three synthesized sets; Talon chose B "Harbor Terminal" for the game.
Run from anywhere: python3 make_ui_sounds.py  (numpy + ffmpeg) -> out/<set>_<name>.wav/.ogg/.mp3.
Copy out/B_<name>.ogg to src/main/resources/assets/senkouimarket/sounds/ui/<name>.ogg."""
import numpy as np, wave, subprocess, os, sys
SR=44100
rng=np.random.default_rng(7)
def T(d): return np.arange(int(SR*d))/SR
def env(d,a=.003,dec=None,hold=0.0):
    t=T(d); dec=dec or d/4
    e=np.minimum(1,t/a)*np.where(t<a+hold,1,np.exp(-(t-a-hold)/dec)); return e
def sine(f,d,ph=0):
    t=T(d); f=np.broadcast_to(f,t.shape) if np.ndim(f) else np.full(t.shape,f)
    return np.sin(2*np.pi*np.cumsum(f)/SR+ph)
def sweep(f0,f1,d,curve='exp'):
    t=T(d); return f0*(f1/f0)**(t/d) if curve=='exp' else f0+(f1-f0)*t/d
def fm(fc,ratio,idx,d,idx_dec=None):
    t=T(d); mod=np.sin(2*np.pi*fc*ratio*t)*idx*(np.exp(-t/idx_dec) if idx_dec else 1)
    return np.sin(2*np.pi*fc*t+mod)
def noise(d): return rng.standard_normal(int(SR*d))
def bp(x,lo,hi):
    X=np.fft.rfft(x); f=np.fft.rfftfreq(len(x),1/SR)
    m=1/(1+((f/hi)**4))*(1-1/(1+((f/lo)**4))) if lo>0 else 1/(1+((f/hi)**4))
    return np.fft.irfft(X*m,len(x))
def lp(x,hi): return bp(x,0,hi)
def hp(x,lo):
    X=np.fft.rfft(x); f=np.fft.rfftfreq(len(x),1/SR); return np.fft.irfft(X*(1-1/(1+(f/lo)**4)),len(x))
def pad(x,d):
    n=int(SR*d); return np.pad(x,(0,max(0,n-len(x))))[:max(n,len(x))]
def at(x,t,total):
    out=np.zeros(int(SR*total)); i=int(SR*t); n=min(len(x),len(out)-i); out[i:i+n]+=x[:n]; return out
def crush(x,bits=6,hold=3):
    q=np.round(x*(2**bits))/(2**bits); return np.repeat(q[::hold],hold)[:len(x)]
def echo(x,dt,fb,n=3):
    out=x.copy(); d=int(SR*dt)
    for k in range(1,n+1):
        out=np.pad(out,(0,d)); out[k*d:k*d+len(x)]+=x*(fb**k)
    return out
def norm(x,peak=.8):
    return x/ (np.max(np.abs(x))+1e-9)*peak
def fade(x,ms=8):
    n=int(SR*ms/1000); x=x.copy(); x[-n:]*=np.linspace(1,0,n); return x
def crackle(d,density=60):
    x=np.zeros(int(SR*d)); idx=rng.integers(0,len(x),int(density*d))
    x[idx]=rng.uniform(-1,1,len(idx)); return lp(x,6000)

S={}
# ---------------- A: GHOST NET (glassy FM, airy static, old net waking up)
def A_open():
    d=.55; t=T(d)
    st=hp(noise(d),2500)*np.exp(-t/.06)*.25                   # static burst
    swell=fm(sweep(330,990,d),2.01,2.5,d,.2)*env(d,.04,.18)*.35
    shim=sine(sweep(1980,2640,d),d)*env(d,.08,.15)*.12
    tail=echo(sine(1320,.12)*env(.12,.002,.03)*.2,.09,.45,3)
    return fade(norm(st+swell+shim+at(tail,.18,d+.4)[:len(t)] if False else st+swell+shim+at(tail,.18,d)[:len(t)],.75))
def A_hover():
    d=.05; return fade(norm(fm(2600,3.5,1.2,d,.01)*env(d,.001,.008)*.6+hp(noise(d),5000)*env(d,.0005,.003)*.15,.35))
def A_confirm():
    d=.22
    a=fm(1320,2,1.5,.07,.02)*env(.07,.001,.02)
    b=fm(1980,2,1.2,.15,.03)*env(.15,.001,.04)
    x=at(a,0,d)+at(b,.055,d)
    return fade(norm(echo(x,.06,.25,2)[:int(SR*d)],.6))
def A_coin():
    d=.5; out=np.zeros(int(SR*d))
    for i,f in enumerate([1568,2093,2637,3136]):
        out+=at(fm(f,3.01,1.0,.3,.05)*env(.3,.001,.07)*.5,i*.04,d)
    out+=at(hp(noise(.25),6000)*env(.25,.01,.06)*.08,.05,d)
    return fade(norm(out,.6))
def A_error():
    d=.3; t=T(d)
    x=fm(sweep(220,150,d),1.5,4,d)*env(d,.002,.08)
    x=crush(x,4,6)*.7+hp(noise(d),1500)*env(d,.001,.03)*.2
    gate=(np.sin(2*np.pi*28*t)>-.2)
    return fade(norm(x*gate,.55))
def A_close():
    d=.35; t=T(d)
    x=fm(sweep(990,180,d),2,2,d,.1)*env(d,.003,.08)*.5+hp(noise(d),3000)*env(d,.001,.02)*.12
    return fade(norm(x,.6))
# ---------------- B: HARBOR TERMINAL (warm CRT, analog thump, soft chirps)
def B_open():
    d=.6; t=T(d)
    thump=sine(sweep(110,45,.15),.15)*env(.15,.002,.05)
    hum=sine(60,d)*.08+sine(120,d)*.05
    whine=sine(sweep(9000,15000,d),d)*env(d,.05,.2)*.04
    chirp=at(sine(sweep(600,1200,.12),.12)*env(.12,.003,.04)*.3,.14,d)+at(sine(1200,.15)*env(.15,.002,.05)*.25,.24,d)
    x=at(thump,0,d)*.8+(hum*env(d,.05,.25))+whine+chirp+crackle(d,90)*.15*np.exp(-t/.2)
    return fade(norm(lp(x,9000),.75))
def B_hover():
    d=.04; return fade(norm(lp(sine(1800,d)*env(d,.001,.006)+bp(noise(d),1500,4000)*env(d,.0005,.004)*.4,6000),.3))
def B_confirm():
    d=.2
    x=at(sine(880,.06)*env(.06,.002,.02),0,d)+at(sine(1174.7,.12)*env(.12,.002,.04),.06,d)+at(sine(sweep(90,50,.06),.06)*env(.06,.001,.02)*.6,0,d)
    return fade(norm(lp(x,7000),.6))
def B_coin():
    d=.45; out=np.zeros(int(SR*d))
    for i,f in enumerate([987.8,1318.5]):
        tone=sine(f,.35)+.35*sine(f*2.76,.35)+.2*sine(f*5.4,.35)
        out+=at(tone*env(.35,.001,.09)*.5,i*.08,d)
    out+=at(bp(noise(.05),3000,8000)*env(.05,.001,.008)*.3,0,d)
    return fade(norm(out,.6))
def B_error():
    d=.28; t=T(d)
    x=(np.sign(sine(140,d))*.5+sine(147,d)*.5)*env(d,.003,.07,hold=.05)
    x=lp(x,2200)+crackle(d,200)*.3*env(d,.001,.08)
    return fade(norm(x,.5))
def B_close():
    d=.4; t=T(d)
    x=sine(sweep(800,60,.25),.25)*env(.25,.002,.07)*.5
    dot=sine(1600,.08)*env(.08,.001,.05)*.2
    hiss=bp(noise(d),2000,9000)*np.exp(-t/.05)*.15
    return fade(norm(at(x,0,d)+at(dot,.02,d)+hiss+crackle(d,60)*.1,.6))
# ---------------- C: ZAIBATSU CLEAN (crisp corporate digital, minimal)
def C_open():
    d=.4
    x=np.zeros(int(SR*d))
    for i,f in enumerate([523.25,783.99,1046.5]):
        x+=at((sine(f,.25)+.3*sine(2*f,.25))*env(.25,.004,.08)*.4,i*.05,d)
    x+=hp(noise(d),8000)*env(d,.001,.01)*.08
    return fade(norm(x,.65))
def C_hover():
    d=.025; t=T(d); return fade(norm(sine(3200,d)*np.exp(-t/.004),.25))
def C_confirm():
    d=.14
    x=at(sine(1567.98,.05)*env(.05,.001,.012),0,d)+at(sine(2093,.09)*env(.09,.001,.025),.04,d)
    return fade(norm(x,.55))
def C_coin():
    d=.35
    x=at(sine(2093,.12)*env(.12,.001,.03),0,d)+at((sine(3136,.3)+.2*sine(6272,.3))*env(.3,.001,.08),.06,d)
    return fade(norm(x,.55))
def C_error():
    d=.24
    x=at(sine(392,.09)*env(.09,.002,.03),0,d)+at(sine(311.1,.14)*env(.14,.002,.04),.09,d)
    return fade(norm(x,.5))
def C_close():
    d=.3
    x=np.zeros(int(SR*d))
    for i,f in enumerate([1046.5,783.99,523.25]):
        x+=at(sine(f,.18)*env(.18,.003,.05)*.4,i*.045,d)
    return fade(norm(x,.6))

for v in "ABC":
    for n in ["open","hover","confirm","coin","error","close"]:
        x=globals()[f"{v}_{n}"]()
        if v=="A": x=fade(norm(lp(x,5500 if n!="hover" else 7000),max(abs(x))))   # tame FM fizz
        S[f"{v}_{n}"]=x
os.makedirs("out",exist_ok=True)
for k,a in S.items():
    a=np.clip(a,-1,1); pcm=(a*32767).astype(np.int16).tobytes()
    with wave.open(f"out/{k}.wav","wb") as w: w.setnchannels(1);w.setsampwidth(2);w.setframerate(SR);w.writeframes(pcm)
    subprocess.run(["ffmpeg","-y","-loglevel","error","-i",f"out/{k}.wav","-c:a","libvorbis","-q:a","5",f"out/{k}.ogg"],check=True)
    subprocess.run(["ffmpeg","-y","-loglevel","error","-i",f"out/{k}.wav","-b:a","128k",f"out/{k}.mp3"],check=True)
print(len(S))
