"""Build the portable compare view, material sprites and GIMP-compatible palette from two release JARs."""
import argparse
import base64
import io
import json
from pathlib import Path
import sys
from zipfile import ZipFile
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "furnigen"))
import riverside_materials as mats

ASSETS = 'assets/livingcities/'
DIR = 'block/furniture/'
DETAILS = {
    'steel': ('Сталь', 'Светлая полоса по направлению прокатки. Ручки и муфты.', 0),
    'ash': ('Ясень', 'Вытянутые волокна и сучки. Рабочая столешница.', 0),
    'resin': ('Пластик', 'Мягкий переход на кромках. Корпус маски и держатель.', 2),
    'canvas': ('Брезент', 'Саржевое плетение с краевым швом. Боковина катушки.', 1),
    'glass': ('Стекло', 'Холодные блики на тонированном щитке маски.', 2),
    'rubber': ('Резина', 'Рёбра в тени. Рукоять ствола и шланг баллонов.', 1),
    'concrete': ('Бетон', 'Кромка плиты, заполнитель и угловые крепления.', 3),
}


def encode(data):
    return base64.b64encode(data).decode('ascii')


def model(jar, name, version, textures):
    if name == 'floor_tile_concrete':
        faces = {k: dict(texture='#face', uv=[0, 0, 16, 16]) for k in ('north', 'south', 'west', 'east', 'up', 'down')}
        m = dict(textures={'face': 'livingcities:' + DIR + name},
                 elements=[{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': faces}])
    else:
        m = json.loads(jar.read(ASSETS + 'models/' + DIR + name + '.json'))
    refs = {}
    boxes = m['elements']
    for code, path in m['textures'].items():
        if code == 'particle':
            continue
        key = version + '/' + path  # Existing sprite names may have different pixels across revisions.
        if key not in textures:
            data = jar.read(ASSETS + 'textures/' + path.split(':')[1] + '.png')
            with Image.open(io.BytesIO(data)) as im:
                textures[key] = [im.width, im.height, encode(im.convert('RGBA').tobytes())]
        refs[code] = key
    center = [(min(e['from'][i] for e in boxes) + max(e['to'][i] for e in boxes))/2 for i in range(3)]
    for e in boxes:
        assert 'rotation' not in e
        for k in ('from', 'to'):
            e[k] = [v - c + t for v, c, t in zip(e[k], center, [8, 15, 10])]
        for f in e['faces'].values():
            assert not f.get('rotation') and f['texture'][1:] in refs
    return dict(elements=boxes, textures=refs)


def samples(jar, output):
    output.mkdir(exist_ok=True, parents=True)
    rows = []
    lines = ['GIMP Palette', 'Name: Living Cities / Riverside', 'Columns: 6', '#']
    for key, stem in mats.NAMES.items():
        data = jar.read(ASSETS + 'textures/' + DIR + stem + '.png')
        ref = mats.render(key)
        with Image.open(io.BytesIO(data)) as im:
            assert im.size == ref.size == (32, 32) and im.convert('RGB').tobytes() == ref.tobytes(), key
        (output / (stem + '.png')).write_bytes(data)
        title, note, target = DETAILS[key]
        rows.append(dict(stem=stem, title=title, note=note, target=target, src='data:image/png;base64,' + encode(data),
                         shades=mats.RAMPS[key].split()))
        for i, (r, g, b) in enumerate(mats.palette(key)):
            lines.append(f'{r:3} {g:3} {b:3}    {key} {i+1}')
    gpl = ('\n'.join(lines) + '\n').encode('ascii')
    (output / 'Riverside.gpl').write_bytes(gpl)
    return rows, encode(gpl)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('before', type=Path)
    parser.add_argument('after', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    textures = {}
    models = []
    with ZipFile(args.before) as old, ZipFile(args.after) as new:
        for name in ('fire_desk', 'fire_hose', 'air_pack', 'floor_tile_concrete'):
            for state in ('', '_on') if name in ('fire_hose', 'air_pack') else ('',):
                models.append([model(old, name + state, 'R23', textures), model(new, name + state, 'R23.1', textures)])
        rows, gpl = samples(new, args.output.parent / 'Materials')
    template = Path(__file__).with_name('materials_template.html').read_text('utf-8-sig')
    payload = dict(models=models, textures=textures, rows=rows, gpl=gpl)
    args.output.write_bytes(template.replace('/*BUNDLE*/', json.dumps(payload, ensure_ascii=False)).encode())
    print(len(rows), 'materials,', len(models), 'paired views,', len(textures), 'texture references')


if __name__ == '__main__':
    main()
