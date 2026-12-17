# SPDX-License-Identifier: MPL-2.0
"""Private QA recorder for the extracted CHRONICLES handoff. No game launch."""
import argparse, csv, json, sys, re, shutil, datetime
from pathlib import Path
from collections import Counter
ROOT=Path(__file__).resolve().parent
sys.path.insert(0,str(ROOT))
sys.path.insert(0,str(ROOT/'tools'))
import doctor
from doctor import require, checksum
PACK='Chronicles-UI-0.9.9.zip'

def errors(path):
    counts=Counter()
    with path.open(encoding='utf8',errors='replace') as stream:
        for line in stream:
            level=re.search(r'\b(ERROR|FATAL)\b',line)
            if not level:continue
            word=level[1]
            counts[word]+=1
            for tag in ('cdmoveset','epicfight','VillagerWrapper','jei','TrustManager','PKIX','SSLHandshake','Mixin','animation','recipe','loot'):
                if tag.lower() in line.lower():counts[word+'/'+tag]+=1
    return counts

def scenarios(file):
    with file.open(encoding='utf-8-sig',newline='') as f:
        rows=list(csv.reader(f,delimiter=';'))[1:]
    require(len(rows)==53 and all(len(row)==9 and row[0]==str(i) for i,row in enumerate(rows,1)),'QA table')
    return {row[0]:row[-1] for row in rows}

def compare(old,new):
    return {key:new.get(key,0)-old.get(key,0) for key in sorted(set(old)|set(new))}

# Names from the original specification select existing settings, never a sixth preset.
ALIASES={'Performance':'Ultra Lite','Cinematic':'Ultra'}

def prepare(src,dst,preset):
    preset=ALIASES.get(preset,preset)
    from home_check import local
    require(not local()['issues'],'Handoff damaged')
    info=doctor.inspect(src)
    require(info['java17'] and info['forge']=='47.4.28','Java 17 / Prism Forge')
    require(not (doctor.game(src)/'resourcepacks'/PACK).exists(),'Pack already present, check manually')
    doctor.copy_instance(src,dst,ROOT/'build',preset)
    game=doctor.game(dst)
    pack=game/'resourcepacks'/PACK
    pack.parent.mkdir(exist_ok=True)
    with pack.open('xb') as out:out.write((ROOT/PACK).read_bytes())
    require(checksum(pack)==checksum(ROOT/PACK),'UI copy')
    return dict(profile=preset,pack=checksum(pack),modules=doctor.staged(ROOT/'build'))

def record(instance,folder,previous=None,status=None):
    game=doctor.game(instance)
    require(not folder.resolve().is_relative_to(instance.resolve()),'Use a new folder outside the instance')
    latest=game/'logs/latest.log'
    require(latest.is_file(),'No latest.log')
    prior=json.loads((previous/'report.json').read_text('utf8')) if previous else None
    states=scenarios(status or ROOT/'GAME_QA.csv')
    folder.mkdir(parents=True,exist_ok=False)
    hashes={}
    for name in ('latest.log','debug.log'):
        src=game/'logs'/name
        if src.is_file():
            dst=folder/name
            shutil.copyfile(src,dst)
            hashes[name]=checksum(dst)
    current=errors(folder/'latest.log')
    expected=doctor.staged(ROOT/'build')
    def match(path,digest):return path.is_file() and checksum(path)==digest
    report=dict(utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
        version=(ROOT/'REVISION').read_text().strip(),logs=hashes,environment=doctor.inspect(instance),
        config={p.name:checksum(p) for p in (game/'config').glob('chronicles-*.properties') if 'dialogue' not in p.name},
        modules={n:match(game/'mods'/n,h) for n,h in expected.items()},
        pack=match(game/'resourcepacks'/PACK,checksum(ROOT/PACK)),
        errors=current,delta=compare(prior['errors'],current) if prior else None,
        scenarios=states,totals=Counter(states.values()))
    (folder/'report.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),'utf8')
    return dict(errors=current,delta=report['delta'],totals=report['totals'])

if __name__=='__main__':
    cli=argparse.ArgumentParser()
    sub=cli.add_subparsers(dest='mode',required=True)
    p=sub.add_parser('prepare')
    p.add_argument('profile',choices=[*doctor.profile.TUNING,*ALIASES])
    p=sub.add_parser('record')
    p.add_argument('--previous',type=Path)
    p.add_argument('--status',type=Path)
    for cmd in sub.choices.values():
        cmd.add_argument('instance',type=Path)
        cmd.add_argument('destination',type=Path)
    a=cli.parse_args()
    result=prepare(a.instance,a.destination,a.profile) if a.mode=='prepare' else record(a.instance,a.destination,a.previous,a.status)
    print(json.dumps(result,indent=2))
