"""Fetch an explicitly selected, hash-pinned Modrinth file to a staging folder. No auto-install."""
from pathlib import Path
from urllib.parse import urlsplit
import argparse, json, re, sys
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'gradle'))
from bootstrap import fetch, ROOT, digest

def validate(name, row):
    uri=urlsplit(row['url'])
    if not (re.fullmatch(r'[A-Za-z0-9_-]+',row['project']) and re.fullmatch(r'[A-Za-z0-9_-]+',row['id'])
            and re.fullmatch(r'[0-9a-f]{64}',row['sha256'])
            and uri.scheme=='https' and uri.netloc=='cdn.modrinth.com' and not uri.query and not uri.fragment
            and uri.path.startswith('/data/'+row['project']+'/versions/'+row['id']+'/')
            and uri.path.endswith('.jar') and '..' not in uri.path
            and not re.search(r'[\\/:*?"<>|\x00-\x1f]',name) and name.endswith('.jar')):
        raise ValueError('Invalid manifest entry: '+name)

if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('--version',help='Exact version id from docs/modrinth.json')
    args=parser.parse_args()
    index=json.loads((ROOT/'docs/modrinth.json').read_text('utf8'))
    for name,row in index.items():validate(name,row)
    if not args.version:
        print(len(index),'manifest entries validated. No files downloaded.')
        sys.exit(0)
    matches=[(k,v) for k,v in index.items() if v['id']==args.version]
    if len(matches)!=1:parser.error('Unknown or ambiguous version')
    name,row=matches[0]
    dest=ROOT/'.chronicles'/'staging'/name
    if dest.exists() and digest(dest,row['sha256'])!=row['sha256']:
        raise FileExistsError('Existing file differs, preserving it')
    fetch(dest,row['url'],row['sha256'])
    print('Verified',name,row['sha256'])
