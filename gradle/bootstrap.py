"""Checksum-gated bootstrap. No launcher account or existing Minecraft instance required."""
import concurrent.futures, hashlib, json, os, subprocess, sys, tempfile, zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent
CACHE=ROOT/'.chronicles'
def digest(p,h):
    with p.open('rb') as f:
        return hashlib.file_digest(f,'sha256' if len(h)==64 else 'sha1').hexdigest()
def fetch(p,url,h):
    if p.is_file() and digest(p,h)==h:
        return
    p.parent.mkdir(parents=True,exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=p.parent,delete=False) as tmp:
        file=Path(tmp.name)
    try:
        subprocess.run(['curl','-fsSL','--proto','=https','--proto-redir','=https','--retry','3','--connect-timeout','20','--max-time','240',url,'-o',str(file)],check=True)
        if digest(file,h)!=h:
            raise ValueError('Checksum mismatch: '+p.name)
        file.replace(p)
    finally:
        file.unlink(missing_ok=True)
def prepare():
    deps=json.loads((ROOT/'gradle/dependencies.json').read_text('utf8'))
    def dep(key):
        if Path(key).name!=key:raise ValueError(key)
        sub=('client/versions/1.20.1' if key.startswith('1.20.1.') else '.' if key=='installer.jar' else 'deps')
        fetch(CACHE/sub/key,*deps[key])
    with concurrent.futures.ThreadPoolExecutor(5) as pool:list(pool.map(dep,deps))
    client=CACHE/'client'
    stamp=client/'.installed'
    libs=client/'libraries'
    paths=['net/minecraft/client/1.20.1-20230612.114412/client-1.20.1-20230612.114412-srg.jar']
    paths += ['net/minecraftforge/forge/1.20.1-47.4.28/forge-1.20.1-47.4.28-'+suffix+'.jar' for suffix in ['client','universal']]
    lock=deps['installer.jar'][1]
    if not (stamp.exists() and stamp.read_text()==lock and all(zipfile.is_zipfile(libs/n) for n in paths)):
        (client/'launcher_profiles.json').write_text('{"profiles":{}}','utf8')
        java=str(Path(os.environ['JAVA_HOME'])/'bin/java') if os.environ.get('JAVA_HOME') else 'java'
        with (CACHE/'install.log').open('w') as log:
            result=subprocess.run([java,'-jar','installer.jar','--installClient','client'],cwd=CACHE,stdout=log,stderr=subprocess.STDOUT)
        if result.returncode or not all(zipfile.is_zipfile(libs/n) for n in paths):
            print((CACHE/'install.log').read_text(errors='replace')[-2000:])
            raise RuntimeError('Forge installation failed')
        stamp.write_text(lock)
if __name__=='__main__':
    if sys.argv[1]=='wrapper':
        fetch(ROOT/'gradle/wrapper/gradle-wrapper.jar','https://raw.githubusercontent.com/gradle/gradle/v8.10.2/gradle/wrapper/gradle-wrapper.jar','2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046')
    elif sys.argv[1]=='prepare':prepare()
    else:raise ValueError('unknown action')
