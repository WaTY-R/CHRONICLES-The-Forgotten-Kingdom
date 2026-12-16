"""Original regional sound cues. Python 3.10+, NumPy and FFmpeg with libvorbis.
Usage: python music090.py assets/chronicles_ui [ffmpeg executable]
"""
from pathlib import Path
import json,sys,subprocess
import numpy as np

def generate(n):
    rate=24000
    t=np.arange(rate*8)/rate
    rng=np.random.default_rng(90600+n)
    base=(98,82.407,110,73.416,87.307,65.406,92.499,77.782)[n]
    def tone(f,u):
        return np.sin(2*np.pi*f*u)
    # A bowed fifth and a slow filtered wind bed. Each region answers in a different mode.
    sound=.14*tone(base,t)+.105*tone(base*1.5,t)+.05*tone(base*1.505,t)
    sound+=.026*np.interp(t,np.linspace(0,8,8800),rng.normal(size=8800))
    notes=[(0,7,14,10),(7,0,3,2),(0,3,10,7),(5,7,0,12),(0,2,3,-5),(3,10,7,0),(7,3,2,0),(12,7,1,0)]
    for i,note in enumerate(notes[n]):
        for delay,amp in [(0,.34),(.29,.08),(.64,.04)]:
            u=np.maximum(0,t-.34-i*1.17-delay)
            f=2*base*2**(note/12)
            sound+=amp*np.exp(-1.18*u)*(1-np.exp(-45*u))*(tone(f,u)+.22*tone(2.006*f,u)+.08*tone(3.85*f,u))
    sound*=np.clip(t*2,0,1)*np.clip((8-t)/3,0,1)**2
    return (sound*.52/np.abs(sound).max()).astype('<f4')

def merge(p,m):
    p.parent.mkdir(parents=True,exist_ok=True)
    d=json.loads(p.read_text('utf-8-sig')) if p.exists() else {}
    d.update(m)
    p.write_text(json.dumps(d,ensure_ascii=False,indent=2)+'\n','utf8')

if __name__=='__main__':
    dst=Path(sys.argv[1])
    ffmpeg=sys.argv[2] if len(sys.argv)>2 else 'ffmpeg'
    (dst/'sounds').mkdir(parents=True,exist_ok=True)
    run=lambda args,data:subprocess.run([ffmpeg,'-loglevel','error']+args,input=data,capture_output=True,check=True).stdout
    for i in range(8):
        key='border_'+str(i)
        ogg=run(['-f','f32le','-ar','24000','-ac','1','-i','pipe:0','-c:a','libvorbis','-q:a','4','-f','ogg','pipe:1'],generate(i).tobytes())
        decoded=np.frombuffer(run(['-i','pipe:0','-f','f32le','pipe:1'],ogg),dtype='<f4')
        assert abs(len(decoded)-192000)<2048 and .25<np.max(np.abs(decoded))<.8
        (dst/'sounds'/(key+'.ogg')).write_bytes(ogg)
        merge(dst/'sounds.json',{key:{'sounds':['chronicles_ui:'+key],'subtitle':'chronicles_ui.subtitles.border'}})
        print(key,len(decoded),round(float(np.max(np.abs(decoded))),3))
    for locale in ('ru_ru','en_us'):
        merge(dst/('lang/'+locale+'.json'),{'chronicles_ui.subtitles.border':'Отголосок межи' if locale=='ru_ru' else 'Echo of the border'})
