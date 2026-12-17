# SPDX-License-Identifier: MPL-2.0
"""Local diagnostics and copy-only staging. Run from a trusted source checkout."""
import argparse,collections,ctypes,json,os,re,shutil,stat,subprocess,tempfile,tomllib,zipfile
from pathlib import Path
import compat,fetch_mod,profile

ROOT=Path(__file__).resolve().parents[1]
INDEX=json.loads((ROOT/'docs/modrinth.json').read_text('utf8'))
OWN={'chronicles_expansion':'chronicles-expansion-0.9.9.jar',
     'chronicles_civilizations':'chronicles-civilizations-0.9.9.jar',
     'chronicles_kingdom':'chronicles-kingdom-ui-0.9.9.jar',
     'veil_chronicles':'veil-chronicles-1.0.1.jar'}
REQUIRED={'patchouli','puffish_skills','irons_spellbooks','mca','ftbquests'}
def require(ok,msg):
    if not ok:raise ValueError(msg)

def memory():
    if os.name=='nt':
        class Status(ctypes.Structure):
            _fields_=[('length',ctypes.c_uint32),('load',ctypes.c_uint32)]+[(k,ctypes.c_uint64) for k in 'abcdefg']
        m=Status()
        m.length=ctypes.sizeof(m)
        if ctypes.windll.kernel32.GlobalMemoryStatusEx(ctypes.byref(m)):return m.a,m.b
    elif hasattr(os,'sysconf'):
        try:return tuple(os.sysconf(x)*os.sysconf('SC_PAGE_SIZE') for x in ('SC_PHYS_PAGES','SC_AVPHYS_PAGES'))
        except (ValueError,OSError):pass
    return 0,0

def java17():
    home=os.getenv('JAVA_HOME')
    exe=str(Path(home)/'bin'/('java.exe' if os.name=='nt' else 'java')) if home else shutil.which('java')
    if not exe:return False
    try:
        r=subprocess.run([exe,'-version'],capture_output=True,timeout=10)
        return r.returncode==0 and bool(re.search(rb'version "17[."]',r.stderr+r.stdout))
    except (OSError,subprocess.TimeoutExpired):return False

def game(root):
    hits=[p for p in [root,root/'minecraft',root/'.minecraft'] if (p/'mods').is_dir()]
    require(len(hits)==1,'Expected exactly one mods directory')
    return hits[0]

def ids(path):
    with zipfile.ZipFile(path) as z:
        names=z.namelist()
        require(len(set(names))==len(names) and sum(i.file_size for i in z.infolist())<1024**3,'Duplicate ZIP path or size')
        require(z.testzip() is None,'Bad CRC')
        if 'META-INF/mods.toml' not in names:return {}
        obj=tomllib.loads(z.read('META-INF/mods.toml').decode('utf-8-sig'))
        mods=obj.get('mods',[])
        result={m['modId']:m.get('version','?') for m in mods}
        require(len(result)==len(mods),'Duplicate modId')
        return result

def checksum(p):return fetch_mod.digest(p,'0'*64)
def inspect(root,server=False):
    folder=game(root)
    installed=collections.defaultdict(list)
    errors=[]
    unverified=[]
    for p in sorted((folder/'mods').glob('*.jar')):
        try:
            found=ids(p)
            if not found and p.name in OWN.values():errors.append('No metadata '+p.name)
            for key,version in found.items():installed[key].append([p.name,version])
            if p.name in INDEX:
                if checksum(p)!=INDEX[p.name]['sha256']:errors.append('SHA256 '+p.name)
            elif p.name not in OWN.values():unverified.append(p.name)
        except Exception as exc:errors.append(type(exc).__name__+' '+p.name)
    for key,entries in installed.items():
        if len(entries)>1:errors.append('duplicate '+key)
        if key in OWN and entries[0][1]!=('1.0.1' if key=='veil_chronicles' else '0.9.9'):
            errors.append('version '+key)
    needed=REQUIRED|set(OWN)
    if server:
        needed.remove('chronicles_kingdom')
        if 'chronicles_kingdom' in installed:errors.append('client UI on server')
    for p in (folder/'config').glob('*.toml'):
        try:tomllib.loads(p.read_text('utf-8-sig'))
        except (ValueError,OSError):errors.append('TOML '+p.name)
    forge='unknown'
    meta=root/'mmc-pack.json'
    if meta.is_file():
        try:
            components=json.loads(meta.read_text('utf-8-sig'))['components']
            def version(uid):
                values=[v['version'] for v in components if v['uid']==uid]
                require(len(values)==1,uid)
                return values[0]
            forge=version('net.minecraftforge')
            if version('net.minecraft')!='1.20.1' or forge!='47.4.28':errors.append('Minecraft/Forge')
        except (ValueError,KeyError,TypeError):errors.append('mmc-pack.json')
    total,free=memory()
    recommendation=next((k for k,v in reversed(list(profile.TUNING.items())) if total>=v[0]*2**30 and free>=v[1]*2**20),None)
    log=folder/'logs/latest.log'
    counts=collections.Counter()
    if log.is_file():
        with log.open(encoding='utf8',errors='replace') as stream:
            for line in stream:
                if re.search('ERROR|FATAL|Exception|invalid path',line,re.I):
                    for term in ('mixin','cdmoveset','epicfight','TrustManager','VillagerWrapper','jei','SSLHandshake','PKIX','recipe','loot','animation'):
                        if term.lower() in line.lower():counts[term]+=1
    return dict(java17=java17(),ram=total,available=free,freeDisk=shutil.disk_usage(root).free,
        suggested= recommendation,forge=forge,missing=sorted(needed-installed.keys()),issues=errors,
        mods=installed,unverified=sorted(set(unverified)),logCounts=counts)

def staged(build):
    table={}
    for line in (build/'SHA256SUMS').read_text('ascii').splitlines():
        digest,name=line.split()
        require(name in OWN.values() and name not in table and re.fullmatch('[a-f0-9]{64}',digest),'Unexpected manifest')
        table[name]=digest
    for key,name in OWN.items():
        p=build/'libs'/name
        require(name in table and checksum(p)==table[name] and set(ids(p))=={key},'Invalid module '+name)
    return table

def guard(root):
    size=0
    for p in [root,*root.rglob('*')]:
        s=p.lstat()
        require(not p.is_symlink() and not getattr(s,'st_file_attributes',0)&0x400 and
                (stat.S_ISREG(s.st_mode) or stat.S_ISDIR(s.st_mode)),'Links or special files')
        size+=s.st_size
    return size

def copy_instance(root,dest,build=None,preset=None,versions=(),overlay=False):
    require(not root.is_symlink() and not getattr(root.lstat(),'st_file_attributes',0)&0x400,'Source link')
    root=root.resolve(strict=True)
    dest=dest.absolute()
    require(dest.name not in ('','.','..') and dest.parent.resolve(strict=True)==root.parent and
            not dest.exists() and not dest.is_symlink(),'Choose a new sibling directory')
    need=guard(root)
    if build:
        require((root/'instance.cfg').is_file() and game(root)!=root,'Prism copy only')
        before=inspect(root)
        require(before['java17'] and before['forge']=='47.4.28' and 'Minecraft/Forge' not in before['issues'],'Java 17 and confirmed Forge required')
        staged(build)
        need+=sum((build/'libs'/n).stat().st_size for n in OWN.values())
    require(shutil.disk_usage(root.parent).free>need+64*2**20,'Disk space')
    with tempfile.TemporaryDirectory(dir=root.parent) as tmp:
        stage=Path(tmp)/'copy'
        shutil.copytree(root,stage)
        if build:
            mods=game(stage)/'mods'
            for p in mods.glob('*.jar'):
                found=set(ids(p))
                if found.intersection(OWN):
                    require(len(found)==1 and p.name.startswith(('chronicles-','veil-chronicles-')),'Unexpected module container')
                    p.unlink()
            for name,expected in staged(build).items():
                target=mods/name
                require(not target.exists(),'Unrelated file '+name)
                shutil.copyfile(build/'libs'/name,target)
                require(checksum(target)==expected,name)
            for version in versions:
                hits=[(n,r) for n,r in INDEX.items() if r['id']==version]
                require(len(hits)==1,'Unknown version')
                name,row=hits[0]
                fetch_mod.validate(name,row)
                require(not (mods/name).exists(),'Already present')
                fetch_mod.fetch(mods/name,row['url'],row['sha256'])
                require(checksum(mods/name)==row['sha256'],'Dependency checksum')
            if overlay:compat.build(game(stage))
            if preset:profile.apply(profile.plan(stage,preset,'off'),Path(tmp)/'settings')
            report=inspect(stage)
            require(not report['issues'] and not report['missing'],str((report['issues'],report['missing'])))
        require(not dest.exists(),'Destination changed')
        stage.rename(dest)

if __name__=='__main__':
    cli=argparse.ArgumentParser()
    cli.add_argument('source',type=Path)
    cli.add_argument('--server',action='store_true')
    cli.add_argument('--copy',type=Path)
    cli.add_argument('--restore',type=Path)
    cli.add_argument('--build',type=Path)
    cli.add_argument('--profile',choices=profile.TUNING)
    cli.add_argument('--version',action='append',default=[])
    cli.add_argument('--compat',action='store_true')
    a=cli.parse_args()
    if a.copy or a.restore:
        require(not a.server and bool(a.copy)!=bool(a.restore),'Choose one client operation')
        if a.copy:require(a.build,'Specify --build')
        else:require(not (a.build or a.profile or a.version or a.compat),'Restore only')
        copy_instance(a.source,a.copy or a.restore,a.build,a.profile,a.version,a.compat)
    else:require(not(a.build or a.profile or a.version or a.compat),'Specify --copy')
    print(json.dumps(inspect(a.copy or a.restore or a.source,a.server),indent=2))
