# Original, synthesized sound effects for Clockaroo (no third-party audio).
import wave, struct, math, random, os
SR=22050
OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)),"..","app/src/main/res/raw")
def save(name, s, gain=0.85):
    pk=max(1e-9,max(abs(x) for x in s))
    w=wave.open(f"{OUT}/{name}.wav","wb"); w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes(b"".join(struct.pack("<h",int(x/pk*gain*32767)) for x in s)); w.close()
def tone(f,dur,decay=6.0,f2=None,harm=(1,0.3),vib=0):
    n=int(SR*dur); out=[]; ph=0
    for i in range(n):
        t=i/SR; ff=(f if f2 is None else f+(f2-f)*t/dur)*(1+vib*math.sin(2*math.pi*6*t))
        ph+=2*math.pi*ff/SR
        s=sum(a*math.sin((k+1)*ph) for k,a in enumerate(harm))
        out.append(s*math.exp(-decay*t)*min(1,t*300))
    return out
def mix(parts,total):
    o=[0.0]*int(SR*total)
    for st,sig in parts:
        b=int(st*SR)
        for i,x in enumerate(sig):
            if b+i<len(o): o[b+i]+=x
    return o
random.seed(3)
def click(f,dur,dec):
    return [(random.uniform(-1,1)*0.35+math.sin(2*math.pi*f*i/SR))*math.exp(-i/SR*dec) for i in range(int(SR*dur))]
save("tick",click(2600,0.035,190),0.6)
save("tock",click(1300,0.06,110),0.75)
save("pop",tone(500,0.12,25,f2=1100))
save("success",mix([(0,tone(523,0.5,5)),(0.09,tone(659,0.5,5)),(0.18,tone(784,0.5,5)),(0.27,tone(1047,0.7,4))],1.0))
save("oops",mix([(0,tone(440,0.25,9)),(0.15,tone(330,0.35,8))],0.55))
save("unlock",mix([(i*0.07,tone(880*(1.12**i),0.4,8)) for i in range(7)],1.0))
bell=lambda f,d=1.2: tone(f,d,3,harm=(1,0.5,0.25,0.12))
save("chime",mix([(0,bell(784)),(0.25,bell(988)),(0.5,bell(1175,1.5))],2.0))
cuck=lambda st: [(st,tone(784,0.28,4,harm=(1,0.15))),(st+0.32,tone(622,0.45,4,harm=(1,0.15)))]
save("cuckoo",mix(cuck(0),0.9))
# ---- alarm sounds (loopable, ~3–5 s) ----
save("alarm_cuckoo",mix(cuck(0)+cuck(1.0)+cuck(2.0),3.2))
save("alarm_bells",mix([(i*0.09,tone(1400 if i%2 else 1250,0.12,18,harm=(1,0.6,0.3))) for i in range(30)],2.9))
mel=[523,659,784,1047,784,659,880,1175,1047,784,659,523]
save("alarm_magic",mix([(i*0.22,tone(f,0.6,4,harm=(1,0.4,0.2),vib=0.004)) for i,f in enumerate(mel)],3.2))
save("alarm_boing",mix([(i*0.55,tone(180,0.5,5,f2=620,vib=0.06)) for i in range(6)],3.4))
rob=[880,660,990,660,1320,0,880,880,1320,990]
save("alarm_robot",mix([(i*0.18,[x*(1 if math.sin(2*math.pi*f*j/SR)>0 else -1)*0.5 for j,x in enumerate(tone(f,0.14,2))]) for i,f in enumerate(rob) if f],2.2))
print("ok")
