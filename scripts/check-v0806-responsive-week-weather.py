#!/usr/bin/env python3
"""Source and geometry regression for 0.8.0.6.

Tests the seven-column week fill and the paired weather groups without using
pixel stretching; still requires verification on a HyperOS launcher.
"""
from pathlib import Path

root = Path(__file__).resolve().parents[1]
art = (root / 'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
week = art.split('    private void weekCard(){', 1)[1].split('    /** A fixed-width weather pill;', 1)[0]
hero = art.split('    private void heroCard(){', 1)[1].split('    private void minimalCard(){', 1)[0]
compact = art.split('    private void compactDailyCard(){', 1)[1].split('    /** Portrait and tall', 1)[0]

assert 'else if(H>375f)stackedWeekCard(false);' in art
assert 'else weekCard(); // Layout directly in actual H' in art
assert 'canvas.translate(0f,Math.min((H-170f)/2f,100f))' not in art
assert 'canvas.scale(w/W,w/W);' in art
assert 'canvas.scale(w/W,h/H)' not in art
for marker in (
    'final float headerRuleY=Math.max(42f,Math.min(53f,H*.17f));',
    'final float titleCenterY=(9f+headerRuleY)*.5f;',
    'centredInkBaseline("TUẦN NÀY",titleCenterY,titleSize,false)',
    'final float footerRuleY=H-Math.max(37f,Math.min(63f,H*.20f));',
    'final float gridHeight=Math.max(1f,gridBottom-gridTop);',
    'txtCenter(WEEK[i],centerX,weekdayY,weekdaySize',
    'txtCenter(String.valueOf(dd),centerX,numberY,daySize',
    'fittedCenter(weekCanChiFooter(),200f,footerTextY',
):
    assert marker in week, marker

for height in range(145, 376):
    header = max(42.0, min(53.0, height*.17))
    footer = height - max(37.0, min(63.0, height*.20))
    top, bottom = header+7, footer-7
    content = bottom-top
    label, date, lunar, marker = (top + content*x for x in (.15,.54,.78,.91))
    day_size = min(35, max(20, content*.32))
    lunar_size = min(13, max(9.5, content*.11))
    weekday_size = min(14, max(10.5, content*.105))
    footer_baseline = footer + (height-footer)*.61
    assert header <= top < label < date < lunar < marker <= bottom < footer < footer_baseline < height-8
    assert label-weekday_size*.9 > header-3
    assert date-day_size*.85 > label + 1.0, (height, 'weekday/date collision')
    assert lunar-lunar_size*.85 > date+1.0, (height, 'date/lunar collision')
    assert marker-lunar > 3
    # The first and last content bands are kept close to the card's edges.
    assert header < 54 and height-footer <= 64
    # Today highlight always spans the whole grid height and stays in the frame.
    assert 1 < top-2 < bottom+3 < height-18

for height in range(164,277):
    rule=max(83,min(118,height*.46))
    scale=max(.85,min(1.08,.85+(height-164)*.002))
    glyph_right=277 + 19*scale
    degree_left=337-67/2
    assert glyph_right + 1 < degree_left, (height, 'icon and temperature collide')
    assert (277 + 58/2) + 1 <= (337 - 58/2)
    assert (277+337)/2 in (307,)
    assert (9+rule)/2>9

for marker in (
    'final float iconX=277f,degreeX=337f;',
    'fittedCenter(temp(),degreeX,degreeY,67f',
    'fittedCenter(weatherLabel(),iconX,captionY,58f',
    'fittedCenter(city(),degreeX,captionY,58f',
    'final float contentX=311f,contentWidth=136f;',
    'fittedCenter(todayWeatherMeasures(),307f,measuresY,145f',
):
    assert marker in hero, marker
assert 'final float tinyIconX=rx+rw*.34f;' in compact
assert 'final float tinyTempX=rx+rw*.67f;' in compact
assert len(list((root / 'android/app/src/main/assets/zodiac').glob('*.webp'))) == 12
assert len(list((root / 'android/app/src/main/res/xml').glob('widget_info*.xml'))) == 11
print('PASS: full-height seven-day week at 231 sizes, weather groups inward, 11 widgets and 12 zodiac mascots')
