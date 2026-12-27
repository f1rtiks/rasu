import numpy as np,subprocess
sr=44100;rng=np.random.default_rng(3)
def load(f):
    r=subprocess.run(['ffmpeg','-v','error','-i',f,'-ac','1','-ar',str(sr),'-f','f32le','-'],capture_output=True).stdout
    return np.frombuffer(r,np.float32).astype(float)
def bell(f,d=.5,tau=.16,br=1.):
    t=np.arange(int(d*sr))/sr;a=np.minimum(1,t/.003)
    x=np.sin(2*np.pi*f*t)*(.7*np.exp(-t/tau)+.3*np.exp(-t/(tau*2.6)))
    for k,g,q in((2,.22,.5),(3.98,.16*br,.22),(6.1,.05*br,.12)): x+=g*np.sin(2*np.pi*f*k*t+.3)*np.exp(-t/(tau*q))
    return x*a
def band(x,lo,hi):
    F=np.fft.rfft(x);f=np.fft.rfftfreq(len(x),1/sr);F*=(1/(1+(lo/np.maximum(f,1))**6))*(1/(1+(f/hi)**6));return np.fft.irfft(F,len(x))
def air(d=.06,lo=6000,hi=14000): return band(rng.standard_normal(int((d+.1)*sr)),lo,hi)*np.exp(-np.arange(int((d+.1)*sr))/sr/d*2.2)
def mix(L,parts):
    o=np.zeros(int(L*sr))
    for t,g,x in parts:
        i=int(t*sr);n=min(len(x),len(o)-i);o[i:i+n]+=g*x[:n]
    return o
def room(x,w=.16,tau=.22):
    n=int(tau*3*sr);h=band(rng.standard_normal(n)*np.exp(-np.arange(n)/sr/tau),300,7000);h/=np.sqrt((h**2).sum())
    N=len(x)+n;return (np.pad(x,(0,n))+w*np.fft.irfft(np.fft.rfft(x,N)*np.fft.rfft(h,N),N))[:len(x)]
Ab,C,F,Bb=425,530,700,940
A={}
A['postup']=room(mix(.7,[(0,.25,air(.03)),(0,.7,bell(F,.5,.1)),(.075,1,bell(Bb,.55,.13))]))
A['done']=room(mix(1.4,[(0,.35,air())]+[(i*.07,.75+.1*i,bell(f,.9,.15+.03*i)) for i,f in enumerate((C,F,Bb,F*2))]+[(.21,.4,bell(Bb,.9,.25)),(.21,.3,air(.12,8000,15000))]),.2)
up=np.arange(int(.32*sr))/sr;sweep=band(rng.standard_normal(len(up)),3000,12000)*(up/.32)**2.5
boom=np.sin(2*np.pi*(118*np.arange(int(.7*sr))/sr+6*np.exp(-np.arange(int(.7*sr))/sr/.03)*.2))*np.exp(-np.arange(int(.7*sr))/sr/.16)
A['tier']=room(mix(2.4,[(0,.35,air()),(0,.8,bell(Bb/2,.8,.16)),(.1,.85,bell(F,.8,.16)),(.2,.9,bell(Bb,.8,.17)),(.05,.22,sweep),(.36,.9,boom),(.36,.4,air(.16,7000,15000))]+[(.36+.008*i,g,bell(f,2,.42,.8)) for i,(f,g) in enumerate(((Bb/2,.7),(592,.55),(F,.65),(Bb,.95),(1184,.5),(F*2,.55),(Bb*2,.3)))]+[(.62+.09*i,.22,bell(f,.9,.2)) for i,f in enumerate((F*2,Bb*2,1184*2))]),.26,.38)
def dull(f,d,tau): return band(bell(f,d,tau,.2),80,2600)
th=np.sin(2*np.pi*78*np.arange(int(.5*sr))/sr)*np.exp(-np.arange(int(.5*sr))/sr/.09)
A['fail']=room(mix(1.2,[(0,.12,air(.03,3000,9000)),(0,.85,dull(F,.5,.12)),(.11,.9,dull(C,.6,.14)),(.24,1,dull(Ab,.9,.24)),(.24,.6,dull(Ab*.841,.9,.26)),(.24,.8,th)]),.18)
K='/tmp/snd/ki/addons/kenney_interface_sounds/'
B={'postup':load(K+'confirmation_001.wav'),'done':load(K+'confirmation_002.wav'),'tier':load(K+'confirmation_004.wav'),'fail':load(K+'error_006.wav')}
def loud(a):
    w=int(.05*sr);c=np.convolve(a*a,np.ones(w)/w,'valid');return np.sqrt(c.max())
ref=loud(load('/tmp/q.wav'))
for tag,S in(('a',A),('b',B)):
    for n,x in S.items():
        x=x*ref/loud(x)*{'postup':.8,'done':1.05,'tier':1.3,'fail':.95}[n];e=min(len(x),int(.05*sr));x[-e:]*=np.linspace(1,0,e);pk=abs(x).max();x*=min(1,.9/pk)
        p=subprocess.Popen(['ffmpeg','-v','error','-y','-f','f32le','-ar',str(sr),'-ac','1','-i','-','-c:a','aac','-b:a','128k','-movflags','+faststart',f'snd/{tag}_{n}.mp4'],stdin=subprocess.PIPE);p.communicate(x.astype(np.float32).tobytes())
        p=subprocess.Popen(['ffmpeg','-v','error','-y','-f','f32le','-ar',str(sr),'-ac','1','-i','-','-c:a','libvorbis','-q:a','5',f'snd/{tag}_{n}.ogg'],stdin=subprocess.PIPE);p.communicate(x.astype(np.float32).tobytes())
        s=x[:16384]*np.hanning(min(16384,len(x)))if len(x)>=16384 else x*np.hanning(len(x));Fq=abs(np.fft.rfft(s,65536));f=np.fft.rfftfreq(65536,1/sr);print(tag,n,round(len(x)/sr,2),'peak',round(abs(x).max(),2),'head',round(abs(x[:int(.02*sr)]).max(),3),'cent',int((Fq*f).sum()/Fq.sum()),'main',int(f[Fq.argmax()]))
