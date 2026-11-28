#!/usr/bin/env python3
"""Local WebView-like layout QA. Does NOT test native widgets on HyperOS."""
from pathlib import Path
from playwright.sync_api import sync_playwright
from PIL import Image, ImageDraw, ImageFont
import re, json, base64
root=Path(__file__).resolve().parents[1]
assets=root/'android/app/src/main/assets'
html=(assets/'index.html').read_text()
html=re.sub(r'<meta http-equiv="Content-Security-Policy"[^>]*>', '', html)
html=re.sub(r'<link rel="stylesheet" href="[^"]+">', '', html)
html=re.sub(r'<script src="[^"]+" defer></script>', '', html)
css_files=['app.css','luxe-ui.css','jade-app-v064.css','jade-reference-v065.css','jade-wallpaper-v066.css','jade-compact-v067.css']
with sync_playwright() as p:
  browser=p.chromium.launch(headless=True,executable_path='/usr/bin/chromium',args=['--no-sandbox','--disable-dev-shm-usage'])
  shots=[]
  summary=[]
  for width in (320,360,393,430):
    page=browser.new_page(viewport={'width':width,'height':852},device_scale_factor=1)
    errors=[]
    page.on('pageerror',lambda e:errors.append(str(e)))
    page.set_content(html)
    page.evaluate('''() => {const values={}; Object.defineProperty(window, 'localStorage', {configurable:true,value:{getItem:k=>values[k]??null,setItem:(k,v)=>values[k]=String(v),removeItem:k=>delete values[k]}})}''')
    for f in css_files:page.add_style_tag(content=(assets/f).read_text())
    for f in ('reference-features.js','app.js'):
      script=(assets/f).read_text()
      if f=='app.js':
        # Test-only data URIs let a set_content() page display bundled WebP
        # artwork instead of empty placeholders due to about:blank file policy.
        for art in (assets/'luxe-icons').glob('*.webp'):
          key='luxe-icons/'+art.name
          script=script.replace(key,'data:image/webp;base64,'+base64.b64encode(art.read_bytes()).decode())
      page.add_script_tag(content=script)
    page.wait_for_timeout(90)
    for label,tab in [('Lịch','calendar'),('Sự kiện','events'),('Đổi ngày','convert'),('Tốt xấu','good'),('Tiện ích','widget')]:
      page.locator(f'[data-nav="{tab}"]').click()
      page.wait_for_timeout(50)
      out=page.evaluate('''() => {
       const screen=document.querySelector('#screen');
       const nav=document.querySelector('.nav');
       const heading=document.querySelector('.page-heading');
       const elems=[...document.querySelectorAll('.page-heading,.hero[data-jade-hero],.jade-weather,.card,.section-head,.ref-tool,.ref-view,.field,.nav')];
       const overflow=elems.filter(el=>{const r=el.getBoundingClientRect();return r.width>0&&(r.left < -1 || r.right > innerWidth+1)}).map(el=>({cls:el.className,left:el.getBoundingClientRect().left,right:el.getBoundingClientRect().right})).slice(0,4);
       return {bodyWidth:document.documentElement.scrollWidth, viewport:innerWidth, headingHeight:heading?Math.round(heading.getBoundingClientRect().height):0, heroHeight:document.querySelector('.hero[data-jade-hero]')?.getBoundingClientRect().height||0, navHeight:Math.round(nav.getBoundingClientRect().height), overflow,scrollHeight:screen.scrollHeight,clientHeight:screen.clientHeight, controls:[...document.querySelectorAll('.button,.nav button')].filter(e=>e.getBoundingClientRect().height<36).length};
      }''')
      if errors:raise AssertionError(f'{width} {tab} JS errors: {errors}')
      if out['overflow']:raise AssertionError(f'{width} {tab} horizontal content overflow: {out}')
      if out['bodyWidth']>width+1:raise AssertionError(f'{width} {tab} body overflow: {out}')
      summary.append({'width':width,'tab':tab,**out})
      if width==393:
        dest=root.parent/f'HyperLichAm-v0.6.7-{tab}-Compact.png'
        page.screenshot(path=str(dest),animations='disabled')
        shots.append((label,dest))
    if width in (320,393):
      page.locator('[data-nav="widget"]').click()
      for tool in ('terms','hours','weekly','holidays','countdown','zodiac','journal'):
        page.locator(f'.ref-tool[data-tool="{tool}"]').click()
        page.wait_for_timeout(12)
        state=page.evaluate('''() => ({w:document.documentElement.scrollWidth,viewport:innerWidth,view:(()=>{const r=document.querySelector('.ref-view').getBoundingClientRect();return [r.left,r.right]})()})''')
        assert state['w']<=width+1 and state['view'][0]>=-1 and state['view'][1]<=width+1,(width,tool,state)
        page.locator('button.ref-back').click()
      if errors:raise AssertionError(f'{width} nested utilities JS errors: {errors}')
    page.close()
  browser.close()
# vertical mosaic overview
W,H=393,852
canvas=Image.new('RGB',(W*5+16*6,H+62),'#092926');d=ImageDraw.Draw(canvas)
try:font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',19)
except OSError:font=ImageFont.load_default()
for i,(label,shot) in enumerate(shots):
    x=16+i*(W+16)
    d.text((x+6,10),label,fill='#f7db9a',font=font)
    canvas.paste(Image.open(shot).convert('RGB'),(x,45))
output=root.parent/'HyperLichAm-v0.6.7-5-Tabs-Compact.png';canvas.save(output)
with open(root.parent/'HyperLichAm-v0.6.7-Visual-QA.json','w') as f:json.dump(summary,f,ensure_ascii=False,indent=2)
print('PASS: 5 tabs * 4 widths, no horizontal clipping or browser errors')
print('headings:',[(x['width'],x['tab'],x['headingHeight']) for x in summary if x['tab']=='events'])
print('Saved',output)
