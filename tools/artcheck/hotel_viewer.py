"""Build a standalone Lyra preview with paired idle / active models and sound samples."""
import argparse
import base64
import io
import json
from pathlib import Path
from zipfile import ZipFile

from PIL import Image

ASSETS = 'assets/livingcities/'

KEYS = ['hotel_door_item', 'quiet_sign', 'hotel_bell', 'luggage_cart_item', 'suitcase', 'hotel_safe',
        'hotel_desk', 'hotel_sign_item']
SOUNDS = ['lock_accept', 'guest_call', 'desk_chime', 'cart_wheels', 'case_unzip', 'safe_open', 'encode_card', 'metal_set']


def model(jar, key, textures):
    def load(name):
        return json.loads(jar.read(ASSETS + 'models/block/furniture/' + name + '.json'))

    if key == 'hotel_door_item_on':
        m = load('hotel_door_lower_open')
        upper = load('hotel_door_upper_open')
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
            if i < 3:
                group.append(model(new, key + '_on', textures))
            models.append(group)
        card = base64.b64encode(new.read(ASSETS + 'textures/item/hotel_card.png')).decode()
        sounds = ['data:audio/ogg;base64,' + base64.b64encode(
            new.read(ASSETS + 'sounds/' + key + '_1.ogg')).decode() for key in SOUNDS]
    template = Path(__file__).with_name('hotel_template.html').read_text('utf-8-sig')
    payload = dict(textures=textures, models=models, sounds=sounds)
    args.output.parent.mkdir(exist_ok=True, parents=True)
    args.output.write_bytes(template.replace('CARD_PNG', card).replace('/*BUNDLE*/', json.dumps(payload, separators=(',', ':'))).encode())
    print(len(models), 'models,', len(textures), 'texture references,', len(sounds), 'sounds')


if __name__ == '__main__':
    main()
