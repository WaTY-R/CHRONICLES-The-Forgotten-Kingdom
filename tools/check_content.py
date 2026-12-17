# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at https://mozilla.org/MPL/2.0/.
"""Cross-check the 0.9.9 skill graph, item gates, shared art and compatibility rules."""
import json
from pathlib import Path
import re
import struct

import compat

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
JAVA = ROOT / 'src/main/java/chronicles'
VEIL = RES / 'veil_chronicles'
DATA = VEIL / 'data/veil_chronicles'
PACK = ROOT / 'resources/ui095'
UI = PACK / 'assets/chronicles_ui'
BRANCHES = ('combat', 'magic', 'farming', 'smithing', 'mining', 'survival')
RANKS = ('apprentice', 'journeyman', 'master')


def read(path):
    return json.loads(path.read_text('utf-8-sig'))


def require(ok, context):
    if not ok:
        raise ValueError(context)


def dimensions(path, width, height):
    with path.open('rb') as stream:
        actual = struct.unpack('>II', stream.read(24)[16:24])
    require(actual == (width, height), (path, actual))


def skills():
    categories = DATA / 'puffish_skills/categories'
    require({d.name for d in categories.iterdir() if d.is_dir()} == set(BRANCHES), categories)
    langs = [read(VEIL / f'assets/veil_chronicles/lang/{locale}.json') for locale in ('en_us','ru_ru')]
    book = (JAVA / 'expansion/TravelBook.java').read_text('utf8')
    ids = re.search(r'IDS\s*=\s*\{([^}]+)\}', book)[1]
    require(json.loads('['+ids+']') == [*BRANCHES, 'none'], 'TravelBook path order')
    for branch in BRANCHES:
        folder = categories / branch
        nodes = read(folder/'skills.json')
        definitions = read(folder/'definitions.json')
        require(set(nodes) == set(definitions) == set(RANKS), branch)
        require(read(folder/'connections.json') == [list(RANKS[:2]), list(RANKS[1:])], branch)
        require(len({(v['x'], v['y']) for v in nodes.values()}) == 3, branch)
        points = [(nodes[key]['x'],nodes[key]['y']) for key in RANKS]
        for (x,y),(xx,yy) in zip(points,points[1:]):
            require(48 <= xx-x <= 96 and abs(yy-y)<=32, (branch,points))
        require(points[-1][0]-points[0][0]+48<=240,branch)
        category = read(folder/'category.json')
        require(category['icon']['data']['texture'] == f'chronicles_ui:textures/gui/emblems/{branch}.png', branch)
        dimensions(UI/f'textures/gui/emblems/{branch}.png', 96, 96)
        require(category['background']['texture'] == 'chronicles_ui:textures/gui/skills_bg.png', branch)
        xp = read(folder/'experience.json')
        require(xp['experience_per_level']['data']['expression'] == '24 + level * 8', branch)
        require(len(xp['sources']) == {'combat':3, 'mining':4, 'survival':1}.get(branch, 0), branch)
        for i, rank in enumerate(RANKS):
            key = f'{branch}_{rank}'
            node, spec = nodes[rank], definitions[rank]
            require(node['definition'] == rank and node.get('root', False) == (i == 0), key)
            require(spec['cost'] == i+1, key)
            for field in ('title','description'):
                label = spec[field]['translate']
                require(all(lang.get(label) for lang in langs), label)
            commands = [r['data']['command'] for r in spec['rewards'] if r['type']=='puffish_skills:command']
            require(commands == [f'function veil_chronicles:unlock/{key}'], key)
            function = (DATA/f'functions/unlock/{key}.mcfunction').read_text('utf8')
            require(spec['title']['translate'] in function, key)
            for state in ('locked','available','affordable','unlocked'):
                path = f'textures/frames/{branch}_{state}.png'
                require(spec['frame']['data'][state] == 'veil_chronicles:'+path, key)
                dimensions(VEIL/'assets/veil_chronicles'/path,96,96)
    print('PASS 6 paths, 18 nodes, costs, XP source counts, 18 functions, 72 frame links')


def gates():
    folder = DATA/'pufferfish_skill_gate_rules'
    expected = set()
    for branch, action, items in [('combat','attack',['sword']), ('mining','break',['pickaxe']),
                                  ('farming','use',['hoe']), ('smithing','equip_armor',['boots','leggings','chestplate','helmet'])]:
        for rank, material in zip(RANKS, ('stone','iron','diamond')):
            if material == 'stone' and branch != 'mining':
                continue
            path = folder/f'{branch}_{rank}.json'
            expected.add(path)
            rule = read(path)
            require(rule['gates'] == [action], path)
            require(rule['skills'] == [{'category':'veil_chronicles:'+branch,'skill':rank}], path)
            require(sorted(rule['items']) == sorted(f'minecraft:{material}_{item}' for item in items), path)
    require(set(folder.glob('*.json')) == expected, folder)
    print('PASS 9 item gates, 15 item IDs and actions')


def assets():
    require(read(PACK/'pack.mcmeta')['pack']['pack_format']==15, 'pack format')
    for name, w, h in [('obsidian',1536,1024), ('mist',768,192), ('crest',128,128),
                       ('relic',72,72), ('steel',72,72), ('bezel',72,72)]:
        dimensions(UI/f'textures/gui/{name}.png', w,h)
    for i in range(7):
        dimensions(UI/f'textures/gui/rank_{i}.png',72,72)
        dimensions(UI/f'textures/item/seal_{i}.png',128,128)
        model = read(PACK/f'assets/chronicles_expansion/models/item/seal_{i}.json')
        require(model['textures']['layer0'] == f'chronicles_ui:item/seal_{i}', i)
    sounds=set()
    for path in PACK.glob('assets/*/sounds.json'):
        for event in read(path).values():
            for entry in event['sounds']:
                name = entry if isinstance(entry,str) else entry['name']
                namespace, sound = name.split(':')
                audio = PACK/f'assets/{namespace}/sounds/{sound}.ogg'
                with audio.open('rb') as stream:
                    require(stream.read(4)==b'OggS', audio)
                sounds.add(name)
    require(len(sounds)==13, sounds)
    mixins = read(RES/'kingdom_ui/chronicles_kingdom.mixins.json')['client']
    code=(JAVA/'kingdom/mixin/Screens.java').read_text('utf8')
    require(sorted(mixins)==sorted(re.findall(r'\bclass\s+(\w+Skin)\b',code)), 'Mixin declarations')
    print('PASS pack metadata, dimensions, 7 seal models, 13 Ogg links,',len(mixins),'Mixin declarations')


def compatibility():
    sample = [{'name':'enlightened_end:ender_smithing_template'},
              {'enchantments':['enlightened_end:frost_aspect','enlightened_end:permafrost_curse']}]
    compat.convert(sample)
    require(sample[0]['name']=='enlightened_end:adamantite_smithing_template', sample)
    require(sample[1]['enchantments']==['minecraft:frost_walker','enlightened_end:permafrost_curse'], sample)
    result=compat.patch('data/example/progression/candelabra.json','{"item":"beautify:lamp_candleabra"}')
    require(result['item']=='beautify:lamp_candelabra_white', result)
    print('PASS synthetic Enlightened and Beautify ID conversions')


if __name__ == '__main__':
    skills()
    gates()
    assets()
    compatibility()
