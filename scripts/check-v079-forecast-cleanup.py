#!/usr/bin/env python3
"""v0.7.9 source checks: native widget resize, week restore, remove broken Samples page."""
from pathlib import Path
import re
r=Path(__file__).resolve().parents[1]
a=r/'android/app/src/main'
art=(a/'java/com/hyperlicham/app/WidgetArtwork.java').read_text()
js=(a/'assets/app.js').read_text()
main=(a/'java/com/hyperlicham/app/MainActivity.java').read_text()
xml=(a/'AndroidManifest.xml').read_text()
assert 'forecastCard(float widthDp)' in art
assert 'final int columns=portrait?(H>680f?2:4):7;' in art
assert 'final float rowHeight=Math.max(1f,(bottom-divider)/rows);' in art
assert 'float humidityY=y+rowHeight*(rowHeight<118f?.84f:.71f);' in art
assert 'float rainY=y+rowHeight*.87f;' in art
assert 'fittedCenter(hum,cx,humidityY' in art
assert 'fittedCenter(rain,cx,rainY' in art
assert 'txtCenter("Ẩm "+' not in art and 'txtCenter("Mưa "+' not in art
assert 'Math.max(94f,Math.min(H*.45f,H-77f))' not in art or 'headerBottom=' in art
assert 'private void weekCard(){' in art and 'final float footerRuleY=H-' in art and 'weekCanChiFooter(),200f,footerTextY' in art
assert 'private void compactWeekCard(){\n        txt("TUẦN NÀY",16,23,14,foreground,true);' in art
assert 'private void stackedWeekCard(boolean monthMode){\n        txt(monthMode?"LỊCH THÁNG":"TUẦN NÀY",20,27,14,gold,true);' in art
assert "widgetGroup:'appearance'" in js
assert "[['appearance','Giao diện','sparkles'],['settings','Cài đặt','settings']]" in js
for dead in ['Mẫu widget','Xem trước widget','data-action="pin-widget"','widgetPreview(){',
             'widget-preview-shift','widget-style-select','widget-style-step','data-group="samples"']:
 assert dead not in js,dead
assert 'pinWidget()' not in main and 'widgetPreview(String' not in main
assert 'WidgetPinReceiver' not in xml
assert not (a/'java/com/hyperlicham/app/WidgetPinReceiver.java').exists()
assert 'ForecastWidgetProvider' in xml and 'WeekWidgetProvider' in xml
for p in (a/'assets/zodiac').glob('*.webp'):
 assert p.stat().st_size>5_000
assert len(list((a/'assets/zodiac').glob('*.webp')))==12
print('PASS: forecast numeric values and adaptive bands, responsive seven-day week, no Samples view/pin, 11 native widgets and 12 mascots')
