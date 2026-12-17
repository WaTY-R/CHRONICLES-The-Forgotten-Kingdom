# SPDX-License-Identifier: MPL-2.0
"""Assemble a public source pack or a private local overlay. Never export a source archive."""
import argparse,base64,hashlib,html,json,struct,zipfile
from pathlib import Path
from verify import png
ROOT=Path(__file__).resolve().parents[1]
UI='7b3ba2468891d0d0e600ec94d45239f71aa09ed3f7f0c06b86e8ff11e572ff61'
def sha(data):return hashlib.sha256(data).hexdigest()

def build(out,old=None):
    folder=ROOT/'resources/ui095'
    data={p.relative_to(folder).as_posix():p.read_bytes() for p in folder.rglob('*') if p.is_file() and p.suffix in ('.png','.mcmeta','.json','.ogg')}
    tracked=set(data)
    if old:
        if sha(old.read_bytes())!=UI:raise ValueError('Expected original UI 0.9.8')
        with zipfile.ZipFile(old) as z:
            for n in z.namelist():data.setdefault(n,z.read(n))
    gui='assets/chronicles_ui/textures/gui/'
    if not old:data[gui+'skills_bg.png']=data[gui+'obsidian.png']
    title='Локальное сравнение 0.9.8 и 0.9.9' if old else 'CHRONICLES · 0.9.9'
    cards=[]
    sources={}
    for n,b in sorted(data.items()):
        source='Git' if n in tracked else 'UI 0.9.8 · локально' if old else 'Git · obsidian'
        sources[n]=dict(source=source,sha256=sha(b))
        if n.endswith(('.mcmeta','.json')):
            obj=json.loads(b)
            if '/animations/' in n and not obj.get('animations'):raise ValueError(n)
        if n.endswith('.ogg') and not (b.startswith(b'OggS') and b'vorbis' in b[:128]):raise ValueError(n)
        if not n.endswith('.png'):continue
        png(b)
        w,h=struct.unpack('>II',b[16:24])
        required={'active.png':(66,66),'belt.png':(546,66),'logo.png':(768,116),'panorama.png':(1672,941),'panorama_ember.png':(1672,941),'frame_hd.png':(1774,887)}
        if n.startswith(gui) and required.get(Path(n).name,(w,h))!=(w,h):raise ValueError(n)
        if n.endswith('frame_hd.png') and (1723>w or 610+249>h):raise ValueError('frame UV')
        sources[n].update(width=w,height=h,alpha=b[25] in (4,6) or b'tRNS' in b)
        cards.append(f'<figure><img loading="lazy" src="data:image/png;base64,{base64.b64encode(b).decode()}"><figcaption>{html.escape(n)}<br>{w} × {h} · {source}</figcaption></figure>')
    out.mkdir(exist_ok=True,parents=True)
    name='Chronicles-UI-0.9.9' + ('-PRIVATE' if old else '')
    with zipfile.ZipFile(out/(name+'.zip'),'w',zipfile.ZIP_DEFLATED) as z:
        for n,b in sorted(data.items()):
            if '..' in n or '\\' in n or n.startswith('/') or ':' in n:raise ValueError(n)
            z.writestr(zipfile.ZipInfo(n),b,compress_type=zipfile.ZIP_DEFLATED)
    (out/(name+'.json')).write_text(json.dumps(sources,ensure_ascii=False,indent=2),'utf8')
    view="""<!doctype html><meta charset=utf-8><title>CHRONICLES · UI</title>
<style>body{background:#100e14;color:#f0e5d6;margin:4vw;font:16px Georgia}h1{color:#e1b374}main{display:grid;grid-template-columns:repeat(auto-fit,minmax(280px,1fr));gap:18px}figure{margin:0;border:1px solid #564448;padding:12px;background:#201b20;overflow-wrap:anywhere}img{height:210px;width:100%;object-fit:contain;cursor:zoom-in;background:repeating-conic-gradient(#232429 0 25%,#393941 0 50%) 0/24px 24px}figure:has(img.big){grid-column:1/-1}img.big{height:auto;cursor:zoom-out}input{padding:12px;background:#31242b;color:white;width:70%;margin:12px}</style>
<h1>"""+title+"""</h1>Статические текстуры · вне игры. Нажмите для увеличения.<br><input placeholder="Поиск по пути"><main>"""+''.join(cards)+"""</main><script>document.querySelector('input').oninput=e=>document.querySelectorAll('figure').forEach(x=>x.hidden=!x.innerText.toLowerCase().includes(e.target.value.toLowerCase()));document.querySelectorAll('img').forEach(x=>x.onclick=()=>x.classList.toggle('big'))</script>"""
    (out/(name+'.html')).write_text(view,'utf8')
    print(name,len(data),'entries',len(cards),'textures')
if __name__=='__main__':
    a=argparse.ArgumentParser()
    a.add_argument('out',type=Path)
    a.add_argument('--private-ui',type=Path)
    args=a.parse_args()
    build(args.out,args.private_ui)
