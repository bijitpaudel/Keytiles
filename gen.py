import numpy as np,wave,subprocess
import os
os.makedirs("res/raw",exist_ok=True)
R=48000
def save(n,x):
    w=wave.open(f'res/raw/{n}.wav','wb');w.setnchannels(1);w.setsampwidth(2);w.setframerate(R);w.writeframes((x*32767).astype('<i2').tobytes());w.close()
    subprocess.run(['ffmpeg','-v','error','-y','-i',f'res/raw/{n}.wav','-c:a','libvorbis','-q:a','3',f'res/raw/{n}.ogg'],check=True);os.remove(f'res/raw/{n}.wav')
def env(n,a):
    e=np.exp(-np.arange(n)/n*7);k=int(a*R);e[:k]*=np.linspace(0,1,k);e[-480:]*=np.linspace(1,0,480);return e
def tone(f,n,h2,h3):
    t=np.arange(n)/R;return sum(a*np.sin(2*np.pi*f*m*t) for m,a in ((1,1),(2,h2),(3,h3)))
for i in range(25):
    f=440*2**((12*(4+i//5)+[0,2,4,7,9][i%5]-69)/12);n=int(.6*R);x=tone(f,n,.25,.08)*env(n,.005)
    save(f'n{i}',x/abs(x).max()*.33*min(1,(523/f)**.3))
C=['C3 G3 B3 E4|A2 G3 C4 E4|F2 A3 C4 E4|G2 B3 D4 E4','F2 A3 C4 E4 G4|G2 B3 D4 E4|E2 G3 B3 D4|A2 G3 B3 C4 E4','A2 G3 C4 E4|D3 F3 A3 C4|G2 C4 D4 F4|C3 E3 G3 B3','C3 G3 B3 E4|F2 A3 C4 E4|C3 G3 B3 E4','E2 G3 B3 D4|F2 A3 C4 E4|G2 B3 D4 E4|C3 E3 G3 B3 D4']
for i,c in enumerate(C):
    gap=2.3 if i==3 else 1.7;att=[.04,.25,.08,.2,.08][i];ch=c.split('|');out=np.zeros(int((gap*len(ch)+.6)*R))
    for j,notes in enumerate(ch):
        for k,s in enumerate(notes.split()):
            m=12*(int(s[1])+1)+dict(C=0,D=2,E=4,F=5,G=7,A=9,B=11)[s[0]];n=int((gap+.5)*R);at=int((gap*j+(.06*k if i==0 else 0))*R);n=min(n,len(out)-at)
            out[at:at+n]+=tone(440*2**((m-69)/12),n,.15,0)*env(n,att)
    a=1-np.exp(-2*np.pi*1800/R);y=0;z=out.copy()
    for t in range(len(out)):y+=a*(out[t]-y);z[t]=y
    save(f'c{i}',z/abs(z).max()*.126)
