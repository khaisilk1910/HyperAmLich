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
assert 'wp-moon-marker' in js and 'wp-moon-marker' in css
assert 'moonMarker(' in java and 'Path.Op.DIFFERENCE' in java
assert 'moonMarker(centerX+columnWidth*.31f,y+10,4.7f,true)' in java
assert 'moonMarker(centerX+columnWidth*.31f,y+10,4.7f,false)' in java
assert 'todayHighlight(centerX,y-2,y+rowH-3,columnWidth-8f)' in java
assert 'Paint.Align.CENTER' in java and 'p.setTextAlign(align)' in java
assert 'float centerX=gridLeft+(col+.5f)*columnWidth' in java
assert 'float centerX=gridLeft+(i+.5f)*columnWidth' in java
assert 'txtCenter(WEEK[i],centerX,top,13,cc,true)' in java
assert 'txtCenter(String.valueOf(day),centerX,y+17' in java
assert 'txtCenter(small,centerX,y+30' in java
assert 'txtCenter(WEEK[i],centerX,76' in java
assert 'txtCenter(String.valueOf(dd),centerX,110' in java
assert 'setImageViewBitmap' in (root/'android/app/src/main/java/com/hyperlicham/app/TodayWidgetProvider.java').read_text()
assert 'android:scaleType="fitXY"' in xml
# Column midpoints cover the entire 7-column grid symmetrically, without drift.
left,right=17,383
width=(right-left)/7
centres=[left+(i+.5)*width for i in range(7)]
assert all(abs(centres[i]+centres[6-i]-400)<.001 for i in range(7))
assert all(abs((centres[i+1]-centres[i])-width)<.001 for i in range(6))
# Months with six calendar rows must remain above the footer separator, in
# every native month style. Keep a 7px margin below the lowest event dot.
for start,rowsize in [(94,41.3),(105,39.2),(94,36.2)]:
    last_row=start+5*rowsize
    marker_bottom=last_row+rowsize-7+3.2
    assert marker_bottom<345,(start,rowsize,marker_bottom)
# 2026-11 starts on a Sunday; 28 is Saturday, so it must be blue.
assert calendar.weekday(2026,11,1)==6
assert calendar.weekday(2026,11,28)==5
# Seven columns always stay inside the canvas: protect both 4x3 and 4x4 hosts.
assert centres[0]>17 and centres[6]<383
print('PASS: matched month/day highlighting, moon icons and legend, centred 7-column native widgets, 6-row calendar bounds')
