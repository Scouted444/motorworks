"""Turns the 1.20.1 item and mesh files into what 1.21.4+ reads: models/mesh, models/item and an items/ entry each.
Run it after merging model changes from the 1.20.1 branch."""
import json, os, glob
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/motorworks')
def dump(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w'), separators=(',', ':'))
poses = {}
for p in glob.glob(f'{A}/meshes/*.json'):
    j = json.load(open(p)); n = os.path.basename(p)
    if n == '_items.json': poses = j
    else: dump(f'{A}/models/mesh/{n}', {'fabric:type': 'motorworks:mesh', **j})
    os.remove(p)
if os.path.isdir(f'{A}/meshes'): os.rmdir(f'{A}/meshes')
for k, i in poses.items():
    dump(f'{A}/models/item/{k}.json', {'fabric:type': 'motorworks:pose', 'of': 'motorworks:mesh/' + i['mesh'], **{t: i[t] for t in ('scale', 'y', 'yaw')}})
for p in glob.glob(f'{A}/models/item/*.json'):
    n = os.path.basename(p)[:-5]; m = {'type': 'minecraft:model', 'model': f'motorworks:item/{n}'}
    j = json.load(open(p)); t = j.get('textures', {})
    if 'elements' in j and 'particle' not in t: t['particle'] = next(iter(t.values())); json.dump(j, open(p, 'w'), indent=1)
    if 'layer1' in t: m['tints'] = [{'type': 'motorworks:paint'}]
    dump(f'{A}/items/{n}.json', {'model': m})
print(len(glob.glob(f'{A}/items/*.json')), 'items')
