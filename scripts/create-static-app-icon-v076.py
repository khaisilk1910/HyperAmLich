#!/usr/bin/env python3
"""v0.7.6: generate a permanent branded launcher icon; never show stale lunar dates.
One stable launcher alias remains for existing installations; no dynamic icons.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageChops
import math
ROOT=Path(__file__).resolve().parents[1]
BASE=ROOT/'android/app/src/main'
RES=BASE/'res'; DRAW=RES/'drawable-nodpi'
S=1024
font_candidates=[
 '/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf',
 '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
]
font=next((p for p in font_candidates if Path(p).exists()),font_candidates[-1])
def f(size):return ImageFont.truetype(font,size)
# Paint a premium warm-ivory tile. The corners are alpha-safe for shaped launchers.
bg=Image.new('RGBA',(S,S),(0,0,0,0)); pix=bg.load()
for y in range(S):
 for x in range(S):
  t=y/(S-1)
  glow=max(0,1-math.hypot(x-S*.28,y-S*.18)/S*.85)
  pix[x,y]=(min(255,round(255-10*t+7*glow)),min(255,round(250-20*t+5*glow)),min(255,round(237-32*t+8*glow)),255)
mask=Image.new('L',(S,S));m=ImageDraw.Draw(mask)
m.rounded_rectangle((14,14,S-15,S-15),radius=207,fill=255)
bg.putalpha(mask)
d=ImageDraw.Draw(bg)
d.rounded_rectangle((20,20,1004,1004),radius=203,outline=(255,255,255,248),width=17)
d.rounded_rectangle((39,39,984,984),radius=185,outline=(173,104,31,255),width=13)
d.rounded_rectangle((55,55,968,968),radius=174,outline=(255,216,129,255),width=6)
d.rounded_rectangle((66,66,957,957),radius=161,outline=(145,110,66,120),width=3)
# Top title and fine divider retain the user's original icon hierarchy.
red=(189,36,36,255);brown=(118,73,42,255)
d.text((512,165),'LỊCH ÂM',anchor='mm',font=f(77),fill=red,stroke_width=1,stroke_fill=(247,215,158))
# Render number into a mask, centered on the icon's geometric axis, then shade it.
numfont=f(565)
num_mask=Image.new('L',(S,S),0);nd=ImageDraw.Draw(num_mask)
nd.text((512,510),'8',anchor='mm',font=numfont,fill=255,stroke_width=5,stroke_fill=255)
shade=Image.new('RGBA',(S,S),(0,0,0,0));sp=shade.load()
for y in range(235,800):
 for x in range(180,850):
  t=max(0,min(1,(y-250)/550));spark=max(0,1-math.hypot(x-357,y-310)/450)
  sp[x,y]=(min(255,round(251-29*t+8*spark)),round(218-79*t+18*spark),round(115-65*t+10*spark),255)
shadow=num_mask.filter(ImageFilter.GaussianBlur(10))
shade_alpha=shade.getchannel('A');shade_alpha=Image.composite(num_mask,Image.new('L',(S,S),0),shade_alpha)
shade.putalpha(shade_alpha)
sh=Image.new('RGBA',(S,S),(0,0,0,0));sh.putalpha(shadow.point(lambda a:int(a*.27)))
bg.alpha_composite(sh,(0,11));bg.alpha_composite(shade)
d=ImageDraw.Draw(bg)
d.line([(150,819),(866,819)],fill=(196,143,62,220),width=5)
d.text((440,906),'LỊCH VIỆT',anchor='mm',font=f(68),fill=brown)
# Vietnamese Year of the Horse mascot: isolated artwork, foreground lower-right,
# in front of number 8 without obscuring its two white counter-shapes.
horse=Image.open(BASE/'assets/zodiac/ngo.webp').convert('RGBA')
bbox=horse.getchannel('A').getbbox();horse=horse.crop(bbox)
horse.thumbnail((420,390),Image.Resampling.LANCZOS)
x,y=620,550
hs=Image.new('RGBA',horse.size,(0,0,0,0));hs.putalpha(horse.getchannel('A').filter(ImageFilter.GaussianBlur(13)).point(lambda a:int(a*.29)))
bg.alpha_composite(hs,(x+5,y+11));bg.alpha_composite(horse,(x,y))
# Rounded transparent corners must stay clean, including all shadows.
bg.putalpha(ImageChops.multiply(bg.getchannel('A'),mask))
DRAW.mkdir(parents=True,exist_ok=True)
main=bg.resize((432,432),Image.Resampling.LANCZOS)
main.save(DRAW/'launcher_static_8_horse.png',optimize=True)
# Keep exactly one launcher icon; the manifest's legacy alias points to
# @mipmap/ic_launcher and does not need another bitmap resource.
# Fixed app icon for OS settings, system shares and any component without aliases.
for name in ['mdpi','hdpi','xhdpi','xxhdpi','xxxhdpi']:
 size={'mdpi':48,'hdpi':72,'xhdpi':96,'xxhdpi':144,'xxxhdpi':192}[name]
 p=RES/f'mipmap-{name}';p.mkdir(exist_ok=True)
 for file in ['ic_launcher.png','ic_launcher_round.png']:
  bg.resize((size,size),Image.Resampling.LANCZOS).save(p/file,optimize=True)
 # Foreground image for adaptive icon: scale into a safe central area to avoid crop.
 fg=Image.new('RGBA',(size,size),(0,0,0,0))
 inner=bg.resize((round(size*.78),round(size*.78)),Image.Resampling.LANCZOS)
 fg.alpha_composite(inner,((size-inner.width)//2,(size-inner.height)//2))
 fg.save(p/'ic_launcher_foreground.png',optimize=True)
# The header brand asset uses identical brand artwork, not a separate old calendar symbol.
main.resize((192,192),Image.Resampling.LANCZOS).save(BASE/'assets/brand-icon.png',optimize=True)
main.save(ROOT/'docs/icon_tinh_viet_8.png',optimize=True)
print('PASS fixed 8 + horse launcher icon, 5 launcher mipmap densities')
