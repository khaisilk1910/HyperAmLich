#!/usr/bin/env python3
"""Source and mathematical regression for v0.8.0.2; not device rendering QA.
Checks lunar Can Chi footer, no week/month mascot, and month row bounds.
"""
from pathlib import Path
import calendar
import re

root=Path(__file__).resolve().parents[1]
java=(root/'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
js=(root/'android/app/src/main/assets/reference-features.js').read_text()
css=(root/'android/app/src/main/assets/zodiac-v070.css').read_text()

def body(method, next_method):
    return java.split('private void '+method,1)[1].split('private void '+next_method,1)[0]

week=body('weekCard(){','compactWeatherPill(')
month=body('monthGrid(boolean agenda,boolean pro){','__never__') if 'private void __never__' in java else java.split('private void monthGrid(boolean agenda,boolean pro){',1)[1]
for text in ('Hôm nay: '+'' ,'mascotBadge('):
    assert text not in week, text
assert 'mascotBadge(' not in month
assert 'fittedCenter(weekCanChiFooter()' in week
assert 'fittedCenter(monthCanChiFooter()' in month
assert 'lunar().optString("yearName"' in java
assert 'dayStem()' in java and 'monthStem()' in java
assert 'final float weekdayBaseline=62f, separatorY=72f, gridStart=80f;' in month
assert 'line(18f,separatorY,382f,separatorY' in month
assert 'final float rowH=Math.max(1f,(gridEnd-gridStart)/weeks);' in month
assert 'canvas.scale(w/W,w/W);' in java
assert 'Math.min(current?17f:16f,rowH*.48f)' in month
assert 'Math.min(9.8f,rowH*.34f)' in month
assert 'if(H<260f ||' in java
assert 'briefHourRange' in js and 'padStart(2' in js
assert 'detail-mascot-face-left' in css and 'transform:scaleX(-1)' in css
assert 'clamp(75px,24vw,102px)' in css

# Real Gregorian month lengths and Monday-based start offsets.
# Four to six weeks occur over successive years, and every lunar date must fit
# before the footer regardless of height / row count.
counts=set()
for year in range(2025,2038):
    for m in range(1,13):
        weekday,days=calendar.monthrange(year,m)
        weeks=min(6,(weekday+days+6)//7)
        counts.add(weeks)
        for H in (260,270,280,300,320,360,400,520,720):
            rule_y=72.0
            grid_start=80.0
            footer_divider=H-32.0
            end=footer_divider-4.0
            row_h=(end-grid_start)/weeks
            assert 62<rule_y<grid_start
            assert row_h>0
            for row in range(weeks):
                top=grid_start+row*row_h
                solar=top+.50*row_h
                lunar=solar+min(16.0,.38*row_h)
                solar_size=min(16.,.48*row_h)
                lunar_size=min(9.8,.34*row_h)
                assert solar-solar_size>=top-.25,(year,m,H,row,'day outside top')
                assert lunar+2.5<top+row_h,(year,m,H,row,'lunar outside bottom')
                assert lunar-lunar_size>solar-.1,(year,m,H,row,'lunar overlaps solar')
                assert top+row_h<=footer_divider-3.9
assert counts=={4,5,6},counts
print('PASS: 4/5/6-week month geometry at nine heights; lunar Can Chi footers, mascot exclusion and compact hours')
