"""Build an offline Dvor preview using the packed game models, textures and OGG files."""
import argparse
import base64
import io
import json
from pathlib import Path
from zipfile import ZipFile

from PIL import Image

ASSETS = 'assets/livingcities/'

KEYS = ['park_swing_item', 'play_spinner', 'play_slide_item', 'sandpit', 'spring_pony',
        'pull_up_bar_item', 'park_stepper_item', 'play_rubber', 'track_rubber']
SOUNDS = ['swing_creak', 'round_roll', 'slide_glide', 'wood_tap', 'metal_tap', 'grip_bar',
          'step_pump', 'mat_step', 'mat_step']


def model(jar, key, textures):
    def load(name):
        return json.loads(jar.read(ASSETS + 'models/block/furniture/' + name + '.json'))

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
    if key == 'park_swing_item':
        seats = len(load('park_swing_0')['elements'])
        chains = len(load('park_swing_1')['elements'])
        for i, cube in enumerate(boxes[:seats + chains]):
            cube['motion'] = 'seat' if i < seats else 'chain'
    if key == 'play_spinner':
        for cube in boxes:
            cube['motion'] = 'round'
    for e in boxes:
        if 'rotation' in e:
            rot = e['rotation']
            assert rot['axis'] == 'z' and not rot.get('rescale')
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
    args = parser.parse_args()
    textures = {}
    models = []
    with ZipFile(args.jar) as new:
        models = [model(new, key, textures) for key in KEYS]
        sounds = ['data:audio/ogg;base64,' + base64.b64encode(
            new.read(ASSETS + 'sounds/' + key + '_1.ogg')).decode() for key in SOUNDS]
    template = Path(__file__).with_name('play_template.html').read_text('utf-8-sig')
    payload = dict(textures=textures, models=models, sounds=sounds)
    args.output.parent.mkdir(exist_ok=True, parents=True)
    args.output.write_bytes(template.replace('/*BUNDLE*/', json.dumps(payload, separators=(',', ':'))).encode())
    print(len(models), 'models,', len(textures), 'texture references,', len(sounds), 'sounds')


if __name__ == '__main__':
    main()
