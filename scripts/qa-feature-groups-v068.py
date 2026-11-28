#!/usr/bin/env python3
"""Phone viewport UI and route QA; Chromium only (not native launcher hardware)."""
from pathlib import Path
from playwright.sync_api import sync_playwright
from PIL import Image, ImageDraw, ImageFont
import base64,re,json
root=Path(__file__).resolve().parents[1]; assets=root/'android/app/src/main/assets'; dest=root.parent
html=(assets/'index.html').read_text()
html=re.sub(r'<meta http-equiv="Content-Security-Policy"[^>]*>', '', html)
html=re.sub(r'<link rel="stylesheet" href="[^"]+">', '', html)
html=re.sub(r'<script src="[^"]+" defer></script>', '', html)
css=['app.css','luxe-ui.css','jade-app-v064.css','jade-reference-v065.css','jade-wallpaper-v066.css','jade-compact-v067.css','jade-hub-v068.css']
shots=[]; report=[]
with sync_playwright() as p:
 browser=p.chromium.launch(headless=True,executable_path='/usr/bin/chromium',args=['--no-sandbox','--disable-dev-shm-usage'])
 for width in (320,360,393,430):
  page=browser.new_page(viewport={'width':width,'height':852},device_scale_factor=1)
  page.set_default_timeout(3500)
  errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
  page.set_content(html)
  page.evaluate('''() => {const vals={};Object.defineProperty(window,'localStorage',{configurable:true,value:{getItem:k=>vals[k]??null,setItem:(k,v)=>{vals[k]=String(v)},removeItem:k=>{delete vals[k]}}})}''')
  for f in css:page.add_style_tag(content=(assets/f).read_text())
  for f in ('reference-features.js','app.js'):
   source=(assets/f).read_text()
   if f=='app.js':
    for pic in (assets/'luxe-icons').glob('*.webp'):
     source=source.replace('luxe-icons/'+pic.name,'data:image/webp;base64,'+base64.b64encode(pic.read_bytes()).decode())
   page.add_script_tag(content=source)
  def check(label):
   print('QA',width,label,flush=True)
   page.wait_for_timeout(35)
   info=page.evaluate('''() => {const nodes=[...document.querySelectorAll('.page-heading,.card,.hub-group-tabs,.hub-feature-grid,.hub-widget-tabs,.hub-disclosure,.hub-related-links,.hub-convert-modes,.hub-quick-links,.nav,.ref-view')];const overflow=nodes.filter(e=>{let r=e.getBoundingClientRect();return r.width>0&&(r.left < -1||r.right>innerWidth+1)}).slice(0,5).map(e=>({cls:e.className,left:e.getBoundingClientRect().left,right:e.getBoundingClientRect().right})); return {bodyWidth:document.documentElement.scrollWidth,viewport:innerWidth,overflow,main:document.querySelector('#screen').scrollHeight,visible:document.querySelector('#screen').clientHeight,groups:[...document.querySelectorAll('.hub-group-tabs .active')].map(e=>e.dataset.group),tabs:[...document.querySelectorAll('.nav button.active')].map(e=>e.dataset.nav),tool:document.querySelector('.ref-view')?.getAttribute('aria-label')}}''')
   assert not errors,(width,label,errors)
   assert info['bodyWidth'] <= width+1,(width,label,info)
   assert not info['overflow'],(width,label,info)
   report.append(dict(width=width,view=label,**info))
   if width==393 and label in ('Tra cứu','Cá nhân','Widget','Màu','Hệ thống','Đổi dương','Đổi âm','Sự kiện','Lịch'):
    path=dest/f'HyperLichAm-v0.6.8-{len(shots):02d}-{label.replace(" ","-")}.png'
    page.screenshot(path=str(path),animations='disabled')
    shots.append((label,path))
  check('Lịch')
  for label,tab in [('Sự kiện','events'),('Đổi dương','convert'),('Tra cứu','widget')]:
   page.locator(f'.nav [data-nav="{tab}"]').click();check(label)
   if tab=='events':
    page.locator('.hub-disclosure summary').click();check('Sự kiện-cài đặt')
    page.locator('[data-action="open-countdown"]').click();check('Đếm ngược')
    page.locator('[data-action="ref-tool"][data-tool=""]').click();check('Cá nhân-trở lại')
    page.locator('.nav [data-nav="events"]').click()
   if tab=='convert':
    page.locator('[data-action="convert-mode"][data-mode="lunar"]').click();check('Đổi âm')
    assert page.locator('#lunar-day').count()==1 and page.locator('#solar-input').count()==0
    page.locator('[data-action="convert-mode"][data-mode="solar"]').click()
   if tab=='widget' and width in (320,393):
    page.locator('[data-action="utility-group"][data-group="lookup"]').click();check('Tra cứu')
    for tool in ('terms','hours','weekly','holidays','zodiac'):
     page.locator(f'.ref-tool[data-tool="{tool}"]').click();check('Tra cứu-'+tool)
     assert page.locator('.hub-feature-grid').count()==0
     page.locator('.ref-back').click()
    page.locator('[data-action="utility-group"][data-group="personal"]').click();check('Cá nhân')
    for tool in ('countdown','journal'):
     page.locator(f'.ref-tool[data-tool="{tool}"]').click();check('Cá nhân-'+tool)
     page.locator('.ref-back').click()
    page.locator('[data-action="utility-group"][data-group="appearance"]').click();check('Widget')
    assert page.locator('.widget-stage').count()==1
    page.locator('[data-action="widget-group"][data-group="colors"]').click();check('Màu')
    assert page.locator('.widget-opacity-range').count()==1
    page.locator('[data-action="widget-group"][data-group="system"]').click();check('Hệ thống')
    assert page.locator('[data-action="app-theme"]').count()==3
    page.locator('[data-action="widget-group"][data-group="samples"]').click()
  page.locator('.nav [data-nav="good"]').click();check('Tốt xấu')
  page.close()
 browser.close()
# overview of top 9 screens
n=len(shots);W=393;H=852;cols=3;rows=(n+cols-1)//cols
canvas=Image.new('RGB',(W*cols+16*(cols+1),(H+38)*rows+16),'#072a2a')
draw=ImageDraw.Draw(canvas)
try: font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',18)
except OSError:font=ImageFont.load_default()
for i,(label,path) in enumerate(shots):
 x=16+(i%cols)*(W+16); y=16+(i//cols)*(H+38)
 draw.text((x+5,y+2),label,fill='#ffe5ac',font=font)
 canvas.paste(Image.open(path).convert('RGB'),(x,y+30))
canvas.save(dest/'HyperLichAm-v0.6.8-Feature-Groups.png')
(dest/'HyperLichAm-v0.6.8-QA.json').write_text(json.dumps(report,ensure_ascii=False,indent=2))
print(f'PASS {len(report)} viewport/route checks, {len(shots)} previews')
print('Gallery:',dest/'HyperLichAm-v0.6.8-Feature-Groups.png')
