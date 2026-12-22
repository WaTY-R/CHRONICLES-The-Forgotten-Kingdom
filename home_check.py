"""Private QA tool. Run python home_check.py [instance] [--server]. Writes only stdout."""
# SPDX-License-Identifier: MPL-2.0
import sys, re, zipfile, hashlib, json, argparse, tomllib
from pathlib import Path
ROOT=Path(__file__).resolve().parent
sys.path.insert(0,str(ROOT/'tools'))
import doctor
from verify import png

def unique(pairs):
    obj={}
    for k,v in pairs:
        if k in obj:raise ValueError('duplicate JSON key')
        obj[k]=v
    return obj

def local():
    errors=[]
    sums=(ROOT/'SHA256SUMS').read_text('utf8').splitlines()
    for line in sums:
        expected,name=line.split('  ',1)
        path=(ROOT/name).resolve()
        if not path.is_relative_to(ROOT) or not path.is_file() or doctor.checksum(path)!=expected:
            errors.append('checksum '+name)
    for p in (ROOT/'src/main/resources').rglob('*'):
        try:
            if p.suffix in ('.json','.mcmeta'):json.loads(p.read_bytes(),object_pairs_hook=unique)
            if p.suffix=='.toml':tomllib.loads(p.read_text('utf-8-sig'))
            if p.suffix=='.png':png(p.read_bytes())
        except Exception:errors.append('data '+p.relative_to(ROOT).as_posix())
    try:
        doctor.staged(ROOT/'build')
        with zipfile.ZipFile(ROOT/'Chronicles-UI-0.9.9.zip') as z:
            if z.testzip():errors.append('UI CRC')
            for p in z.namelist():
                b=z.read(p)
                if p.endswith('.png'):png(b)
                if p.endswith(('.json','.mcmeta')):json.loads(b,object_pairs_hook=unique)
                if p.endswith('.ogg') and not (b.startswith(b'OggS') and b'vorbis' in b[:128]):errors.append('audio '+p)
    except Exception as exc:errors.append('package '+type(exc).__name__)
    return dict(checked=len(sums),issues=errors)

def providers(folder):
    findings=[]
    for p in sorted((folder/'mods').glob('*.jar')):
        counters={}
        try:
            with zipfile.ZipFile(p) as z:
                for name in z.namelist():
                    low=name.lower()
                    key=None
                    if low.startswith('assets/cdmoveset/'):
                        key='cdmoveset'
                        if re.search('[^a-z0-9_/.-]',name):counters['invalid_path']=counters.get('invalid_path',0)+1
                    elif low.endswith('/textures/block/magic_injector.png'):key='injector_texture'
                    elif any(s in low for s in ('commonality','fantasyfurniture','apexcore')) and low.endswith('.jar'):key='nested_trust_candidate'
                    elif low.endswith('.mixins.json') and z.getinfo(name).file_size<262144:
                        obj=json.loads(z.read(name))
                        if 'minVersion' not in obj:key='mixin_no_minVersion'
                    elif low.startswith('data/') and ('/recipes/' in low or '/loot_tables/' in low) and low.endswith('.json') and z.getinfo(name).file_size<1048576:
                        try:json.loads(z.read(name),object_pairs_hook=unique)
                        except ValueError:key='recipe_or_loot_json'
                    if key:counters[key]=counters.get(key,0)+1
        except Exception as exc:counters['inspection_incomplete']=type(exc).__name__
        if counters:findings.append([p.name,doctor.checksum(p),counters])
    return findings

if __name__=='__main__':
    arg=argparse.ArgumentParser()
    arg.add_argument('instance',type=Path,nargs='?')
    arg.add_argument('--server',action='store_true')
    a=arg.parse_args()
    report={'handoff':local()}
    if a.instance:
        report['environment']=doctor.inspect(a.instance,a.server)
        report['candidates']=providers(doctor.game(a.instance))
    print(json.dumps(report,indent=2,ensure_ascii=True))
    if report['handoff']['issues']:raise SystemExit(1)
