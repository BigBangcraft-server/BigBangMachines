"""Original voxel models, pixel art and bench recipes. Run from repo with Python 3 and Pillow."""
from PIL import Image,ImageDraw,ImageColor
import random, json, re
from pathlib import Path
res=Path('src/main/resources')
ns='bigbangmachines'
assets=res/'assets'/ns
kinds={k.lower():v for k,v in re.findall(r'^  ([A-Z_]+)\("([^"]+)"',Path('src/main/java/com/bigbangcraft/machines/Kind.java').read_text(),re.M)}
lang={'block.'+ns+'.'+k:v for k,v in kinds.items()}
def dump(f,v):
    f.parent.mkdir(exist_ok=True,parents=True)
    f.write_text(json.dumps(v,ensure_ascii=False,separators=(',',':'))+'\n')
def obj(path,data): dump(assets/(path+'.json'),data)
def png(sub,name,img):
    path=assets/'textures'/sub/(name+'.png')
    path.parent.mkdir(exist_ok=True,parents=True)
    img.save(path)
def tint(c,n=0):
    if isinstance(c,str): c=ImageColor.getrgb('#'+c)
    return tuple(max(0,min(255,v+n)) for v in c)
colors=dict(slate='425367',steel='697989',ink='273547',rubber='182331',silver='acb8bb',ceramic='e6e1c8',brass='ce8041',mint='49cfb9',lime='8fca58',red='d45343',orange='ed993d',blue='319acf',violet='9f76d9',rose='ea7196',aqua='57e3ec',yellow='eaca52',wood='955535')
for mat,c in colors.items():
    r=random.Random(mat)
    a=Image.new('RGB',(16,16));d=ImageDraw.Draw(a)
    for y in range(16):
        for x in range(16):
            n=r.randint(-7,7)+[7,3,-2,-6][y//4]
            if min(x,y)==0:n+=18
            if max(x,y)==15:n-=20
            a.putpixel((x,y),tint(c,n))
    png('block',mat,a)
def panel(name,c,design):
    a=Image.new('RGB',(16,16),tint('101c2a'));d=ImageDraw.Draw(a)
    def box(x,y,w,h,c): d.rectangle((x,y,x+w-1,y+h-1),fill=tint(c))
    bright=tint(c,62);shadow=tint(c,-68)
    box(1,1,14,14,'263849');box(2,2,12,12,'142433')
    if design=='vent':
        for y in (3,6,9,12):
            box(2,y,12,1,c);box(3,y+1,10,1,shadow)
    elif design=='hazard':
        for y in range(16):
            for x in range(16):
                if (x+y)%8<4:a.putpixel((x,y),tint(c,15-y*2))
    elif design=='light':
        box(1,1,14,14,shadow);box(2,2,12,12,c);box(3,3,10,2,bright)
        box(3,5,2,4,bright);box(3,12,10,1,shadow);box(11,8,1,2,bright)
    elif design=='gauge':
        for i in range(4):
            box(3,3+i*3,10,2,c if i else shadow);box(3,3+i*3,2,2,bright if i else c)
    elif design=='dial':
        d.ellipse((1,1,14,14),fill=tint('8fa2ac'));d.ellipse((2,2,13,13),fill=tint('f6e7bf'))
        for x,y in [(3,8),(4,5),(7,3),(11,5),(12,8)]:box(x,y,1,2,'594453')
        d.line((7,9,11,4),fill=tint(c),width=2);box(6,8,3,3,'283242')
    elif design=='fan':
        for y in range(16):
            for x in range(16):
                X=x-7.5;Y=y-7.5;v=X*X+Y*Y
                if 38<v<56:a.putpixel((x,y),tint(c,-20))
                if v<35 and (abs(X*Y)<6 or abs(X)-abs(Y)==1):a.putpixel((x,y),tint(c,10-y))
        box(6,6,4,4,'42465b');box(7,7,2,2,'ffe5ad')
    elif design=='signal':
        for x in range(2,14,2):box(x,2,1,12,shadow)
        for y in range(2,14,2):box(2,y,12,1,shadow)
        for x,h in enumerate([8,8,8,6,4,8,11,8,7,8,8,8]):box(2+x,h,1,2,bright)
        box(10,12,3,1,c)
    elif design=='flower':
        box(7,4,2,10,'689444');box(4,9,3,2,'98d459');box(9,8,3,2,'98d459')
        box(5,3,6,4,c);box(6,2,4,6,c);box(6,3,3,2,bright)
    elif design=='pcb':
        for i in [3,6,9,12]:
            box(i,0,1,16,shadow);box(0,i,16,1,shadow)
        box(4,4,8,8,c);box(5,5,6,6,'182839');box(6,6,3,2,bright)
    png('block',name,a)
for name,design,mat in [('warning','hazard','yellow'),('vent','vent','steel'),('dial','dial','red'),('fan','fan','silver'),('turbine','fan','aqua'),('screen','signal','mint'),('board','pcb','mint'),('flower','flower','rose'),('sapling','flower','lime')]:
    panel(name,colors[mat],design)
for mat in ['mint','red','orange','lime','blue','violet','rose','aqua','yellow']:
    panel(mat+'_lit',colors[mat],'light');panel(mat+'_bar',colors[mat],'gauge')
sides='north east south west up down'.split()
def cube(x,y,z,X,Y,Z,mat,front=None,top=None):
    faces={}
    for f in sides:
        tex=(front if f=='north' else top if f=='up' else None) or mat
        face={'texture':'#'+tex}
        if tex not in colors:face['uv']=[0,0,16,16]
        faces[f]=face
    els.append({'from':[x,y,z],'to':[X,Y,Z],'faces':faces})
def model(name):
    used={v['texture'][1:] for e in els for v in e['faces'].values()}
    t={k:ns+':block/'+k for k in sorted(used)}
    t['particle']=ns+':block/slate'
    obj('models/block/'+name,{'parent':'minecraft:block/block','textures':t,'elements':els})
def block(name):
    obj('blockstates/'+name,{'variants':{'facing='+d:{'model':ns+':block/'+name,'y':90*i} for i,d in enumerate(sides[:4])}})
    obj('models/item/'+name,{'parent':ns+':block/'+name})
    model(name)
def pole(x,z,c='steel',bottom=2,top=15):
    cube(x,bottom,z,x+2,top,z+2,c)
    for y in [bottom,top-1]:cube(x-.25,y,z-.25,x+2.25,y+1,z+2.25,'brass')
def vat(x,z,w,col,b=3,t=14):
    cube(x,b,z,x+w,t,z+w,col+'_lit')
    for y in (b,t-1):cube(x-.25,y,z-.25,x+w+.25,y+1,z+w+.25,'steel')
    cube(x+1,b+1,z-.1,x+1.5,t-1,z,'ceramic')
def face(x,y,w,h,mat,z=1):
    cube(x,y,z-.35,x+w,y+h,z,'rubber',mat)
def feet(color):
    cube(.5,1,.5,15.5,3,15.5,'ink')
    for x in [1,12]:
        for z in [1,12]:cube(x,0,z,x+3,1,z+3,'rubber')
    cube(1,3,1,15,4,15,color)
    cube(4,1,.25,12,2.75,.5,'steel','vent')
def frame(color,body='slate'):
    cube(1,4,1,15,14,15,body)
    cube(.5,14,.5,15.5,15.5,15.5,'ink',color,'vent')
    for x in (0,14):
        cube(x,4,3,x+2,14,13,'steel')
        for z in [3,11]:cube(x,4,z,x+2,14,z+2,color)
        for y in (6,8,10,12):cube(x, y,5,x+2.1 if x==0 else 16,y+1,11,'rubber')
    face(2,5,12,8,'vent')
def unit(k,c):
    feet(c)
    if k in ('press','crusher','compactor','molder','assembler','ball_assembler'):
        cube(1,4,11,15,14,15,'slate','vent')
        for x in (1,13):pole(x,2,'silver',4,15)
        cube(.5,13,.5,15.5,15.5,15.5,c,'warning' if k in ('crusher','press') else c,'board')
        cube(3,4,1,13,5,11,'steel','warning')
        if k=='crusher':
            for x in [3.75,8.25]:
                cube(x,6,2,x+4,11,11,'ink','fan')
                for z in [3,6,9]:cube(x-.25,5.5,z,x+4.25,11.5,z+1,'steel')
        elif k in ('assembler','ball_assembler'):
            cube(4,5,3,12,6,10,'rubber',top='board')
            for x in [4,10]:
                cube(x,9,4,x+2,13,6,'ink');cube(x+.5,8,4.5,x+1.5,9,5.5,'brass')
            if k=='ball_assembler':
                cube(6,6,4,10,8,8,'ceramic');cube(6,8,4,10,10,8,'red')
            else:cube(6,6,4,10,7,8,'mint','board','board')
        else:
            cube(6,9,4,10,13,8,'silver')
            cube(3.5,8,1.5,12.5,10,11,'ink',c)
            if k=='compactor':cube(4,5,2,12,7,10,'slate','vent')
            if k=='molder':cube(6,5,3,10,7,7,'rose_lit')
    elif k in ('greenhouse','orchard','composter'):
        cube(1,4,1,15,7,15,'wood','vent')
        cube(1,7,1,15,8,15,'ink')
        for x in (1,13):
            for z in (1,13):pole(x,z,'mint' if k=='greenhouse' else 'wood',7,15)
        if k=='composter':
            cube(2,8,2,14,12,14,'wood','sapling','lime_lit')
            cube(.75,12,.75,15.25,14,15.25,'steel',top='fan')
        else:
            for x,z,y in [(3.5,3,12),(9,5,13),(5,9,14)]:
                cube(x+1,8,z+1,x+2,y,z+2,'lime')
                cube(x,y-3,z,x+3,y,z+3,'lime_lit','flower' if k=='orchard' else 'sapling')
            cube(.5,14,.5,15.5,15.5,15.5,c,'mint_bar','aqua_lit')
    elif k in ('lab','refinery','extractor','synthesizer','bio','compressor','tank','purifier'):
        cube(2,4,11,14,14,15,'ink','vent')
        if k=='tank':
            vat(2,2,12,'blue',4,15)
            face(7,5,2,8,'aqua_bar',2)
        else:
            vat(1,2,6,c,4,15)
            vat(9,3,5,{'lab':'mint','bio':'yellow','refinery':'orange','purifier':'blue','compressor':'aqua','extractor':'lime','synthesizer':'rose'}[k],4,12)
            cube(4,12,5,13,14,7,'brass')
            cube(10,13,4,12,16,6,'steel')
            cube(8,4,.75,15,9,3,'ink','dial' if k in ('compressor','purifier') else 'screen')
        cube(.5,4,12,15.5,15,14,'slate')
    elif k in ('pump','irrigator','hydraulic','wind'):
        cube(2,4,4,14,14,14,'ink')
        cube(3,4,1,13,14,5,c,'fan' if k=='wind' else 'turbine')
        for x in [0,13]:
            cube(x,6,5,x+3,11,10,'steel')
            cube(x+.5,5,1,x+2.5,13,5,'brass')
        if k=='wind':
            for y in [6,9,12]:cube(1,y,10,15,y+1,16,'ceramic')
        if k=='pump':cube(5,14,5,11,16,11,'steel','blue_bar','fan')
        if k=='irrigator':cube(1,14,7,15,16,9,'blue','aqua_bar')
        if k=='hydraulic':vat(5,8,6,'blue',12,16)
    elif k=='electric':
        cube(1,4,10,15,13,15,'slate','board')
        for x in (2,10):
            cube(x,4,3,x+4,15,7,'yellow_lit')
            for y in (5,8,11,14):cube(x-.5,y,2.5,x+4.5,y+1,7.5,'brass')
        cube(5,4,.5,11,9,3,'ink','dial')
    elif k=='chest':
        cube(1,4,1,15,11,15,'steel')
        cube(.5,11,.5,15.5,15,15.5,'slate',top='vent')
        for x in (2,12):cube(x,4,.3,x+2,15.3,15.7,c)
        cube(6,8,0,10,12,2,'brass','yellow_lit')
    else:
        frame(c,'ceramic' if k in ('controller','recycler') else 'slate')
        if k in ('thermal','furnace'):
            face(3,5,10,6,c+'_lit',.6)
            for x in (4,7,10):cube(x,5,.1,x+1,11,.6,'ink')
            face(4,11,8,2,'warning',.6)
            if k=='thermal':
                for x in (2,11):cube(x,14,9,x+3,16,13,'steel',top='rubber')
        if k=='controller':
            cube(2,5,0,14,14,1,'rubber','screen')
            for x in (3,6,9,12):cube(x,3,.1,x+1,4,.5,'mint_lit' if x>3 else 'red_lit')
        if k=='battery':
            for x in (3,7,11):face(x,5,2,8,'yellow_bar',.55)
            cube(3,15.5,5,6,16,10,'red');cube(10,15.5,5,13,16,10,'silver')
        if k=='recycler':face(4,5,8,8,'fan',.55)
    block(k)
palette='yellow red blue aqua lime blue orange orange red aqua mint yellow blue violet lime rose rose aqua lime rose red violet violet mint'.split()
for k,c in list(zip(kinds,palette))+[('battery','yellow'),('tank','blue'),('chest','brass'),('controller','mint')]:
    els=[];unit(k,c)
for k,c in [('pipe','orange'),('duct','blue'),('cable','yellow'),('filter','mint')]:
    els=[]
    cube(4,4,4,12,12,12,'slate','board' if k=='filter' else c+'_lit',c+'_bar')
    model(k)
    multi=[{'apply':{'model':ns+':block/'+k}}]
    for d,(rx,ry) in zip(sides,[(0,0),(0,90),(0,180),(0,270),(270,0),(90,0)]):
        multi.append({'when':{d:'true'},'apply':{'model':ns+':block/'+k+'_arm','x':rx,'y':ry}})
    obj('blockstates/'+k,{'multipart':multi})
    els=[]
    cube(5,5,0,11,11,4,c);cube(4.5,4.5,.25,11.5,11.5,1.5,'ink');cube(4.5,4.5,3,11.5,11.5,4,'steel')
    model(k+'_arm')
    cube(4,4,4,12,12,12,'slate','board' if k=='filter' else c+'_lit',c+'_bar')
    cube(5,5,12,11,11,16,c);cube(4.5,4.5,14,11.5,11.5,15.75,'ink')
    model(k+'_icon')
    obj('models/item/'+k,{'parent':ns+':block/'+k+'_icon'})
parts=dict(wrench='Chave inglesa',rotor='Rotor',circuit='Circuito de controle',speed_module='Módulo de velocidade',economy_module='Módulo de eficiência',capacity_module='Módulo de capacidade',refined_redstone='Redstone refinada',carbon_briquette='Briquete de carvão',biomass='Biomassa',seed_oil='Óleo de sementes',lubricant='Lubrificante',pressurized_water='Água pressurizada',feed='Ração',rich_feed='Ração nutritiva',premium_feed='Ração premium',extract='Extrato de berries',alloy='Liga industrial',scrap='Sucata')
for metal,pt in zip(['copper','iron','gold'],['cobre','ferro','ouro']):
    parts[metal+'_plate']='Placa de '+pt
    parts[metal+'_dust']='Pó de '+pt
    parts['washed_'+metal]=pt.capitalize()+' purificado'
for col,pt in zip('red blue yellow black green pink white'.split(),'vermelha azul amarela preta verde rosa branca'.split()):
    parts[col+'_shell']='Casca moldada '+pt
palette='silver steel mint orange lime blue red ink lime yellow orange blue brass mint violet rose orange steel brass brass brass silver silver silver yellow yellow yellow red blue yellow ink lime rose ceramic'.split()
for (name,title),mat in zip(parts.items(),palette,strict=True):
    lang['item.'+ns+'.'+name]=title
    c=colors[mat]
    img=Image.new('RGBA',(16,16));d=ImageDraw.Draw(img)
    def poly(p,color=c):
        d.polygon(p,fill=tint(color),outline=tint('171e31'))
    def line(p,v=45):
        d.line(p,fill=tint(c,v))
    def rect(x,y,x2,y2,v=0):
        d.rectangle((x,y,x2,y2),fill=tint(c,v))
    if name=='wrench':
        poly([(9,2),(12,1),(10,4),(12,6),(15,3),(14,7),(12,9),(10,9),(4,15),(1,14),(1,12),(7,6),(7,4)])
        line([2,12,9,5]);rect(8,4,9,6,50);d.point((3,13),fill=tint('141f22'))
    elif name=='rotor':
        for p in [[7,7,5,2,10,0,9,7],[8,7,14,5,15,10,8,9],[8,8,10,14,5,15,6,8],[7,8,1,10,0,5,7,6]]:
            poly(p)
        d.ellipse((5,5,10,10),fill=tint('da8a4a'),outline=tint('182838'));rect(7,7,8,8,-45)
    elif name.endswith('module') or name=='circuit':
        for x in [3,6,9,12]:d.line((x,1,x,14),fill=tint('ffc35f'))
        poly([2,2,13,2,13,13,2,13]);rect(3,3,12,3,40);rect(4,5,11,11,-78)
        if name=='speed_module':line([5,6,7,8,5,10,7,8,5,6]);line([8,6,10,8,8,10])
        elif name=='economy_module':line([6,6,9,6,6,10,9,10])
        elif name=='capacity_module':rect(5,8,10,8,60);rect(7,6,8,10,60)
        else:rect(6,7,9,9,25)
    elif name.endswith('dust') or name=='refined_redstone':
        poly([1,12,5,8,6,6,9,5,14,11,14,13,9,14,4,14])
        line([3,12,7,7,9,7]);line([8,13,12,11],-26);rect(3,5,4,6,20);rect(10,2,11,3)
    elif name.endswith('plate') or name=='alloy':
        poly([1,8,9,3,15,7,15,10,7,14,1,11]);line([2,8,7,11,14,7]);line([2,10,7,13,14,9],-45)
    elif name.endswith('shell'):
        poly([1,10,2,7,5,4,10,4,14,8,14,11,11,13,4,13,1,11])
        rect(4,7,5,8,57);rect(6,6,8,6,57);line([3,11,12,11],-32)
    elif name in ['seed_oil','lubricant','pressurized_water','extract']:
        poly([5,1,10,1,10,5,13,8,13,13,10,15,5,15,2,13,2,8,5,5],'94bec7')
        d.rectangle((5,1,10,3),fill=tint('62473d'));rect(4,8,11,12);rect(5,13,10,13,-30);rect(4,8,5,10,68)
    elif name.endswith('feed'):
        poly([4,2,11,2,10,5,13,9,13,13,10,15,4,15,2,13,2,9,5,5])
        rect(4,5,11,5,-50);rect(4,8,10,12,30);rect(6,9,8,11,-37)
    else:
        poly([1,8,5,3,10,2,14,6,14,12,10,14,4,13]);rect(4,6,8,9,40);rect(8,4,11,7,23);rect(9,9,12,12,-41)
    png('item',name,img)
    obj('models/item/'+name,{'parent':'minecraft:item/generated','textures':{'layer0':ns+':item/'+name}})
for locale in ['pt_br','en_us']:obj('lang/'+locale,lang)
def ident(name):
    return ns+':'+name[1:] if name.startswith('@') else 'minecraft:'+name
def bench(key,pattern,ingredients,count=1):
    letters=sorted(set(''.join(pattern)) - {' '})
    assert len(letters)==len(ingredients),(key,letters)
    data={'type':'minecraft:crafting_shaped','category':'redstone','pattern':pattern,
        'key':{a:{'item':ident(v)} for a,v in zip(letters,ingredients)},'result':{'id':ns+':'+key,'count':count}}
    dump(res/'data'/ns/'recipe'/(key+'.json'),data)
bench('wrench',['I I',' C ',' I '],['copper_ingot','iron_ingot'])
bench('seed_oil',['SS','SS'],['wheat_seeds'])
bench('circuit',['CRC',' G ','CRC'],['copper_ingot','gold_ingot','redstone'])
bench('rotor',[' I ','ICI',' I '],['copper_ingot','iron_ingot'])
for name,core in [('speed','sugar'),('capacity','chest'),('economy','emerald')]:
    bench(name+'_module',['ACA','BDB','ACA'],['@alloy',core,'@circuit','diamond'])
for name,core in zip(['cable','pipe','duct','filter'],['redstone','hopper','bucket','comparator']):
    bench(name,['CCC','GXG','CCC'],['copper_ingot','glass',core],2 if name=='filter' else 8)
cores='redstone_block furnace water_bucket feather wheat_block bucket grindstone blast_furnace piston cauldron crafting_table iron_block heavy_weighted_pressure_plate blaze_powder wheat_seeds oak_sapling shears sprinkler composter terracotta snowball brewing_stand ender_pearl stonecutter'.replace('wheat_block','hay_block').replace('sprinkler','dispenser').split()
for i,(k,core) in enumerate(list(zip(kinds,cores))+[('battery','lightning_rod'),('tank','glass'),('chest','chest'),('controller','observer')]):
    advanced=k in ('controller','lab','synthesizer','ball_assembler','recycler','refinery','compressor')
    bench(k,['ABA','CXC','ADA'],['@alloy' if advanced else 'iron_ingot','@circuit','@copper_plate' if advanced else 'copper_ingot','@rotor',core])
assert len(kinds)==32 and len(parts)==34
