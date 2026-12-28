"""Builds the Bedrock add-on from the same models, textures, names and recipes as the Java mod.
usage: build.py [version]   ->  dist/*.mcaddon   (needs python3, numpy, Pillow, ffmpeg)"""
import sys, glob, zipfile, subprocess
from common import *
import vehicles as V, blocks as B
VER = [int(x) for x in (sys.argv[1] if len(sys.argv) > 1 else '1.0.0').split('.')]; VS = '.'.join(map(str, VER))
ERAS = ['The 1930s', 'The 1940s', 'The 1950s', 'The 1960s', 'The 1970s', 'The 1980s', 'The 1990s', 'The 2000s', 'The 2010s', 'The 2020s', 'Concept cars']
SHOW = [('1', '1930s to 1960s', range(0, 4)), ('2', '1970s to 1980s', range(4, 6)), ('3', '1990s to 2000s', range(6, 8)), ('4', '2010s and beyond', range(8, 11))]
def manifest(kind, name, desc, key, needs, script=False):
    mods = [{'type': 'data' if kind == 'bp' else 'resources', 'uuid': uid(key+kind+'module'), 'version': VER}]
    if script: mods.append({'type': 'script', 'language': 'javascript', 'entry': 'scripts/main.js', 'uuid': uid(key+'script'), 'version': VER})
    dep = [{'uuid': uid(k), 'version': VER} for k in needs]
    if script: dep += [{'module_name': '@minecraft/server', 'version': '2.6.0'}, {'module_name': '@minecraft/server-ui', 'version': '2.0.0'}]
    return {'format_version': 2, 'header': {'name': name, 'description': desc, 'uuid': uid(key+kind), 'version': VER, 'min_engine_version': MIN}, 'modules': mods, 'dependencies': dep, 'metadata': {'authors': ['Scouted444'], 'license': 'GPL-3.0', 'url': 'https://github.com/Scouted444/motorworks', 'product_type': 'addon'}}
def pack(name, dirs):
    p = f'{HERE}/dist/{name}.mcaddon'; os.makedirs(HERE + '/dist', exist_ok=True)
    with zipfile.ZipFile(p, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for d in dirs:
            for f in sorted(glob.glob(d + '/**', recursive=True)):
                if os.path.isfile(f): z.write(f, os.path.basename(d) + '/' + os.path.relpath(f, d))
    print(f'{name}.mcaddon {os.path.getsize(p)/1e6:.1f} MB')
shutil.rmtree(OUT, ignore_errors=True); BP, RP = OUT + '/motorworks_bp', OUT + '/motorworks_rp'; icons = {}; lang = {'itemGroup.name.' + k: v for k, v in ()}; groups = {}
def catalog(bp, cats):
    dump(bp + '/item_catalog/crafting_item_catalog.json', {'format_version': '1.21.60', 'minecraft:crafting_items_catalog': {'categories': [{'category_name': c, 'groups': [{'group_identifier': {'name': f'{NS}:itemGroup.name.{g}', 'icon': f'{NS}:{items[0]}'}, 'items': [f'{NS}:{i}' for i in items]} for g, _, items in gs]} for c, gs in cats.items()]}})
def texts(rp, names):
    for l in ('en_US', 'en_GB'): text(f'{rp}/texts/{l}.lang', '\n'.join(f'{k}={v}' for k, v in names.items()) + '\n')
    dump(rp + '/texts/languages.json', ['en_US', 'en_GB'])
# -------------------------------------------------------------------------------- the main pack
core = [v for v in V.VEH.values() if v.get('decade', -1) < 0]; names = {}
for v in core: V.add(v, BP, RP, icons, f'{NS}:itemGroup.name.vehicles')
show = {}
for k, label, ds in SHOW:                                                              # built now, so that their tiles are in the shared paint
    bp, rp = f'{OUT}/motorworks_showroom_{k}_bp', f'{OUT}/motorworks_showroom_{k}_rp'; ic = {}; cars = [v for v in V.VEH.values() if v.get('decade', -1) in ds]; show[k] = (label, bp, rp, ic, cars)
    for v in cars: V.add(v, bp, rp, ic, f'{NS}:itemGroup.name.era{v["decade"]}')
V.ATLAS.write([RP]); dump(RP + '/render_controllers/motorworks.render_controllers.json', V.controllers())
B.build()
ore = lambda b: {'*': {'texture': b, 'render_method': 'alpha_test'}, 'chunks': {'texture': B.flat('fossil_fuel_ore_overlay'), 'render_method': 'alpha_test'}}
face = lambda m: {f: {'uv': [0, 0], 'uv_size': [16, 16], 'material_instance': m} for f in ('north', 'south', 'east', 'west', 'up', 'down')}
B.GEO['ore'] = {'format_version': '1.21.0', 'minecraft:geometry': [{'description': {'identifier': f'geometry.{NS}.block.ore', 'texture_width': 16, 'texture_height': 16, 'visible_bounds_width': 2, 'visible_bounds_height': 2, 'visible_bounds_offset': [0, .5, 0]}, 'bones': [{'name': 'all', 'pivot': [0, 0, 0], 'cubes': [{'origin': [-8, 0, -8], 'size': [16, 16, 16], 'uv': face('*')}, {'origin': [-8, 0, -8], 'size': [16, 16, 16], 'inflate': .01, 'uv': face('chunks')}]}]}]}
for n, b, h in (('fossil_fuel_ore', 'stone', 3), ('deepslate_fossil_fuel_ore', 'deepslate', 4.5)):
    B.block(n, tx='x', hard=h, group='fuel'); c = B.BLOCKS[n]['minecraft:block']['components']; c['minecraft:geometry'] = f'geometry.{NS}.block.ore'; c['minecraft:material_instances'] = ore(b); c['minecraft:loot'] = f'loot_tables/blocks/{n}.json'
    dump(f'{BP}/loot_tables/blocks/{n}.json', {'pools': [{'rolls': 1, 'entries': [{'type': 'item', 'name': f'{NS}:fossil_fuel', 'functions': [{'function': 'set_count', 'count': {'min': 1, 'max': 3}}]}]}]})
    dump(f'{BP}/features/{n}.json', {'format_version': '1.21.0', 'minecraft:ore_feature': {'description': {'identifier': f'{NS}:{n}'}, 'count': 10, 'replace_rules': [{'places_block': f'{NS}:{n}', 'may_replace': ['minecraft:stone', 'minecraft:granite', 'minecraft:diorite', 'minecraft:andesite'] if b == 'stone' else ['minecraft:deepslate', 'minecraft:tuff']}]}})
    dump(f'{BP}/feature_rules/{n}_rule.json', {'format_version': '1.21.0', 'minecraft:feature_rules': {'description': {'identifier': f'{NS}:{n}_rule', 'places_feature': f'{NS}:{n}'}, 'conditions': {'placement_pass': 'underground_pass', 'minecraft:biome_filter': [{'test': 'has_biome_tag', 'operator': '==', 'value': 'overworld'}]}, 'distribution': {'iterations': 12, 'coordinate_eval_order': 'zyx', 'x': {'distribution': 'uniform', 'extent': [0, 16]}, 'y': {'distribution': 'uniform', 'extent': [0, 80] if b == 'stone' else [-60, 0]}, 'z': {'distribution': 'uniform', 'extent': [0, 16]}}}})
for i, b in B.BLOCKS.items(): dump(f'{BP}/blocks/{i}.json', b)
for i, g in B.GEO.items(): dump(f'{RP}/models/blocks/motorworks/{i}.geo.json', g)
terr = {}
for k, im in B.TERRAIN.items(): save(f'{RP}/textures/blocks/motorworks/{k[3:]}.png', im); terr[k] = {'textures': f'textures/blocks/motorworks/{k[3:]}'}
dump(RP + '/textures/terrain_texture.json', {'resource_pack_name': 'motorworks', 'texture_name': 'atlas.terrain', 'padding': 8, 'num_mip_levels': 4, 'texture_data': terr}); dump(RP + '/blocks.json', {'format_version': '1.21.40', **B.SOUNDS})
# -------------------------------------------------------------------------------- items
TOOLS = {'repair_kit': 16, 'gas_can': 1, 'spray_gun': 1, 'key_fob': 1, 'showroom_catalogue': 1, 'gasoline_bucket': 1, 'fuel': 64, 'fossil_fuel': 64, 'road_paint_roller': 1}; FURNACE = {'fuel': 120, 'fossil_fuel': 80}
for i, n in TOOLS.items():
    c = {'minecraft:icon': f'{NS}_{i}', 'minecraft:display_name': {'value': LANG[f'item.{NS}.{i}']}, 'minecraft:max_stack_size': n}
    if i in FURNACE: c['minecraft:fuel'] = {'duration': float(FURNACE[i])}
    if n == 1: c['minecraft:hand_equipped'] = i != 'showroom_catalogue'
    if i == 'showroom_catalogue': c[f'{NS}:catalogue'] = {}
    if i == 'road_paint_roller': c[f'{NS}:roller'] = {}
    dump(f'{BP}/items/{i}.json', {'format_version': '1.26.0', 'minecraft:item': {'description': {'identifier': f'{NS}:{i}', 'menu_category': {'category': 'equipment', 'group': f'{NS}:itemGroup.name.tools'}}, 'components': c}}); icons[f'{NS}_{i}'] = {'textures': f'textures/items/motorworks/{i}'}
    p = f'{A}/textures/item/{i}.png'; im = Image.open(p if os.path.exists(p) else glob.glob(f'{A}/textures/**/{i}*.png', recursive=True)[0]).convert('RGBA')
    if i == 'gasoline_bucket':                                                          # the Java item lays gasoline over the game's own bucket; this is ours
        q = np.zeros((16, 16, 4), np.uint8)
        for y in range(2, 15):
            a = 2 + max(0, (y - 4) // 4); q[y, a:16-a] = (150, 150, 154, 255); q[y, a] = q[y, 15-a] = (70, 70, 74, 255); q[y, a+1:a+3] = (206, 206, 210, 255); q[y, 13-a:15-a] = (110, 110, 114, 255)
        q[1, 4:12] = q[14, 4:12] = (70, 70, 74, 255); q[14, :4] = q[14, 12:] = 0; base = Image.fromarray(q); base.alpha_composite(im); im = base
    if i == 'spray_gun' and os.path.exists(f'{A}/textures/item/spray_gun_cup.png'): cup = np.array(Image.open(f'{A}/textures/item/spray_gun_cup.png').convert('RGBA')).astype(float); cup[..., :3] *= np.array([200, 30, 35])/255; im.alpha_composite(Image.fromarray(cup.astype(np.uint8)))
    save(f'{RP}/textures/items/motorworks/{i}.png', im)
dump(RP + '/textures/item_texture.json', {'resource_pack_name': 'motorworks', 'texture_name': 'atlas.items', 'texture_data': icons})
# -------------------------------------------------------------------------------- recipes, from the Java ones
HAVE = set(B.BLOCKS) | set(TOOLS) | {v['id'] for v in core}; VID = {v['id'] for v in core}
TAGS = {'c:iron_ingots': 'iron_ingot', 'c:gold_ingots': 'gold_ingot', 'c:copper_ingots': 'copper_ingot', 'c:glass_blocks': 'glass', 'c:glass_panes': 'glass_pane', 'minecraft:beds': 'bed', 'c:diamonds': 'diamond'}; SAME = {'minecraft:chain': 'minecraft:iron_chain', 'minecraft:black_wool': 'minecraft:black_wool'}
def ing(o):
    if isinstance(o, list): o = o[0]
    if 'tag' in o:
        t = o['tag']
        if t in TAGS: return {'item': 'minecraft:' + TAGS[t]}
        if t.startswith('c:') and t.endswith('_dyes'): return {'item': 'minecraft:' + t[2:-1]}
        return {'tag': {'minecraft:planks': 'minecraft:planks', 'minecraft:boats': 'minecraft:boats'}[t]}
    i = o['item']; i = SAME.get(i, i)
    if i.startswith(NS + ':') and i[11:] not in HAVE: raise KeyError(i)
    return {'item': i + '_item' if i[11:] in VID and i.startswith(NS) else i}
skipped = []
for f in sorted(glob.glob(D + '/recipes/*.json')):
    j = json.load(open(f)); n = os.path.basename(f)[:-5]; t = j['type'].split(':')[-1]; r = j['result']; ri, rc = (r, 1) if isinstance(r, str) else (r['item'], r.get('count', 1)); rid = ri[11:]
    if rid not in HAVE: skipped.append(n); continue
    ri = ri + '_item' if rid in VID else ri; d = {'description': {'identifier': f'{NS}:{n}'}}
    try:
        if t == 'crafting_shaped': w = max(map(len, j['pattern'])); k = {a: ing(b) for a, b in j['key'].items()}; body = {'minecraft:recipe_shaped': {**d, 'tags': ['crafting_table'], 'pattern': [q.ljust(w) for q in j['pattern']], 'key': k, 'unlock': [next(iter(k.values()))], 'result': {'item': ri, 'count': rc}}}
        elif t == 'crafting_shapeless':
            c = {}
            for q in j['ingredients']: q = json.dumps(ing(q)); c[q] = c.get(q, 0)+1
            body = {'minecraft:recipe_shapeless': {**d, 'tags': ['crafting_table'], 'ingredients': [{**json.loads(q), 'count': k} for q, k in c.items()], 'unlock': [json.loads(next(iter(c)))], 'result': {'item': ri, 'count': rc}}}
        elif t in ('smelting', 'blasting'): body = {'minecraft:recipe_furnace': {**d, 'tags': ['furnace' if t == 'smelting' else 'blast_furnace'], 'input': ing(j['ingredient'])['item'], 'output': ri}}
        else: skipped.append(n); continue
    except KeyError as e: skipped.append(f'{n} ({e})'); continue
    dump(f'{BP}/recipes/{n}.json', {'format_version': '1.21.0', **body})
print('no Bedrock recipe:', ', '.join(skipped))
# -------------------------------------------------------------------------------- sounds
S = f'{RP}/sounds/motorworks'; os.makedirs(S, exist_ok=True); sd = {}
for k, f, dist in (('crash', 'car_crash', 48), ('horn', 'car_horn', 64), ('ratchet', 'ratchet', 16), ('siren', 'siren', 96), ('skid', 'tyre_skid', 32)): shutil.copy(f'{A}/sounds/{f}.ogg', f'{S}/{k}.ogg'); sd[f'{NS}.{k}'] = {'category': 'neutral', 'max_distance': dist, 'sounds': [{'name': f'sounds/motorworks/{k}', 'volume': 1.0}]}
ff = lambda *a: subprocess.run(['ffmpeg', '-v', 'error', '-y', *a], check=True)
ff('-stream_loop', '1', '-i', f'{A}/sounds/car_engine.ogg', '-t', '0.42', '-af', 'afade=t=in:d=0.16,afade=t=out:st=0.24:d=0.18', '-ac', '1', f'{S}/engine.ogg')      # short overlapping notes, so the pitch can follow the revs
ff('-f', 'lavfi', '-i', 'aevalsrc=0.16*sin(2*PI*330*t)+0.10*sin(2*PI*662*t)+0.05*sin(2*PI*1320*t):d=0.42:s=44100', '-af', 'afade=t=in:d=0.16,afade=t=out:st=0.24:d=0.18', '-ac', '1', f'{S}/motor.ogg')
for k in ('engine', 'motor'): sd[f'{NS}.{k}'] = {'category': 'neutral', 'max_distance': 40, 'sounds': [{'name': f'sounds/motorworks/{k}', 'volume': .8, 'load_on_low_memory': True}]}
dump(RP + '/sounds/sound_definitions.json', {'format_version': '1.20.20', 'sound_definitions': sd})
# -------------------------------------------------------------------------------- names, scripts, manifests
for f in glob.glob(HERE + '/scripts/*.js'): os.makedirs(BP + '/scripts', exist_ok=True); shutil.copy(f, BP + '/scripts/')
text(BP + '/scripts/data.js', '// Made by build.py from the Java mod\'s own figures.\nexport const CARS = ' + json.dumps({i: V.stats(v) for i, v in V.VEH.items()}, separators=(',', ':')).replace('},"', '},\n"') + ';\nexport const COLORS = ' + json.dumps(COLOR_NAMES) + ';\nexport const DECADES = ' + json.dumps(ERAS) + ';\n')
byg = {}
for i, b in B.BLOCKS.items(): byg.setdefault(b['minecraft:block']['description']['menu_category']['group'].split('.')[-1], []).append(i)
G = {'roads': 'Roads', 'roadside': 'Roadside', 'garage': 'Garage', 'fuel': 'Fuel'}
names.update({f'{NS}:itemGroup.name.{k}': n for k, n in {**G, 'vehicles': 'Motorworks Vehicles', 'tools': 'Motorworks Tools', **{f'era{i}': 'Cars: ' + n for i, n in enumerate(ERAS)}}.items()})
names.update({f'entity.{NS}:{v["id"]}.name': V.title(v) for v in V.VEH.values()})
catalog(BP, {'construction': [(g, n, byg[g]) for g, n in G.items()], 'equipment': [('vehicles', '', [v['id'] + '_item' for v in core]), ('tools', '', list(TOOLS))]}); texts(RP, names)
icon = Image.open(A + '/icon.png').convert('RGBA').resize((256, 256), Image.NEAREST)
for d in (BP, RP): save(d + '/pack_icon.png', icon)
dump(BP + '/manifest.json', manifest('bp', 'Motorworks', 'Drivable cars, bikes, boats, roads and gas stations.', 'core', ['corerp'], True)); dump(RP + '/manifest.json', manifest('rp', 'Motorworks Resources', 'Models, textures and sounds for Motorworks.', 'core', ['corebp']))
pack('motorworks-bedrock', [BP, RP])
for k, (label, bp, rp, ic, cars) in show.items():
    dump(rp + '/textures/item_texture.json', {'resource_pack_name': 'motorworks', 'texture_name': 'atlas.items', 'texture_data': ic}); by = {}
    for v in cars: by.setdefault(v['decade'], []).append(v['id'] + '_item')
    catalog(bp, {'equipment': [(f'era{d}', '', l) for d, l in sorted(by.items())]})
    for d in (bp, rp): save(d + '/pack_icon.png', icon)
    dump(bp + '/manifest.json', manifest('bp', f'Motorworks Showroom {k}', f'{len(cars)} more cars, {label}. Needs Motorworks.', 'show'+k, [f'show{k}rp', 'corebp'])); dump(rp + '/manifest.json', manifest('rp', f'Motorworks Showroom {k} Resources', f'Models for {label}.', 'show'+k, [f'show{k}bp', 'corerp'])); pack(f'motorworks-bedrock-showroom-{k}', [bp, rp]); print(len(cars), 'cars')
print(len(V.ATLAS.keys), 'tiles,', len(B.BLOCKS), 'blocks,', len(core), 'vehicles in the main pack')
