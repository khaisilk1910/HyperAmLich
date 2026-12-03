#!/usr/bin/env python3
"""Week-title optical centring, responsive mascot, current-weather details.

These are source and geometry contracts. Full Canvas rendering on Xiaomi
HyperOS still needs device QA after installing a built APK.
"""
from pathlib import Path
from math import isclose
root = Path(__file__).resolve().parents[1]
source = (root/'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
weather_source = (root/'android/app/src/main/java/com/hyperlicham/app/WeatherJobService.java').read_text()
week = source.split('    private void weekCard(){',1)[1].split('    /** A fixed-width weather pill;',1)[0]
hero = source.split('    private void heroCard(){',1)[1].split('    private void minimalCard(){',1)[0]
measures = source.split('    private String todayWeatherMeasures(){',1)[1].split('    private void weatherIcon(',1)[0]

assert 'final float titleCenterY=(9f+headerRuleY)*.5f;' in week
assert 'centredInkBaseline("TUẦN NÀY",titleCenterY,titleSize,false)' in week
assert 'final float titleY=headerRuleY-18f' not in week
assert 'final float headerRuleY=Math.max(42f,Math.min(53f,H*.17f));' in week
for h in range(145,376):
    rule=max(42.,min(53.,h*.17))
    middle=(9.+rule)*.5
    assert isclose(middle-9.,rule-middle,abs_tol=0.0001)
    size=min(17.,15.3+max(0.,h-180.)*.006)
    # title ink fits between the border inset and its divider
    assert middle-size*.46 > 9 and middle+size*.46 < rule

assert 'todayWeatherMeasures()' in hero
assert 'fittedCenter(todayWeatherMeasures(),307f,measuresY,145f,' in hero
assert 'final float measuresY=weatherRuleY-9f;' in hero
assert 'final float captionY=weatherRuleY-25f;' in hero
assert 'weatherCode>=95?Math.min(.78f,normalIconScale)' in hero
for h in range(164,277):
    rule=max(83.,min(118.,h*.46))
    scale=max(.85,min(1.08,.85+(h-164)*.002))
    icon_y=rule-67
    caption=rule-25
    metrics=rule-9
    temp_baseline=rule-49
    assert icon_y-12*scale>5
    assert icon_y+26*scale+2<caption-10 # drizzle/cloud cannot cover text
    assert icon_y+35*.78+1<caption-10 # thunder lightning safely shorter
    assert temp_baseline<caption-19
    assert metrics-caption==16 and metrics+3<rule

for key in ('dateKey.equals(record.optString("date",""))',
            'hasWeather()', 'weather.optInt("humidity",-1)',
            'Double.isFinite(rain)', 'String.format(Locale.US,"%.1fmm",rain)',
            'forecast.optJSONObject(i)', 'datedRoot'):
    assert key in measures,key
for key in ('"precipitation_sum"', '"relative_humidity_2m"', '"temperature_2m_max"', '"temperature_2m_min"'):
    assert key in weather_source,key
assert '"—°/—°  ·  —%  ·  —mm"' in measures

# Critically, do not cap the mascot by the number's X extent when the image
# starts BELOW the real number's Y extent: this is what used to prevent growth.
for key in ('maxBelowNumber','maxRightOfNumber','maxRightOfMonth',
            'Math.max(maxBelowNumber,maxRightOfNumber)',
            'final float mascotSize=Math.max(0f,Math.min(preferredMascot,',
            'final float mascotHeight=mascotSize*300f/320f;',
            'mascotBottom-mascotHeight*.5f'):
    assert key in hero,key
assert 'Math.min(87f,H*.405f)' not in hero
assert 'Math.min(122f,H*.55f)' in source
# Conservative glyph bounds illustrate that expanding to a taller 4x3 widget
# now allows the animal to grow significantly without reaching ink.
def max_mascot(height, num_bottom, num_right=184, month_right=155):
    inset=max(9.,min(14.,height*.052))
    bottom=height-inset+1
    right=237.
    desired=min(116.,height*.55)
    by_num_y=max(0.,(bottom-num_bottom-5)*320/300)
    by_num_x=max(0.,right-num_right-5)
    by_month_x=max(0.,right-month_right-6)
    return max(0.,min(desired,by_month_x,max(by_num_y,by_num_x)))
small=max_mascot(185,134)
large=max_mascot(275,174)
assert large>small+15,(small,large)
assert large<=237-155-6

assert len(list((root/'android/app/src/main/assets/zodiac').glob('*.webp'))) == 12
assert len(list((root/'android/app/src/main/res/xml').glob('widget_info*.xml'))) == 11
print('PASS: optical week heading, live daily values, resize-safe larger mascot, 11 widgets / 12 zodiac')
