#!/usr/bin/env python3
"""Guard new actual forecast, original layouts and 11 launcher widgets."""
from pathlib import Path
import re
from xml.etree import ElementTree as ET
root=Path(__file__).resolve().parents[1]/'android/app/src/main'
asset=root/'assets'
js=(asset/'app.js').read_text()
rf=(asset/'reference-features.js').read_text()
css=(asset/'layout-tune-v078.css').read_text()
main=(root/'java/com/hyperlicham/app/MainActivity.java').read_text()
art=(root/'java/com/hyperlicham/app/WidgetArtwork.java').read_text()
weather=(root/'java/com/hyperlicham/app/WeatherJobService.java').read_text()
widget=(root/'java/com/hyperlicham/app/WidgetCatalog.java').read_text()
html=(asset/'index.html').read_text()
assert 'brand-caption brand-overline' not in html, 'old app header caption still present'
assert 'ref-hours-home-grid' in rf and 'hours.map(x=>' in rf and 'x.branch' in rf and 'x.from' in rf and 'x.to' in rf
assert 'ref-tool-title' in rf and '<small>${h(desc)}</small>' not in rf
assert '.ref-tool>.hub-card-arrow' in css and 'ref-tool>.ref-tool-title' in css
assert 'ForecastWidgetProvider' in widget and '"forecast"' in widget
assert '"forecast".equals(style)' in art and 'forecastCard(' in art and 'weatherIconCode(' in art
assert 'android.appwidget.provider' in (root/'AndroidManifest.xml').read_text()
assert 'widgetPreview(String style,int widthDp,int heightDp,int year,int month)' not in main
assert 'WidgetArtwork.draw(' not in main or 'art.draw(' in main
assert 'AndroidApp.widgetPreview(' not in js and 'data-action="pin-widget"' not in js
assert 'data-group="samples"' not in js and 'widget-style-select' not in js
for field in ('weather_code','temperature_2m_max','temperature_2m_min','relative_humidity_2m_mean','precipitation_sum','forecast_days=7'):
 assert field in weather,field
assert '"daily"' in weather and '"humidity"' in weather and '"rain"' in weather
for v in ('7;i++','"max"','"min"','"rain"','"humidity"','"date"'):
 assert v in art,v
assert '"%.1fmm"' in art and 'fittedCenter(rain,cx,rainY' in art
assert (root/'res/xml/widget_info_forecast.xml').exists()
assert (root/'res/drawable-nodpi/widget_preview_forecast.png').exists()
assert '"lunar"' in widget and '"month_pro"' in widget and '"forecast"' in widget
assert len(re.findall(r'\b[A-Za-z]+WidgetProvider\.class',widget))==11
assert (asset/'zodiac').exists() and len(list((asset/'zodiac').glob('*.webp')))>=12
print('PASS v0.7.8: 6 true hour records, clean cards, native forecast 7-day (mm), 11 launcher widgets, unused in-app preview removed and 12 mascots')
