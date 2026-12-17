"""Read-only acceptance check for the private two-run workstation probe."""
from pathlib import Path
import argparse, re

def check(before, after, events):
    marker = 'jeresources.util.VillagersHelper.getPoiBlocks'
    broken = 'jeresources.jei.villager.VillagerWrapper@'
    if marker not in before or broken not in before or 'NoSuchElementException' not in before:
        raise ValueError('Missing JER baseline stack')
    if any(s in after for s in (broken, marker, 'Mixin apply failed', 'InjectionError')):
        raise ValueError('Broken villager ingredients or failed injection')
    for log in (before, after):
        if 'All dimensions are saved' not in log or 'jeresources' not in log:
            raise ValueError('Incomplete world or JER startup')
    match = re.search(r'JER jobs=(\d+) no-site=(\d+) errors=(\d+)', events)
    if not match:
        raise ValueError('No registry probe')
    jobs, absent, errors = map(int, match.groups())
    if not 0 < absent < jobs or errors or len(re.findall(r' no POI \S+', events)) != absent:
        raise ValueError('Incomplete POI coverage or unexpected result')
    return dict(jobs=jobs, with_site=jobs-absent, no_site=absent, errors=errors)

if __name__ == '__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('baseline',type=Path)
    parser.add_argument('retest',type=Path)
    parser.add_argument('events',type=Path)
    args=parser.parse_args()
    print(check(*(p.read_text('utf8',errors='replace') for p in (args.baseline,args.retest,args.events))))
