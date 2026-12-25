"""Writes the tags that teach Motorworks about other mods' blocks, fluids and tools (and them about ours).
Needs a scan of the mods made by tools/scan_mods.py:  python3 tools/compat.py scan.json"""
import json, os, re, sys
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/data')
scan = json.load(open(sys.argv[1]))
opt = lambda i: {'id': i, 'required': False}
B = sorted({b for o in scan.values() for b in o['blocks'] if re.fullmatch(r'[a-z0-9_.-]+:[a-z0-9_./-]+', b) and b.split(':')[0] not in ('minecraft', 'motorworks')})
def write(p, values, keep=False):
    p = os.path.join(R, p + '.json'); os.makedirs(os.path.dirname(p), exist_ok=True); own = []
    if keep and os.path.exists(p): own = [v for v in json.load(open(p))['values'] if isinstance(v, str)]
    json.dump({'replace': False, 'values': own + [v for v in values if v not in own]}, open(p, 'w'), indent=1); return len(values)
# things that aren't ground, whatever their name says
NOT = re.compile(r'(wall|fence|gate|door|pane|button|plate|sign|lamp|light|lantern|torch|pot|flower|sapling|bush|crop|ore|chest|barrel|glass|vertical|post|pillar|column|carpet|banner|bed|chair|table|pipe|cable|window|trapdoor|ladder|rail|bars|stand|head|skull|candle|cauldron|bucket|leaves|log|wood|planks|egg|spawner|cluster|bud|vine|root|grass_fern|fern|reed|cactus|mushroom|coral|statue|frame|panel|curtain|bricks?|tiles?|chiseled|polished|cut_|smooth_sand|sandstone|stone_sand|castle|paint|sculk|farmland_)', re.I)
def pick(rx, notrx=NOT, extra=None):
    out = []
    for b in B:
        n = b.split(':')[1].split('/')[-1]
        if re.search(rx, n) and not (notrx and notrx.search(re.sub(rx, '', n))) and not (extra and re.search(extra, n)): out.append(b)
    return out
road = pick(r'(asphalt|tarmac|blacktop|(^|_)road(_marking\w*)?$|scorched_road|^(white|orange|magenta|light_blue|yellow|lime|pink|gray|light_gray|cyan|purple|blue|brown|green|red|black)_concrete(_slab|_stairs)?$|pavement|highway|racetrack)', re.compile(r'(wall|fence|gate|door|pane|button|plate|sign|lamp|light|lantern|powder|vertical|post|pillar|column|off_road|block_entity|barrier)'), 'powder|off_road|path')
packed = pick(r'(dirt\w*_path$|grass\w*_path$|mud\w*_path$|nylium_path$|gravel_path$|dirt_path|packed_dirt|gravel_path|coarse_\w*dirt|packed_mud)')
gravel = pick(r'(^|_)(gravel|cobble_gravel|pebbles|scree|ballast)(_slab|_stairs|_block)?$')
sand = pick(r'(^|_)(sand|quicksand|red_sand|black_sand|white_sand|dune)(_slab|_stairs|_block)?$', NOT, 'soul')
snow = pick(r'(^|_)(snow|snow_block|packed_snow|powder_snow|permafrost|frozen_dirt)(_slab|_stairs)?$')
mud = pick(r'(^|_)(mud|soul_sand|soul_soil|mud_block|peat|bog|silt|slime_block|quagmire|moss_mud|ash_mud)(_slab|_stairs)?$', None, 'brick|packed|dried|wall')
dirt = pick(r'(^|_)(dirt|(?<!soul_)soil|grass_block|mycelium|podzol|loam|humus|turf|moss_block|nylium|off_road)(_slab|_stairs)?$', None, 'path|packed|wall|brick|pot')
ice = pick(r'(^|_)(ice|packed_ice|blue_ice|black_ice)(_slab|_stairs)?$')
n = {}
for name, v in dict(road=road, packed=packed, gravel=gravel, sand=sand, snow=snow, mud=mud, dirt=dirt, ice=ice).items(): n[name] = write('motorworks/tags/blocks/surface/' + name, [opt(b) for b in v], True)
glass = [b for b in B if re.search(r'glass(_pane|_block)?$', b.split(':')[1]) and not re.search('door|spy|hour|table|lamp|magnif', b)]
leaves = [b for b in B if re.search(r'leaves(_carpet|_pile)?$', b.split(':')[1])]
n['smashable'] = write('motorworks/tags/blocks/smashable', [opt('#c:glass_blocks'), opt('#c:glass_panes')] + [opt(b) for b in glass + leaves], True)
n['flimsy'] = write('motorworks/tags/blocks/flimsy', [opt(b) for b in B if re.search(r'(traffic|road)_?(cone|barrel|works_barrier)|(^|_)cone$', b.split(':')[1])], True)
n['cushioning'] = write('motorworks/tags/blocks/cushioning', [opt(b) for b in B if re.search(r'(^|_)(tire|tyre)s?(_|$)|(^|_)(hay|straw)(_bale|_block)$', b.split(':')[1])], True)
# fluids: what each mod really calls its fuels
flows = lambda *a: [opt(x) for i in a for x in (i, i.split(':')[0] + ':flowing_' + i.split(':')[1])]
tag = lambda *a: [opt('#' + x) for x in a]
n['fuel'] = write('motorworks/tags/fluids/fuel/regular', ['motorworks:gasoline', 'motorworks:flowing_gasoline'] + tag('c:gasoline', 'c:petrol', 'c:diesel', 'c:fuel', 'c:refined_fuel', 'c:kerosene', 'c:light_fuel', 'c:heavy_fuel', 'c:biodiesel', 'c:lpg', 'forge:gasoline', 'forge:diesel', 'forge:fuel', 'forge:biodiesel', 'ad_astra:fuel')
    + flows('modern_industrialization:diesel', 'modern_industrialization:biodiesel', 'modern_industrialization:light_fuel', 'modern_industrialization:heavy_fuel', 'modern_industrialization:naphtha', 'techreborn:diesel', 'ad_astra:fuel', 'createdieselgenerators:diesel', 'createdieselgenerators:gasoline', 'createdieselgenerators:biodiesel', 'vehicle:fuelium', 'car:bio_diesel', 'thermal:refined_fuel', 'immersive_aircraft:fuel', 'tfmg:gasoline', 'tfmg:diesel', 'tfmg:kerosene', 'tfmg:naphtha', 'tfmg:lpg', 'gtceu:diesel', 'gtceu:gasoline', 'createbb:methanol'))
write('motorworks/tags/fluids/fuel/strong', tag('c:rocket_fuel', 'c:nitro_diesel', 'c:high_octane_gasoline') + flows('modern_industrialization:boosted_diesel', 'techreborn:nitro_diesel', 'techreborn:nitrofuel', 'techreborn:nitrocoal_fuel', 'ad_astra:cryo_fuel', 'gtceu:high_octane_gasoline', 'gtceu:cetane_boosted_diesel'))
write('motorworks/tags/fluids/fuel/weak', tag('c:ethanol', 'c:bioethanol', 'c:biofuel', 'c:methanol', 'forge:ethanol', 'forge:biofuel') + flows('modern_industrialization:ethanol', 'modern_industrialization:raw_biodiesel', 'techreborn:biofuel', 'createaddition:bioethanol', 'createdieselgenerators:ethanol', 'gtceu:ethanol'))
for t in ('c/tags/fluids/gasoline', 'c/tags/fluids/fuel'): write(t, ['motorworks:gasoline', 'motorworks:flowing_gasoline'])
write('liquidburner/tags/fluids/blaze_burner_fuel_regular', ['motorworks:gasoline', 'motorworks:flowing_gasoline'])
# wrenches from any mod
W = sorted({x for o in scan.values() for k, v in o['tags'].items() if k in ('item c:wrenches', 'item c:tools/wrench', 'item c:wrench', 'item fabric:wrenches') for x in v if not x.startswith('#')} | {i.replace('item.', '', 1).replace('.', ':', 1) for o in scan.values() for i in o.get('lang', {}) if re.fullmatch(r'item\.[a-z0-9_]+\.(\w+_)?wrench', i) and 'motorworks' not in i})
n['wrenches'] = write('motorworks/tags/items/wrenches', tag('c:wrenches', 'c:tools/wrench', 'c:wrench', 'fabric:wrenches') + [opt(w) for w in W])
# ours, in the tags other mods look at
write('c/tags/blocks/ores', ['motorworks:fossil_fuel_ore', 'motorworks:deepslate_fossil_fuel_ore']); write('c/tags/items/ores', ['motorworks:fossil_fuel_ore', 'motorworks:deepslate_fossil_fuel_ore'])
write('c/tags/blocks/storage_blocks', ['motorworks:fuel_block']); write('c/tags/items/storage_blocks', ['motorworks:fuel_block'])
write('c/tags/blocks/asphalt', ['motorworks:asphalt']); write('c/tags/items/asphalt', ['motorworks:asphalt']); write('c/tags/blocks/chests', ['motorworks:tool_chest'])
many = ['motorworks:' + x for x in ('street_lamp', 'traffic_light', 'road_sign', 'boom_gate', 'ev_charger', 'fuel_tank', 'gas_pump', 'plain_gas_pump', 'garage_door', 'car_lift', 'turntable')]
for t in ('carryon/tags/blocks/block_blacklist', 'create/tags/blocks/non_movable', 'c/tags/blocks/relocation_not_supported', 'c/tags/blocks/relocation_not_allowed', 'c/tags/blocks/immovable', 'supplementaries/tags/blocks/un_rotatable', 'fabric/tags/blocks/movement_restricted'): write(t, many)
write('create/tags/blocks/brittle', ['motorworks:' + x for x in ('speed_bump', 'wheel_stop', 'road_reflector', 'shop_light')])
write('create/tags/blocks/wrench_pickup', ['motorworks:' + x for x in ('traffic_cone', 'traffic_barrel', 'road_barricade', 'tool_chest', 'oil_drum', 'tyre_stack', 'cd_player', 'bollard', 'guardrail', 'jersey_barrier')])
write('create/tags/blocks/safe_nbt', ['motorworks:oil_drum', 'motorworks:tool_chest'])
L = json.load(open(R + '/../assets/motorworks/lang/en_us.json')); ents = [k[7:].replace('.', ':', 1) for k in L if k.startswith('entity.motorworks.')]
for t in ('carryon/tags/entity_types/entity_blacklist', 'c/tags/entity_types/capturing_not_supported', 'supplementaries/tags/entity_types/capture_blacklist'): write(t, [opt(e) for e in ents])
used = lambda v: {b.split(':')[0] for b in v}
print(n, 'entities', len(ents)); print('mods whose blocks are named:', len(used(road + packed + gravel + sand + snow + mud + dirt + ice + glass + leaves)))
for k, v in dict(road=road, packed=packed, gravel=gravel, sand=sand, snow=snow, mud=mud, dirt=dirt, ice=ice).items(): print(k, len(v), v[::max(1, len(v) // 14)][:16])
