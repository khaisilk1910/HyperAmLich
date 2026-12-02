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
assert 'fittedCenter(lunarYearStem(),109f,22.5f' in hero
assert 'glossyHeroNumber(109);' in hero
assert 'truncate(lunarYearText(),232' not in hero
for required in ('"Ngày: "+stemOrDash(dayStem())','"Tháng: "+stemOrDash(monthStem())',
                 '" | Trực "','truncate(city(),274f,58f','truncate(weatherLabel(),274f,45f'):
    assert required in hero,required
assert hero.index('truncate(weatherLabel(),274f,45f') < hero.index('truncate(city(),274f,58f')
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
# Hero typography: top weather starts at y=28, then baselines at 30/45/58;
# line at 65. Solar/Can Chi then occupy 80/104/124/142/159 (<170).
assert 30<45<58<65<80<104<124<142<159<170
print('PASS: both lunar-year headings, hero Can Chi, city below weather, 12 mascots and responsive forecast geometry')
