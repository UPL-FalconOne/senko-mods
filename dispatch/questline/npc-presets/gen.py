import sys, gzip, uuid, re, copy, time
sys.path.insert(0, '/tmp/npc/src'); import nbt
G = open('/tmp/npc/guide.txt').read().split('\n')
def para(label, start_after):
    # find "label (" or exact "label" line after start marker, take next 2 lines
    i = G.index(start_after)
    for j in range(i, len(G)):
        if G[j] == label or G[j].startswith(label + ' ('):
            return G[j+1] + ' ' + G[j+2]
    raise KeyError(label)
def ia(u=None):
    u = u or uuid.uuid4(); b = u.bytes
    return [int.from_bytes(b[k:k+4], 'big', signed=True) for k in range(0, 16, 4)]
S = lambda v: (8, v)
def action(t, cmd=None):
    a = [('Type', S(t)), ('Id', (11, ia()))]
    if cmd is not None: a.append(('Cmd', S(cmd)))
    return a
def button(name, label, actions):
    return [('Name', S(name)), ('Actions', (9, (10, actions))), ('Label', S(label))]
def dialog(name, label, text, buttons):
    return [('Buttons', (9, (10, buttons))), ('Texts', (9, (10, [[('Text', S(text))]]))),
            ('Name', S(name)), ('Label', S(label))]
import json
TN = json.load(open('/mnt/project-files/quests/full-v1/talk_numbers.json'))
LBL = {'outer_wards':'a2_outer_wards','anglers':'sj_anglers_1','ferry':'sj_ferry_1','drowned_line':'hc_drowned_1','trade_papers':'a2_trade_papers','market_regular':'sj_market_1','seawall_patrol':'a2_seawall_patrol','last_watch':'hc_watch_1','ironclad':'hc_ironclad_1','deep_survey':'a2_deep_survey','debris_assay':'a3_debris_assay','survey_crew':'hc_survey_1','through_the_grid':'a3_through_the_grid','ghosts':'hc_ghosts_1','sealed_vault':'hc_vault_1','rooftop_gardens':'sj_garden_1','strays':'sj_strays_1','lanterns':'sj_lanterns_1','portal_room':'a4_portal_room','restore_grid':'a4_restore_the_grid'}
def quest_buttons(n):
    return [button('Accept', 'button_1', [action('COMMAND', f'scoreboard players set @initiator senko.talk {n}'), action('CLOSE_DIALOG')]),
            button('Back', 'button_2', [action('OPEN_NAMED_DIALOG', 'greeting')]),
            button('Leave', 'button_3', [action('CLOSE_DIALOG')])]
NPCS = [
 # file, name, header in guide, talk n, variant, [(button name, label, dialog title)]
 ('dockmaster_hamada_full', 'Dockmaster Hamada', '1. Dockmaster Hamada (talk number 1)', 1, 'JUNGLE_FISHERMAN',
  [('Outer Wards','outer_wards','Act 2: Outer Wards'),('Pier Nine Anglers','anglers','Pier Nine Anglers'),('Ferry Lines','ferry','Ferry Lines'),('The Drowned Line','drowned_line','Hard: The Drowned Line')]),
 ('broker_shiomi', 'Broker Shiomi', '2. Broker Shiomi (talk number 2)', 2, 'PLAINS_CARTOGRAPHER',
  [('Trade Papers','trade_papers','Act 2: Trade Papers'),('Salt Market Regular','market_regular','Salt Market Regular')]),
 ('captain_kuroda', 'Captain Kuroda', '3. Captain Kuroda (talk number 3)', 3, 'TAIGA_WEAPONSMITH',
  [('Seawall Patrol','seawall_patrol','Act 2: Seawall Patrol'),('The Last Watch','last_watch','Hard: The Last Watch'),('Watchhouse Ironclad','ironclad','Hard: Watchhouse Ironclad')]),
 ('foreman_ishizaki', 'Foreman Ishizaki', '4. Foreman Ishizaki (talk number 4)', 4, 'SNOW_TOOLSMITH',
  [('Deep Survey','deep_survey','Act 2: Deep Survey'),('Debris Assay','debris_assay','Act 3: Debris Assay'),('Deep Survey Crew','survey_crew','Hard: Deep Survey Crew')]),
 ('archivist_fumi', 'Archivist Fumi', '5. Archivist Fumi (talk number 5)', 5, 'PLAINS_LIBRARIAN',
  [('Through the Grid','through_the_grid','Act 3: Through the Grid'),('Ghosts of the Old Net','ghosts','Hard: Ghosts of the Old Net'),('The Sealed Vault','sealed_vault','Hard: The Sealed Vault')]),
 ('midori_of_the_rooftops', 'Midori of the Rooftops', '6. Midori of the Rooftops (talk number 6)', 6, 'JUNGLE_FARMER',
  [('Rooftop Gardens','rooftop_gardens','Rooftop Gardens'),('Harbor Strays','strays','Harbor Strays')]),
 ('engineer_hikaru', 'Engineer Hikaru', '7. Engineer Hikaru (talk number 7)', 7, 'SWAMP_ARMORER',
  [('Lantern Makers','lanterns','Lantern Makers'),('The Portal Room','portal_room','Act 4: The Portal Room'),('Restore the Grid','restore_grid','Act 4: Restore the Grid')]),
]
TRAINERS = [
 ('kaizen_retrainer', 'Kaizen', 'Zaibatsu Retrainer', 'Kaizen, Zaibatsu Retrainer (respec)', 'SAVANNA_CLERIC', 'Reset my talents', 'senko_respec'),
 ('tenshoku_transfer_clerk', 'Tenshoku', 'Transfer Clerk', 'Tenshoku, Transfer Clerk (repath)', 'DESERT_LIBRARIAN', 'Transfer paths', 'senko_path'),
]
def setk(comp, key, val):
    for i, (k, v) in enumerate(comp):
        if k == key: comp[i] = (key, val); return
    comp.append((key, val))
def getk(comp, key):
    return next(v for k, v in comp if k == key)
src = gzip.decompress(open('/tmp/npc/in/dockmaster_hamada.npc.nbt', 'rb').read())
rootname, ROOT = nbt.rd(src)
now = int(time.time() * 1000)
def build(fname, name, variant, dialogs, category='Quest', desc=''):
    r = copy.deepcopy(ROOT); meta = getk(r[1], 'PresetMetadata')[1]; data = getk(r[1], 'data')[1]
    for k, v in [('name', S(fname)), ('created', (4, now)), ('modified', (4, now)), ('category', S(category)),
                 ('description', S(desc)), ('variantType', S(variant))]: setk(meta, k, v)
    biome, prof = variant.split('_', 1)
    setk(data, 'UUID', (11, ia())); setk(data, 'PresetUUID', (11, ia()))
    setk(data, 'SkinData', (10, [('Name', S(variant))])); setk(data, 'VariantType', S(variant))
    setk(data, 'VillagerData', (10, [('type', S('minecraft:' + biome.lower())), ('profession', S('minecraft:' + prof.lower()))]))
    setk(data, 'CustomName', (10, [('color', S('#FFFFFF')), ('text', S(name))]))
    setk(data, 'ActionData', (10, [('ActionEventSet', (10, [('ON_INTERACTION', (9, (10, [action('OPEN_DEFAULT_DIALOG')])))])), ('ActionPermissionLevel', (3, 2))]))
    setk(data, 'DialogData', (10, [('Type', S('STANDARD')), ('DialogDataSet', (9, (10, dialogs)))]))
    out = gzip.compress(nbt.wr(rootname, r), mtime=0)
    open(f'/tmp/npc/out/{fname}.npc.nbt', 'wb').write(out)
    return r
for fname, name, hdr, n, variant, quests in NPCS:
    gbtns = [button(b, f'button_{i+1}', [action('OPEN_NAMED_DIALOG', lab)]) for i, (b, lab, _) in enumerate(quests)]
    gbtns.append(button('Leave', f'button_{len(quests)+1}', [action('CLOSE_DIALOG')]))
    ds = [dialog('Greeting', 'greeting', para('greeting', hdr), gbtns)]
    for b, lab, title in quests:
        ds.append(dialog(title, lab, para(lab, hdr), quest_buttons(TN[LBL[lab]])))
    build(fname, name, variant, ds)
for fname, name, title, hdr, variant, bname, obj in TRAINERS:
    btns = [button(bname, 'button_1', [action('COMMAND', f'scoreboard players set @initiator {obj} 1'), action('CLOSE_DIALOG')]),
            button('Leave', 'button_2', [action('CLOSE_DIALOG')])]
    i = G.index(hdr); text = G[i+2] + ' ' + G[i+3]
    build(fname, f'{name}, {title}', variant, [dialog('Greeting', 'greeting', text, btns)], category='General')
print('ok')
