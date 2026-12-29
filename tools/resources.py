"""Deterministic authoring source for the Cisternworks models, pixel art and data."""
import random,json,gzip,struct,math,itertools
from pathlib import Path
from PIL import Image, ImageDraw
base=Path(__file__).resolve().parents[1]/'src'
res=base/'main/resources'
a=res/'assets/cisternworks'
d=res/'data/cisternworks'
random.seed(193)
def put(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,indent=2)+'\n',encoding='utf8')
def png(image,path):
    path.parent.mkdir(parents=True,exist_ok=True)
    image.save(path)
def mul(col,k):
    return tuple(max(0,min(255,round(i*k))) for i in col)
def color(h):return tuple(bytes.fromhex(h))
def tex(name,h,tile=False,frames=1,size=16):
    im=Image.new('RGB',(size,size*frames))
    c=color(h)
    for f in range(frames):
        for x,y in itertools.product(range(size),repeat=2):
            k=1+random.uniform(-.034,.034)
            if tile:
                if x%8==0 or y%8==0:k=.52
                elif x%8==1 or y%8==1:k=1.19
                elif x%8==7 or y%8==7:k=.83
                elif (x+y)%8==5:k=1.04
            elif frames>1:
                k+=.13*math.sin((x+y*2+f*2)*math.pi/8)+.06*math.cos((2*x-y+f*2)*math.pi/8)
                if (x+(y-f)*3)%17==2:k+=.24
            elif name in ['brass','steel','gunmetal','gold','copper','chrome']:
                k+=[-.12,.06,.22,.08,-.05,-.08,-.14,.02][(x+y//3)%8]
            elif name=='waste':k+=.18*math.cos(y*2+x//4)
            else:k+=.03*math.sin((x+y)*.74)
            im.putpixel((x,y+size*f),mul(c,k))
    path=a/f'textures/block/{name}.png'
    png(im,path)
    if frames>1:put(Path(str(path)+'.mcmeta'),{'animation':{'frametime':2,'interpolate':True}})
for pair in 'glaze:eaf3f6 ivory:d7e4ea shadow:b2c5cf brass:cb853d steel:758898 gunmetal:344253 gold:f6bd32 copper:b86642 chrome:c2d5e6 rubber:233039 teal:267673 mint:50b8ad red:c43a2b green:53ce70 waste:75421f soil:9a6730 paper:fff7db lamp:ffd76a'.split():tex(*pair.split(':'))
tex('water','4fbbe0',False,8)
tex('sewage_still','714324',False,8)
tex('sewage_flow','704224',False,8,32)
dyes='white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black'.split()
lang={'tab.cisternworks':'Cisternworks','fluid.cisternworks.sewage':'Sewage','entity.cisternworks.perch':'Bathroom Seat','entity.minecraft.villager.cisternworks.plumber':'Plumber','entity.minecraft.villager.plumber':'Plumber','entity.minecraft.villager.cisternworks:plumber':'Plumber','block.cisternworks.sewage':'Sewage'}
def title(n):return n.replace('_',' ').title()
def loot(name):
    tag='cisternworks:'+name
    put(d/f'loot_table/blocks/{name}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':tag}],'conditions':[{'condition':'minecraft:survives_explosion'}]+([{'condition':'minecraft:block_state_property','block':tag,'properties':{'half':'lower'}}] if name=='bathroom_stall_door' else [])}]})
    lang['block.cisternworks.'+name]=title(name)
def recipe(name,inputs,count=1,ident=None):
    items=[{'item':i if ':' in i else 'minecraft:'+i} for i in inputs.split()]
    put(d/f'recipe/{ident or name}.json',{'type':'minecraft:crafting_shapeless','category':'misc','ingredients':items,'result':{'id':'cisternworks:'+name,'count':count}})
def blockmodel(n,m):put(a/f'models/block/{n}.json',m)
def itemmodel(n,m):put(a/f'models/item/{n}.json',m)
def states(n,v):put(a/f'blockstates/{n}.json',{'variants':v})
def simple(n,t):
    loot(n)
    blockmodel(n,{'parent':'minecraft:block/cube_all','textures':{'all':'cisternworks:block/'+t}})
    itemmodel(n,{'parent':'cisternworks:block/'+n})
    states(n,{'':{'model':'cisternworks:block/'+n}})
for n,h in zip(dyes,'e0edec de7937 ba5099 5aaed9 edc94c 8ac54f f7a6ae 53606b a7b1b6 28888c 8250a4 425791 81513c 54783a b34037 30353c'.split()):
    key=n+'_bathroom_tiles'
    tex(key,h,True);simple(key,key);recipe(key,'quartz calcite '+n+'_dye',8)
simple('turd_block','waste')
names='porcelain_toilet golden_toilet industrial_toilet urinal sink bathtub shower septic_tank water_filter sewage_treatment_machine toilet_paper_holder indicator soap_dispenser hand_dryer sewer_grate manhole_cover'.split()
def box(t,x,y,z,X,Y,Z,r=None):
    textures[t]='cisternworks:block/'+t
    b={'from':[x,y,z],'to':[X,Y,Z],'faces':{face:{'texture':'#'+t} for face in 'north east south west up down'.split()}}
    if r:b['rotation']={'angle':r,'axis':'x','origin':[8,9,11]}
    elements.append(b)
def rim(t,x,y,z,X,Y,Z,w=1,r=None):
    box(t,x,y,z,X,Y,z+w,r);box(t,x,y,Z-w,X,Y,Z,r)
    box(t,x,y,z+w,x+w,Y,Z-w,r);box(t,X-w,y,z+w,X,Y,Z-w,r)
def model():
    textures['particle']=next(iter(textures.values()))
    return {'parent':'minecraft:block/block','textures':textures,'elements':elements,'ambientocclusion':False}
def shapes(n,s):
    b=box
    if n.endswith('_toilet'):
        t,edge,seat={'porcelain_toilet':('glaze','ivory','shadow'),'golden_toilet':('gold','brass','ivory'),'industrial_toilet':('steel','gunmetal','rubber')}[n]
        b(edge,3,0,3,13,1,15);b(t,4,1,5,12,4,14);b(edge,3,3,4,13,5,14)
        b(t,2,4,2,14,6,13);rim(t,2,6,1,14,8,13,2)
        b('soil' if s==4 else 'water',4,6,3,12,6.8,11)
        if s in (3,4):b('waste',6,6.8,6,9,7.8,8);b('soil',7,7.8,6,9,8.2,7.5)
        b(edge,3,6,12,13,10,15);b(t,2,9,12,14,15,16);b(edge,1.5,15,11.5,14.5,16,16)
        b('chrome',3,13,11,6,14,12);b('brass',3,12,10.7,4,13,11.5)
        for x in [3,11]:b('chrome',x,1,4,x+1,1.5,5);b('steel',x,8,10,x+2,9,12)
        if s==1:rim(seat,2,8,1,14,9,11,1.5,22.5)
        elif s==3:rim(seat,2,8,1,14,9,11,1.5,45)
        else:rim(seat,2,8,1,14,9,11,1.5)
        if s==0:b(t,2,9,1,14,10,11)
        elif s==1:b(t,2,9,1,14,10,11,45)
        else:b(t,2,9,10,14,19,11);b(edge,3,10,9.8,13,18,10)
        if n=='industrial_toilet':
            for x in (1,14):b('copper',x,3,12,x+1,13,15);b('rubber',x,9,11,x+1,11,16)
    if n=='sink':
        b('shadow',5,0,6,11,1,13);b('ivory',6,1,7,10,8,12);b('glaze',1,7,4,15,9,16)
        rim('glaze',1,9,4,15,11,16,1.5);b('gunmetal',7,9,8,9,9.2,10)
        b('chrome',7,10,13,9,15,15);b('chrome',7,14,9,9,15,13)
        for x,t in [(4,'red'),(11,'teal')]:b(t,x,11,13,x+1.5,12.5,15)
        if s:b('water',7.5,9.2,9,8.5,14,10)
    if n=='urinal':
        b('ivory',3,3,12,13,14,16);b('glaze',3,2,7,13,5,14);rim('glaze',3,5,6,13,7,14,1)
        for x in (3,12):b('glaze',x,6,9,x+1,13,13)
        b('chrome',6,13,11,10,15,13);b('water',5,5,7,11,5.2,11);b('steel',7,6,11.6,9,7,12)
    if n=='bathtub':
        for x in (1,13):
            for z in (1,13):b('brass',x,0,z,x+2,2,z+2)
        b('ivory',1,2,1,15,4,15);rim('ivory',1,4,1,15,9,15);rim('glaze',0,9,0,16,10,16,2)
        b('chrome',6,10,14,8,14,16);b('chrome',6,13,11,8,14,14);b('steel',7,4,7,9,4.1,9)
        if s:b('water',2,4,2,14,8.7,14)
    if n=='shower':
        if s==5:
            b('chrome',7,0,14,9,15,16);b('chrome',7,14,7,9,15,14)
            b('steel',5,13,5,11,14,11);b('gunmetal',5.5,12.6,5.5,10.5,13,10.5)
        else:
            b('glaze',0,0,0,16,1,16);rim('ivory',0,1,0,16,2,16);b('steel',6,1,6,10,1.25,10)
            b('chrome',7,1,14,9,16,16);b('gunmetal',5,9,12,11,11,15)
            b('red',5,9,11,7,11,12);b('teal',9,9,11,11,11,12)
            if s:
                for x,z in [(6,6),(8,8),(10,6),(6,10),(10,10)]:b('water',x,1.25,z,x+.45,28.5,z+.45)
    if n in names[7:10]:
        shell={'septic_tank':'steel','water_filter':'teal','sewage_treatment_machine':'copper'}[n]
        for y in (0,14):b('gunmetal',0,y,0,16,y+2,16)
        b(shell,1,2,1,15,14,15)
        for x in [0,13]:
            for z in [0,13]:
                b('brass',x,2,z,x+3,14,z+3);b('chrome',x+1,14,z+1,x+2,16.2,z+2)
        for z in [0,15]:
            b('gunmetal',4,3,z,12,11,z+1);b('waste' if z or n=='septic_tank' else 'water',5,4,z-.06,11,10,z+1.06)
        b('green' if s else 'red',4,12,.4,6,13,1);b('ivory',7,12,.4,11,13,1)
        if n=='septic_tank':
            for y in [5,8]:b('steel',3,y,-.1,13,y+1,1)
            b('steel',4,16,4,12,16.5,12)
        elif n=='water_filter':
            for x in [5,8,11]:b('chrome',x,3,-.2,x+.6,11,.3)
        else:
            b('brass',6,5,-.4,10,9,0);b('gunmetal',7,6,-.6,9,8,0)
            for y in (4,7,10):b('steel',14,y,4,15.5,y+1,12)
    if n in names[10:14]:
        b('gunmetal',3,6,14,13,14,16)
        if n=='toilet_paper_holder':
            b('brass',2,10,11,14,11,15);b('paper',4,8,9,12,13,14);b('glaze',4,6,8.8,12,11,9)
            b('soil',3.8,10,11,12.2,11,12)
        if n=='indicator':
            b('green' if not s else 'red',4,7,13,12,13,14)
            b('glaze',7,8,12.8,9,12,13) if s else b('glaze',5,9,12.8,11,11,13)
        if n=='soap_dispenser':
            b('mint',5,7,11,11,13,14);b('ivory',5,12,10,11,14,14);b('steel',7,5,12,9,7,14)
            if s:b('mint',7,3,12,8,5,13)
        if n=='hand_dryer':
            b('ivory',3,7,11,13,14,15);b('steel',4,5,11,12,7,14)
            for x in (5,7,9):b('rubber',x,5,10.7,x+1,7,11)
            b('green' if s else 'red',7,9,10.7,9,10,11)
    if n in names[14:]:
        if n=='manhole_cover' and s:b('gunmetal',0,0,14,16,16,16);b('steel',2,2,13,14,14,14)
        else:
            rim('gunmetal',0,14,0,16,16,16,2)
            for x in range(2,14,3):b('steel',x,14,2,x+1.5,16,14)
            if n=='manhole_cover':b('gunmetal',2,14,2,14,15,14);b('brass',6,15,6,10,16,10)
for n in names:
    loot(n);variants={}
    stages=[0,1,2,3,4] if n.endswith('_toilet') else [0,1,5] if n=='shower' else [0] if n in ['urinal','sewer_grate','septic_tank','toilet_paper_holder'] else [0,1]
    for s in stages:
        textures={};elements=[]
        shapes(n,s);blockmodel(n+str(s),model())
    for i,f in enumerate(['north','east','south','west']):
        for s in range(6):
            m=s if s in stages else 0
            variants[f'facing={f},stage={s}']={'model':'cisternworks:block/'+n+str(m),'y':i*90}
    states(n,variants)
    itemmodel(n,{'parent':'cisternworks:block/'+n+'0'})
lang['block.cisternworks.indicator']='Occupied / Vacant Indicator'

n='bathroom_stall_door';loot(n);v={}
for top,locked in itertools.product(range(2),repeat=2):
    textures={};elements=[]
    box('teal',0,0,13,16,16,16)
    box('mint',2,1,12.8,14,15,16.2)
    for x in [0,15]:box('gunmetal',x,0,12.5,x+1,16,16.4)
    if top:
        box('gunmetal',4,4,12,12,9,16.5)
        box('red' if locked else 'green',5,5,11.7,11,8,16.8)
    else:box('brass',10,12,12,14,14,17)
    label=n+str(top)+str(locked)
    blockmodel(label,model())
    for i,f in enumerate(['north','east','south','west']):
        for opened,hinge in itertools.product(range(2),repeat=2):
            key=f'facing={f},half={["lower","upper"][top]},hinge={["left","right"][hinge]},locked={str(bool(locked)).lower()},open={str(bool(opened)).lower()}'
            v[key]={'model':'cisternworks:block/'+label,'y':(i+opened*(1 if not hinge else -1))%4*90}
states(n,v)
for n in ['plumbing_wrench','plunger','toilet_paper','turd','fertilizer','sewage_bucket','bathroom_stall_door']:
    im=Image.new('RGBA',(16,16));pen=ImageDraw.Draw(im)
    ink='#202c38'
    def rect(coords,c):pen.rectangle(coords,fill='#'+c,outline=ink)
    if n=='plumbing_wrench':
        pen.line((2,13,11,4),ink,5);pen.line((2,13,11,4),'#df874a',3);pen.line((2,12,9,5),'#fac069',1)
        pen.polygon([(12,0),(7,2),(6,6),(10,10),(14,8),(15,4),(12,6),(10,4)],'#9eb7bd',ink)
        pen.point((3,12),ink)
    if n=='plunger':
        pen.line((6,10,14,1),ink,4);pen.line((6,10,14,1),'#d6995a',2)
        pen.polygon([(0,10),(4,7),(8,7),(10,10),(10,15),(7,15)],'#b74933',ink)
        pen.line((0,10,8,15),ink,2);pen.line((4,8,6,8),'#ff8c69',1)
    if n=='toilet_paper':
        rect((2,4,12,13),'dddcd0');rect((8,5,14,14),'fff7e4')
        pen.ellipse((2,1,12,7),'#fffdea',ink);pen.ellipse((5,3,9,5),'#845944',ink)
        pen.line((4,8,4,11),'white',2)
    if n=='turd':
        for x,y,w in [(1,10,13),(3,7,10),(5,4,7),(7,2,4)]:
            pen.ellipse((x,y,x+w,y+4),'#8d5126','#46281c');pen.line((x+2,y+1,x+3,y+1),'#cd8947')
    if n=='fertilizer':
        rect((3,5,12,14),'c78e58');rect((4,2,11,5),'ecbd80');rect((2,7,13,12),'fcdf9d')
        pen.line((7,11,10,8),'#345e3a',2);pen.line((7,10,5,8),'#529644',2)
    if n=='sewage_bucket':
        pen.polygon([(1,4),(14,4),(12,14),(4,14)],'#82959f',ink)
        pen.line((3,6,5,12),'#f3f6e8',2);pen.ellipse((1,2,14,7),'#c8d6d7',ink)
        pen.ellipse((3,4,12,6),'#774325');pen.line((5,5,8,5),'#bf843a')
    if n=='bathroom_stall_door':
        rect((3,0,12,15),'346662');rect((4,1,11,14),'559d93');rect((6,3,9,5),'72df76');pen.line((9,8,11,8),'#ffce75',2)
    png(im,a/f'textures/item/{n}.png')
    itemmodel(n,{'parent':'minecraft:item/generated','textures':{'layer0':'cisternworks:item/'+n}})
    if n!='bathroom_stall_door':lang['item.cisternworks.'+n]=title(n)
for line in """porcelain_toilet quartz quartz quartz water_bucket copper_ingot create:fluid_pipe
golden_toilet cisternworks:porcelain_toilet gold_ingot gold_ingot gold_ingot
industrial_toilet cisternworks:porcelain_toilet create:brass_ingot iron_ingot create:mechanical_pump
urinal quartz quartz iron_nugget create:fluid_pipe
sink quartz quartz iron_ingot create:fluid_pipe
bathtub quartz quartz quartz quartz iron_ingot create:fluid_pipe
shower glass glass iron_ingot create:fluid_pipe
septic_tank iron_ingot copper_ingot create:fluid_tank
water_filter charcoal sand gravel create:fluid_pipe create:andesite_casing
sewage_treatment_machine cisternworks:water_filter create:mechanical_pump create:brass_casing create:fluid_tank
toilet_paper_holder stick iron_nugget copper_ingot
indicator redstone green_dye red_dye iron_ingot
soap_dispenser glass_bottle slime_ball quartz
hand_dryer iron_ingot redstone create:propeller
sewer_grate iron_bars iron_bars copper_ingot
manhole_cover iron_trapdoor copper_ingot iron_nugget
bathroom_stall_door iron_door cyan_dye copper_ingot
toilet_paper paper paper paper stick
plunger slime_ball red_dye stick
plumbing_wrench copper_ingot iron_ingot create:andesite_alloy
fertilizer cisternworks:turd wheat_seeds bone_meal
turd_block """ .strip().splitlines():
    key,*parts=line.split()
    recipe(key,' '.join(parts or ['cisternworks:turd']*9),{'toilet_paper':12,'fertilizer':4}.get(key,1))
recipe('turd','cisternworks:turd_block',9)
for key,value in dict(dry='Needs clean water at the rear or top',clog='Clogged! Use a plunger.',full='Waste tank full. Pump from below.',overflow='Sewage overflow!',flushed='Flushed',status='In %s mB • Out %s mB • Dirt %s/6 • Items %s',clear='Drain cleared',clean='Bowl scrubbed',reject='Wrong fluid or tank full',bucket='A full bucket of output is required',paper='%s rolls stocked',busy='Occupied',dirty='Clean with a brush',blocked='Check the supply, drain and headroom',sit='Right-click again to flush',bath='Fill with a water bucket to bathe',vacant='Vacant',locked='Privacy lock engaged',need='Time for a bathroom break').items():lang['msg.cisternworks.'+key]=value
for key,value in dict(water_filter='1,000 mB sewage → 750 mB water and one turd. Feed the rear. Pump from the front.',sewage_treatment_machine='1,000 mB sewage → 1,000 mB water and one fertilizer. Feed the rear. Pump from the front.',toilet='Supply clean water at the rear or top. Pump sewage from underneath. Right-click to sit and again to flush.',plumbing='Supply taps at the rear or top and extract waste below. A septic tank stores 32 buckets of sewage.').items():lang['guide.cisternworks.'+key]=value
for k,lines in {'plumbing':['Connecting a toilet','Pump clean water into the rear or top.','Pump sewage out underneath to a septic tank.','Power both pumps. Sit, then right-click again to flush.'],'treatment':['Reclaiming water','Feed a bucket of sewage into the back of the machine.','Pump clean water from the front. Collect fertilizer by hand or hopper.','A basic filter gives 750 mB and solid waste instead.']}.items():
    for i,line in enumerate(lines):lang['cisternworks.ponder.'+k+('.header' if i==0 else '.text_'+str(i))]=line
for i,(key,item,name,desc) in enumerate([('root','porcelain_toilet','Indoor Plumbing','Craft a porcelain toilet'),('recycle','fertilizer','Full Circle','Produce your first fertilizer')]):
    obj={'display':{'title':name,'description':desc,'icon':{'id':'cisternworks:'+item}},'criteria':{'get':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':'cisternworks:'+item}]}}}}
    if i:obj['parent']='cisternworks:root'
    else:obj['display']['background']='cisternworks:textures/block/cyan_bathroom_tiles.png'
    put(d/f'advancement/{key}.json',obj)
put(a/'lang/en_us.json',lang)
put(d/'worldgen/configured_feature/waterworks.json',{'type':'cisternworks:waterworks','config':{}})
put(d/'worldgen/placed_feature/waterworks.json',{'feature':'cisternworks:waterworks','placement':[]})
put(d/'neoforge/biome_modifier/waterworks.json',{'type':'neoforge:add_features','biomes':'#minecraft:is_overworld','features':'cisternworks:waterworks','step':'top_layer_modification'})
put(res/'data/minecraft/tags/point_of_interest_type/acquirable_job_site.json',{'replace':False,'values':['cisternworks:treatment']})
put(res/'pack.mcmeta',{'pack':{'pack_format':34,'description':'Cisternworks textures and data'}})
# A tiny writer for original structure templates (big-endian NBT).
def string(s):return struct.pack('>H',len(s.encode()))+s.encode()
def tag(v):
    if isinstance(v,str):return 8,string(v)
    if isinstance(v,int):return 3,struct.pack('>i',v)
    if isinstance(v,list):return 9,bytes([tag(v[0])[0] if v else 10])+struct.pack('>i',len(v))+b''.join(tag(i)[1] for i in v)
    return 10,b''.join(bytes([tag(i)[0]])+string(k)+tag(i)[1] for k,i in v.items())+b'\0'
def structure(path,size,blocks):
    palette=[];data=[]
    for p,n,props in blocks:
        state={'Name':n}
        if props:state['Properties']=props
        if state not in palette:palette.append(state)
        data.append({'pos':list(p),'state':palette.index(state)})
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_bytes(gzip.compress(b'\x0a\x00\x00'+tag({'DataVersion':3955,'size':size,'palette':palette,'blocks':data,'entities':[]})[1],mtime=0))
structure(base/'gameTest/resources/data/cisternworks_tests/structure/lab.nbt',[20,18,20],[((0,0,0),'minecraft:stone',{})])
for name in ['treatment','plumbing']:
    blocks=[((x,0,z),'cisternworks:cyan_bathroom_tiles',{}) for x in range(7) for z in range(7)]
    def add(x,y,n,**p):blocks.append(((x,y,3),n,p))
    def pipe(x,y,*directions):add(x,y,'create:fluid_pipe',**{i:'true' for i in directions})
    if name=='treatment':
        add(0,1,'cisternworks:septic_tank');pipe(1,1,'west','east');add(2,1,'create:mechanical_pump',facing='east')
        add(3,1,'cisternworks:sewage_treatment_machine',facing='east')
        add(4,1,'create:mechanical_pump',facing='east');pipe(5,1,'west','east');add(6,1,'create:fluid_tank')
    else:
        add(2,3,'cisternworks:porcelain_toilet',facing='west');add(6,3,'create:fluid_tank')
        pipe(2,2,'up','down');pipe(2,1,'up','east');add(6,1,'cisternworks:septic_tank')
        for y,direction in [(1,'east'),(3,'west')]:
            pipe(3,y,'east','west');pipe(5,y,'east','west');add(4,y,'create:mechanical_pump',facing=direction)
    structure(a/f'ponder/{name}.nbt',[7,5,7],blocks)
structure(base/'gameTest/resources/data/cisternworks_tests/structure/village.nbt',[34,24,34],[((0,0,0),'minecraft:stone',{})])
blockmodel('sewage',{'textures':{'particle':'cisternworks:block/sewage_still'}})
states('sewage',{'':{'model':'cisternworks:block/sewage'}})
# Pixel stitched overalls for the plumber, using the vanilla profession UV layout.
im=Image.new('RGBA',(64,64))
pen=ImageDraw.Draw(im)
for x in [16,36]:
    pen.rectangle((x,25,x+14,39),fill='#21474d')
    pen.rectangle((x,32,x+14,34),fill='#925337')
    pen.rectangle((x+4,32,x+7,34),fill='#edaf53')
    for o in [2,10]:
        pen.rectangle((x+o,20,x+o+2,29),fill='#27828a')
        pen.point((x+o+1,28),'#ffd179')
pen.rectangle((0,8,31,10),fill='#29898e')
pen.rectangle((8,0,23,7),fill='#277375')
pen.rectangle((11,8,12,9),fill='#ffc164')
png(im,a/'textures/entity/villager/profession/plumber.png')
png(im,a/'textures/entity/zombie_villager/profession/plumber.png')
