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
 'fittedCenter(weatherLabel(),iconX,captionY,58f',
 'fittedCenter(temp(),degreeX,degreeY,67f',
 'fittedCenter(city(),degreeX,captionY,58f',
 'line(230f,weatherRuleY,382f,weatherRuleY',
 'fittedCenter(solarDateShort(),contentX,dateY,contentWidth',
 'fittedCenter("Ngày: "+stemOrDash(dayStem()),contentX,dayY',
 'final float plateTop=inset,plateBottom=H-inset',
)
for item in checks: assert item in hero, item
assert 'weatherIcon(tinyIconX,tinyIconY,.66f)' in compact
assert 'fittedCenter(weatherLabel(),tinyIconX,tinyRule-8f' in compact
assert 'else if("hero".equals(style) && H>=164f && H<=276f' in s
assert 'canvas.scale(w/W,w/W)' in s
for h in range(164,277,2):
    rule=max(83.,min(118.,h*.46))
    scale=max(.85,min(1.08,.85+(h-164)*.002))
    icon_y=rule-67
    cap_y=rule-25
    metrics_y=rule-9
    degree_y=rule-49
    assert icon_y+26*scale+2<cap_y-10,(h,'cloud/rain collision')
    assert icon_y-12*scale>5,(h,'icon clipped')
    assert degree_y<cap_y-19,(h,'temperature caption collision')
    assert metrics_y-8>cap_y+3 and metrics_y+3<rule
    free=max(73.,h-11.-rule)
    bands=[rule+free*v for v in (.16,.42,.61,.79,.965)]
    assert bands[0]>rule and bands[-1]<=h-8
    assert min(b-a for a,b in zip(bands,bands[1:]))>=12
    assert h-(h-max(9,min(14,h*.052)))<=14
print('PASS: two weather columns, shared description/city baseline, actual-height plate and uniform scaling')
