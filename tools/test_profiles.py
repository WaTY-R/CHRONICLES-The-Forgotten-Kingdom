"""Run with python tools/test_profiles.py. No real instance is used."""
import tempfile
from pathlib import Path
from profile import plan, apply, PRESETS

with tempfile.TemporaryDirectory() as tmp:
    base=Path(tmp)
    root=base/'instance'
    game=root/'minecraft'
    for sub in ['mods','config','shaderpacks','chronicles-ai']:(game/sub).mkdir(parents=True)
    (game/'mods/chronicles-expansion-0.9.9.jar').touch()
    (game/'shaderpacks/Example.zip').touch()
    (game/'config/oculus.properties').write_text('shaderPack=Example.zip\n')
    for name in ['llama-server.exe','qwen-1.5b.gguf','qwen-3b.gguf']:(game/'chronicles-ai'/name).touch()
    (game/'config/chronicles-dialogue.properties').write_text('llama=chronicles-ai/llama-server.exe\n')
    (root/'instance.cfg').write_text('[General]\nJvmArgs="-XX:ActiveProcessorCount=4"\n')
    (game/'options.txt').write_text('lang:ru_ru\nrenderDistance:9\n')
    for preset,params in PRESETS.items():
        assert 5<=params['simulationDistance']<=32
        changes=plan(root,preset)
        apply(changes,base/preset)
        options=(game/'options.txt').read_text()
        assert 'lang:ru_ru' in options and options.count('renderDistance:')==1
        assert 'renderDistance:'+str(params['renderDistance'])+'\n' in options
        assert 'simulationDistance:'+str(params['simulationDistance'])+'\n' in options
        assert 'enableShaders='+str(params['shaders']).lower() in (game/'config/oculus.properties').read_text()
        assert 'scriptedOnly='+str(preset in ('Ultra Lite','Lite')).lower() in (game/'config/chronicles-dialogue.properties').read_text()
        assert 'townChecks='+str(params['maxTownUpdatesPerTick']) in (game/'config/chronicles-performance.properties').read_text()
        assert (root/'instance.cfg').read_text().count('max.bg.threads')==1
        assert all(a==b for a,b in plan(root,preset).values())
    old=(root/'instance.cfg').read_bytes()
    pending=plan(root,'Lite','3B')
    (game/'options.txt').write_text('lang:fr_fr\n')
    try:apply(pending,base/'rollback')
    except ValueError:pass
    else:raise AssertionError('Concurrent change accepted')
    assert old==(root/'instance.cfg').read_bytes()
    assert (game/'options.txt').read_text()=='lang:fr_fr\n'
    print('PASS 5 presets, idempotence, preferences, concurrent edit rollback')
