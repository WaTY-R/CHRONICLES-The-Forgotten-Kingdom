"""Validate tracked assets and inspect reachable Git blobs without printing secrets."""
from pathlib import Path
import json, re, subprocess, tomllib, zlib, struct, collections

def git(*args):
    return subprocess.check_output(['git',*args])

def png(data):
    if data[:8]!=b'\x89PNG\r\n\x1a\n':
        raise ValueError('PNG signature')
    pos=8
    names=[]
    while pos<len(data):
        length,kind=struct.unpack_from('>I4s',data,pos)
        end=pos+8+length
        if zlib.crc32(data[pos+4:end])!=struct.unpack_from('>I',data,end)[0]:
            raise ValueError('PNG CRC')
        if kind==b'IHDR':
            if length!=13 or not all(0<n<=16384 for n in struct.unpack_from('>II',data,pos+8)):
                raise ValueError('PNG dimensions')
        names.append(kind)
        pos=end+4
    if not names or names[0]!=b'IHDR' or b'IDAT' not in names or names[-1]!=b'IEND':
        raise ValueError('incomplete PNG')

def scan():
    secret=re.compile(rb'(?:gh[pousr]_[A-Za-z0-9]{36,}|github_pat_[A-Za-z0-9_]{50,}|sk-[A-Za-z0-9_-]{32,}|AKIA[A-Z0-9]{16}|-----BEGIN (?:OPENSSH |RSA |EC )?PRIVATE KEY-----|(?i:(?:api[_-]?key|password|access_token)\s*[:=]\s*["\x27]?[A-Za-z0-9_.-]{24,}))')
    ids={s.split()[0] for s in git('rev-list','--objects','--all','HEAD').splitlines()}
    ids.update(s.split()[1] for s in git('ls-files','-s').splitlines())
    count=0
    with subprocess.Popen(['git','cat-file','--batch'],stdin=subprocess.PIPE,stdout=subprocess.PIPE) as proc:
        for key in sorted(ids):
            proc.stdin.write(key+b'\n')
            proc.stdin.flush()
            sha,kind,size=proc.stdout.readline().split()
            data=proc.stdout.read(int(size))
            if proc.stdout.read(1)!=b'\n':
                raise ValueError('incomplete object')
            if kind==b'blob':
                count+=1
                if secret.search(data):
                    raise ValueError('possible secret in object '+sha.decode())
        proc.stdin.close()
        if proc.wait()!=0:
            raise ValueError('git cat-file')
    print('Secret patterns checked in',count,'reachable blobs and index objects')

if __name__=='__main__':
    counts=collections.Counter()
    for name in git('ls-files','-z').decode().split('\0'):
        if not name:continue
        path=Path(name)
        if re.search(r'(?i)(?:\.(?:jar|gguf|exe|dll|key|pem|zip|p12|jks)$|(?:^|/)(?:\.env(?:\..*)?|saves|accounts.json|chronicles-dialogue.properties)(?:/|$))',name):
            raise ValueError('private/binary file: '+name)
        try:
            ext=path.suffix.lower()
            if ext in ('.json','.mcmeta'):json.loads(path.read_text('utf-8-sig'))
            elif ext=='.toml':tomllib.loads(path.read_text('utf-8-sig'))
            elif ext=='.png':png(path.read_bytes())
            else:continue
            counts[ext]+=1
        except Exception as e:
            raise ValueError(name) from e
    print('Assets:',dict(counts))
    scan()
    import check_content
    check_content.journals()
    check_content.skills()
    check_content.gates()
    check_content.assets()
    check_content.compatibility()
    import csv
    root=Path(__file__).resolve().parents[1]
    matrix=(root/'docs/REQUIREMENTS_42.md').read_text('utf8').split('## Проверка 0.9.9 по ORIGINAL_TZ.txt')[-1]
    rows=[line.split('|')[1:-1] for line in matrix.splitlines() if re.match(r'^\|\d+\|',line)]
    with (root/'STATUS_42.csv').open(encoding='utf-8-sig',newline='') as stream:
        if rows!=list(csv.reader(stream,delimiter=';'))[1:] or len(rows)!=42:
            raise ValueError('Requirements and CSV differ')
    start=7
    for index,row in enumerate(rows,1):
        first,last=map(int,row[2].split('–'))
        if len(row)!=8 or int(row[0])!=index or first!=start or last<first:
            raise ValueError('Invalid requirement '+str(index))
        start=last+1
    if start!=915:raise ValueError('Incomplete specification')
    print('PASS 42 requirements, matching CSV, original lines 7-914')
