#!/usr/bin/env python3
"""Guard startup contracts that previously caused immediate launch crashes.

This is a source-level regression check, not a replacement for Android logcat.
"""
from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
manifest=root/'android/app/src/main/AndroidManifest.xml'
jobs=(root/'android/app/src/main/java/com/hyperlicham/app/BackgroundJobs.java').read_text()
activity=(root/'android/app/src/main/java/com/hyperlicham/app/MainActivity.java').read_text()
rustlib=(root/'android/app/src/main/java/com/hyperlicham/app/NativeCalendar.java').read_text()
xml=ET.parse(manifest).getroot()
ns='{http://schemas.android.com/apk/res/android}'
permissions={el.attrib.get(ns+'name') for el in xml.findall('uses-permission')}
assert 'android.permission.INTERNET' in permissions
if 'setRequiredNetworkType(' in jobs or 'setRequiredNetwork(' in jobs:
    assert 'android.permission.ACCESS_NETWORK_STATE' in permissions, 'Android 14+ crashes when a network-constrained JobScheduler job lacks ACCESS_NETWORK_STATE'
assert 'catch(RuntimeException ex)' in jobs, 'JobScheduler failures must be isolated'
assert 'BackgroundJobs.schedule(app);' in activity, 'Background jobs must initialize asynchronously'
assert 'new Thread(' in activity, 'Avoid blocking first UI frame'
assert 'showStartupError(ex)' in activity, 'Show native library initialization diagnostics'
assert 'loadLibraryOrExplain("hypercalendar")' in rustlib
assert 'loadLibraryOrExplain("hyperbridge")' in rustlib
assert 'error.getMessage()' in rustlib
assert 'startupErrorDetails(error)' in activity
assert 'Sao chép chi tiết lỗi' in activity
assert 'useLegacyPackaging = true' in (root/'android/app/build.gradle.kts').read_text()
assert 'android:extractNativeLibs="true"' in manifest.read_text()
print('OK: Android 14+ JobScheduler permission + defensive startup + native preflight')
