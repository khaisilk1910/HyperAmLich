#!/usr/bin/env python3
"""v0.7.6 regression: fixed number-8/horse icon, 5 tabs and responsive 10 widgets."""
from pathlib import Path
import struct
import zlib
import hashlib
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
MAIN=ROOT/'android/app/src/main'
ASSETS=MAIN/'assets'
BASE=MAIN/'java/com/hyperlicham/app'
ICON=MAIN/'res/drawable-nodpi/launcher_static_8_horse.png'
def png_size_and_alpha_samples(path, points):
    """Read RGBA PNG samples using Python's stdlib; CI needs no Pillow.

    PNG scanline filters must be reversed before inspecting the alpha values.
    The launcher asset is deliberately an 8-bit, non-interlaced RGBA PNG.
    """
    raw = path.read_bytes()
    assert raw.startswith(b"\x89PNG\r\n\x1a\n"), "Not a PNG"
    offset, idat, dims = 8, [], None
    while offset < len(raw):
        assert offset + 12 <= len(raw), "Truncated PNG chunk"
        length = struct.unpack_from(">I", raw, offset)[0]
        name = raw[offset + 4:offset + 8]
        payload = raw[offset + 8:offset + 8 + length]
        assert len(payload) == length, "Truncated PNG payload"
        if name == b"IHDR":
            width, height, depth, color, compression, filtering, interlace = struct.unpack(">IIBBBBB", payload)
            assert (depth, color, compression, filtering, interlace) == (8, 6, 0, 0, 0), "Expected 8-bit non-interlaced RGBA"
            dims = (width, height)
        elif name == b"IDAT":
            idat.append(payload)
        elif name == b"IEND":
            break
        offset += length + 12
    assert dims is not None and idat, "Missing PNG image data"
    width, height = dims
    stride = width * 4
    stream = zlib.decompress(b"".join(idat))
    assert len(stream) == height * (stride + 1), "Unexpected PNG scanline length"
    samples = {}
    previous = bytearray(stride)
    pos = 0
    by_row = {}
    for x, y in points:
        assert 0 <= x < width and 0 <= y < height
        by_row.setdefault(y, []).append(x)
    for y in range(height):
        filter_type = stream[pos]
        row = bytearray(stream[pos + 1:pos + 1 + stride])
        pos += stride + 1
        assert filter_type in (0, 1, 2, 3, 4), "Invalid PNG filter"
        for i in range(stride):
            left = row[i - 4] if i >= 4 else 0
            above = previous[i]
            upper_left = previous[i - 4] if i >= 4 else 0
            if filter_type == 1:
                predictor = left
            elif filter_type == 2:
                predictor = above
            elif filter_type == 3:
                predictor = (left + above) // 2
            elif filter_type == 4:
                p = left + above - upper_left
                distances = (abs(p - left), abs(p - above), abs(p - upper_left))
                predictor = (left, above, upper_left)[distances.index(min(distances))]
            else:
                predictor = 0
            row[i] = (row[i] + predictor) & 255
        for x in by_row.get(y, ()):
            samples[(x, y)] = row[4 * x + 3]
        previous = row
    return dims, samples

assert ICON.is_file()
size, alphas = png_size_and_alpha_samples(ICON, ((0, 0), (216, 216)))
assert size == (432, 432)
assert alphas[(0, 0)] == 0, "Icon corners must remain transparent"
assert alphas[(216, 216)] > 240, "Icon center must remain opaque"
# All previous launcher activity-alias component names continue to resolve and
# show the same permanent icon even if the user had selected a style before.
hash0=hashlib.sha256(ICON.read_bytes()).hexdigest()
animals=['ty','suu','dan','mao','thin','tysnake','ngo','mui','than','dau','tuat','hoi']
for theme in ('jade','ivory'):
 for animal in animals:
  p=MAIN/f'res/drawable-nodpi/launcher_{theme}_{animal}.png'
  assert p.is_file() and hashlib.sha256(p.read_bytes()).hexdigest()==hash0, p
for density in ('mdpi','hdpi','xhdpi','xxhdpi','xxxhdpi'):
 for kind in ('ic_launcher.png','ic_launcher_round.png','ic_launcher_foreground.png'):
  assert (MAIN/f'res/mipmap-{density}'/kind).is_file()
xml=ET.parse(MAIN/'AndroidManifest.xml').getroot()
ns='{http://schemas.android.com/apk/res/android}'
aliases=[a for a in xml.iter('activity-alias')]
assert len(aliases)==24
assert sum(a.get(ns+'enabled')=='true' for a in aliases)==1
assert not [x for x in xml.iter('receiver') if x.get(ns+'name') in ('.LunarIconRefreshReceiver','.LunarIconPinReceiver')]
assert not [x for x in xml.iter('provider') if x.get(ns+'name')=='.LunarIconDataProvider']
assert not (ASSETS/'hyperlicham_lunar_dynamic.mtz').exists()
assert not (BASE/'LunarDynamicIcon.java').exists()
assert (BASE/'LunarIconTileArtwork.java').exists() and (BASE/'LunarIconTileProvider.java').exists()
js=(ASSETS/'app.js').read_text()
assert 'staticAppIconCard()' in js
assert 'Biểu tượng ứng dụng cố định' in js
for stale in ('export-xiaomi-maml','apply-lunar-launcher-icon','lunar-icon-style','pin-lunar-icon-tile','dynamicLunarIconCard'):
 assert stale not in js, stale
assert 'function mascotForDay' in js and 'VIET_ZODIAC' in js
html=(ASSETS/'index.html').read_text()
assert 'layout-polish-v076.css' in html
css=(ASSETS/'layout-polish-v076.css').read_text()
for item in ('@media(max-width:679px)','@media(max-width:359px)','@media(min-width:680px)',
             '.page-heading','.ref-view','.widget-stage','.month-card','.nav','.hub-group-tabs'):
 assert item in css,item
widget=(BASE/'WidgetArtwork.java').read_text()
for feature in ('canvas.scale(w/W,w/W)','float renderSize=Math.min','compactDailyCard()','tallDailyCard()','stackedWeekCard','todayHighlight'):
 assert feature in widget,feature
assert 'canvas.scale(w/W,h/H)' not in widget
catalog=(BASE/'WidgetCatalog.java').read_text()
assert catalog.count('TodayWidgetProvider.class')>=1
assert len([n for n in ['hero','month','agenda','lunar','minimal','weather','classic','neon','week','month_pro'] if '"'+n+'"' in catalog])==10
print('PASS: single branded number 8 + horse launcher icon, legacy alias compatibility, retired MAML/shortcuts, 5-tab compact CSS, 10 responsive widgets.')
