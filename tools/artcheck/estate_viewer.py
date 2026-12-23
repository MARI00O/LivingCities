"""Build a standalone Kvartal preview with paired idle / active models and sound samples."""
import argparse
import base64
import io
import json
from pathlib import Path
from zipfile import ZipFile

from PIL import Image

ASSETS = 'assets/livingcities/'

KEYS = ['apartment_model', 'house_model', 'shop_model', 'plan_easel_item', 'key_display', 'agency_desk',
        'lounge_chair', 'citrus_planter', 'estate_sign_item']
SOUNDS = ['model_light', 'brochure', 'model_light', 'plan_flip', 'key_hook', 'portfolio_slide',
          'fabric_rustle', 'planter_set', 'metal_set']


def model(jar, key, textures):
    def load(name):
        return json.loads(jar.read(ASSETS + 'models/block/furniture/' + name + '.json'))

    if key == 'plan_easel_item_on':
        base = key.removesuffix('_item_on')
        suffix = '_on'
        m = load(base + '_lower' + suffix)
        upper = load(base + '_upper' + suffix)
        for part in upper['elements']:
            for corner in ('from', 'to'):
                part[corner][1] += 16
        m['elements'].extend(upper['elements'])
        m['textures'].update(upper['textures'])
    else:
        m = load(key)
    refs = {}
    for code, path in m['textures'].items():
        if code == 'particle':
            continue
        ref = path
        if ref not in textures:
            data = jar.read(ASSETS + 'textures/' + path.split(':')[1] + '.png')
            with Image.open(io.BytesIO(data)) as im:
                textures[ref] = [im.width, im.height, base64.b64encode(im.convert('RGBA').tobytes()).decode()]
        refs[code] = ref
    boxes = m['elements']
    center = [(min(e['from'][i] for e in boxes) + max(e['to'][i] for e in boxes)) / 2 for i in range(3)]
    for e in boxes:
        assert 'rotation' not in e
        for k, face in e['faces'].items():
            assert not face.get('rotation') and face['texture'][1:] in refs
        for k in ('from', 'to'):
            e[k] = [v - c + t for v, c, t in zip(e[k], center, [8, 15, 10])]
    return dict(elements=boxes, textures=refs)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('jar', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    textures = {}
    models = []
    with ZipFile(args.jar) as new:
        for i, key in enumerate(KEYS):
            group = []
            group.append(model(new, key, textures))
            if i < 5:
                group.append(model(new, key + '_on', textures))
            models.append(group)
        sounds = ['data:audio/ogg;base64,' + base64.b64encode(
            new.read(ASSETS + 'sounds/' + key + '_1.ogg')).decode() for key in SOUNDS]
    template = Path(__file__).with_name('estate_template.html').read_text('utf-8-sig')
    payload = dict(textures=textures, models=models, sounds=sounds)
    args.output.parent.mkdir(exist_ok=True, parents=True)
    args.output.write_bytes(template.replace('/*BUNDLE*/', json.dumps(payload, separators=(',', ':'))).encode())
    print(len(models), 'models,', len(textures), 'texture references,', len(sounds), 'sounds')


if __name__ == '__main__':
    main()
