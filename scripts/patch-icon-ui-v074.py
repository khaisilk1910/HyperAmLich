from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
base=ROOT/'android/app/src/main'
js=base/'assets/app.js'
s=js.read_text()
start=s.index('function dynamicLunarIconCard(){')
end=s.index('\nfunction widgetScreen(){',start)
new='''function dynamicLunarIconCard(){
  const lunar=dayData(TODAY)?.lunar;
  const name=String(lunar?.yearName||'Bính Ngọ').toUpperCase();
  const chi=name.split(/\\s+/).at(-1);
  const animal=VIET_ZODIAC.find(row=>row[0].toUpperCase()===chi);
  const mascot=animal?.[2]||'ngo';
  const status=native&&typeof AndroidApp.launcherIconStatus==='function'?
    parse(AndroidApp.launcherIconStatus(),{}):{};
  const icon='launcher-icons/launcher_'+lunarIconStyle+'_'+mascot+'.png';
  return `<section class="card dynamic-icon-card" aria-label="Đổi biểu tượng ứng dụng">
    <div class="dynamic-icon-header"><div><b>${ic('calendar')} Biểu tượng ứng dụng HyperLichAm</b>
      <p>Đổi <strong>icon gốc</strong> trong danh sách ứng dụng, không tạo lối tắt khác. Linh vật chọn theo <strong>năm âm lịch</strong> từ Rust (Mão là mèo).</p></div></div>
    <div class="dynamic-icon-row">
      <img class="launcher-icon-preview" src="${icon}" alt="Xem trước biểu tượng ứng dụng: ${h(name)}" />
      <div class="dynamic-icon-meta"><b>${h(name)} · ${h(lunar?.year||2026)}</b>
        <span>Linh vật năm: ${h(animal?.[1]||'—')}</span>
        <span>Ngày ${h(lunar?.day||1)} / tháng ${h(lunar?.month||1)}${lunar?.leap?' nhuận':''}</span>
        <small>Ngày và tháng âm cập nhật trong widget; icon ứng dụng là mẫu đóng gói sẵn.</small>
        <small>${status.applied?'Icon đang dùng: '+(status.style==='ivory'?'Sáng · vàng đỏ':'Ngọc lục bảo'):'Chọn mẫu rồi bấm Áp dụng.'}</small></div>
    </div>
    <div class="dynamic-icon-styles" role="group" aria-label="Chọn mẫu biểu tượng ứng dụng">
      <button type="button" data-action="lunar-icon-style" data-style="jade" class="${lunarIconStyle==='jade'?'active':''}">Ngọc lục bảo</button>
      <button type="button" data-action="lunar-icon-style" data-style="ivory" class="${lunarIconStyle==='ivory'?'active':''}">Sáng · vàng đỏ</button>
    </div>
    <button type="button" class="button full" data-action="apply-lunar-launcher-icon">${ic('check')} Áp dụng icon ứng dụng</button>
    <p class="dynamic-icon-note">Không tạo biểu tượng phụ. Android chỉ cho chuyển giữa các icon đã đóng gói sẵn; không thể vẽ lại số ngày/tháng âm tùy ý trên icon gốc hằng ngày. HyperOS có thể lưu icon cũ hoặc thay vị trí icon màn hình chính khi đổi mẫu. Để xem ngày âm thay đổi hằng ngày trực tiếp ngoài màn hình, dùng widget.</p>
  </section>`;
}
'''
s=s[:start]+new+s[end:]
start=s.index("  if(a==='lunar-icon-style'){")
end=s.index("  if(a==='pin-widget')",start)
replacement='''  if(a==='lunar-icon-style'){
    lunarIconStyle=el.dataset.style==='ivory'?'ivory':'jade';
    if(!native)localStorage.setItem('lunar-icon-style',lunarIconStyle);
    render();return;
  }
  if(a==='apply-lunar-launcher-icon'){
    if(native&&typeof AndroidApp.applyLunarLauncherIcon==='function'){
      const message=AndroidApp.applyLunarLauncherIcon(lunarIconStyle);
      toast(message||'Đã gửi yêu cầu đổi biểu tượng ứng dụng.');
      render();
    }else toast('Chỉ áp dụng icon ứng dụng khi cài APK trên Android.');
    return;
  }
'''
s=s[:start]+replacement+s[end:]
js.write_text(s)

css=base/'assets/dynamic-icon-v073.css'
s=css.read_text()
s+='''\n/* v0.7.4 real Android launcher icon: preview uses EXACT packaged bitmap. */
.launcher-icon-preview{width:164px;height:164px;flex:none;object-fit:contain;border-radius:36px;box-shadow:0 8px 22px #0004}
@media(max-width:355px){.launcher-icon-preview{width:140px;height:140px;border-radius:29px}}
'''
css.write_text(s)

main=base/'java/com/hyperlicham/app/MainActivity.java'
s=main.read_text()
s=s.replace('''            try {LunarDynamicIcon.refreshIfNeeded(app);LunarDynamicIcon.scheduleNext(app);}''',
'''            try {LauncherAppIcon.refreshIfNeeded(app);LunarDynamicIcon.refreshIfNeeded(app);LunarDynamicIcon.scheduleNext(app);}''')
s=s.replace('''        new Thread(()->{LunarDynamicIcon.refreshIfNeeded(getApplicationContext());
            LunarDynamicIcon.scheduleNext(getApplicationContext());},"hyper-icon-resume").start();''',
'''        new Thread(()->{LauncherAppIcon.refreshIfNeeded(getApplicationContext());
            LunarDynamicIcon.refreshIfNeeded(getApplicationContext());
            LunarDynamicIcon.scheduleNext(getApplicationContext());},"hyper-icon-resume").start();''')
anchor='''        @JavascriptInterface public String lunarIconStyle(){return LunarDynamicIcon.style(MainActivity.this);}'''
assert anchor in s
s=s.replace(anchor,'''        @JavascriptInterface public String launcherIconStatus(){return LauncherAppIcon.status(MainActivity.this);}
        @JavascriptInterface public String applyLunarLauncherIcon(String style){
            return LauncherAppIcon.apply(getApplicationContext(),style);
        }
'''+anchor)
main.write_text(s)

boot=base/'java/com/hyperlicham/app/BootReceiver.java'
s=boot.read_text().replace('''try{LunarDynamicIcon.refreshIfNeeded(ctx.getApplicationContext());''','''try{LauncherAppIcon.refreshIfNeeded(ctx.getApplicationContext());
                        LunarDynamicIcon.refreshIfNeeded(ctx.getApplicationContext());''')
s=s.replace('''                LunarDynamicIcon.refreshIfNeeded(ctx.getApplicationContext());''', '''                LauncherAppIcon.refreshIfNeeded(ctx.getApplicationContext());
                LunarDynamicIcon.refreshIfNeeded(ctx.getApplicationContext());''')
boot.write_text(s)
refresh=base/'java/com/hyperlicham/app/LunarIconRefreshReceiver.java'
s=refresh.read_text().replace('''                LunarDynamicIcon.refreshIfNeeded(context.getApplicationContext());''', '''                LauncherAppIcon.refreshIfNeeded(context.getApplicationContext());
                LunarDynamicIcon.refreshIfNeeded(context.getApplicationContext());''')
refresh.write_text(s)

native=base/'java/com/hyperlicham/app/LunarDynamicIcon.java'
s=native.read_text().replace('''            if(sm==null || (!hasId(sm.getPinnedShortcuts())&&!hasId(sm.getDynamicShortcuts())))return;''','''            if(sm==null)return; // The inexact alarm also refreshes the real app icon at lunar New Year.''')
native.write_text(s)
print('Patched main Java/JS/receiver/CSS')
