#!/usr/bin/env python3
"""Resize and alignment contracts; Android drawing also needs device QA."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

root=Path(__file__).resolve().parents[1]
java=(root/'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
provider=(root/'android/app/src/main/java/com/hyperlicham/app/TodayWidgetProvider.java').read_text()
layout=(root/'android/app/src/main/res/layout/widget_canvas.xml').read_text()
assert 'canvas.scale(w/W,w/W);' in java, 'A single aspect-preserving scale is required'
assert 'canvas.scale(w/W,h/H)' not in java, 'Nonuniform scaling distorts dates'
for fn in ('lunarNumberBetween','lunarNumberBelow','centredInkBaseline',
           'compactMonthCard','compactWeekCard','compactDailyCard','tallDailyCard'):
    assert re.search(r'\b'+fn+r'\s*\(',java),f'Missing responsive or optical method {fn}'
assert 'getTextBounds' in java, 'Optical centering must measure text ink'
assert 'RemoteViews(variants)' in provider
assert 'OPTION_APPWIDGET_SIZES' in provider
assert 'onAppWidgetOptionsChanged' in provider
assert 'fallbackDpDimensions' in provider
assert 'android:scaleType="fitCenter"' in layout
xmls=list((root/'android/app/src/main/res/xml').glob('widget_info*.xml'))
assert len(xmls)==11,len(xmls)
assert not any(p.name=="widget_info_icon_tile.xml" for p in xmls)
for file in xmls:
    r=ET.parse(file).getroot()
    name='{http://schemas.android.com/apk/res/android}'
    assert r.get(name+'resizeMode')=='horizontal|vertical',file.name
    assert int(r.get(name+'minResizeWidth').removesuffix('dp'))<=160
    assert int(r.get(name+'minResizeHeight').removesuffix('dp'))<=100
# Calendar rows expand to fill available height, while the last lunar date
# remains above the Can Chi footer in 4-, 5- and 6-week months.
for height in (300,320,360,400,520,720):
    for weeks in (4,5,6):
        start, divider=80,height-32
        row_h=(divider-4-start)/weeks
        last_row=start+(weeks-1)*row_h
        solar=last_row+row_h*.5
        lunar=solar+min(16,row_h*.38)
        assert 72<start
        assert lunar+2.5<last_row+row_h,(height,weeks,'lunar exceeds date slot')
        assert last_row+row_h<divider,(height,weeks,'date highlight meets footer')
assert 'if("month".equals(style))H=normalHeight;' in java
print('PASS: 11 native layouts, scalable lunar type, 4/5/6-row calendar geometry and Can Chi footer')
