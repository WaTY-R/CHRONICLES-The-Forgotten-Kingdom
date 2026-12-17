# SPDX-License-Identifier: MPL-2.0
import json,tempfile,zipfile
from pathlib import Path
import doctor as d

def jar(p,key,version='0.9.9'):
    with zipfile.ZipFile(p,'w') as z:
        z.writestr('META-INF/mods.toml',f'[[mods]]\nmodId="{key}"\nversion="{version}"\n')

def reject(fn):
    try:fn()
    except (ValueError,zipfile.BadZipFile):return
    raise AssertionError('expected rejection')

with tempfile.TemporaryDirectory() as temp:
    base=Path(temp)
    src=base/'src'
    mods=src/'minecraft/mods'
    mods.mkdir(parents=True)
    (src/'instance.cfg').write_text('[General]\nJvmArgs=""\n')
    meta=src/'mmc-pack.json'
    meta.write_text(json.dumps(dict(components=[dict(uid='net.minecraft',version='1.20.1'),dict(uid='net.minecraftforge',version='47.4.28')])))
    for k in d.REQUIRED:jar(mods/(k+'.jar'),k)
    build=base/'build'
    libs=build/'libs'
    libs.mkdir(parents=True)
    hashes=[]
    for k,name in d.OWN.items():
        jar(libs/name,k,'1.0.1' if k=='veil_chronicles' else '0.9.9')
        hashes.append(d.checksum(libs/name)+'  '+name)
    (build/'SHA256SUMS').write_text('\n'.join(hashes))
    old=mods/'chronicles-expansion-old.jar'
    jar(old,'chronicles_expansion','0.9.8')
    backup=d.checksum(old)
    dest=base/'qa'
    d.copy_instance(src,dest,build,'Lite')
    assert not d.inspect(dest)['issues'] and not d.inspect(dest)['missing']
    assert 'client UI on server' in d.inspect(dest,True)['issues']
    assert (d.game(dest)/'config/chronicles-performance.properties').is_file()
    assert d.checksum(old)==backup and not (d.game(dest)/'mods'/old.name).exists()
    reject(lambda:d.copy_instance(src,dest,build))
    reject(lambda:d.copy_instance(src,src/'bad',build))
    d.copy_instance(src,base/'restored')
    assert d.checksum(base/'restored/minecraft/mods'/old.name)==backup
    jar(mods/'duplicate.jar','mca')
    assert 'duplicate mca' in d.inspect(src)['issues']
    reject(lambda:d.copy_instance(src,base/'bad',build))
    assert not (base/'bad').exists()
    (mods/'duplicate.jar').write_bytes(b'bad')
    assert any('BadZipFile' in x for x in d.inspect(src)['issues'])
    meta.write_text(meta.read_text().replace('47.4.28','47.3.0'))
    assert 'Minecraft/Forge' in d.inspect(src)['issues']
    (build/'SHA256SUMS').write_text('\n'.join(hashes).replace(hashes[0][:64],'0'*64))
    reject(lambda:d.staged(build))
    print('PASS copy-only update, backup, restore, profile, duplicates, wrong Forge, server UI, CRC, hash rejection')
