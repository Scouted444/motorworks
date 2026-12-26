"""Rewrites the data files that tools/blocks.py and tools/compat.py make (in 1.20.1's layout) for this Minecraft version.
Safe to run again: only touches what is still in the old layout. Run it after merging data changes from the 1.20.1 branch."""
import json, os, glob, shutil
D = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/data')
FOLDERS = {'recipes': 'recipe', 'loot_tables': 'loot_table', 'advancements': 'advancement'}
TAGS = {'blocks': 'block', 'items': 'item', 'fluids': 'fluid', 'entity_types': 'entity_type'}
def move(a, b):
    if not os.path.isdir(a): return
    for r, _, fs in os.walk(a):
        for f in fs:
            t = os.path.join(b, os.path.relpath(os.path.join(r, f), a)); os.makedirs(os.path.dirname(t), exist_ok=True); os.replace(os.path.join(r, f), t)
    shutil.rmtree(a)
for ns in os.listdir(D):
    for a, b in FOLDERS.items(): move(f'{D}/{ns}/{a}', f'{D}/{ns}/{b}')
    for a, b in TAGS.items(): move(f'{D}/{ns}/tags/{a}', f'{D}/{ns}/tags/{b}')
CTAG = {f'c:{m}_ingots': f'c:ingots/{m}' for m in ('iron', 'gold', 'copper')}
CTAG.update({f'c:{c}_dyes': f'c:dyes/{c}' for c in 'white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black'.split()})
def tags(o):
    if isinstance(o, list): return [tags(x) for x in o]
    if isinstance(o, dict): return {k: CTAG.get(v, v) if k == 'tag' and isinstance(v, str) else tags(v) for k, v in o.items()}
    return o
def recipe(j):
    j = tags(j); r = j.get('result')
    if isinstance(r, str): j['result'] = {'id': r}
    elif isinstance(r, dict) and 'item' in r: j['result'] = {'id': r.pop('item'), **r}
    # since 1.21.2 an ingredient is just its id, or #tag
    ing = lambda o: [ing(x) for x in o] if isinstance(o, list) else ('#' + o['tag'] if 'tag' in o else o['item']) if isinstance(o, dict) else o
    if 'key' in j: j['key'] = {k: ing(v) for k, v in j['key'].items()}
    if 'ingredients' in j: j['ingredients'] = [ing(v) for v in j['ingredients']]
    if 'ingredient' in j: j['ingredient'] = ing(j['ingredient'])
    if j.get('type') == 'motorworks:police_laptop': j['type'] = 'minecraft:crafting_shaped'      # (Devices Mod is only on 1.20.1)
    return j
def loot(o):
    if isinstance(o, list): return [loot(x) for x in o]
    if not isinstance(o, dict): return o
    o = {k: loot(v) for k, v in o.items()}
    if o.get('condition') == 'minecraft:match_tool' and 'enchantments' in o.get('predicate', {}):
        o['predicate'] = {'predicates': {'minecraft:enchantments': [{'enchantments': e.get('enchantment'), 'levels': e['levels']} for e in o['predicate']['enchantments']]}}
    if o.get('function') == 'minecraft:copy_nbt':
        o = {'function': 'minecraft:copy_custom_data', 'source': o['source'], 'ops': o['ops']}
    return o
def each(pat, f):
    n = 0
    for p in glob.glob(pat, recursive=True):
        a = json.load(open(p)); b = f(json.loads(json.dumps(a)))
        if a != b: json.dump(b, open(p, 'w'), indent=2); n += 1
    return n
print('recipes', each(f'{D}/*/recipe/**/*.json', recipe), 'loot', each(f'{D}/*/loot_table/**/*.json', loot))
