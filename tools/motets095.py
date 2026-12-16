"""Original regional soundscapes. Run with Python 3, numpy and the path to ffmpeg."""
from pathlib import Path
import sys, subprocess, json
import numpy as np
rate=24000
root=Path('overlay095/assets')
ui=root/'chronicles_ui'
(ui/'sounds').mkdir(parents=True,exist_ok=True)
def save(file,data):
 file.parent.mkdir(parents=True,exist_ok=True)
 file.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n','utf8')
def bake(key,arr,peak):
 arr=np.nan_to_num(arr)
 arr*=peak/max(1.e-5,np.abs(arr).max())
 data=arr.astype('<f4').tobytes()
 def codec(args,data):
  return subprocess.run([sys.argv[1],'-loglevel','error',*args],input=data,capture_output=True,check=True).stdout
 ogg=codec(['-f','f32le','-ar',str(rate),'-ac','1','-i','pipe:0','-c:a','libvorbis','-q:a','5','-f','ogg','pipe:1'],data)
 pcm=np.frombuffer(codec(['-i','pipe:0','-f','f32le','pipe:1'],ogg),dtype='<f4')
 assert abs(len(pcm)-len(arr))<2048 and np.max(np.abs(pcm))<.75 and np.all(np.isfinite(pcm))
 print(key,round(len(pcm)/rate,3),'s  peak dBFS %.2f  RMS %.2f'%(20*np.log10(abs(pcm).max()),10*np.log10(np.mean(pcm**2))))
 (ui/'sounds'/(key+'.ogg')).write_bytes(ogg)
def compose(index):
 root=[98,82.407,110,73.416,87.307,65.406,92.499,77.782,73.416][index]
 motif=[(0,7,14,10),(7,0,3,2),(0,3,10,7),(5,7,0,12),(0,2,3,-5),(3,10,7,0),(7,3,2,0),(12,7,1,0),(7,12,15,14)][index]
 t=np.arange((72 if index==8 else 32)*rate)/rate
 rng=np.random.default_rng(9500+index)
 y=.016*np.interp(t,np.linspace(0,len(t)/rate,len(t)//13),rng.normal(size=len(t)//13))
 def note(start,hz,length,amp,bow=False):
  start=int(start*rate)
  u=t[:min(len(t)-start,int(length*rate))]
  if not len(u):return
  phase=2*np.pi*hz*u
  envelope=(np.sin(np.pi*u/length)**1.7 if bow else (1-np.exp(-40*u))*np.exp(-2*u)*np.minimum(1,(length-u)*5))
  y[start:start+len(u)]+=amp*envelope*(np.sin(phase+.07*np.sin(18*u))+.26*np.sin(2.002*phase)+.095*np.sin(3.009*phase))
 for k in range(int(t[-1]/4)+1):
  note(4*k,root*2**([0,0,-5,-2,0,3,-5,0][k%8]/12),8,.16,True)
  note(4*k,root*1.5,7,.095,True)
  if k%2:note(4*k+.2,2*root*2**(motif[k%4]/12),5,.054,True)
 for i,start in enumerate(np.arange(.4,t[-1]-2,1.45+.04*index)):
  if i%8 in (4,7):continue
  interval=motif[(i if i%16<8 else -i)%4]+(12 if i%8==6 else 0)
  for d,v in [(0,.26),(.39,.064),(.92,.023)]:
   note(start+d,root*2*2**(interval/12),3.5,v)
 return y*np.minimum(1,t/2)*np.clip((t[-1]-t)/4,0,1)**2
events={}
for i in range(9):
 name='menu' if i==8 else 'border_'+str(i)
 bake(name,compose(i),.43)
 if i<8:events[name]={'sounds':[{'name':'chronicles_ui:'+name,'stream':True}],'subtitle':'chronicles_ui.subtitles.border'}
for key,f,length,level in [('click',692,.155,.16),('quest',293.66,1.35,.30),('relic',392,2.4,.38),('council',196,3.6,.4)]:
 t=np.arange(round(length*rate))/rate
 y=0
 for j,ratio in enumerate([1,1.5,2.003,2.67]):
  u=np.maximum(0,t-j*length*.12)
  y+=np.sin(2*np.pi*f*ratio*u)*np.exp(-6*u/length)*(1-np.exp(-400*u))/(1+.55*j)
 bake(key,y*np.clip((length-t)*25,0,1),level)
 if key!='click':events[key]={'sounds':['chronicles_ui:'+key],'subtitle':'chronicles_ui.subtitles.'+key}
save(ui/'sounds.json',events)
save(root/'minecraft/sounds.json',{'ui.button.click':{'replace':True,'sounds':['chronicles_ui:click']},'music.menu':{'replace':True,'sounds':[{'name':'chronicles_ui:menu','stream':True}]}})
for locale,strings in [('ru_ru',['Отголосок межи','Завершено поручение','Звон печати','Совет утвердил устав']),('en_us',['The border echoes','A request is fulfilled','A seal rings','The council ratifies the charter'])]:
 save(ui/('lang/'+locale+'.json'),{'chronicles_ui.subtitles.'+k:v for k,v in zip(['border','quest','relic','council'],strings)})
