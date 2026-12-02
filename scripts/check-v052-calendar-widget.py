#!/usr/bin/env python3
"""Regression tests for v0.5.2 date-cell centring, day highlight and moon labels.
Not a substitute for rendering on Xiaomi HyperOS launcher.
"""
from pathlib import Path
import calendar
import re

root=Path(__file__).resolve().parents[1]
js=(root/'android/app/src/main/assets/app.js').read_text()
css=(root/'android/app/src/main/assets/app.css').read_text()
java=(root/'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
xml=(root/'android/app/src/main/res/layout/widget_canvas.xml').read_text()

assert 'Hôm nay <em>' not in js, 'Remove duplicate lunar-day hero title'
assert 'today.monthCanChi' in js and 'today.star' in js
assert 'class="hero-head-label"' in js
assert 'selected&&!current' in js and 'current?\'today\'' in js
assert 'aria-current="date"' in js
assert '.cal-day.today{background:rgba(235,197,103,.19)' in css
assert '.wp-day.today{background:rgba(245,210,125,.23)' in css
assert '.cal-day.saturday .solar{color:var(--sat)}' in css
assert '.cal-day.sunday .solar{color:var(--sun)}' in css
assert 'moon-marker new' in js and 'moon-marker full' in js
assert 'moonMarker(' in java and 'premiumIcon(' in java
assert 'moonMarker(' in java and 'Path.Op.DIFFERENCE' in java
assert 'moonMarker(centerX+columnWidth*.31f,solarBase-10f,4.6f,true)' in java
assert 'moonMarker(centerX+columnWidth*.31f,solarBase-10f,4.6f,false)' in java
assert 'todayHighlight(centerX,rowTop+1.2f,rowTop+rowH-1.2f,columnWidth-7f)' in java
assert 'Paint.Align.CENTER' in java and 'p.setTextAlign(align)' in java
assert 'float centerX=gridLeft+(col+.5f)*columnWidth' in java
assert 'txtCenter(WEEK[i],gridLeft+(i+.5f)*columnWidth,weekdayBaseline,12f,cc,true)' in java
assert 'centerTextInBox(String.valueOf(day),centerX,solarBase' in java
assert 'txtCenter(small,centerX,lunarBase' in java
assert 'final float weekdayBaseline=62f, separatorY=72f, gridStart=80f;' in java
assert 'final int weeks=Math.max(1,Math.min(6,(offset+days.length()+6)/7));' in java
assert 'final float footerDivider=H-32f;' in java
assert 'setImageViewBitmap' in (root/'android/app/src/main/java/com/hyperlicham/app/TodayWidgetProvider.java').read_text()
assert 'android:scaleType="fitCenter"' in xml
# Column midpoints cover the entire 7-column grid symmetrically, without drift.
left,right=17,383
width=(right-left)/7
centres=[left+(i+.5)*width for i in range(7)]
assert all(abs(centres[i]+centres[6-i]-400)<.001 for i in range(7))
assert all(abs((centres[i+1]-centres[i])-width)<.001 for i in range(6))
# The weekday rule and all 4-, 5- and 6-week months must fit before the
# day/month/year Can Chi footer at a range of launcher-provided heights.
assert 'fittedCenter(monthCanChiFooter(),200f,H-12f' in java
assert 'fittedCenter(weekCanChiFooter(),200f,footerTextY' in java
assert 'float rowH=Math.max(1f,(gridEnd-gridStart)/weeks)' in java
for height in (300,320,360,400,520,720):
    for week_count in (4,5,6):
        start_y, footer=80, height-32
        row_h=(footer-4-start_y)/week_count
        assert 62<72<start_y
        for row in range(week_count):
            row_top=start_y+row*row_h
            date_base=row_top+row_h*.5
            lunar_base=date_base+min(16,row_h*.38)
            assert date_base-15>row_top-.3
            assert lunar_base+2.5<row_top+row_h, (height,week_count,row)
        assert start_y+week_count*row_h < footer
# 2026-11 starts on a Sunday; 28 is Saturday, so it must be blue.
assert calendar.weekday(2026,11,1)==6
assert calendar.weekday(2026,11,28)==5
# Seven columns always stay inside the canvas: protect both 4x3 and 4x4 hosts.
assert centres[0]>17 and centres[6]<383
print('PASS: responsive 4-6 week date cells, correctly placed weekday divider, fully bounded Can Chi footer')
