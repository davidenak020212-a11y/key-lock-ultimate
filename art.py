"""Rebuild the original pixel textures and cuboid models with Pillow."""
from PIL import Image,ImageColor
from pathlib import Path
import json, random
root=Path(__file__).parent/'resources'
base=root/'assets/prism'
def save(file,obj):
    file.parent.mkdir(parents=True,exist_ok=True)
    file.write_text(json.dumps(obj,ensure_ascii=False,separators=(',',':')),encoding='utf8')
colors='red orange yellow lime green cyan blue purple pink black'.split()
ru='Красный Оранжевый Жёлтый Лаймовый Зелёный Бирюзовый Синий Фиолетовый Розовый Чёрный'.split()
hexes='b63831 de6922 e7b535 81b62c 4d903d 238e96 405bab 873bb2 df789b 393844'.split()
langs=[{},{}]
def lang(k,r,e):
    for d,t in zip(langs,[r,e]):d[k]=t
def recipe(name,rows,keys):
    save(root/f'data/prism/recipe/{name}.json',dict(type='minecraft:crafting_shaped',category='misc',pattern=rows,key={k:'minecraft:'+v for k,v in keys.items()},result=dict(id='prism:'+name,count=1)))
def material(name,color):
    rgb=ImageColor.getrgb('#'+color)
    palette=[rgb,tuple(int(i*.52) for i in rgb),tuple(int(i*.58+106) for i in rgb)]
    palette+=[ImageColor.getrgb('#'+x) for x in '171727 946033 eab451 fff1a6 46303a 696574 bbbab8 f1f0eb 3a3743 4dfedf 19969f ffffff 84452e'.split()]
    img=Image.new('RGB',(16,16))
    rng=random.Random(16)
    for i,c in enumerate(palette):
        for x in range(4):
            for y in range(4):
                delta=[20,0,0,-22][y]+(8 if x==0 else -8 if x==3 else 0)
                img.putpixel((i%4*4+x,i//4*4+y),tuple(max(0,min(255,a+delta)) for a in c))
    file=base/f'textures/item/{name}.png'
    file.parent.mkdir(parents=True,exist_ok=True)
    img.save(file)
def box(x,y,z,X,Y,Z,m):
    def face(i):
        u,v=i%4*4,i//4*4
        return dict(uv=[u,v,u+4,v+4],texture='#metal')
    sides={0:1,5:4,9:8,12:13}
    faces={k:face(sides.get(m,m) if k in ['down','east','west'] else {0:2,5:6,9:10}.get(m,m) if k=='up' else m) for k in 'up down east west north south'.split()}
    def point(a,b,c):return [round(8+i*scale,4) for i in [a,b,c]]
    parts.append({'from':point(x,y,z),'to':point(X,Y,Z),'faces':faces})
def model(name,tex,lock=False):
    def pose(r,s,t=[0,0,0]):return dict(rotation=r,scale=[s]*3,translation=t)
    view={'gui':pose([15,-24,0] if lock else [5,-15,-42],1.66 if lock else 1.12),'ground':pose([0,0,0],.85,[0,3,0]),'fixed':pose([0,180,0],1.45 if lock else .8)}
    for side in ['righthand','lefthand']:
        view['firstperson_'+side]=pose([0,-48,5 if lock else -28],1.08 if lock else .74,[1,3,0])
        view['thirdperson_'+side]=pose([0,80,0],.95 if lock else .68,[0,3,1])
    path='prism:item/'+tex
    save(base/f'models/item/{name}.json',dict(textures=dict(metal=path,particle=path),elements=parts,display=view))
    save(base/f'items/{name}.json',dict(model=dict(type='minecraft:model',model='prism:item/'+name)))
def plate(x,y,X,Y,z,depth,m):
    box(x,y,z,X,Y,z+depth,m)
    box(x,y,-z-depth,X,Y,-z,m)
for i,(c,r,h) in enumerate(zip(colors,ru,hexes)):
    material(c,h)
    parts=[]
    scale=.36
    # steel bow and collars
    for a in [-6,3]:
        box(a,1,-6,a+3,8,6,9)
        box(a-.5,1,-6.5,a+3.5,2.5,6.5,8)
        plate(a+.5,2.5,a+1,8,6,.12,10)
    box(-5,8,-6,5,10,6,9)
    box(-3,10,-6,3,11,6,10)
    # enamel case, raised brass edges and garniture
    box(-8,-9,-6,8,1,6,0)
    box(-7,-10,-6,7,-9,6,1)
    box(-7,-11,-6,7,-10,6,8)
    for y in [-10,0]:box(-8.2,y,-6.4,8.2,y+1,6.4,8)
    for x in [-8,7]:
        plate(x,-9,x+1,0,6,.28,1)
    plate(-7,-1,7,0,6,.14,2)
    for x in [-6.6,5.6]:
        for y in [-8.35,-2.6]:plate(x,y,x+1,y+1,6,.42,9)
    plate(-3.5,-7.5,3.5,-1.5,6,.35,1)
    plate(-3,-7,3,-2,6.35,.35,5)
    plate(-2,-8,2,-7,6.35,.35,4)
    plate(-2,-2,2,-1,6.35,.35,6)
    plate(-1.5,-5,1.5,-3,6.7,.16,3)
    plate(-.8,-7.2,.8,-5,6.7,.16,3)
    model(c+'_lock',c,True)
    lang('item.prism.'+c+'_lock',r+' замок',c.title()+' Lock')
    lang('item.prism.'+c+'_key',r+' ключ',c.title()+' Key')
    recipe(c+'_lock',[' I ','IDI','INI'],dict(I='iron_ingot',D=c+'_dye',N='iron_nugget'))
    recipe(c+'_key',[' DN',' IN','I  '],dict(D=c+'_dye',I='iron_ingot',N='gold_nugget'))
for i,c in enumerate(colors+['master']):
    parts=[]
    scale=.54
    royal=i==10
    if royal:material(c,'40e8cb')
    m=5 if royal else 9
    box(-1,-13,-1,1,4,1,m)
    plate(-.9,-12,-.35,3,1,.1,6 if royal else 10)
    for j in range(3):
        box(1,-12+j*2.5,-1,3+((i>>j)&1)+royal,-10.5+j*2.5,1,m)
    for y in [0,2]:box(-2,y,-1.55,2,y+1,1.55,5)
    box(-4,3,-1.4,4,5,1.4,5)
    box(-4,11,-1.4,4,13,1.4,5)
    for x in [-6,4]:
        box(x,5,-1.4,x+2,11,1.4,5)
        for y in [4,10]:box(x+.5 if x<0 else x-1,y,-1.55,x+2.5 if x<0 else x+1,y+2,1.55,6)
    box(-3,5,-1.6,3,11,1.6,0)
    box(-4,6,-1.6,-3,10,1.6,1)
    box(3,6,-1.6,4,10,1.6,1)
    plate(-2,6,2,10,1.6,.38,0)
    plate(-2,9,0,10,1.98,.12,2)
    plate(-2,8,-1,9,1.98,.12,14)
    if royal:
        for x in [-4,0,4]:box(x-1,12,-1,x+1,15 if x==0 else 14,1,5)
        plate(-1,7,1,9,2.1,.2,6)
    model(c+'_key',c)
parts=[]
scale=.54
box(-1.7,-13,-1,1.7,-2,1,7)
for y in [-12,-9,-6,-3]:box(-1.9,y,-1.15,1.9,y+1,1.15,4 if y<-3 else 5)
box(-.75,-2,-.6,.75,10,.6,9)
box(.75,9,-.6,2.5,11,.6,9)
box(2.5,10,-.6,4,12,.6,10)
model('lockpick','black')
recipe('lockpick',['  N',' N ','S  '],dict(N='iron_nugget',S='stick'))
recipe('master_key',['GDG',' N ',' GE'],dict(G='gold_ingot',D='diamond',N='netherite_ingot',E='emerald'))
lang('item.prism.master_key','Универсальный ключ','Master Key')
lang('item.prism.lockpick','Отмычка','Lockpick')
# Recessed redstone keypad and prismarine reader
material('redstone','a63732')
material('prismarine','389b91')
for code in [True,False]:
    name='code_lock' if code else 'card_lock'
    parts=[]
    scale=.38
    box(-7,-9,-6,7,9,6,11)
    box(-8,-8,-5.7,8,8,5.7,8)
    for x in [-8,7]:plate(x,-8,x+1,8,5.7,.6,9)
    for y in [-10,8]:box(-7,y,-6.3,7,y+2,6.3,9)
    plate(-6,-8,6,8,6,.22,8)
    plate(-5,3,5,7,6.22,.3,3)
    plate(-4,4,4,6,6.52,.1,0 if code else 12)
    if code:
        for x in [-4,-1,2]:
            for y in [-7,-4.5,-2,.5]:plate(x,y,x+2,y+1.6,6.22,.65,9 if x!=2 or y!=-7 else 0)
    else:
        plate(-5,-6,5,1,6.22,.48,11)
        plate(-5,-1,5,0,6.7,.2,12)
        plate(-4,-5,4,-3,6.7,.25,3)
        plate(-4,-6,4,-5,6.7,.25,9)
    model(name,'redstone' if code else 'prismarine',True)
parts=[]
scale=.58
box(-11,-7,-.7,11,7,.7,9)
plate(-10,-6,10,6,.7,.15,10)
plate(-10,2,10,5,.85,.1,11)
plate(-10,-6,10,-4,.85,.1,0)
plate(-8,-3,-3,1,.85,.2,5)
plate(-6,-3,-5,1,1.05,.05,4)
for y in [-3,-1]:plate(0,y,8,y+1,.85,.15,8)
model('keycard','prismarine')
recipe('code_lock',['IRI','IBI','INI'],dict(I='iron_ingot',R='redstone',B='stone_button',N='iron_nugget'))
recipe('card_lock',['ICI','IRI','INI'],dict(I='iron_ingot',C='copper_ingot',R='redstone',N='iron_nugget'))
recipe('keycard',['PPP','GRC'],dict(P='paper',G='gold_nugget',R='redstone',C='copper_ingot'))
for k,r,e in [('code_lock','Кодовый замок','Keypad Lock'),('card_lock','Карточный замок','Card Reader'),('keycard','Ключ-карта','Keycard')]:
    lang('item.prism.'+k,r,e)

# Standalone inventory sprites; hand and door views keep the cuboid mesh.
lock_icon="""
......####......
....##WWWW##....
....#WISSIW#....
....#IS##SI#....
....#IS..SI#....
..###########...
.#HHHHHHHHHHC#..
.#HCCCCCCHCCS#..
.#HCCCGGGGCCS#..
.#HCCG####GCS#..
.#CCCcG##GCCS#..
.#CCCcG##GccS#..
.#cCccGGGGccS#..
..#ccccccccc#...
...#########....
................"""
key_icon="""
..........###...
.........#HHH#..
........#HCccH#.
.......#HCc##c#.
.......#HCc##c#.
.......#ICcccc#.
......#WI#ccc#..
.....#WI#S###...
....#WI#.#......
...#WI#.........
..#WIIS#........
.#WI#IS#........
.#IS####........
.#IIS#..........
..###...........
................"""
pick_icon="""
................
............##..
...........#WI#.
..........#WI##.
.........#WI#...
........#WI#....
.......#WI#.....
......#WI#......
.....#WI#.......
....#GG#........
...#BbG#........
..#BbB#.........
.#BbB#..........
.#bB#...........
..##............
................"""
device="""
....########....
...#WWIIIIII#...
..#WI######IS#..
..#WI#HHHH#IS#..
..#WI######IS#..
..#WISSSSSSIS#..
..#WIWWIWWIWS#..
..#WIISISSIIS#..
..#WIWWIWWIWS#..
..#WIISISSIIS#..
..#WIWWIWWICS#..
..#WIISISSIcS#..
..#SSSSSSSSSS#..
...##########...
................
................"""
card_icon="""
................
................
................
.##############.
#WWWWWWWWWWWWWW#
#SSSSSSSSSSSSSS#
#SSSSSSSSSSSSSS#
#WWWWWWWWWWWWWI#
#WGGGWIISSSSSWI#
#WGBGWIIIIIIIII#
#IIIIIIIIIIIIII#
#HHHHHHHHHHHHHC#
.##############.
................
................
................"""
def icon(name,pattern,h):
    rgb=ImageColor.getrgb('#'+h)
    pal={k:ImageColor.getrgb('#'+v) for k,v in zip('#WISGBb','29242c f7f6ec b9b9b8 686776 fbc74c b27747 754632'.split())}
    pal.update(C=rgb,c=tuple(int(x*.60) for x in rgb),H=tuple(int(x*.55+112) for x in rgb))
    if name=='master_key':pal.update(W=(255,255,170),I=(251,196,44),S=(160,85,22))
    img=Image.new('RGBA',(16,16))
    for y,row in enumerate(pattern.strip().splitlines()):
        assert len(row)==16,row
        for x,k in enumerate(row):
            if k!='.':img.putpixel((x,y),pal[k]+(255,))
    img.save(base/f'textures/item/{name}_icon.png')
    save(base/f'models/icon/{name}.json',dict(parent='minecraft:item/generated',textures=dict(layer0='prism:item/'+name+'_icon')))
    save(base/f'items/{name}.json',dict(model={'type':'minecraft:select','property':'minecraft:display_context','cases':[dict(when='gui',model=dict(type='minecraft:model',model='prism:icon/'+name))],'fallback':dict(type='minecraft:model',model='prism:item/'+name)}))
for c,h in zip(colors,hexes):
    icon(c+'_lock',lock_icon,h)
    icon(c+'_key',key_icon,h)
icon('master_key',key_icon.replace('..........###...','........G.G.G...').replace('.........#HHH#..','........#GGGGG#.'),'39cbb2')
icon('lockpick',pick_icon,'737373')
icon('code_lock',device,'d02a23')
reader=device.strip().splitlines()
reader[6:12]=['..#WI######IS#..','..#WIHHHHHHIS#..','..#WICCCCCCIS#..','..#WI######IS#..','..#WISSSSSSIS#..','..#IIIIIIIIIS#..']
icon('card_lock','\n'.join(reader),'24ad9c')
icon('keycard',card_icon,'24ad9c')

for k,r,e in [
 ('set','Задай код','Set a PIN'),('enter','Введи код','Enter PIN'),('wrong','Неверный код','Wrong PIN'),
 ('tension','Вскрытие замка','Lockpicking'),
 ('begin','Зажми ЛКМ или пробел','Hold LMB or Space'),
 ('follow','Держи бегунок в зоне','Stay inside the zone'),
 ('denied','Нужна привязанная ключ-карта','Use the paired keycard'),
 ('need_card','Возьми ключ-карту во вторую руку','Hold a keycard in your off hand'),
 ('closed','Заперто • %s','Locked • %s'),
 ('power','Отключи сигнал редстоуна','Disconnect redstone first'),
 ('broken','Отмычка сломалась','Lockpick broke')]:lang('prism.'+k,r,e)
for k,d in zip(['ru_ru','en_us'],langs):save(base/f'lang/{k}.json',d)
for file in (root/'data/prism/recipe').glob('*.json'):
    name=file.stem
    ingredient='netherite_ingot' if name=='master_key' else 'iron_nugget' if name=='lockpick' else 'iron_ingot'
    save(root/f'data/prism/advancement/recipes/{name}.json',dict(parent='minecraft:recipes/root',criteria=dict(material=dict(trigger='minecraft:inventory_changed',conditions=dict(items=[dict(items='minecraft:'+ingredient)]))),rewards=dict(recipes=['prism:'+name])))
