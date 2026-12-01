#!/usr/bin/env python3
"""Regression: ten independent launcher-visible AppWidget providers with real previews."""
from pathlib import Path
from xml.etree import ElementTree as ET
import re
import struct

root=Path(__file__).resolve().parents[1]
main=root/'android/app/src/main'
java=main/'java/com/hyperlicham/app'
res=main/'res'
ns='{http://schemas.android.com/apk/res/android}'
expected=[
 ('hero','TodayWidgetProvider','widget_info'),
 ('month','MonthWidgetProvider','widget_info_month'),
 ('agenda','AgendaWidgetProvider','widget_info_agenda'),
 ('lunar','LunarWidgetProvider','widget_info_lunar'),
 ('minimal','MinimalWidgetProvider','widget_info_minimal'),
 ('weather','WeatherWidgetProvider','widget_info_weather'),
 ('classic','ClassicWidgetProvider','widget_info_classic'),
 ('neon','NeonWidgetProvider','widget_info_neon'),
 ('week','WeekWidgetProvider','widget_info_week'),
 ('month_pro','MonthProWidgetProvider','widget_info_month_pro')
]
manifest=ET.parse(main/'AndroidManifest.xml').getroot()
app=manifest.find('application')
receiver=[]
for element in app.findall('receiver'):
    metadata=element.find("meta-data[@"+ns+"name='android.appwidget.provider']")
    if metadata is not None:receiver.append((element,metadata))
assert len(receiver)==11,f'Expected 10 original widgets + mini lunar icon; got {len(receiver)}'
assert len([x for x,md in receiver if x.get(ns+'name')=='.LunarIconTileProvider'])==1
seen=set()
strings=ET.parse(res/'values/strings.xml').getroot()
resources={x.attrib.get('name'):x.text for x in strings.findall('string')}
for style,classname,meta in expected:
    items=[(element,md) for element,md in receiver if element.get(ns+'name')=='.'+classname]
    assert len(items)==1,f'{style} not registered exactly once'
    node,md=items[0]
    assert node.get(ns+'exported')=='true',style+' not launcher-visible'
    assert node.get(ns+'enabled')=='true',style+' disabled'
    assert node.get(ns+'label')=='@string/widget_name_'+style
    assert 'widget_name_'+style in resources
    assert 'widget_description_'+style in resources
    assert md.get(ns+'resource')=='@xml/'+meta
    intents=node.find('intent-filter')
    assert intents is not None
    actions={x.get(ns+'name') for x in intents.findall('action')}
    assert 'android.appwidget.action.APPWIDGET_UPDATE' in actions
    provider_xml=res/'xml'/(meta+'.xml')
    info=ET.parse(provider_xml).getroot()
    assert info.tag=='appwidget-provider'
    assert info.get(ns+'widgetCategory')=='home_screen'
    assert info.get(ns+'initialLayout')=='@layout/widget_canvas'
    assert info.get(ns+'previewImage')=='@drawable/widget_preview_'+style
    assert info.get(ns+'description')=='@string/widget_description_'+style
    for key in ['minWidth','minHeight','targetCellWidth','targetCellHeight']:
        assert info.get(ns+key),style+': '+key
    png=res/'drawable-nodpi'/('widget_preview_'+style+'.png')
    if not png.is_file():
        raise SystemExit(f"Missing widget preview {png}. Restore with: python3 scripts/restore-widget-previews.py")
    blob=png.read_bytes()
    assert blob[:8]==b"\x89PNG\r\n\x1a\n",png
    width,height=struct.unpack(">II",blob[16:24])
    assert width>=300 and height>=200,(style,width,height)
    assert png.stat().st_size>3000
    body=(java/(classname+'.java')).read_text()
    assert 'class '+classname+' extends '+('AppWidgetProvider' if style=='hero' else 'TodayWidgetProvider') in body
    assert classname not in seen
    seen.add(classname)
registry=(java/'WidgetCatalog.java').read_text()
for style,classname,_ in expected:
    assert '"'+style+'"' in registry
    assert classname+'.class' in registry
assert 'allWidgetIds(Context context,AppWidgetManager manager)' in registry
assert 'styleForId(AppWidgetManager manager,int id)' in registry
provider=(java/'TodayWidgetProvider.java').read_text()
assert 'WidgetCatalog.allWidgetIds(ctx,manager)' in provider
assert 'WidgetCatalog.styleForId(manager,id)' in provider
assert 'WidgetCatalog.classForId(manager,id)' in provider
assert 'individualConfig(cfg,dates,id,fixedStyle)' in provider
main_activity=(java/'MainActivity.java').read_text()
assert 'WidgetCatalog.classForStyle(selected)' in main_activity
assert 'requestPinAppWidget(provider,null,success)' in main_activity
widget_js=(main/'assets/app.js').read_text()
for style,_,_ in expected:
    assert "['"+style+"'" in widget_js
assert len(re.findall(r"\['(?:hero|month|agenda|lunar|minimal|weather|classic|neon|week|month_pro)'",widget_js))>=10
print('PASS: 10 independent widget layouts plus 1 lunar icon widget, labels, previews and pin routing')
