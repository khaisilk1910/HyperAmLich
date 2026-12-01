#!/usr/bin/env python3
"""Validate real app launcher icon resources, manifest and JS bridge."""
from pathlib import Path
import xml.etree.ElementTree as ET
from PIL import Image
root=Path(__file__).resolve().parents[1]
base=root/'android/app/src/main'
animals=['ty','suu','dan','mao','thin','tysnake','ngo','mui','than','dau','tuat','hoi']
ns='{http://schemas.android.com/apk/res/android}'
xml=ET.parse(base/'AndroidManifest.xml').getroot()
activities=xml.findall('.//activity'); aliases=xml.findall('.//activity-alias')
assert len(aliases)==24,len(aliases)
assert not activities[0].find('intent-filter'), 'MainActivity must not have a second LAUNCHER entry'
assert len([a for a in aliases if a.get(ns+'enabled')=='true'])==1
assert next(a for a in aliases if a.get(ns+'enabled')=='true').get(ns+'name')=='.Launcher_jade_ngo'
for style in ['jade','ivory']:
 for animal in animals:
  key=f'{style}_{animal}'
  alias=next(a for a in aliases if a.get(ns+'name')=='.Launcher_'+key)
  assert alias.get(ns+'icon')=='@drawable/launcher_'+key
  assert alias.get(ns+'targetActivity')=='.MainActivity'
  assert 'android.intent.category.LAUNCHER' in ET.tostring(alias,encoding='unicode')
  file=base/'res/drawable-nodpi'/f'launcher_{key}.png'
  thumb=base/'assets/launcher-icons'/f'launcher_{key}.png'
  assert file.exists() and thumb.exists(),key
  img=Image.open(file)
  assert img.size==(432,432) and img.mode=='RGBA',(key,img.size,img.mode)
  assert img.getpixel((0,0))[3]==0,key
  assert img.getpixel((216,216))[3]==255,key
java=(base/'java/com/hyperlicham/app/LauncherAppIcon.java').read_text()
for required in ['NativeCalendar.dayJson','setComponentEnabledSettings','setComponentEnabledSetting',
                 'Launcher_','DONT_KILL_APP','yearAnimal()','mão','tysnake','getComponentEnabledSetting']:
 assert required in java,required
main=(base/'java/com/hyperlicham/app/MainActivity.java').read_text()
assert 'applyLunarLauncherIcon(String style)' in main
js=(base/'assets/app.js').read_text()
assert 'data-action="apply-lunar-launcher-icon"' in js
assert 'AndroidApp.applyLunarLauncherIcon' in js
assert 'data-action="pin-lunar-icon"' not in js
assert 'launcher-icons/launcher_' in js
assert 'LauncherAppIcon.refreshIfNeeded' in (base/'java/com/hyperlicham/app/BootReceiver.java').read_text()
assert 'LauncherAppIcon.refreshIfNeeded' in (base/'java/com/hyperlicham/app/LunarIconRefreshReceiver.java').read_text()
print('PASS: 24 packaged launcher aliases, exact previews, apply icon action, Rust year mascot, no pin UI')
