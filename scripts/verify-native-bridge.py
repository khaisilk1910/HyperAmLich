#!/usr/bin/env python3
"""Static integration checks; does NOT replace Cargo/Gradle/device tests."""
from pathlib import Path
from xml.etree import ElementTree
import re

root=Path(__file__).resolve().parents[1]
read=lambda p:(root/p).read_text(encoding='utf-8')
lib=read('rust-core/src/lib.rs')
events=read('rust-core/src/events.rs')
c=read('android/app/src/main/cpp/calendar_jni.c')
java=read('android/app/src/main/java/com/hyperlicham/app/NativeCalendar.java')
js=read('android/app/src/main/assets/app.js')
activity=read('android/app/src/main/java/com/hyperlicham/app/MainActivity.java')
scheduler=read('android/app/src/main/java/com/hyperlicham/app/ReminderScheduler.java')
build=read('android/app/build.gradle.kts')
manifest=ElementTree.parse(root/'android/app/src/main/AndroidManifest.xml').getroot()
for item in ['hyper_normalize_state_json','hyper_schedule_json']:
    assert f'fn {item}' in lib and item in c, f'Missing Rust/C ABI: {item}'
for item in ['normalizeStateNative','scheduleNative']:
    assert item in java and ('Java_com_hyperlicham_app_NativeCalendar_'+item) in c, f'Wrong JNI symbol: {item}'
for method in ['normalizeState', 'schedulePreview', 'saveState']:
    assert '@JavascriptInterface public String '+method in activity, f'Missing restricted JS interface: {method}'
assert 'AndroidApp.schedulePreview(' in js and 'AndroidApp.normalizeState(' in js
assert 'NativeCalendar.scheduleJson(' in scheduler
assert 'AlarmManager' in scheduler and 'android.app.AlarmManager' not in events
assert 'serde_json' in read('rust-core/Cargo.toml')
assert 'version = release(37)' in build and 'minorApiLevel = 0' in build and 'targetSdk = 37' in build
version = re.search(r'(?m)^\s*versionCode\s*=\s*(\d+)\s*$', build)
assert version and int(version.group(1)) >= 4, 'Invalid Android versionCode'
assert 'useLegacyPackaging = true' in build
assert 'android:debuggable="true"' not in read('android/app/src/main/AndroidManifest.xml')
assert 'android:usesCleartextTraffic="false"' in read('android/app/src/main/AndroidManifest.xml')
for value in ['solar_to_lunar','lunar_to_solar','schedule_for_state','normalize_event','leap']:
    assert value in (lib+events)
for xml in (root/'android/app/src/main/res').rglob('*.xml'):
    ElementTree.parse(xml)
print('PASS: Rust/Java/JNI bridge contracts, API 37.0 config, Android XML structures.')
