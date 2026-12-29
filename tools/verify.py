"""Static release consistency checks. Run from repository root with the game version."""
import json
import sys
from pathlib import Path
from zipfile import ZipFile

game = sys.argv[1]
candidates = list((Path('build')/game/'libs').glob('BlockPhone-*+'+game+'.jar'))
assert len(candidates) == 1, candidates
with ZipFile(candidates[0]) as jar:
    entries = set(jar.namelist())
    def parse(path):
        return json.loads(jar.read(path))
    meta = parse('fabric.mod.json')
    assert meta['depends']['minecraft'] == '='+game
    assert set(meta['entrypoints']) == {'main','client'}
    for key in ('main','client'):
        assert meta['entrypoints'][key][0].replace('.','/')+'.class' in entries
    assert meta['icon'] in entries and 'LICENSE_BlockPhone' in entries
    assert not any(n.endswith(('.pem','.key','GameSmoke.class','ServerSmoke.class','.log')) or n.startswith(('config/','saves/')) for n in entries)
    for item in ('phone_black','phone_silver','phone_white','phone_blue','phone_purple'):
        parse('assets/blockphone/items/'+item+'.json')
        parse('assets/blockphone/models/item/'+item+'.json')
        assert 'assets/blockphone/textures/item/'+item+'.png' in entries
        assert parse('data/blockphone/recipe/'+item+'.json')['result']['id']=='blockphone:'+item
    for sound in ('drop','tap'):
        assert jar.read('assets/blockphone/sounds/'+sound+'.ogg')[:4] == b'OggS'
    for name in entries:
        if name.endswith('.class'):
            data=jar.read(name)
            assert int.from_bytes(data[6:8],'big') <= (65 if game=='1.21.11' else 69)
            if '/client/' not in name:
                assert b'net/minecraft/client/' not in data and b'dev/blockphone/client/' not in data, name
print("Verified",candidates[0])
