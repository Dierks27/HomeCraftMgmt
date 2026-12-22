#!/usr/bin/env python3
"""Makes food/vanilla-uses-<version>.tsv, the list VanillaUsesTest holds every Kitchen and farm base to.

    python3 make_list.py <data root> <dump folder> <out.tsv> "<what it was read from>"

<data root>    the folder that holds data/minecraft/..., unpacked from the Minecraft server jar
               (in Paper's bundler jar: META-INF/versions/<version>/server-<version>.jar, then its data/ folder)
<dump folder>  what VanillaUsesDump (the plugin beside this script) wrote on a running Paper server of that
               version: items.tsv, repair.tsv, brewing.txt, recipes.tsv (plugins/VanillaUsesDump/)
<what ...>     one line for the head of the list, e.g.
               "Minecraft 26.2 (world version 4903, data pack 107.1), read from the Paper 26.2 build 135 server on 2026-12-22"

The recipes come from the data folder (so the special recipes, which the Bukkit API cannot describe, are in) and are
checked against the plugin's Bukkit.recipeIterator() dump: the script stops if that names an input the data lacks.
"""
import collections
import csv
import glob
import json
import os
import sys

root, dump, out_path, note = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]

items = {}
with open(os.path.join(dump, 'items.tsv')) as f:
    for r in csv.DictReader(f, delimiter='\t'):
        items[r['id']] = r

tags = {}
tag_root = os.path.join(root, 'data/minecraft/tags/item')
for path in glob.glob(tag_root + '/**/*.json', recursive=True):
    with open(path) as f:
        tags[os.path.relpath(path, tag_root)[:-5]] = json.load(f)['values']


def resolve(tag):
    found = set()
    for v in tags[tag]:
        if isinstance(v, dict):
            v = v['id']
        if v.startswith('#'):
            found |= resolve(v[1:].split(':')[1])
        else:
            found.add(v)
    return found


uses = collections.defaultdict(lambda: collections.defaultdict(set))

# ---- recipes: every string in a recipe that names an item or an item tag, outside its result ----
NOT_INPUTS = {'type', 'category', 'group', 'result', 'pattern', 'show_notification', 'experience', 'cookingtime'}


def walk(v, kind, name):
    if isinstance(v, dict):
        for k, x in v.items():
            if k not in NOT_INPUTS:
                walk(x, kind, name)
    elif isinstance(v, list):
        for x in v:
            walk(x, kind, name)
    elif isinstance(v, str):
        if v.startswith('#'):
            for i in resolve(v[1:].split(':')[1]):
                uses[i]['recipe:' + kind].add(name)
        elif v in items:
            uses[v]['recipe:' + kind].add(name)
        elif ':' in v:
            sys.exit('a recipe names something that is neither an item nor a tag: %s in %s' % (v, name))


recipes = sorted(glob.glob(os.path.join(root, 'data/minecraft/recipe/*.json')))
for path in recipes:
    with open(path) as f:
        j = json.load(f)
    kind, name = j['type'].split(':')[1], os.path.basename(path)[:-5]
    walk(j['key'] if kind == 'crafting_shaped' else j, kind, name)

in_data = {i for i, u in uses.items() if any(k.startswith('recipe:') for k in u)}
in_bukkit = set()
with open(os.path.join(dump, 'recipes.tsv')) as f:
    for line in f:
        key, _, mats = line.rstrip('\n').split('\t')
        if key.startswith('minecraft:'):
            in_bukkit |= {m.rstrip('*') for m in mats.split(',') if m and not m.startswith('?')}
if in_bukkit - in_data:
    sys.exit('the running server has recipe inputs the data lacks: %s' % sorted(in_bukkit - in_data))

# ---- what the running server said ----
for i, r in items.items():
    if int(r['fuel']) > 0:
        uses[i]['fuel'].add(r['fuel'])
    if float(r['compost']) > 0:
        uses[i]['compost'].add(r['compost'])
    if r['brewIngredient'] == 'true':
        uses[i]['brewing:ingredient'].add('')
with open(os.path.join(dump, 'brewing.txt')) as f:
    for line in f:
        if line.startswith('slot '):
            p = line.split()
            if p[1] in '012':
                uses[p[3]]['brewing:bottle'].add('')
            if p[1] == '4':
                uses[p[3]]['brewing:fuel'].add('')

# ---- what villagers buy, and every item tag ----
trade_root = os.path.join(root, 'data/minecraft/villager_trade')
for path in glob.glob(trade_root + '/**/*.json', recursive=True):
    with open(path) as f:
        j = json.load(f)
    for k in ('wants', 'additional_wants'):
        if k in j:
            uses[j[k]['id']]['trade'].add(os.path.relpath(path, trade_root)[:-5])
for t in sorted(tags):
    for i in resolve(t):
        uses[i]['tag:' + t].add('')

# ---- the rows ----
DOES_SOMETHING = set(
    'equippable,jukebox_playable,provides_banner_patterns,ominous_bottle_amplifier,potion_contents,'
    'suspicious_stew_effects,death_protection,instrument,bundle_contents,container,tool,weapon,damage,recipes,'
    'stored_enchantments,provides_trim_material,bucket_entity_data,map_id,fireworks,firework_explosion,'
    'charged_projectiles,writable_book_content,written_book_content,blocks_attacks,kinetic_weapon,piercing_weapon,'
    'use_cooldown,glider,food,consumable,use_remainder,enchantment_glint_override,debug_stick_state,'
    'lodestone_tracker'.split(','))


def material(i):
    return i.split(':')[1].upper()


def some(v):
    v = sorted(v)
    return '|'.join(v[:3]) + ('|+%d' % (len(v) - 3) if len(v) > 3 else '')


rows = []
for i in sorted(items):
    r, u = items[i], uses.get(i, {})
    rec = [(k[7:], v) for k, v in sorted(u.items()) if k.startswith('recipe:')]
    if rec:
        rows.append(('recipe', material(i), ' '.join(t + ':' + some(v) for t, v in rec)))
    if 'fuel' in u:
        rows.append(('fuel', material(i), sorted(u['fuel'])[0] + ' ticks'))
    if 'compost' in u:
        rows.append(('compost', material(i), sorted(u['compost'])[0]))
    brews = sorted(k.split(':')[1] for k in u if k.startswith('brewing:'))
    if brews:
        rows.append(('brewing', material(i), ','.join(brews)))
    if 'enchantable' in r['components'].split(','):
        rows.append(('enchantable', material(i), 'anvil and enchanting table'))
    if 'trade' in u:
        rows.append(('trade', material(i), some(u['trade'])))
    in_tags = sorted(k[4:] for k in u if k.startswith('tag:'))
    if in_tags:
        rows.append(('tag', material(i), ','.join(in_tags)))
    if r['block'] == 'true':
        rows.append(('block', material(i), 'places a block'))
    if r['overrides'] and r['class'] not in ('BlockItem', 'AirItem'):
        rows.append(('use', material(i), r['class'] + ':' + r['overrides']))
    does = sorted(set(r['components'].split(',')) & DOES_SOMETHING)
    if does:
        rows.append(('component', material(i), ','.join(does)))
repairs = collections.defaultdict(list)
with open(os.path.join(dump, 'repair.tsv')) as f:
    for line in f:
        item, with_ = line.rstrip('\n').split('\t')
        for x in with_.split(','):
            repairs[x].append(item.split(':')[1])
for x, v in sorted(repairs.items()):
    rows.append(('repair', material(x), '|'.join(v[:3]) + ('|+%d' % (len(v) - 3) if len(v) > 3 else '')))

ORDER = ['recipe', 'fuel', 'compost', 'brewing', 'repair', 'enchantable', 'trade', 'tag', 'block', 'use', 'component']
rows.sort(key=lambda row: (ORDER.index(row[0]), row[1]))

HEAD = '''# What vanilla does with each item, for VanillaUsesTest: no Kitchen or farm item may be built on an item listed
# under one of the kinds JEI shows (recipe, fuel, compost, brewing, repair, enchantable), and what its base does by
# itself (trade, tag, block, use, component) has to be known and covered.
#
# %s:
#   recipe       every data/minecraft/recipe/*.json in the server jar (%d recipes; crafting shaped, shapeless,
#                transmute, dye, imbue, decorated pot and the special ones, smelting, blasting, smoking, campfire,
#                stonecutting, smithing), item tags resolved; cross-checked against Bukkit.recipeIterator() on the
#                running server (it names no input this list lacks)
#   fuel         FuelValues.burnDuration > 0 on the running server
#   compost      ComposterBlock.COMPOSTABLES
#   brewing      PotionBrewing.isIngredient (ingredient) and what a brewing stand's bottle and fuel slots take
#   repair       the items in any item's "repairable" component (an anvil's repair material)
#   enchantable  the item has the "enchantable" component (JEI lists a book-on-anvil recipe for each)
#   trade        a villager buys it (data/minecraft/villager_trade: wants, additional_wants)
#   tag          every item tag it is in (data/minecraft/tags/item): what makes a mob or a block treat it specially
#   block        the item places a block
#   use          the item's class has its own right-click (use, useOn, interactLivingEntity ...)
#   component    default components that do something by themselves
# kind<TAB>MATERIAL<TAB>detail. Generated by vanilla-uses-tools/make_list.py; do not edit by hand.
'''
with open(out_path, 'w') as f:
    f.write(HEAD % (note, len(recipes)))
    for row in rows:
        f.write('\t'.join(row) + '\n')
print(len(rows), 'rows:', dict(collections.Counter(row[0] for row in rows)))
