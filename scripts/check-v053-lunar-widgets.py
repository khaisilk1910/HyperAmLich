#!/usr/bin/env python3
"""v0.5.3: native widget contract tests. No device/runtime claims."""
from pathlib import Path
from xml.etree import ElementTree as ET
from hashlib import sha256
import re,struct
root=Path(__file__).resolve().parents[1]
java=(root/'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
provider=(root/'android/app/src/main/java/com/hyperlicham/app/TodayWidgetProvider.java').read_text()
js=(root/'android/app/src/main/assets/app.js').read_text()
xml=(root/'android/app/src/main/res/layout/widget_canvas.xml').read_text()
assert 'isMonth=style.equals("month");' in java
assert 'H=isMonth?390:(style.equals("agenda")||style.equals("month_pro")?390:245);' in java
assert 'views.setViewVisibility(R.id.widget_clock,View.GONE);' in provider
assert 'boolean liveClock' not in provider
assert '<TextClock' not in xml
assert '<TextView android:id="@+id/widget_clock"' in xml
assert 'wp-live-clock' not in js
assert "if(type==='month')" in js
assert "else if(type==='week')" in js
for style,method in [('hero','heroCard'),('agenda','agendaCard'),('lunar','lunarCard'),
  ('minimal','minimalCard'),('weather','weatherCard'),('classic','classicCard'),
  ('neon','neonCard'),('month_pro','proCard')]:
    assert 'private void '+method+'(){' in java,method
    assert ('default:heroCard();' in java if style=='hero' else 'case "'+style+'":'+method+'();break;' in java),style
    assert "type==='"+style+"'" in js,style
assert 'private void weekCard(){' in java and 'private void monthGrid(boolean agenda,boolean pro){' in java
assert 'Paint.Align.CENTER' in java and 'moonMarker(' in java
assert 'weather.optInt("humidity"' in java and 'weather.optDouble("wind"' in java
assert 'premiumIcon(' in java and 'BitmapFactory.decodeStream' in java
assert 'lunarDayPlate(' in java
assert 'lunarYearText()' in java and 'solarDateShort()' in java
assert 'l.optBoolean("leap")' in java
ET.parse(root/'android/app/src/main/res/values/strings.xml')
icons=['new-moon','full-moon','sun','cloud','rain','storm','auspicious-star','lotus','date','month','event','compass']
for name in icons:
    icon=root/'android/app/src/main/assets/luxe-icons'/ (name+'.webp')
    blob=icon.read_bytes()
    assert blob[:4]==b'RIFF' and blob[8:12]==b'WEBP' and len(blob)>2500,name
styles=['hero','month','agenda','lunar','minimal','weather','classic','neon','week','month_pro']
sha=[]
for style in styles:
    p=root/'android/app/src/main/res/drawable-nodpi'/('widget_preview_'+style+'.png')
    blob=p.read_bytes();assert blob[:8]==b'\x89PNG\r\n\x1a\n'
    w,h=struct.unpack('>II',blob[16:24]);assert w>=400 and h>=250,style
    sha.append(sha256(blob).digest())
assert len(set(sha))==10,'Launcher preview PNGs must be distinct'
assert not any(x in provider for x in ['art.style.equals("hero")','art.style.equals("neon")'])
print('PASS: eight lunar-first layouts, no TextClock, 10 distinct previews, 12 WebP icons, unchanged month/week endpoints')
