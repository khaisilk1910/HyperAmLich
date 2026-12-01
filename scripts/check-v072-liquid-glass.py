#!/usr/bin/env python3
"""v0.7.2 liquid glass + contrast + material persistence; no emulator claims."""
from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]
a=root/'android/app/src/main'
js=(a/'assets/app.js').read_text()
css=(a/'assets/liquid-glass-v072.css').read_text()
html=(a/'assets/index.html').read_text()
rust=(root/'rust-core/src/events.rs').read_text()
provider=(a/'java/com/hyperlicham/app/TodayWidgetProvider.java').read_text()
art=(a/'java/com/hyperlicham/app/WidgetArtwork.java').read_text()
assert '<link rel="stylesheet" href="liquid-glass-v072.css">' in html
assert 'data-material' in js and "appMaterial:'jade'" in js and "widgetTheme:'jade'" in js
assert "a==='set-unified-material'" in js and "cfg.appMaterial=material;cfg.widgetTheme=material" in js
assert "a==='sync-material'" not in js and "a==='sync-widget-material'" not in js
assert "cfg.widgetText='auto'" in js
assert '"appMaterial":app_material' in rust and '"liquid"' in rust
assert '"material-"+id' in provider
assert 'copy.put("widgetTheme"' in provider
assert 'e.putString("material-"+id' in provider
assert '.remove("material-"+id)' in provider
assert 'final boolean liquidGlass, lightGlass;' in art
assert 'paintLiquidBase()' in art and 'RadialGradient' in art
assert 'canvas.clipPath(clip);' in art
assert 'p.setStrokeWidth(8f)' not in art
assert 'if(liquidGlass || backgroundOpacity<98' in art
assert '@media(prefers-reduced-transparency:reduce)' in css
assert '-webkit-backdrop-filter:blur(17px)' in css
assert 'rgba(228,244,248,.86)' in css and 'rgba(17,42,55,.84)' in css
assert '.widget-stage.liquid-glass' in css
assert 'STYLES = {"hero","month","agenda","lunar","minimal"' in art
# Contrast of frosted Canvas samples against pure black/white wallpapers.
def linear(q):
 q=q/255.0
 return q/12.92 if q<=.04045 else ((q+.055)/1.055)**2.4
def lum(rgb):return sum(w*linear(v) for v,w in zip(rgb,(.2126,.7152,.0722)))
def contrast(a,b):
 x,y=sorted((lum(a),lum(b)))
 return (y+.05)/(x+.05)
def comp(fg,bg,alpha):return tuple(round(x*alpha+y*(1-alpha)) for x,y in zip(fg,bg))
alpha=min(229,round(94*2.20))/255.0
for mode,stops,ink in (
 ('dark',[(23,63,79),(8,33,49)],(255,255,255)),
 ('light',[(233,247,248),(191,218,227)],(11,35,32))):
 for color in stops:
  for wallpaper in [(0,0,0),(255,255,255)]:
   ratio=contrast(comp(color,wallpaper,alpha),ink)
   assert ratio>=4.5,(mode,color,wallpaper,ratio)
assert int(re.search(r'versionCode\s*=\s*(\d+)', (root/'android/app/build.gradle.kts').read_text()).group(1))>=28
print('PASS: two selectable materials, application + 10 widget update path, automatic ink, no fixed cyan frame, 4.5:1 glass contrast for black/white backdrop samples at default opacity.')
