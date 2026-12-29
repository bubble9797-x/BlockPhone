"""Rebuild BlockPhone's pixel art, models and short UI effects. Requires Pillow, numpy and soundfile."""
import json
from pathlib import Path
from PIL import Image, ImageDraw
import numpy as np
import soundfile as sf

base = Path('src/main/resources')
root = base / 'assets/blockphone'

def write(file, obj):
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(json.dumps(obj, indent=2) + '\n', encoding='utf8')

colors = dict(black='#292838', white='#fff9ed', purple='#9656e8', blue='#1779dd', silver='#afbacc')
lang = {'key.blockphone.open':'Open BlockPhone', 'key.category.blockphone.phone':'BlockPhone'}
for name, color in colors.items():
    id = 'phone_'+name
    tex = 'blockphone:item/'+id
    lang['item.blockphone.'+id] = name.title()+' BlockPhone'
    img = Image.new('RGB', (32,32),color)
    d = ImageDraw.Draw(img)
    d.rectangle((0,0,15,31),'#0d0c19')
    for y in range(2,30):
        for x in range(1,15):
            k = max(0, 1 - abs(y - (17+5*np.sin(x/4))) / 12)
            d.point((x,y), (int(36+90*k),int(45+161*k),int(115+138*k)))
    d.line((6,3,9,3),'#111225',1)
    for y in [7,11,23]:
        for i,c in enumerate(['#54fcb3','#ffe88d','#fe7683']): d.rectangle((3+i*4,y,4+i*4,y+1),c)
    d.line((6,28,9,28),'white')
    d.rectangle((17,2,21,11),'#35344b')
    for y in (3,8):
        d.rectangle((18,y,20,y+2),'#120f20')
        d.point((19,y),'#83adff')
    d.line((28,0,28,31),'#cbdaef')
    d.line((31,0,31,31),'#232338')
    path = root / ('textures/item/'+id+'.png')
    path.parent.mkdir(parents=True,exist_ok=True)
    img.save(path)
    def piece(a,b,uv,glow=0):
        return {'from':a, 'to':b, 'light_emission':glow, 'faces':{side:{'texture':'#case','uv':uv.get(side,uv['all'])}
             for side in ('south','north','west','east','up','down')}}
    model = {'textures':{'case':tex,'particle':tex},'gui_light':'front',
      'elements':[piece([4,0,7.3],[12,16,8.7],{'all':[14,0,16,16],'north':[8,0,16,16]}),
                  piece([4,0,8.7],[12,16,8.74],{'all':[0,0,8,16]},13),
                  piece([9,10,7],[11.5,15,7.31],{'all':[8.5,1,11,6]}),
                  piece([3.8,9,7.7],[4,12,8.3],{'all':[14,2,15,5]})],
      'display':{}}
    for view, rot, trans, scale in [
        ('gui',[12,-23,-9],[0,0,0],.9),('ground',[0,0,0],[0,3,0],.4),
        ('fixed',[0,180,0],[0,0,0],1),('firstperson_righthand',[0,-18,0],[-3,4,-2],.72),
        ('firstperson_lefthand',[0,-18,0],[-3,4,-2],.72),
        ('thirdperson_righthand',[70,180,0],[0,3,1],.55),('thirdperson_lefthand',[70,180,0],[0,3,1],.55)]:
        model['display'][view]={'rotation':rot,'translation':trans,'scale':[scale]*3}
    write(root/('models/item/'+id+'.json'),model)
    write(root/('items/'+id+'.json'),{'model':{'type':'minecraft:model','model':tex}})
    write(base/('data/blockphone/recipe/'+id+'.json'),{
       'fabric:load_conditions':[{'condition':'blockphone:crafting'}],
       'type':'minecraft:crafting_shaped','category':'equipment','pattern':['IGI','DCD','IRI'],
       'key':{'I':'minecraft:iron_ingot','G':'minecraft:glass_pane','C':'minecraft:copper_ingot',
              'R':'minecraft:redstone','D':'minecraft:'+('light_gray' if name=='silver' else name)+'_dye'},
       'result':{'id':'blockphone:'+id}})
write(root/'lang/en_us.json',lang)
sounds={}
for i, name in enumerate(['drop','tap']):
    folder=root/'sounds'
    folder.mkdir(exist_ok=True)
    t=np.arange(9600)/48000
    audio=.65*np.sin(2*np.pi*(710*t+330*t*t if i==0 else 520*t-680*t*t))*np.exp(-(22+24*i)*t)*np.minimum(1,700*t)
    sf.write(str(folder/(name+'.ogg')),audio,48000,format='OGG',subtype='VORBIS')
    sounds[name]={'sounds':['blockphone:'+name]}
write(root/'sounds.json',sounds)
