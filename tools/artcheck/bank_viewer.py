"""Build a standalone bank preview with paired R23.1 / R24 models and sound samples."""
import argparse
import base64
import io
import json
from pathlib import Path
import sys
from zipfile import ZipFile

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "furnigen"))
import generate_furniture as furniture

ASSETS = 'assets/livingcities/'

KEYS = ['atm_item', 'safe', 'cash_counter', 'teller_window', 'bank_lamp', 'bank_counter', 'deposit_boxes', 'bank_sign_item']
SOUNDS = ['atm_read', 'safe_open', 'bill_feed', 'teller_bell', 'switch_on', 'wood_set', 'metal_drawer', 'metal_set']


def model(jar, key, textures, prior=False):
    legacy = key == 'atm_item' and prior
    path = 'item/atm' if legacy else 'block/furniture/' + key
    m = json.loads(jar.read(ASSETS + 'models/' + path + '.json'))
    refs = {}
    for code, path in m['textures'].items():
        if code == 'particle':
            continue
        ref = ('R23.1/' if prior else 'R24/') + path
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
            if 'uv' not in face:
                assert prior
                face['uv'] = furniture.auto_uv(k, e['from'], e['to'])
            assert not face.get('rotation') and face['texture'][1:] in refs
        for k in ('from', 'to'):
            e[k] = [v - c + t for v, c, t in zip(e[k], center, [8, 15, 10])]
    return dict(elements=boxes, textures=refs)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('before', type=Path)
    parser.add_argument('after', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    textures = {}
    models = []
    with ZipFile(args.before) as old, ZipFile(args.after) as new:
        for i, key in enumerate(KEYS):
            group = []
            if i < 2:
                group.append(model(old, key, textures, prior=True))
            group.append(model(new, key, textures))
            if 2 <= i <= 4:
                group.append(model(new, key + '_on', textures))
            models.append(group)
        sounds = ['data:audio/ogg;base64,' + base64.b64encode(
            new.read(ASSETS + 'sounds/' + key + '_1.ogg')).decode() for key in SOUNDS]
    template = Path(__file__).with_name('bank_template.html').read_text('utf-8-sig')
    payload = dict(textures=textures, models=models, sounds=sounds)
    args.output.parent.mkdir(exist_ok=True, parents=True)
    args.output.write_bytes(template.replace('/*BUNDLE*/', json.dumps(payload, separators=(',', ':'))).encode())
    print(len(models), 'models,', len(textures), 'texture references,', len(sounds), 'sounds')


if __name__ == '__main__':
    main()
