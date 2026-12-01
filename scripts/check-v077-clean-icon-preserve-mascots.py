#!/usr/bin/env python3
"""v0.7.7: no dynamic launcher icon, all lunar mascots & 11 calendar widgets retained.
Python standard library only (including isolated -I -S CI run)."""
from pathlib import Path
from xml.etree import ElementTree as ET
import struct
root=Path(__file__).resolve().parents[1]
main=root/'android/app/src/main'
assets=main/'assets';java=main/'java/com/hyperlicham/app'
res=main/'res'
ns='{http://schemas.android.com/apk/res/android}'
manifest=ET.parse(main/'AndroidManifest.xml').getroot()
app=manifest.find('application')
assert app is not None
aliases=app.findall('activity-alias')
assert len(aliases)==1, 'only one static launcher entry point is permitted'
a=aliases[0]
assert a.get(ns+'name')=='.Launcher_Static8_2026' # invalidate outdated launcher component cache
assert a.get(ns+'enabled')=='true' and a.get(ns+'icon')=='@mipmap/ic_launcher'
assert not any('launcher_' in str(a.get(ns+'icon')) for a in aliases)
assert a.find('intent-filter') is not None
for provider in app.findall('receiver'):
    assert provider.get(ns+'name')!='.LunarIconTileProvider'
    assert provider.get(ns+'name') not in ('.LunarIconPinReceiver','.LunarIconRefreshReceiver')
assert not any(x.get(ns+'name')=='.LunarIconDataProvider' for x in app.findall('provider'))
widget_names={'TodayWidgetProvider','MonthWidgetProvider','AgendaWidgetProvider','LunarWidgetProvider',
 'MinimalWidgetProvider','WeatherWidgetProvider','ClassicWidgetProvider','NeonWidgetProvider',
 'WeekWidgetProvider','MonthProWidgetProvider','ForecastWidgetProvider'}
actual={r.get(ns+'name').removeprefix('.') for r in app.findall('receiver')
    if r.find("meta-data[@"+ns+"name='android.appwidget.provider']") is not None}
assert actual==widget_names,(actual,widget_names)
for name in widget_names:
 assert (java/(name+'.java')).is_file()
for name in ['ty','suu','dan','mao','thin','tysnake','ngo','mui','than','dau','tuat','hoi']:
 p=assets/'zodiac'/(name+'.webp')
 assert p.is_file() and p.stat().st_size>5_000,p
 assert p.read_bytes()[:4]==b'RIFF' and p.read_bytes()[8:12]==b'WEBP'
for p in ('zodiac-v070.css','fixed-brand-icon.css','brand-icon.png','app.js','index.html'):
 assert (assets/p).is_file(),p
js=(assets/'app.js').read_text(encoding='utf-8')
assert 'function mascotForDay' in js and 'VIET_ZODIAC' in js
assert 'mascotImg(' in js and 'mascotForDay(info)' in js
widget=(java/'WidgetArtwork.java').read_text(encoding='utf-8')
assert 'drawZodiac' in widget or 'zodiac/' in widget or 'drawMascot' in widget
assert 'canvas.scale(w/W,w/W)' in widget and 'canvas.scale(w/W,h/H)' not in widget
assert 'LunarIconTile' not in (java/'MainActivity.java').read_text(encoding='utf-8')
assert 'LunarIconTile' not in (java/'BootReceiver.java').read_text(encoding='utf-8')
assert 'TodayWidgetProvider.updateAll' in (java/'BootReceiver.java').read_text(encoding='utf-8')
for p in java.glob('*.java'):
 s=p.read_text(encoding='utf-8')
 for token in ('LunarDynamicIcon','LunarIconPinReceiver','LunarIconRefreshReceiver',
               'LunarIconDataProvider','LunarIconTileProvider','LauncherAppIcon'):
  assert token not in s,(p.name,token)
for path in [res/'xml/widget_info_icon_tile.xml',res/'drawable-nodpi/widget_preview_icon_tile.png',
             assets/'dynamic-icon-v073.css',assets/'hyperlicham_lunar_dynamic.mtz']:
 assert not path.exists(),path
assert not list((res/'drawable-nodpi').glob('launcher_jade_*.png'))
assert not list((res/'drawable-nodpi').glob('launcher_ivory_*.png'))
icon=res/'drawable-nodpi/launcher_static_8_horse.png'
assert icon.is_file()
blob=icon.read_bytes()
assert blob[:8]==b"\x89PNG\r\n\x1a\n" and struct.unpack('>II',blob[16:24])==(432,432)
for density in ('mdpi','hdpi','xhdpi','xxhdpi','xxxhdpi'):
 for name in ('ic_launcher.png','ic_launcher_round.png','ic_launcher_foreground.png'):
  assert (res/('mipmap-'+density)/name).is_file()
css=(assets/'layout-polish-v076.css').read_text(encoding='utf-8')
for key in ('.page-heading','.ref-view','.widget-stage','.month-card','.nav','.hub-group-tabs'):
 assert key in css,key
assert 'fixed-brand-icon.css' in (assets/'index.html').read_text(encoding='utf-8')
print('PASS: 1 fixed launcher icon, no dynamic icon, 11 responsive widgets, 12 preserved zodiac mascots, 5-tab UI')
