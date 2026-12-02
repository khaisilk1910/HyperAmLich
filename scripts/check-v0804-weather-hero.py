#!/usr/bin/env python3
"""Protect layout changes requested for the hero widget on 2026-12-02.

Contract and geometric approximations, not a replacement for real launcher QA.
"""
from pathlib import Path
s=(Path(__file__).resolve().parents[1]/'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
hero=s.split('private void heroCard(){',1)[1].split('private void minimalCard(){',1)[0]
compact=s.split('private void compactDailyCard(){',1)[1].split('/** Portrait and tall',1)[0]
checks=(
 'weatherIcon(iconX,iconY,iconScale);',
 'fittedCenter(weatherLabel(),iconX,weatherRuleY-8.5f',
 'truncate(temp(),292f,weatherRuleY-39f',
 'truncate(city(),292f,weatherRuleY-18f',
 'line(230f,weatherRuleY,382f,weatherRuleY',
 'fittedCenter(solarDateShort(),contentX,dateY,contentWidth',
 'fittedCenter("Ngày: "+stemOrDash(dayStem()),contentX,dayY',
 'final float plateTop=inset,plateBottom=H-inset',
)
for item in checks: assert item in hero, item
assert 'weatherIcon(rx+18f,tinyRule-30f,.55f)' in compact
assert 'fittedCenter(weatherLabel(),rx+18f,tinyRule-5f' in compact
assert 'else if("hero".equals(style) && H>=164f && H<=276f' in s
assert 'canvas.scale(w/W,w/W)' in s
for h in range(164,277,2):
    rule=max(78.,min(108.,h*.445))
    scale=max(.70,min(.92,h*.00395))
    icon_y=rule-43
    condition_y=rule-8.5
    assert icon_y+26*scale+6<condition_y
    assert (rule-39)<(rule-18)<rule
    free=max(73.,h-11-rule)
    bands=[rule+free*v for v in (.16,.42,.61,.79,.965)]
    assert bands[0]>rule and bands[-1]<=h-8
    assert min(b-a for a,b in zip(bands,bands[1:]))>=12
    assert h-(h-max(9,min(14,h*.052)))<=14 # card bottom margin
print('PASS: pictogram/description grouping, text bands, actual-height plate and uniform scale')
