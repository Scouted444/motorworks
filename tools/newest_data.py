"""Second step after newer_data.py: loot tables and ores in the shape 26.x reads. Safe to run again."""
import json, os, glob
D = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/data')
def one(l, make):
    return l[0] if len(l) == 1 else make(l)
def loot(o):
    if isinstance(o, list): return [loot(x) for x in o]
    if not isinstance(o, dict): return o
    o = {k: loot(v) for k, v in o.items()}
    if isinstance(o.get('condition'), str): o = {'type': o.pop('condition'), **o}
    if 'function' in o: o = {'type': o.pop('function'), **o}
    if o.get('type') == 'minecraft:block_state_property': o = {'type': 'minecraft:match_block', 'blocks': o['block'], 'state': o['properties']}
    if 'conditions' in o: o['condition'] = one(o.pop('conditions'), lambda l: {'type': 'minecraft:all_of', 'terms': l})
    if 'functions' in o: o['modifier'] = one(o.pop('functions'), lambda l: l)
    return o
for p in glob.glob(f'{D}/*/loot_table/**/*.json', recursive=True):
    a = json.load(open(p)); b = loot(json.loads(json.dumps(a)))
    if a != b: json.dump(b, open(p, 'w'), indent=1)
W = f'{D}/motorworks/worldgen/'
for p in glob.glob(W + 'configured_feature/*.json'):
    j = json.load(open(p)); c = j['config']
    for t in c['targets']: t['state'] = t['state']['Name']
    os.makedirs(W + 'feature', exist_ok=True); json.dump({'type': j['type'], **c}, open(W + 'feature/' + os.path.basename(p), 'w'), indent=1); os.remove(p)
if os.path.isdir(W + 'configured_feature'): os.rmdir(W + 'configured_feature')
for p in glob.glob(f'{D}/**/tags/fluid/**/*.json', recursive=True):          # flowing and still are one fluid now
    j = json.load(open(p)); n = [v for v in j['values'] if v != 'motorworks:flowing_gasoline']
    if n != j['values']: j['values'] = n; json.dump(j, open(p, 'w'), indent=1)
