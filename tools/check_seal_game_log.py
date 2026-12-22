"""Verify recorded live-game seal snapshots and completed resource reloads."""
from pathlib import Path
import re,sys,json
def check(text,mode):
 stages=['before','respawn','nether','overworld','after-reload'] if mode=='life' else ['before','respawn','overworld','after-reload']
 lines=text.split('begin '+mode)[-1]
 for stage in stages:
  match=re.search(r' '+stage+r' seals=\[([^]]+)\] foreign=(\d+) pending=(\d+) chapter=(\d+) charter=(\d+) dim=([^\s]+)',lines)
  if not match:raise ValueError('Missing snapshot '+stage)
  counts=[int(x) for x in match[1].split(',')]
  if len(counts)!=7 or any(x not in (0,1) for x in counts) or match[2]!='0' or match[4]!='7' or match[5]!='2':raise ValueError('Seal mismatch '+stage)
  missing=sum(1<<i for i,x in enumerate(counts) if x==0)
  if int(match[3])!=missing:raise ValueError('Incomplete recovery queue '+stage)
  if stage in ('before','after-reload') and missing:raise ValueError('Seals not fully delivered '+stage)
  if stage=='nether' and match[6]!='minecraft:the_nether':raise ValueError('No dimension transition')
 if mode=='restart' and 'foreign seal retained=true' not in lines:raise ValueError('Foreign owner check missing')
 if 'reload end null' not in lines or 'DONE '+mode not in lines:raise ValueError('Incomplete reload or run')
 return mode+' PASS seven owner-bound seals, no duplicate, chapter and charter retained'
if __name__=='__main__':
 p=Path(sys.argv[1]);print(check(p.read_text('utf8'),sys.argv[2]))



