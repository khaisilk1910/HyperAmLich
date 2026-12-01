#!/usr/bin/env python3
"""Guard against redeclaring the forecast day icon position in a nested Java block."""
from pathlib import Path
import re
root = Path(__file__).resolve().parents[1]
src = (root / 'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text(encoding='utf-8')
forecast = src.split('private void forecastCard(float widthDp){', 1)[1].split('private void fittedCenter(', 1)[0]
assert len(re.findall(r'\b(?:final\s+)?float\s+iconY\s*=', forecast)) == 1, 'Current-weather iconY must have one declaration'
assert len(re.findall(r'\b(?:final\s+)?float\s+dayIconY\s*=', forecast)) == 1, 'Forecast-day icon must use its own name'
assert 'weatherIcon(wx,iconY,iconScale);' in forecast
assert 'weatherIconCode(cx,dayIconY,.46f*scale,code,1);' in forecast
assert 'fittedCenter("—",cx,dayIconY+4f,' in forecast
print('PASS: distinct icon positions in forecastCard')
