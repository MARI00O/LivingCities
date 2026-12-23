"""Build an offline retail preview using the packed game models, textures and OGG files."""
import argparse
import base64
import io
import json
from pathlib import Path
from zipfile import ZipFile

from PIL import Image

ASSETS = 'assets/livingcities/'

GROUPS = [
    ('Ателье', ['sewing_machine','clothes_rack_item','mannequin_green_item','dressing_mirror_cherry_item',
               'fitting_booth','bolt_rack_item','boot_display','case_tray','cutting_table']),
    ('Магазины', ['shop_counter','shop_wrap','packing_bags','pantry_rack_item','harvest_crate','tool_wall_item',
                 'builder_bin','travel_rack_item']),
    ('Вывески', [k+'_lightbox' for k in 'tailor clothing hardware general fuel grocery cafe bakery pharmacy furniture'.split()]+['shop_fascia']),
    ('Манекены', ['mannequin_'+k+'_item' for k in 'beige gray charcoal red blue yellow pink'.split()]),
    ('Зеркала', ['dressing_mirror_'+k+'_item' for k in 'oak spruce birch dark_oak white'.split()])]
SOUNDS = ['stitch','bag_unfold','bag_crease','curtain','switch_on','switch_off']


def model(jar, key, textures, prefix=''):
    def load(name):
        return json.loads(jar.read(ASSETS + 'models/block/furniture/' + name + '.json'))

    if key=='shop_counter':
        m=json.loads(jar.read(ASSETS+'models/block/shop_counter.json'))
        m['elements']=[{'from':[0,0,0],'to':[16,16,16],'faces':{
            side:{'texture':'#'+slot,'uv':[0,0,16,16]} for side,slot in
            zip(('up','down','north','south','east','west'),('top','side','front','side','side','side'))}}]
    elif key in ('fitting_booth','fitting_booth_open'):
        suffix=key[len('fitting_booth'):]
        m=load('fitting_booth_lower'+suffix)
        top=load('fitting_booth_upper'+suffix)
        for part in top['elements']:
            for side in ('from','to'):part[side][1]+=16
        m['elements'].extend(top['elements'])
        m['textures'].update(top['textures'])
    else:
        m=load(key)
        if 'elements' not in m:
            base=load(m['parent'].split('/')[-1])
            base['textures'].update(m['textures'])
            m=base
    refs = {}
    for code, path in m['textures'].items():
        if code == 'particle':
            continue
        ref = prefix+path
        if ref not in textures:
            data = jar.read(ASSETS + 'textures/' + path.split(':')[1] + '.png')
            with Image.open(io.BytesIO(data)) as im:
                textures[ref] = [im.width, im.height, base64.b64encode(im.convert('RGBA').tobytes()).decode()]
        refs[code] = ref
    boxes = m['elements']
    center = [(min(e['from'][i] for e in boxes) + max(e['to'][i] for e in boxes)) / 2 for i in range(3)]
    for e in boxes:
        if 'rotation' in e:
            rot = e['rotation']
            assert rot['axis'] == 'x' and not rot.get('rescale')
            rot['origin'] = [v - c + t for v, c, t in zip(rot['origin'], center, [8, 15, 10])]
        for k, face in e['faces'].items():
            assert not face.get('rotation') and face['texture'][1:] in refs
        for k in ('from', 'to'):
            e[k] = [v - c + t for v, c, t in zip(e[k], center, [8, 15, 10])]
    return dict(elements=boxes, textures=refs)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('jar', type=Path)
    parser.add_argument('output', type=Path)
    parser.add_argument('--before',type=Path,help='Optional R34 JAR for same-scale comparisons')
    args = parser.parse_args()
    textures = {}
    models = []
    rows=[]
    with ZipFile(args.jar) as new:
        lang=json.loads(new.read(ASSETS+'lang/ru_ru.json'))
        def add(source,key,prefix=''):
            models.append(model(source,key,textures,prefix))
            return len(models)-1
        for group,keys in GROUPS:
            for key in keys:
                idx=add(new,key)
                alt=add(new,key+'_on') if key.endswith('_lightbox') else add(new,key+'_open') if key=='fitting_booth' else None
                label=lang['block.livingcities.'+key.removesuffix('_item')]
                rows.append(dict(group=group,key=key,idx=idx,alt=alt,old=None,label=label))
        if args.before:
            with ZipFile(args.before) as old:
                for row in rows:
                    key=row['key']
                    if key=='clothes_rack_item':
                        row['old']=add(old,'clothes_rack','old/')
                    elif key.startswith(('mannequin_', 'dressing_mirror_')) or key in ('sewing_machine','clothes_rack','shop_counter'):
                        row['old']=add(old,key,'old/')
        sounds = ['data:audio/ogg;base64,' + base64.b64encode(
            new.read(ASSETS + 'sounds/' + key + '_1.ogg')).decode() for key in SOUNDS]
    template = Path(__file__).with_name('retail_template.html').read_text('utf-8-sig')
    payload = dict(textures=textures, models=models, sounds=sounds, rows=rows)
    args.output.parent.mkdir(exist_ok=True, parents=True)
    args.output.write_bytes(template.replace('/*BUNDLE*/', json.dumps(payload, separators=(',', ':'))).encode())
    print(len(models), 'models,', len(textures), 'texture references,', len(sounds), 'sounds')


if __name__ == '__main__':
    main()
