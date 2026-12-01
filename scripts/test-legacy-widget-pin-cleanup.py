#!/usr/bin/env python3
"""Regression: overlay uploads may leave old widget-pin receiver behind on GitHub."""
from pathlib import Path
from tempfile import TemporaryDirectory
import shutil
import subprocess
import sys

source = Path(__file__).resolve().parents[1]
app = source/'android/app/src/main'
with TemporaryDirectory(prefix='hyperlicham-legacy-pin-') as tmp:
    root = Path(tmp)
    target = root/'android/app/src/main'
    java = target/'java/com/hyperlicham/app'
    zodiac = target/'assets/zodiac'
    scripts = root/'scripts'
    for directory in (java, zodiac, scripts):
        directory.mkdir(parents=True, exist_ok=True)
    for image in (app/'assets/zodiac').glob('*.webp'):
        shutil.copyfile(image, zodiac/image.name)
    assert len(list(zodiac.glob('*.webp'))) == 12
    shutil.copyfile(source/'scripts/cleanup-legacy-icon-components.py',
                    scripts/'cleanup-legacy-icon-components.py')
    original = (app/'AndroidManifest.xml').read_text(encoding='utf-8')
    # Simulate an older, still-tracked AndroidManifest and a stale Java file.
    old = original.replace('</application>',
        '    <receiver android:name=".WidgetPinReceiver" '
        'android:exported="false"/>\n    </application>')
    (target/'AndroidManifest.xml').write_text(old, encoding='utf-8')
    (java/'WidgetPinReceiver.java').write_text(
        'package com.hyperlicham.app; class WidgetPinReceiver {}\n',
        encoding='utf-8')
    for iteration in range(2):
        subprocess.run([sys.executable, '-I', '-S',
                        str(scripts/'cleanup-legacy-icon-components.py')],
                       cwd=root, check=True, capture_output=True, text=True)
        actual = (target/'AndroidManifest.xml').read_text(encoding='utf-8')
        assert 'WidgetPinReceiver' not in actual
        assert not (java/'WidgetPinReceiver.java').exists()
    assert len(list(zodiac.glob('*.webp'))) == 12
print('PASS: stale WidgetPinReceiver removed from both Java and manifest; '
      'cleanup idempotent; all 12 zodiac mascots intact')
