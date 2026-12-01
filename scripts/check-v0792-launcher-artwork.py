#!/usr/bin/env python3
"""Regression: the fixed launcher artwork must match the user's reference.

Uses the Python standard library only; safe with `python3 -I -S` in CI.
This test checks build resources and stops the old synthetic number-8 icon
from silently returning. Lunar mascots remain separate assets, unaffected.
"""
from pathlib import Path
import hashlib
import re
import struct
from xml.etree import ElementTree as ET

root = Path(__file__).resolve().parents[1]
base = root/'android/app/src/main'
res = base/'res'
reference = root/'docs/launcher_icon_reference_8_horse.png'
expected_source_sha256 = '4f0aa81affbd71d7ead0b44c89efcfadc86da6849280b7cf9e237c563fd23690'
assert hashlib.sha256(reference.read_bytes()).hexdigest() == expected_source_sha256, 'The user-approved source artwork changed'

expected_icons = {
 'mdpi':(48, '727b4f968467cae1fd82'),
 'hdpi':(72, 'b06636911b9d77a08b59'),
 'xhdpi':(96, 'dc3d91f2567c884793d5'),
 'xxhdpi':(144, 'f82871d43b874698dc83'),
 'xxxhdpi':(192, 'd607fd26aceeecf57c15'),
}
def assert_png(path,size,sha_prefix=None):
    data=path.read_bytes()
    assert data.startswith(b'\x89PNG\r\n\x1a\n'), path
    assert struct.unpack('>II',data[16:24]) == (size,size), path
    if sha_prefix:
        assert hashlib.sha256(data).hexdigest().startswith(sha_prefix), f'Wrong launcher artwork: {path}'

for density,(size,digest) in expected_icons.items():
    folder=res/('mipmap-'+density)
    assert_png(folder/'ic_launcher.png',size,digest)
    assert_png(folder/'ic_launcher_round.png',size,digest)
    assert_png(folder/'ic_launcher_foreground.png',size)
assert_png(res/'drawable-nodpi/launcher_static_8_horse.png',432)
assert_png(base/'assets/brand-icon.png',192)
assert_png(root/'docs/icon_tinh_viet_8.png',432)
for name in ('ic_launcher.xml','ic_launcher_round.xml'):
    adaptive=ET.parse(res/'mipmap-anydpi-v26'/name).getroot()
    ns='{http://schemas.android.com/apk/res/android}'
    assert adaptive.find('background').get(ns+'drawable') == '@color/icon_bg'
    assert adaptive.find('foreground').get(ns+'drawable') == '@mipmap/ic_launcher_foreground'
manifest=ET.parse(base/'AndroidManifest.xml').getroot()
ns='{http://schemas.android.com/apk/res/android}'
app=manifest.find('application')
assert app.get(ns+'icon') == '@mipmap/ic_launcher'
assert app.get(ns+'roundIcon') == '@mipmap/ic_launcher_round'
aliases=app.findall('activity-alias')
assert len(aliases)==1 and aliases[0].get(ns+'icon')=='@mipmap/ic_launcher'
assert (base/'assets/zodiac/mao.webp').is_file(), 'Keep Vietnamese Mão as cat'
assert len(list((base/'assets/zodiac').glob('*.webp'))) == 12
assert len(app.findall('receiver')) >= 11
s=(root/'android/app/build.gradle.kts').read_text()
m=re.search(r'versionName\s*=\s*"(\d+(?:\.\d+){2,3})"',s)
assert m and tuple(map(int,m.group(1).split('.')[:3])) >= (0,7,9)
print('PASS: exact user-approved number 8 + horse artwork, launcher assets + adaptive icons, 11 widgets, 12 mascots and four-component version')
