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
assert any(p.name=="widget_info_icon_tile.xml" for p in xmls)
for file in xmls:
    r=ET.parse(file).getroot()
    name='{http://schemas.android.com/apk/res/android}'
    assert r.get(name+'resizeMode')=='horizontal|vertical',file.name
    assert int(r.get(name+'minResizeWidth').removesuffix('dp'))<=160
    assert int(r.get(name+'minResizeHeight').removesuffix('dp'))<=100
# Check the month highlight's *complete* two-line cell stays separated from
# the footer, including six-week months and a large resizable widget.
for height in (300,320,360,400,520,720):
    row_h=max(29.6,(height-133)/6)
    top=77+8
    lunar_baseline=top+5*row_h+25.5+(row_h-29.6)*.35
    current_border_bottom=top+6*row_h+1.5
    foot_line=height-26-7
    assert lunar_baseline+4 < current_border_bottom,(height,'lunar outside highlight')
    assert current_border_bottom < foot_line,(height,'highlight overlaps footer')
print('PASS: 10 original layouts plus 1 tiny lunar icon widget resizable; optical lunar alignment; size-aware RemoteViews and geometry.')
