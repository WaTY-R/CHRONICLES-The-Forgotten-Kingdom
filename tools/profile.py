"""Apply a preset to a closed Prism instance. Only changes client/config options."""
from pathlib import Path
import argparse,json, re, tempfile, datetime

PRESETS=json.loads((Path(__file__).resolve().parents[1]/'docs/PROFILES_098.json').read_text('utf8'))['profiles']
# min recommended RAM, heap MiB, worker count, particle mode, discovery interval
TUNING={'Ultra Lite':(8,4096,2,2,240),'Lite':(12,5120,2,1,200),'Balanced':(16,7168,3,1,140),
        'High':(24,8192,4,0,100),'Ultra':(32,10240,5,0,100)}

def edit(raw,values,sep='='):
    text=raw.decode('utf8')
    for key,value in values.items():
        pattern=r'(?m)^'+re.escape(key)+re.escape(sep)+r'[^\r\n]*'
        line=key+sep+str(value)
        if re.search(pattern,text):text=re.sub(pattern,lambda m:line,text)
        else:text=text.rstrip('\r\n')+'\n'+line+'\n'
    return text.encode('utf8')

def general_section(raw):
    # Prism uses QSettings. Appending keys at EOF may put them under a different group.
    sections=list(re.finditer(rb'(?m)^\[([^\]\r\n]+)\][ \t]*\r?$',raw))
    if not sections:return b'',raw,b''
    positions=[i for i,m in enumerate(sections) if m[1]==b'General']
    if len(positions)!=1:raise ValueError('Нужна одна секция [General] в instance.cfg')
    i=positions[0]
    start=sections[i].start()
    end=sections[i+1].start() if i+1<len(sections) else len(raw)
    return raw[:start],raw[start:end],raw[end:]

def atomic(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=path.parent,delete=False) as f:
        tmp=Path(f.name)
        f.write(data)
    try:tmp.replace(path)
    finally:tmp.unlink(missing_ok=True)

def plan(root,name,ai=None):
    root=root.resolve(strict=True)
    game=next((root/x for x in ('minecraft','.minecraft') if (root/x/'mods').is_dir()),None)
    if not game or not (root/'instance.cfg').is_file():raise ValueError('Нужна папка экземпляра Prism с instance.cfg')
    if not list((game/'mods').glob('chronicles-expansion-0.9.9*.jar')):raise ValueError('Нужен профиль Chronicles 0.9.9')
    p=PRESETS[name]
    ram,heap,workers,particles,period=TUNING[name]
    if name=='Ultra Lite' and ai not in (None,'off'):raise ValueError('Ultra Lite работает без модели')
    ai=ai or ('off' if name=='Lite' else p['dialogueModel'])
    files={}
    def change(path,values,sep='='):
        if path.is_symlink() or not path.resolve().is_relative_to(root):raise ValueError('Ссылка вне профиля')
        old=path.read_bytes() if path.exists() else None
        files[path]=(old,edit(old or b'',values,sep))
    cfg=root/'instance.cfg'
    if cfg.is_symlink():raise ValueError('Ссылка на instance.cfg')
    original=cfg.read_bytes()
    prefix,general,suffix=general_section(original)
    raw=general.decode('utf8')
    if len(re.findall(r'(?m)^JvmArgs=',raw))>1:raise ValueError('Несколько строк JvmArgs')
    args=re.search(r'(?m)^JvmArgs=(.*)$',raw)
    opts=args.group(1).strip().strip('"') if args else ''
    if re.search(r'(^|\s)-Xm[xs]',opts):raise ValueError('Уберите ручные -Xmx и -Xms перед сменой профиля')
    opts=re.sub(r'(?<!\S)-Dmax\.bg\.threads=\d+\b','',opts).strip()
    if re.search(r'(?mi)^OverrideJavaArgs=false\s*$',raw):raise ValueError('Включите индивидуальные настройки Java')
    values=dict(OverrideMemory='true',MinMemAlloc=1024,MaxMemAlloc=heap,OverrideJavaArgs='true',
                    JvmArgs='"'+(opts+' -Dmax.bg.threads='+str(workers)).strip()+'"')
    files[cfg]=(original,prefix+edit(general,values)+suffix)
    change(game/'options.txt',dict(renderDistance=p['renderDistance'],simulationDistance=p['simulationDistance'],
        graphicsMode=int(p['graphics']=='fancy'),particles=particles,
        entityDistanceScaling=min(1.5,p['npcRenderRadius']/32),biomeBlendRadius=min(5,workers-1)),':')
    config=game/'config'
    shader=config/'oculus.properties'
    data=shader.read_text('utf8') if shader.exists() else ''
    match=re.search(r'(?m)^shaderPack=([^\r\n]+)',data)
    if p['shaders'] and (not match or not (game/'shaderpacks'/Path(match[1]).name).is_file()):
        raise ValueError('Не найден выбранный шейдер Oculus')
    change(shader,{'enableShaders':str(p['shaders']).lower()})
    change(config/'chronicles-effects.properties',dict(fog=str(ram>=16).lower(),particles=str(ram>=24).lower(),motion=str(ram>=12).lower()))
    dialogue=config/'chronicles-dialogue.properties'
    props=dict(scriptedOnly=str(ai=='off').lower(),startLocalModel=str(ai!='off').lower())
    if ai!='off':
        original=dialogue.read_text('utf8') if dialogue.exists() else ''
        match=re.search(r'(?m)^model=([^\r\n]+)',original)
        folder=Path(match[1]).parent if match else Path('chronicles-ai')
        model=folder/('qwen-'+ai.lower()+'.gguf')
        exe=re.search(r'(?m)^llama=([^\r\n]+)',original)
        if not (game/model).is_file() or not exe or not (game/exe[1]).is_file():raise ValueError('Нет локальной модели или llama-server. Выберите --ai off')
        props.update(model=model.as_posix(),gpu=str(ram>=16).lower())
    change(dialogue,props)
    change(config/'chronicles-performance.properties',dict(discoveryTicks=period,townChecks=p['maxTownUpdatesPerTick'],npcRadius=p['npcRenderRadius']))
    return files

def apply(files,backup):
    backup.mkdir(parents=True,exist_ok=False)
    done=[]
    try:
        for path,(old,data) in files.items():
            if old==data:continue
            if old is not None:(backup/path.name).write_bytes(old)
            if (path.read_bytes() if path.exists() else None)!=old:raise ValueError('Настройки изменились, закройте игру')
            atomic(path,data)
            done.append(path)
    except BaseException:
        for path in reversed(done):
            old=files[path][0]
            if old is None:path.unlink(missing_ok=True)
            else:atomic(path,old)
        raise

if __name__=='__main__':
    a=argparse.ArgumentParser()
    a.add_argument('instance',type=Path,help='Папка экземпляра с instance.cfg')
    a.add_argument('preset',choices=list(TUNING))
    a.add_argument('--ai',choices=['off','1.5B','3B'])
    a.add_argument('--apply',action='store_true',help='Записать настройки при закрытой игре')
    x=a.parse_args()
    changes=plan(x.instance,x.preset,x.ai)
    print(x.preset,'RAM recommendation (GB)',TUNING[x.preset][0],list(p.name for p in changes))
    if x.apply:
        # Keep private backups outside the instance and any export of it.
        dest=Path.home()/'ChroniclesBackups'/(datetime.datetime.now().strftime('%Y%m%d-%H%M%S-%f'))
        apply(changes,dest)
        print('Backup:',dest)
