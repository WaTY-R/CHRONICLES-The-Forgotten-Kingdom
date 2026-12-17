"""Create a private data overlay for exact installed mod builds. Never write to JARs."""
import hashlib, json, sys, tempfile, zipfile
from pathlib import Path

LOCK=json.loads(Path(__file__).with_name('compat-lock.json').read_text('utf8'))
EFFECTS=dict(jump_boost=8,luck=26,nausea=9,resistance=11,absorption=22,regeneration=10)

def convert(node):
    if isinstance(node,list):
        for child in node:convert(child)
    if not isinstance(node,dict):return
    if node.get('function')=='minecraft:set_components':
        comp=node.pop('components')
        contents=comp['minecraft:potion_contents']
        effects=[]
        for fx in contents['custom_effects']:
            ident=EFFECTS[fx['id'].split(':')[1]]
            effects.append('{Id:%db,Amplifier:%db,Duration:%d}'%(ident,fx.get('amplifier',0),fx['duration']))
        tag='{Potion:"minecraft:water",CustomPotionColor:%d,CustomPotionEffects:[%s]}'%(contents['custom_color'],','.join(effects))
        node.update(function='minecraft:set_nbt',tag=tag)
    if node.get('name')=='enlightened_end:ender_smithing_template':
        node['name']='enlightened_end:adamantite_smithing_template'
    if node.get('enchantments')==['enlightened_end:frost_aspect','enlightened_end:permafrost_curse']:
        node['enchantments']=['minecraft:frost_walker','enlightened_end:permafrost_curse']
    for child in node.values():convert(child)

def patch(path,original):
    if path.endswith('/progression/candelabra.json'):
        original=original.replace('beautify:lamp_candleabra','beautify:lamp_candelabra_white')
    obj=json.loads(original)
    if '/tags/' in path:
        values=obj['values']
        if 'cerulean_stalk_blocks' in path:
            values=[v.replace('cerulean_stalk_block','cerulean_log') for v in values]
        else:
            values=[{'id':v,'required':False} if isinstance(v,str) else
                    dict(v,required=False) if v['id'].startswith('potionbundles:') else v for v in values]
        obj.update(values=values,replace=True)
    if path.endswith('/curios/entities/modifier.json'):
        obj['slots'].remove('talisman')
    convert(obj)
    return obj

def build(root):
    target=root/'config'/'chronicles-compat-099'
    mods=root/'mods'
    if target.exists():raise FileExistsError('Existing overlay preserved: '+str(target))
    if not mods.is_dir():raise ValueError('Missing mods folder')
    files={}
    for jar,expected in LOCK.items():
        p=mods/jar
        with p.open('rb') as f:
            if hashlib.file_digest(f,'sha256').hexdigest()!=expected:raise ValueError('Wrong version '+jar)
        with zipfile.ZipFile(p) as archive:
            for n in archive.namelist():
                if not n.startswith('data/') or not n.endswith('.json'):continue
                if (n.endswith(('/collections/ancient_aether_biomes.json','/collections/aether_redux_biomes.json',
                               '/lunch_basket_blacklist.json','/progression/candelabra.json',
                               '/tags/items/cerulean_stalk_blocks.json','/olympic_citadel_supply.json',
                               '/sacrifice_statue_gift.json','/relics/curios/entities/modifier.json'))
                    or n in {f'data/fabric/tags/blocks/mineable/needs_tool_level_{i}.json' for i in range(4)}):
                    files[n]=patch(n,archive.read(n).decode())
    if len(files)!=12:raise ValueError(sorted(files))
    files['pack.mcmeta']={'pack':{'pack_format':15,'description':'Chronicles 0.9.9 В· local compatibility'}}
    target.parent.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=target.parent) as temp:
        base=Path(temp)/'new'
        for name,data in files.items():
            file=base/name
            file.parent.mkdir(parents=True,exist_ok=True)
            file.write_text(json.dumps(data,ensure_ascii=False,indent=2),'utf8')
        base.rename(target)
    print('Validated 6 SHA-256, generated',len(files)-1,'local overrides')

if __name__=='__main__':build(Path(sys.argv[1]))
