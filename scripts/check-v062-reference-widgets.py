#!/usr/bin/env python3
"""0.6.2: source contracts for the reference-screen widget design (not device QA)."""
from pathlib import Path
from xml.etree import ElementTree as ET
r=Path(__file__).resolve().parents[1]
a=r/'android/app/src/main'
j=(a/'java/com/hyperlicham/app/WidgetArtwork.java').read_text()
w=(a/'assets/app.js').read_text()
c=(a/'assets/luxe-ui.css').read_text()
assert 'canvas.clipPath(clip);' in j and 'canvas.restore();' in j
assert 'drawCardFrame();' in j and 'drawRoundRect' in j
assert 'lunarNumberBetween(plateCenter,lunarYearStem()' in j and 'centerTextInBox(' in j
assert 'lunarNumberBetween(cx,lunarYearStem(),22.5f,13f' in j
assert 'Paint.FontMetrics fm=p.getFontMetrics()' in j
assert 'compactWeatherPill(259f,Math.max(7f,headerRuleY-33f),382f,headerRuleY-6f)' in j
assert 'weatherIcon(iconX,iconY,iconScale);' in j
assert 'monthGrid(boolean agenda,boolean pro)' in j and 'weekdayBaseline=62f, separatorY=72f, gridStart=80f' in j
assert 'final float rowH=Math.max(1f,(gridEnd-gridStart)/weeks);' in j and 'final float footerDivider=H-32f;' in j
assert 'moon.optInt("day")==15' in j and 'moon.optInt("day")==1' in j
assert 'premiumIcon("lotus"' not in j and "icon('lotus')" not in w
assert 'private void heroCard()' in j and 'compactWeatherPill(' in j
assert 'jewelPlate(' in j and 'lunarDayPlate(' in j
for style,expected in [('week',(652,273)),('month',(639,437)),('hero',(651,254))]:
    info=('widget_info' if style=='hero' else 'widget_info_'+style)
    provider=ET.parse(a/'res/xml'/f'{info}.xml').getroot()
    ns='{http://schemas.android.com/apk/res/android}'
    assert provider.get(ns+'targetCellHeight') in ('2','3')
    image=(a/'res/drawable-nodpi'/f'widget_preview_{style}.png').read_bytes()
    assert image.startswith(b'\x89PNG\r\n\x1a\n')
    size=(int.from_bytes(image[16:20],'big'),int.from_bytes(image[20:24],'big'))
    assert size==expected
print('PASS: rounded clip, centered lunar numeral, clean weather placement, updated previews')
