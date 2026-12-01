#!/usr/bin/env python3
"""Build the fixed number-8 + horse icon from the user's original artwork.

No date information, MAML, dynamic aliases, or icon redraws.  The image in
`docs/launcher_icon_reference_8_horse.png` is the chosen original, not a
similarly-looking recreation. Requires Pillow only when manually regenerating
artwork; it is NOT invoked in CI / Gradle build.
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
BASE = ROOT / 'android/app/src/main'
RES = BASE / 'res'
REFERENCE = ROOT / 'docs/launcher_icon_reference_8_horse.png'
art = Image.open(REFERENCE).convert('RGBA')
assert art.width == art.height and art.width >= 1000, 'Original icon must be a large square'

def save(image, destination):
    destination.parent.mkdir(parents=True, exist_ok=True)
    image.save(destination, 'PNG', optimize=True)

save(art.resize((432,432),Image.Resampling.LANCZOS),
     RES / 'drawable-nodpi/launcher_static_8_horse.png')
for density, size in [('mdpi',48),('hdpi',72),('xhdpi',96),('xxhdpi',144),('xxxhdpi',192)]:
    folder = RES / ('mipmap-' + density)
    normal = art.resize((size,size), Image.Resampling.LANCZOS)
    for name in ('ic_launcher.png','ic_launcher_round.png'):
        save(normal,folder/name)
    # Android's adaptive icon can be masked into a circle or rounded square.
    # The original entire gold rim is inset so no text/horse is clipped.
    foreground = Image.new('RGBA',(size,size),(0,0,0,0))
    inside = int(round(size * .74))
    icon = art.resize((inside,inside),Image.Resampling.LANCZOS)
    foreground.alpha_composite(icon,((size-inside)//2,(size-inside)//2))
    save(foreground,folder/'ic_launcher_foreground.png')

save(art.resize((192,192),Image.Resampling.LANCZOS), BASE/'assets/brand-icon.png')
save(art.resize((432,432),Image.Resampling.LANCZOS),ROOT/'docs/icon_tinh_viet_8.png')
print('PASS: original fixed number-8/horse artwork installed in 5 Android launcher densities')
