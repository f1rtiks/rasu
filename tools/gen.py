import json,os,zlib,struct
R='/home/claude/rasy/src/main/resources/'
def w(p,o):
    p=R+p; os.makedirs(os.path.dirname(p),exist_ok=True)
    open(p,'w',encoding='utf-8').write(o if isinstance(o,str) else json.dumps(o,ensure_ascii=False,indent=2)+'\n')
w('META-INF/neoforge.mods.toml','''modLoader="javafml"
loaderVersion="[4,)"
license="MIT"
[[mods]]
modId="rasy"
version="0.2.0"
displayName="Раси: Еволюція"
authors="f1rtiks"
description="Раси, які ростуть через випробування. Перша раса: Упир."
[[dependencies.rasy]]
modId="neoforge"
type="required"
versionRange="[21.1.224,)"
ordering="NONE"
side="BOTH"
[[dependencies.rasy]]
modId="minecraft"
type="required"
versionRange="[1.21.1]"
ordering="NONE"
side="BOTH"
[[dependencies.rasy]]
modId="neoorigins"
type="required"
versionRange="[2.2.48,)"
ordering="AFTER"
side="BOTH"
[[dependencies.rasy]]
modId="irons_spellbooks"
type="required"
versionRange="[1.21.1-3.16.5,1.21.1-4)"
ordering="AFTER"
side="BOTH"
[[dependencies.rasy]]
modId="sable"
type="optional"
versionRange="[2,)"
ordering="AFTER"
side="BOTH"
[[dependencies.rasy]]
modId="cataclysm"
type="optional"
versionRange="[0,)"
ordering="AFTER"
side="BOTH"
''')
w('pack.mcmeta',{"pack":{"pack_format":48,"description":"Rasy"}})
P='data/rasy/origins/powers/upyr/'
def power(n,d): w(P+n+'.json',{**d,"name":f"power.rasy.upyr.{n}.name","description":f"power.rasy.upyr.{n}.description"})
def cast(n,spell,icon):
    power(n,{"type":"neoorigins:active_ability","cooldown_ticks":10,"cooldown_icon":icon,"cooldown_countdown":False,
     "entity_action":{"type":"rasy:cast","spell":"irons_spellbooks:"+spell}})
cast('ray','ray_of_siphoning','minecraft:redstone'); cast('blood_step','blood_step','minecraft:ender_pearl'); cast('devour','devour','minecraft:rotten_flesh')
power('sun',{"type":"neoorigins:simple"}); power('sun_weak',{"type":"neoorigins:simple"}); power('lifesteal',{"type":"neoorigins:simple"})
power('diet',{"type":"neoorigins:food_restriction","mode":"whitelist","item_tag":"#rasy:upyr_food"})
power('night_vision',{"type":"neoorigins:night_vision"})
# числа цих дарів рахує Upyr.body за рівнем навички
for n in ('night_speed','health','mana','claw','undying'): power(n,{"type":"neoorigins:simple"})
for n,d in ((2,8.0),(3,16.0)):
    power(f'eyes_{n}',{"type":"neoorigins:entity_glow","hidden":True,"entity_condition":{"type":"neoorigins:living"},"bientity_condition":{"type":"neoorigins:distance","comparison":"<=","compare_to":d},"red":0.85,"green":0.12,"blue":0.18})
on={"type":"neoorigins:power_active","power":"rasy:upyr/bat_on"}
power('bat_on',{"type":"neoorigins:toggle","default":False,"hidden":True})
power('bat_form',{"type":"neoorigins:active_ability","cooldown_ticks":20,"cooldown_icon":"minecraft:phantom_membrane","cooldown_countdown":False,
  "entity_action":{"type":"neoorigins:toggle","power":"rasy:upyr/bat_on"}})
power('bat_flight',{"type":"neoorigins:creative_flight","toggleable":False,"hidden":True,"condition":on})
power('bat_shape',{"type":"neoorigins:entity_model","entity_type":"minecraft:bat","first_person":"hidden","render_held_item":False,"hidden":True,"power_condition":on,"power_condition_mode":"ALLOW"})
power('bat_landing',{"type":"neoorigins:prevent_action","action":"FALL_DAMAGE","hidden":True})
base=['ray','sun','diet']
tiers={1:base,2:base+['night_vision','night_speed','mana','claw'],3:base+['night_vision','night_speed','mana','claw','blood_step','health'],
 4:base+['night_vision','night_speed','mana','claw','blood_step','health','devour','lifesteal']}
tiers[5]=['sun_weak' if x=='sun' else x for x in tiers[4]]+['bat_form','bat_on','bat_flight','bat_shape','bat_landing','undying']
for t,ps in tiers.items():
    o={"name":f"origin.rasy.upyr_{t}.name","description":f"origin.rasy.upyr_{t}.description","icon":"rasy:blood_chronicle","impact":["low","low","medium","high","high"][t-1],"order":-10,"powers":["rasy:upyr/"+x for x in ps]}
    if t>1:o["unchoosable"]=True
    w(f'data/rasy/origins/origins/upyr_{t}.json',o)
# лишаємо у виборі тільки наші раси й прибираємо окремий вибір класу
w('data/neoorigins/origins/origin_layers/origin.json',{"replace":True,"origins":[f"rasy:upyr_{t}" for t in tiers]})
w('data/neoorigins/origins/origin_layers/class.json',{"replace":True,"enabled":False,"origins":[]})
w('data/rasy/tags/item/upyr_food.json',{"values":["minecraft:beef","minecraft:porkchop","minecraft:chicken","minecraft:mutton","minecraft:rabbit",{"id":"#c:foods/raw_meat","required":False}]})
w('data/rasy/damage_type/sunlight.json',{"message_id":"rasy.sunlight","exhaustion":0.0,"scaling":"never","effects":"burning"})
for t in ['bypasses_armor','bypasses_shield','bypasses_effects','bypasses_resistance','bypasses_enchantments','bypasses_cooldown','bypasses_wolf_armor','no_knockback','no_impact']:
    w(f'data/minecraft/tags/damage_type/{t}.json',{"values":["rasy:sunlight"]})
w('data/rasy/loot_modifiers/no_racial_spells.json',{"type":"rasy:no_racial_spells","conditions":[]})
w('data/neoforge/loot_modifiers/global_loot_modifiers.json',{"replace":False,"entries":["rasy:no_racial_spells"]})
icons=['minecraft:redstone','minecraft:bell','minecraft:wither_skeleton_skull','rasy:ancestor_coffin','minecraft:nether_star']
for t in range(1,6):
    a={"display":{"icon":{"id":icons[t-1]},"title":{"translate":f"advancement.rasy.upyr_{t}.title"},"description":{"translate":f"advancement.rasy.upyr_{t}.description"},"frame":"challenge" if t==5 else ("goal" if t>2 else "task"),"announce_to_chat":False},"criteria":{"evolved":{"trigger":"minecraft:impossible"}}}
    if t==1:a["display"]["background"]="minecraft:textures/block/red_nether_bricks.png"
    else:a["parent"]=f"rasy:upyr/tier_{t-1}"
    w(f'data/rasy/advancement/upyr/tier_{t}.json',a)
# модель і текстури
w('assets/rasy/models/item/blood_chronicle.json',{"parent":"minecraft:item/generated","textures":{"layer0":"rasy:item/blood_chronicle"}})
def cube(a,b,tex): return {"from":a,"to":b,"faces":{f:{"texture":tex,"uv":[0,0,16,16] if f in("up","down") else [0,0,16,6]} for f in("up","down","north","south","east","west")}}
w('assets/rasy/models/item/ancestor_coffin.json',{"textures":{"w":"minecraft:block/dark_oak_planks","g":"minecraft:block/gold_block","particle":"minecraft:block/dark_oak_planks"},
 "elements":[cube([5,2,0],[11,7,3],"#w"),cube([3.5,2,3],[12.5,7,8],"#w"),cube([5,2,8],[11,7,16],"#w"),cube([7.4,7,2],[8.6,7.6,13],"#g"),cube([5.5,7,5],[10.5,7.6,6.2],"#g")],
 "display":{"gui":{"rotation":[40,225,0],"scale":[.85,.85,.85]},"ground":{"scale":[.6,.6,.6]},"fixed":{"rotation":[-90,0,0]},"thirdperson_righthand":{"rotation":[75,45,0],"translation":[0,2.5,0],"scale":[.6,.6,.6]},"firstperson_righthand":{"rotation":[0,45,0],"scale":[.55,.55,.55]}}})
pal={'.':(0,0,0,0),'k':(28,6,10,255),'d':(82,10,20,255),'r':(130,18,30,255),'l':(168,34,44,255),'p':(222,208,176,255),'q':(186,168,134,255),'g':(214,170,70,255),'b':(230,30,46,255)}
art='''................
..kkkkkkkkkkk...
.kdrrrrrrrrrrk..
.kdglrrrrrrlgk..
.kdrrrrkkrrrrk..
.kdrrrkbbkrrrk..
.kdrrrkbbkrrrk..
.kdrrkblbbkrrk..
.kdrrkbbbbkrrk..
.kdrrrkbbkrrrk..
.kdrrrrkkrrrrk..
.kdglrrrrrrlgk..
.kdrrrrrrrrrrk..
.kkpqpqpqpqpqk..
..kkkkkkkkkkkk..
................'''.split('\n')
raw=b''.join(b'\0'+b''.join(bytes(pal[c]) for c in row) for row in art)
ch=lambda t,d:struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d))
png=b'\x89PNG\r\n\x1a\n'+ch(b'IHDR',struct.pack('>IIBBBBB',16,16,8,6,0,0,0))+ch(b'IDAT',zlib.compress(raw))+ch(b'IEND',b'')
os.makedirs(R+'assets/rasy/textures/item',exist_ok=True);open(R+'assets/rasy/textures/item/blood_chronicle.png','wb').write(png)
# тексти: (ключ, українська, англійська)
L=[l.split('|') for l in open('/home/claude/lang.txt',encoding='utf-8').read().strip().split('\n') if l]
for l in L: assert len(l)==3,l
for i,n in((1,'uk_ua'),(2,'en_us')): w(f'assets/rasy/lang/{n}.json',{l[0]:l[i].replace('\\n','\n') for l in L})

# шрифти й звуки
import shutil
M='/home/claude/menu/'
for n,lic in (('body','tiny5'),('head','press-start-2p')):
    os.makedirs(R+'assets/rasy/font',exist_ok=True)
    shutil.copy(M+n+'.ttf',R+f'assets/rasy/font/{n}.ttf')
    shutil.copy(f'/tmp/pf/fontsource-{lic}-6.0.0/package/LICENSE',R+f'assets/rasy/font/{n}_license.txt')
    w(f'assets/rasy/font/{n}.json',{"providers":[{"type":"ttf","file":f"rasy:{n}.ttf","size":8.0,"oversample":4.0,"shift":[0.0,0.0]},{"type":"space","advances":{" ":3 if n=='body' else 8}},{"type":"reference","id":"minecraft:default"}]})
os.makedirs(R+'assets/rasy/sounds',exist_ok=True)
S={"taken":"quest.ogg","step":"snd/a_postup.ogg","done":"snd/a_done.ogg","fail":"snd/a_fail.ogg","tier":"snd/a_tier.ogg"}
for n,f in S.items(): shutil.copy(M+f,R+f'assets/rasy/sounds/{n}.ogg')
w('assets/rasy/sounds.json',{n:{"category":"player","sounds":[{"name":"rasy:"+n,"volume":0.5}]} for n in S})
