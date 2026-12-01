#!/usr/bin/env python3
"""Generate immutable real launcher icon artwork (the animal changes by lunar year).

A normal Android app cannot change its launcher icon with a freely rendered Bitmap.
Each icon is a packaged resource for a declared activity-alias. The image must not
show a date that would become stale the next day.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import math

ROOT=Path(__file__).resolve().parents[1]
assets=ROOT/'android/app/src/main/assets/zodiac'
output=ROOT/'android/app/src/main/res/drawable-nodpi'
previews=ROOT/'android/app/src/main/assets/launcher-icons'
output.mkdir(parents=True, exist_ok=True)
previews.mkdir(parents=True, exist_ok=True)
animals=['ty','suu','dan','mao','thin','tysnake','ngo','mui','than','dau','tuat','hoi']
font_path='/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf'
if not Path(font_path).exists():
    font_path='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
fontBig=ImageFont.truetype(font_path,96)
fontSmall=ImageFont.truetype(font_path,30)
SIZE=432
for theme in ('jade','ivory'):
  for key in animals:
    base=Image.new('RGBA',(SIZE,SIZE),(0,0,0,0))
    pix=base.load()
    for y in range(SIZE):
      for x in range(SIZE):
        if theme=='jade':
          q=y/SIZE
          r=int(4+10*q+23*max(0,1-math.hypot(x-90,y-60)/400))
          g=int(87-36*q+32*max(0,1-math.hypot(x-80,y-60)/350))
          b=int(77-27*q+19*max(0,1-math.hypot(x-90,y-60)/350))
        else:
          q=y/SIZE
          r=int(255-4*q);g=int(250-15*q);b=int(234-20*q)
        pix[x,y]=(min(255,r),min(255,g),min(255,b),255)
    # Soft rounded mask. Icon content stays within launcher's adaptive crop circle.
    mask=Image.new('L',(SIZE,SIZE));md=ImageDraw.Draw(mask)
    md.rounded_rectangle((9,9,423,423),radius=101,fill=255)
    base.putalpha(mask)
    dr=ImageDraw.Draw(base)
    gold=(247,200,107,255) if theme=='jade' else (186,126,49,255)
    dr.rounded_rectangle((15,15,417,417),radius=97,outline=gold,width=7)
    dr.rounded_rectangle((25,25,407,407),radius=88,outline=(255,255,255,105) if theme=='jade' else (200,128,71,110),width=3)
    # A restrained halo and glass sheen.
    gl=Image.new('RGBA',(SIZE,SIZE));gd=ImageDraw.Draw(gl)
    gd.ellipse((87,65,365,343),fill=(246,206,96,77 if theme=='jade' else 38))
    gl=gl.filter(ImageFilter.GaussianBlur(44));base=Image.alpha_composite(base,gl)
    dr=ImageDraw.Draw(base)
    ink=(255,231,161) if theme=='jade' else (190,40,44)
    sub=(240,233,196) if theme=='jade' else (131,88,50)
    dr.text((SIZE/2,84),'LỊCH ÂM',anchor='mm',font=fontSmall,fill=ink,stroke_width=0)
    # Large understated symbol that does not impersonate an ever-changing date.
    dr.text((164,226),'ÂM',anchor='mm',font=fontBig,fill=(247,219,151) if theme=='jade' else (204,151,58),stroke_width=1,stroke_fill=(31,75,64) if theme=='jade' else (255,245,212))
    dr.line((75,324,357,324),fill=gold,width=3)
    dr.text((167,362),'LỊCH VIỆT',anchor='mm',font=fontSmall,fill=sub)
    mascot=Image.open(assets/f'{key}.webp').convert('RGBA')
    # Character sits on the lower-right but does not obstruct title / leave frame.
    mascot.thumbnail((224,217),Image.Resampling.LANCZOS)
    sh=Image.new('RGBA',mascot.size,(0,0,0,0))
    sh.putalpha(mascot.getchannel('A').filter(ImageFilter.GaussianBlur(11)).point(lambda a:int(a*.25)))
    base.alpha_composite(sh,(208,170))
    base.alpha_composite(mascot,(208,164))
    p=output/f'launcher_{theme}_{key}.png'
    base.save(p,optimize=True)
    mini=base.resize((216,216),Image.Resampling.LANCZOS)
    mini.save(previews/f'launcher_{theme}_{key}.png',optimize=True)
print('Generated',len(animals)*2,'real launcher resource icons and asset previews')
