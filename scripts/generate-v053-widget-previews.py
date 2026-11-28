from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import math
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'android/app/src/main/res/drawable-nodpi'
ICONS=ROOT/'android/app/src/main/assets/luxe-icons'
DOCS=ROOT/'docs'
font='/usr/share/fonts/truetype/noto/NotoSans-Regular.ttf'
bold='/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf'
F={}
def ft(sz,heavy=False):
 key=(sz,heavy)
 if key not in F:F[key]=ImageFont.truetype(bold if heavy else font,sz)
 return F[key]
fg='#F6FFF8';gold='#FFDD9D';aqua='#ACE9EB';blue='#91D9FF';soft='#D8F1E9';pink='#FFC5B4'
styles=['hero','agenda','lunar','minimal','weather','classic','neon','month_pro']
style_names={'hero':'Ng\u00e0y \u00e2m tinh hoa','month':'L\u1ecbch th\u00e1ng','agenda':'\u00c2m l\u1ecbch & s\u1ef1 ki\u1ec7n','lunar':'Tr\u0103ng v\u00e0 ng\u00e0y \u00e2m','minimal':'Ch\u1eef tinh gi\u1ea3n','weather':'Th\u1eddi ti\u1ebft & \u00e2m l\u1ecbch','classic':'L\u1ecbch Vi\u1ec7t c\u1ed5 \u0111i\u1ec3n','neon':'D\u1ea1 quang \u00e2m l\u1ecbch','week':'L\u1ecbch tu\u1ea7n','month_pro':'V\u1ea1n ni\u00ean chi ti\u1ebft'}

def create(name):
 tall=name in ('agenda','month_pro')
 W,H=460,435 if tall else 260
 c={'hero':(19,108,91),'agenda':(15,93,79),'lunar':(18,74,88),'minimal':(25,94,74),'weather':(15,88,104),'classic':(111,68,35),'neon':(11,23,48),'month_pro':(16,90,79)}[name]
 im=Image.new('RGB',(W,H));px=im.load()
 for y in range(H):
  k=y/max(H-1,1)
  for x in range(W):
   t=max(0,min(1, k*.25+(x/W)*.06))
   px[x,y]=tuple(round(v*(1-t)+vv*t) for v,vv in zip(c,(8,23,27)))
 d=ImageDraw.Draw(im,'RGBA')
 d.ellipse((W-130,-110,W+150,170),outline=(225,207,159,35),width=2)
 d.rounded_rectangle((2,2,W-3,H-3),radius=24,outline=(247,222,160,128),width=2)
 return im,d,W,H

def tx(d,x,y,s,size=17,color=fg,heavy=False,anchor=None,maxw=None):
 if maxw:
  while len(s)>1 and d.textbbox((0,0),s,font=ft(size,heavy))[2]>maxw:s=s[:-2]+'\u2026'
 if anchor:d.text((x,y),s,font=ft(size,heavy),fill=color,anchor=anchor)
 else:d.text((x,y),s,font=ft(size,heavy),fill=color)

def badge(d,xy,fill,outline=None,r=15):d.rounded_rectangle(xy,fill=fill,outline=outline,radius=r,width=2)
def imgicon(im,name,xy,size=38):
 ico=Image.open(ICONS/f'{name}.webp').convert('RGB').resize((size,size),Image.Resampling.LANCZOS)
 im.paste(ico,(xy[0],xy[1]))

def divider(d,y,W=460,col=(250,224,160,90)):d.line((21,y,W-21,y),fill=col,width=2)

def card(name):
 im,d,W,H=create(name)
 if name=='hero':
  tx(d,23,22,'NG\u00c0Y \u00c2M TINH HOA',16,gold,True);imgicon(im,'lotus',(398,13),37)
  badge(d,(20,61,212,243),(252,217,150,23),(255,216,137,125),20)
  tx(d,115,80,'\u00c2M L\u1ecaCH',14,gold,True,anchor='mt')
  tx(d,115,132,'20',102,fg,True,anchor='mm')
  tx(d,115,219,'TH\u00c1NG 10',18,gold,True,anchor='mb')
  tx(d,233,70,'D\u01af\u01a0NG L\u1ecaCH',14,soft,True)
  tx(d,233,97,'28/11/2026',23,fg,True)
  tx(d,233,135,'N\u0103m B\u00ednh Ng\u1ecd',17,gold,True)
  tx(d,233,166,'Ng\u00e0y B\u00ednh Ng\u1ecd',14,fg)
  tx(d,233,193,'Tr\u1ef1c Nguy',14,aqua)
  tx(d,233,222,'B\u00ecnh th\u01b0\u1eddng',13,blue)
 elif name=='agenda':
  tx(d,22,23,'NG\u00c0Y \u00c2M & S\u1ef0 KI\u1ec6N',17,gold,True);imgicon(im,'event',(402,12),35);divider(d,65)
  tx(d,30,72,'20',133,fg,True)
  tx(d,230,107,'TH\u00c1NG 10',27,gold,True)
  tx(d,230,156,'N\u0103m B\u00ednh Ng\u1ecd',22,fg,True)
  tx(d,232,188,'28/11/2026',18,soft)
  badge(d,(22,239,438,385),(255,255,255,17),(222,199,144,70),16)
  tx(d,42,253,'S\u1ef0 KI\u1ec6N TRONG TH\u00c1NG',17,gold,True)
  tx(d,44,294,'B\u00ecnh th\u01b0\u1eddng',21,fg,True)
  tx(d,45,332,'\u2605 Ho\u00e0ng \u0111\u1ea1o  \u00b7  Tr\u1ef1c Nguy',16,soft)
  tx(d,46,360,'Sao tham kh\u1ea3o',15,gold)
  tx(d,23,403,'Th\u1ee9 b\u1ea3y  \u00b7  28/11/2026',16,soft)
 elif name=='lunar':
  imgicon(im,'new-moon',(410,12),36)
  tx(d,230,22,'L\u1ecaCH \u00c2M VI\u1ec6T NAM',15,gold,True,anchor='mt')
  d.ellipse((115,48,345,226),outline=(255,215,125,98),width=2)
  tx(d,230,126,'20',108,fg,True,anchor='mm')
  tx(d,230,198,'TH\u00c1NG 10  \u00b7  B\u00ednh Ng\u1ecd',17,gold,True,anchor='mb')
  divider(d,217);tx(d,230,235,'28/11/2026  \u00b7  B\u00ednh Ng\u1ecd',16,soft,True,anchor='mt')
 elif name=='minimal':
  tx(d,21,20,'\u00c2M L\u1ecaCH / H\u00d4M NAY',15,gold,True);imgicon(im,'month',(400,14),32);divider(d,59)
  tx(d,23,73,'20',122,fg,True)
  d.line((211,84,211,190),fill=(233,215,172,83),width=2)
  tx(d,230,91,'TH\u00c1NG 10',25,gold,True)
  tx(d,232,132,'N\u0103m B\u00ednh Ng\u1ecd',18,fg,True)
  tx(d,232,167,'Ng\u00e0y B\u00ednh Ng\u1ecd',14,soft)
  divider(d,204);tx(d,21,219,'Th\u1ee9 b\u1ea3y, 28/11/2026',16,fg,True)
 elif name=='weather':
  tx(d,21,20,'TH\u1edcI TI\u1ebeT  /  H\u00c0 N\u1ed8I',15,soft,True);imgicon(im,'cloud',(401,12),38)
  badge(d,(19,59,252,187),(255,255,255,24),None,16)
  imgicon(im,'cloud',(40,75),74);tx(d,120,84,'25\u00b0',56,fg,True)
  tx(d,124,151,'Nhi\u1ec1u m\u00e2y',17,fg,True)
  tx(d,30,195,'\u1ea8m 68%  \u00b7  Gi\u00f3 8 km/h',14,aqua)
  badge(d,(264,58,441,201),(255,210,139,23),(255,216,143,115),17)
  tx(d,353,75,'\u00c2M L\u1ecaCH',14,gold,True,anchor='mt')
  tx(d,353,115,'20',81,fg,True,anchor='mm')
  tx(d,353,186,'TH\u00c1NG 10',16,gold,True,anchor='mb')
  divider(d,215);tx(d,20,227,'28/11/2026  \u00b7  B\u00ednh Ng\u1ecd',15,soft,True)
 elif name=='classic':
  badge(d,(12,11,448,248),(233,181,92,16),(242,201,117,130),14)
  tx(d,230,17,'\u2740 L\u1ecaCH VI\u1ec6T C\u1ed4 \u0110I\u1ec2N \u2740',16,gold,True,anchor='mt');divider(d,55)
  badge(d,(24,65,244,188),(255,222,152,26),None,11)
  tx(d,135,75,'NG\u00c0Y \u00c2M',15,gold,True,anchor='mt')
  tx(d,135,130,'20',72,fg,True,anchor='mm')
  tx(d,135,180,'TH\u00c1NG 10',17,gold,True,anchor='mb')
  d.line((255,73,255,182),fill=(246,208,130,100),width=2)
  tx(d,270,80,'D\u01af\u01a0NG L\u1ecaCH',13,soft,True)
  tx(d,271,112,'28/11',35,fg,True)
  tx(d,272,158,'N\u0103m B\u00ednh Ng\u1ecd',16,gold,True,maxw=161)
  divider(d,204);tx(d,230,226,'B\u00ednh Ng\u1ecd \u00b7 Tr\u1ef1c Nguy',16,gold,True,anchor='mt')
 elif name=='neon':
  tx(d,24,20,'HYPER / LUNAR',15,blue,True);imgicon(im,'auspicious-star',(405,11),35);divider(d,55,col=(85,197,251,115))
  d.ellipse((17,64,208,231),outline=(101,213,249,137),width=3)
  tx(d,109,137,'20',83,fg,True,anchor='mm')
  tx(d,109,196,'TH\u00c1NG 10',14,blue,True,anchor='mb')
  tx(d,230,80,'N\u0103m B\u00ednh Ng\u1ecd',19,gold,True)
  tx(d,230,119,'28/11/2026',23,blue,True)
  tx(d,230,156,'Ng\u00e0y B\u00ednh Ng\u1ecd',15,fg)
  tx(d,230,192,'B\u00ecnh th\u01b0\u1eddng',15,gold,True)
 elif name=='month_pro':
  tx(d,22,19,'V\u1ea0N NI\u00caN / NG\u00c0Y \u00c2M',16,gold,True);imgicon(im,'compass',(400,12),35)
  badge(d,(19,66,219,275),(255,229,169,24),(252,217,148,100),19)
  tx(d,117,82,'\u00c2M L\u1ecaCH',16,gold,True,anchor='mt')
  tx(d,119,172,'20',112,fg,True,anchor='mm')
  tx(d,118,252,'TH\u00c1NG 10',20,gold,True,anchor='mb')
  tx(d,246,80,'D\u01af\u01a0NG L\u1ecaCH',14,soft,True)
  tx(d,244,114,'28/11/2026',22,fg,True)
  tx(d,244,150,'B\u00ednh Ng\u1ecd',21,gold,True)
  tx(d,244,181,'Ng\u00e0y B\u00ednh Ng\u1ecd',15,fg)
  tx(d,244,217,'B\u00ecnh th\u01b0\u1eddng',14,blue,True)
  tx(d,244,248,'Tr\u1ef1c Nguy',14,soft)
  badge(d,(19,294,441,387),(255,255,255,20),None,16)
  tx(d,35,306,'\u2605 Ho\u00e0ng \u0111\u1ea1o \u00b7 Tr\u1ef1c Nguy',17,fg,True)
  tx(d,35,345,'\u2726 Sao & h\u01b0\u1edbng vi\u1ec7c h\u1ee3p ng\u00e0y',15,gold)
  tx(d,35,366,'\u00c2m l\u1ecbch Vi\u1ec7t Nam',15,soft)
  tx(d,23,404,'Th\u1ee9 b\u1ea3y, 28/11/2026',15,soft)
 im.save(OUT/f'widget_preview_{name}.png', optimize=True)
 return im

for name in styles:
 im=card(name)
 print(name, im.size)
# Combine source preview images for review; original month and week remain unmodified.
full=['hero','month','agenda','lunar','minimal','weather','classic','neon','week','month_pro']
thumbw,thumbh=500,346
board=Image.new('RGB',(thumbw*2,thumbh*5),(13,29,28))
d=ImageDraw.Draw(board)
for i,name in enumerate(full):
 im=Image.open(OUT/f'widget_preview_{name}.png').convert('RGB')
 im.thumbnail((462,278),Image.Resampling.LANCZOS)
 x=(i%2)*thumbw+19;y=(i//2)*thumbh+12
 d.rounded_rectangle((x-3,y-3,x+466,y+278),radius=22,fill=(27,48,44))
 board.paste(im,(x+(462-im.width)//2,y+(278-im.height)//2))
 d.text((x+10,y+284),f'{i+1:02}  {style_names[name]}',font=ft(19,True),fill=gold)
board.save(DOCS/'widget_gallery.png',optimize=True)
board.save(DOCS/'widget_gallery_v053.png',optimize=True)
