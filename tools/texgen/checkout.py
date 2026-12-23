"""R38. The three baked faces are shared with the atelier generator."""
from pathlib import Path
import subprocess
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]


def checkout(face):
    path = ROOT / 'src/main/resources/assets/livingcities/textures/block' / ('shop_counter_' + face + '.png')
    with Image.open(path) as image:
        return image.copy()


if __name__ == '__main__':
    subprocess.run(['node', str(ROOT / 'tools/atelier/checkout.js')], cwd=ROOT, check=True)
