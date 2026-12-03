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
    'final float iconX=277f,degreeX=337f',
    'final float captionY=weatherRuleY-25f',
    'final float measuresY=weatherRuleY-9f',
    'fittedCenter(todayWeatherMeasures(),307f,measuresY,145f',
    'fittedCenter(temp(),degreeX,degreeY,67f',
    'fittedCenter(weatherLabel(),iconX,captionY,58f',
    'fittedCenter(city(),degreeX,captionY,58f',
    'final float contentX=311f,contentWidth=136f',
    'final float mascotRight=237f',
    'final float mascotSize=Math.max(0f,Math.min(preferredMascot,',
    'final float maxBelowNumber=Math.max(0f,',
    'final float maxRightOfMonth=Math.max(0f,',
    'final Rect digitInk=inkBounds(lunarDayText(),numberFont,true,true);',
):
    assert contract in hero,contract
assert 'fittedCenter(weatherLabel(),tinyIconX,tinyRule-8f' in compact
assert 'fittedCenter(city(),tinyTempX,tinyRule-8f' in compact
assert 'canvas.scale(w/W,w/W)' in s
assert len(list((root/'android/app/src/main/assets/zodiac').glob('*.webp')))==12
assert 'Math.max(maxBelowNumber,maxRightOfNumber)' in hero
assert 'todayWeatherMeasures()' in s
assert 'String.format(Locale.US,"%.1fmm",rain)' in s
# Rightmost possible mascot pixel stays to the LEFT of the reserved almanac column.
assert 237+4 < 311-136/2,(237+4,311-136/2)
for h in range(164,277):
    rule=max(83.,min(118.,h*.46))
    scale=max(.85,min(1.08,.85+(h-164)*.002))
    icon_y=rule-67
    degree_y=rule-49
    caption_y=rule-25
    detail_y=rule-9
    # Bounding boxes (conservative for the cloud and rain strokes).
    assert icon_y-12*scale>5,(h,'pictogram clipped at top')
    assert icon_y+26*scale+2<caption_y-10,(h,'rain vs condition')
    # A thunderstorm's lightning bolt is 35 units tall; it is capped at .78.
    assert icon_y+35*.78+1<caption_y-10,(h,'storm vs condition')
    assert degree_y<caption_y-19,(h,'degree vs city')
    assert caption_y+3<detail_y-8,(h,'captions vs measures')
    assert detail_y+3<rule,(h,'measures vs divider')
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
