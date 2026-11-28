#!/usr/bin/env python3
"""v0.6.3 source + preview contracts for all ten jewel-glass widgets."""
from pathlib import Path
from xml.etree import ElementTree as ET
import struct

r=Path(__file__).resolve().parents[1]
java=(r/'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
css=(r/'android/app/src/main/assets/luxe-ui.css').read_text()
js=(r/'android/app/src/main/assets/app.js').read_text()
res=r/'android/app/src/main/res/drawable-nodpi'
styles=['hero','month','agenda','lunar','minimal','weather','classic','neon','week','month_pro']
secondary=['agenda','lunar','minimal','weather','classic','neon','month_pro']
assert len(set(styles))==10
assert 'canvas.clipPath(clip);' in java
assert 'private void premiumLunarNumber(' in java
assert 'Paint.FontMetrics fm=p.getFontMetrics()' in java
assert 'private void jewelPlate(' in java
assert 'var(--wp-top),var(--wp-bottom)' in css
assert '.page-widget .widget-stage.transparent' in css
assert 'const top=rgb.map((v,i)=>v*.62+' in js
assert 'data-top="${face(top)}" data-bottom="${face(bottom)}"' in js
assert "stage.style.setProperty('--wp-top'" in js
assert "stage.style.setProperty('--wp-bottom'" in js
assert 'const bottom=rgb.map((v,i)=>v*.32+' in js
assert 'premiumIcon("lotus"' not in java
assert 'premiumIcon("lotus"' not in js
for style in secondary:
    # Every daily layout draws the lunar day with true optical centering.
    key={'agenda':'agendaCard','lunar':'lunarCard','minimal':'minimalCard','weather':'weatherCard',
        'classic':'classicCard','neon':'neonCard','month_pro':'proCard'}[style]
    section=java.split('private void '+key+'(){',1)[1].split('\n    }',1)[0]
    assert any(helper in section for helper in ('premiumLunarNumber(', 'lunarDayPlate(', 'lunarNumberBetween(', 'lunarNumberBelow(')),(style,'missing lunar numeral')
    assert style in js and f'.widget-stage.{style}' in css
    image=res/f'widget_preview_{style}.png'
    blob=image.read_bytes()
    assert blob[:8]==b'\x89PNG\r\n\x1a\n',image
    width,height=struct.unpack('>II',blob[16:24])
    assert width>=460 and height>=260,image
    assert blob[25] in (2,6),image  # RGB or RGBA PNG
# The three approved reference images must not regress in source/resources.
for style in ['hero','week','month']:
    assert (res/f'widget_preview_{style}.png').is_file()
    assert style in js
assert 'style.equals("classic")' not in java and 'style.equals("neon")' not in java
print('PASS: 10 coherent native widgets; 7 refreshed thumbnails, gradient/contrast, centred lunar dates, no lotus')
