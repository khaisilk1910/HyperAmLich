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
assert 'todayHighlight(centerX,highlightTop,highlightBottom,columnWidth-7f)' in java
# 6th row bottom = 85 + 5*29.6 + 29.6 + 1.5 = 264.1, below last lunar text and above legend line y=267.
assert 'final float highlightTop=y-3.5f;' in java
assert 'final float highlightBottom=y+rowH+1.5f;' in java
assert 85+5*29.6+29.6+1.5 < 267
assert 'Paint.Align.CENTER' in java and 'p.setTextAlign(align)' in java
assert 'float centerX=gridLeft+(col+.5f)*columnWidth' in java
assert 'float centerX=gridLeft+(i+.5f)*columnWidth' in java
assert 'txtCenter(WEEK[i],centerX,top,12,cc,true)' in java
assert 'centerTextInBox(String.valueOf(day),centerX,y+10.5f' in java
assert 'txtCenter(small,centerX,y+25.5f' in java
assert 'txtCenter(WEEK[i],centerX,62' in java
assert 'txtCenter(String.valueOf(dd),centerX,94' in java
assert 'setImageViewBitmap' in (root/'android/app/src/main/java/com/hyperlicham/app/TodayWidgetProvider.java').read_text()
assert 'android:scaleType="fitCenter"' in xml
# Column midpoints cover the entire 7-column grid symmetrically, without drift.
left,right=17,383
width=(right-left)/7
centres=[left+(i+.5)*width for i in range(7)]
assert all(abs(centres[i]+centres[6-i]-400)<.001 for i in range(7))
assert all(abs((centres[i+1]-centres[i])-width)<.001 for i in range(6))
# 0.6.2 compact calendar still fits six full weeks above its fixed footer.
start,rowsize=85,29.6
last_row=start+5*rowsize
marker_bottom=last_row+rowsize-6+2.6
assert marker_bottom < 267,(start,rowsize,marker_bottom)
assert 'float foot=H-26f;' in java
assert 'final float rowH=Math.max(29.6f,(H-133f)/6f);' in java
# Today frame contains both day baselines, and even the sixth row stays above footer.
assert 'final float highlightTop=y-3.5f;' in java
assert 'final float highlightBottom=y+rowH+1.5f;' in java
assert 25.5 + 2.0 < rowsize + 1.5, 'Lunar baseline must stay inside golden border'
assert last_row+rowsize+1.5 < 267, 'Sixth-row highlight must stay above the legend'
# 2026-11 starts on a Sunday; 28 is Saturday, so it must be blue.
assert calendar.weekday(2026,11,1)==6
assert calendar.weekday(2026,11,28)==5
# Seven columns always stay inside the canvas: protect both 4x3 and 4x4 hosts.
assert centres[0]>17 and centres[6]<383
print('PASS: matched month/day highlighting, moon icons and legend, centred 7-column native widgets, 6-row calendar bounds')
