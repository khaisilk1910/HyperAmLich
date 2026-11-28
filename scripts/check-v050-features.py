#!/usr/bin/env python3
"""v0.5.0 source regression checks; device/Gradle validation still needed."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]
read=lambda rel:(root/rel).read_text(encoding='utf-8')
js=read('android/app/src/main/assets/app.js')
css=read('android/app/src/main/assets/app.css')
index=read('android/app/src/main/assets/index.html')
rust=read('rust-core/src/events.rs')
java=read('android/app/src/main/java/com/hyperlicham/app/MainActivity.java')
sched=read('android/app/src/main/java/com/hyperlicham/app/ReminderScheduler.java')
notice=read('android/app/src/main/java/com/hyperlicham/app/ReminderReceiver.java')
widget=read('android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java')
manifest=read('android/app/src/main/AndroidManifest.xml')
assert 'rootLayout.setOnApplyWindowInsetsListener' in java and 'lp.setMargins(status.left,top' in java
assert 'setContentView(rootLayout)' in java and 'WindowInsets.CONSUMED' in java
assert 'class="hero hero-v2"' in js and 'Âm lịch Việt Nam · Múi giờ GMT+7' not in js
assert 'weekdayIndex===6' in js and '.cal-day.saturday:not(.selected)' in css
assert all(x in index for x in ['picker-sv','picker-hue','picker-hex','picker-apply'])
assert all(x in js for x in ['hsvToHex','hexToHsv','openColorPicker','contrast(blended','opacity===0'])
assert 'widgetPalettes' not in js and 'data-action="widget-palette"' not in js
assert 'id="widget-style-select"' in js and 'widget-style-step' in js
assert 'isRequestPinAppWidgetSupported()' in java and 'showWidgetGuide()' in java
assert 'WidgetPinReceiver' in manifest and (root/'android/app/src/main/java/com/hyperlicham/app/WidgetPinReceiver.java').exists()
assert all(x in widget for x in ['contrastRatio','composite(','Paint.Style.STROKE','col==5?blue'])
assert all(x in js for x in ['getAll(\'leads\')','type="checkbox" name="leads"','reminderTime1','reminderTime2','reminderTime2Enabled'])
assert all(x in rust for x in ['"leads":leads','"reminderTime1"','"reminderTime2"','"reminderTime2Enabled"','fn multiple_leads_and_two_times_create_unique_alarms'])
assert 'int hour=a.optInt("hour",8),minute=a.optInt("minute",0)' in sched and 'hour,minute,0' in sched
assert 'CHANNEL="hyper_lich_reminder_v2"' in notice and 'setLargeIcon(large)' in notice
print('PASS: edge-to-edge margins, 10-widget dropdown, HSV picker, contrast, launcher fallback, multi-lead/two-time scheduling')
