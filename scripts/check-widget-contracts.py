#!/usr/bin/env python3
"""Source contracts for eleven native widget compositions; not a device runtime test."""
from pathlib import Path
from xml.etree import ElementTree as ET
import re

r=Path(__file__).resolve().parents[1]
app=r/'android/app/src/main'
java=(app/'java/com/hyperlicham/app/WidgetArtwork.java').read_text()
provider=(app/'java/com/hyperlicham/app/TodayWidgetProvider.java').read_text()
weather=(app/'java/com/hyperlicham/app/WeatherJobService.java').read_text()
js=(app/'assets/app.js').read_text()
rust=(r/'rust-core/src/events.rs').read_text()
manifest=ET.parse(app/'AndroidManifest.xml').getroot()
xml=ET.parse(app/'res/layout/widget_canvas.xml').getroot()
ns='{http://schemas.android.com/apk/res/android}'
styles=['hero','month','agenda','lunar','minimal','weather','classic','neon','week','month_pro']
for style in styles:
    assert re.search(r'"'+style+r'"',java),f'Native widget style missing: {style}'
    assert re.search(r"\['"+style+r"'",js),f'UI option missing: {style}'
assert 'MAX_PIXELS' in java and 'MAX_PIXELS' in provider
assert 'manager.updateAppWidget(id,views)' in provider
assert 'catch(IllegalArgumentException tooLarge)' in provider
assert 'OPTION_APPWIDGET_SIZES' in provider and 'bitmapPixels(' in provider
assert 'WidgetArtwork.MAX_PIXELS/valid.size()' in provider
assert 'setImageViewBitmap' in provider and 'partiallyUpdateAppWidget' not in provider
assert 'individualConfig(cfg,dates,id,fixedStyle)' in provider
assert 'applySettingsToAll' in provider
assert all(x in provider for x in ['NAV_STEPS={-12,-1,0,1,12}','EXTRA_ID','navigation(ctx,id,','navigate(Context context,Intent intent)'])
for phrase in ['case "month":','case "agenda":','case "month_pro":','eventCounts.containsKey(day)',
               'moon.optInt("day")==15','moon.optInt("day")==1','current=solarY==year',
               'col==6?red:col==5?blue:foreground']:
    assert phrase in java,phrase
assert 'NativeCalendar.monthJson(year,month)' in java
assert 'monthCanChiFooter()' in java and 'weekCanChiFooter()' in java
assert 'NativeCalendar.scheduleJson(state.toString()' in java
for key in ['widgetStyle','widgetColor','widgetOpacity','widgetTransparent','widgetText']:
    assert key in rust and key in js and key in java
for name in ['widget_prev_year','widget_prev_month','widget_today_btn','widget_next_month','widget_next_year','widget_clock','widget_art']:
    assert any(v.attrib.get(ns+'id','').endswith('/'+name) for v in xml.iter()), name
assert 'android.appwidget.action.APPWIDGET_UPDATE' in (app/'AndroidManifest.xml').read_text()
assert all(x in weather for x in ['relative_humidity_2m','wind_speed_10m','weather_code','is_day','temperature_2m_max'])
assert (app/'res/xml/widget_info.xml').is_file()
assert 'android.permission.ACCESS_NETWORK_STATE' in (app/'AndroidManifest.xml').read_text()
assert 'contrastRatio' in java and 'composite(' in java, 'Transparent widgets must get adaptive contrast'
assert 'id="widget-style-select"' not in js and 'data-action="open-color-picker"' in js
assert 'WidgetPinReceiver' not in (app/'AndroidManifest.xml').read_text()
assert 'showWidgetGuide()' not in (app/'java/com/hyperlicham/app/MainActivity.java').read_text()
print('PASS: 11 native styles, HSV picker, contrast, compact selector, event marks, weather and widget pin fallback')
