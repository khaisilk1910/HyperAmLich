#!/usr/bin/env python3
"""Hero weather/mascot layout contracts, no 3rd-party dependencies.

Test geometry for a range of launcher sizes. This cannot replace an APK run
on a real Xiaomi launcher but catches the earlier text-overlap regressions.
"""
from pathlib import Path
import struct

root=Path(__file__).resolve().parents[1]
s=(root/'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
hero=s.split('    private void heroCard(){',1)[1].split('    private void minimalCard(){',1)[0]
compact=s.split('    private void compactDailyCard(){',1)[1].split('    /** Portrait and tall',1)[0]
for contract in (
    'final float iconX=259f,degreeX=337f',
    'final float captionY=weatherRuleY-9f',
    'fittedCenter(temp(),degreeX,degreeY,84f',
    'fittedCenter(weatherLabel(),iconX,captionY,84f',
    'fittedCenter(city(),degreeX,captionY,80f',
    'final float contentX=311f,contentWidth=136f',
    'final float mascotRight=237f',
    'final float mascotSize=Math.min(Math.min(87f,H*.405f)',
    'lunarNumberInkRight(plateCenter,lunarYearStem()',
):
    assert contract in hero,contract
assert 'fittedCenter(weatherLabel(),tinyIconX,tinyRule-8f' in compact
assert 'fittedCenter(city(),tinyTempX,tinyRule-8f' in compact
assert 'canvas.scale(w/W,w/W)' in s
assert len(list((root/'android/app/src/main/assets/zodiac').glob('*.webp')))==12
assert 'Math.max(0f,safeWidth)' in hero
# Rightmost possible mascot pixel stays to the LEFT of the reserved almanac column.
assert 237+4 < 311-136/2,(237+4,311-136/2)
for h in range(164,277):
    rule=max(83.,min(118.,h*.46))
    scale=max(.91,min(1.18,.91+(h-164)*.00242))
    icon_y=rule-(52.+max(0.,rule-83)*.15)
    degree_y=icon_y+12.
    caption_y=rule-9.
    # Weather glyph ends before the caption begins; degree and glyph share the row.
    assert icon_y-12*scale>6,(h,'icon top')
    assert icon_y+26*scale+1.5<caption_y-12,(h,'rain vs condition')
    assert degree_y<caption_y-20,(h,'degree vs city')
    assert caption_y<rule
    free=max(73.,h-11.-rule)
    y=[rule+free*v for v in (.16,.42,.61,.79,.965)]
    assert y==sorted(y)
    assert all(a+11<b for a,b in zip(y,y[1:])),(h,'fact baselines')
    assert y[-1]<h-8
# Source-controlled picker preview must show the new layout and be nonempty PNG.
png=(root/'android/app/src/main/res/drawable-nodpi/widget_preview_hero.png').read_bytes()
assert png[:8]==b'\x89PNG\r\n\x1a\n'
w,h=struct.unpack('>II',png[16:24]); assert w>=600 and h>=240
print('PASS: two-column top weather, 113 launcher heights, protected date facts and transparent zodiac')
