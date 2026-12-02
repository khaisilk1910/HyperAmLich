#!/usr/bin/env python3
"""Contracts and multi-size safety checks for year heading + weekday forecast.

Checks source intent and approximate geometry. Actual Android Canvas rendering must
still be observed after building an APK and resizing on a Xiaomi launcher.
"""
from pathlib import Path
import re

root=Path(__file__).resolve().parents[1]
src=(root/'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
hero=src.split('    private void heroCard(){',1)[1].split('    private void minimalCard(){',1)[0]
forecast=src.split('    private void forecastCard(float widthDp){',1)[1].split('    private void fittedCenter(',1)[0]
compact=src.split('    private void compactDailyCard(){',1)[1].split('    /** Portrait and tall',1)[0]
assert 'fittedCenter(lunarYearStem(),plateCenter,headingY' in hero
assert 'lunarNumberBetween(plateCenter,lunarYearStem()' in hero
assert 'truncate(lunarYearText(),232' not in hero
for required in ('"Ngày: "+stemOrDash(dayStem())', '"Tháng: "+stemOrDash(monthStem())',
                 '" | Trực "', 'weatherIcon(iconX,iconY,iconScale)',
                 'fittedCenter(weatherLabel(),iconX,weatherRuleY-8.5f',
                 'truncate(city(),292f,weatherRuleY-18f',
                 'fittedCenter("DƯƠNG LỊCH",contentX,labelY'):
    assert required in hero,required
assert hero.index('fittedCenter(weatherLabel(),iconX,weatherRuleY-8.5f') < hero.index('line(230f,weatherRuleY')
assert 'lunarHeading=style.equals("hero")?lunarYearStem()' in compact
assert 'lunarDayPlate(22f,top,378f,lunarBottom,true,' in src
assert 'style.equals("hero")?lunarYearStem():"ÂM LỊCH"' in src
assert 'fittedCenter(yearHeading,102f,headingY' in forecast
assert '"Ngày: "+stemOrDash(dayStem())' in forecast
assert 'lunarYearText(),102f' not in forecast
assert 'mascotBadge(194f,headerHeight-43f,mascotSize)' in forecast
assert 'final String yearHeading=lunarYearStem();' in forecast
assert 'weatherIcon(wx,iconY,iconScale)' in forecast
assert 'canvas.scale(w/W,w/W)' in src
assert len(list((root/'android/app/src/main/assets/zodiac').glob('*.webp')))==12
# The enlarged image's true bitmap box stays outside the lunar-date text column,
# safely above the divider and to the left of weather data. The canvas is 400 units.
for H in range(120,179,2):
    size=min(69.,H*.42)*1.16
    size=min(size,max(18.,min(90.,H*.44)))
    left=194-size/2
    right=194+size/2
    top=H-43-size/2/0.8 # conservative: very tall mascot input
    bottom=H-43+size/2/0.8
    assert left>=148,(H,left)
    assert right<241,(H,right)
    # Actual zodiac assets all have ~320/300 ratio. For these assets, the
    # max(.8,aspect) denominator is >1 so they're shorter than this bound.
    assert (H-43+size/2/1.06)<H-1,(H,bottom)
# Wide hero now expands into the real widget height, not 170 centered units.
assert 'else if("hero".equals(style) && H>=164f && H<=276f' in src
assert 'heroCard();' in src
for height in (164.,170.,185.,205.,225.,250.,276.):
    rule=max(78.,min(108.,height*.445))
    free=max(73.,height-11.-rule)
    bases=[rule+free*v for v in (.16,.42,.61,.79,.965)]
    icon_y=rule-43.
    scale=max(.70,min(.92,height*.00395))
    # A cloud with rain has maximum icon ink 26*scale below its centre.
    assert icon_y+26*scale+7.0 < rule-8.5,(height,icon_y,scale,rule)
    assert icon_y-12*scale >= 6,(height,icon_y)
    assert bases==sorted(bases)
    assert bases[-1]<height-8,(height,bases)
    # Header text, date text, day, month, status remain on distinct baselines.
    assert bases[1]-bases[0]>=18
    assert bases[2]-bases[1]>=13
    assert bases[3]-bases[2]>=13
    assert bases[4]-bases[3]>=12
assert 'final float plateTop=inset,plateBottom=H-inset' in hero
print('PASS: lunar-year headers, condition BELOW pictogram, right-column centred, full-height resize geometry')
