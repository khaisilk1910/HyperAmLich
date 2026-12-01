'use strict';
/* Hyper Lịch Âm UI: all calendar, conversions and auspicious calculations are supplied by Rust JNI.
   The browser-only preview below is deliberately labeled as an illustrative demo. */
const native = typeof window.AndroidApp !== 'undefined';
const $ = sel => document.querySelector(sel);
const pad = x => String(x).padStart(2,'0');
const iso = x => `${x.year}-${pad(x.month)}-${pad(x.day)}`;
const h = x => String(x??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const ic = (n,extra='') => `<svg class="ico ${extra}" aria-hidden="true"><use href="#i-${n}"></use></svg>`;
const parse = (s,otherwise={}) => {try{return JSON.parse(s)}catch{return otherwise}};
const weekdayShort = ['CN','T2','T3','T4','T5','T6','T7'];
// Vietnamese zodiac: Mão is CAT (mèo), Sửu is water buffalo, not rabbit/ox.
// Date -> mascot uses Rust's dayCanChi; never infer it from lunar day number.
const VIET_ZODIAC=[
  ['Tý','Chuột','ty'],['Sửu','Trâu','suu'],['Dần','Hổ','dan'],['Mão','Mèo','mao'],
  ['Thìn','Rồng','thin'],['Tỵ','Rắn','tysnake'],['Ngọ','Ngựa','ngo'],['Mùi','Dê','mui'],
  ['Thân','Khỉ','than'],['Dậu','Gà','dau'],['Tuất','Chó','tuat'],['Hợi','Lợn','hoi']
];
function mascotForDay(info){
  const text=String(info?.dayCanChi||'').trim().normalize('NFC');
  const chi=text.split(/\s+/).at(-1);
  return VIET_ZODIAC.find(row=>row[0]===chi)||null;
}
function mascotImg(info,extra=''){
  const z=mascotForDay(info);return z?`<img class="mascot-img ${extra}" src="zodiac/${z[2]}.webp" alt="Linh vật ${h(z[1])} của ngày ${h(z[0])}" loading="lazy">`:'';
}
function mascotStrip(info){
  const z=mascotForDay(info);if(!z)return '';
  return `<div class="zodiac-day-strip" aria-label="Linh vật ngày ${h(z[0])}: ${h(z[1])}">
    <span class="zodiac-day-art">${mascotImg(info)}</span>
    <span class="zodiac-day-info"><small>LINH VẬT NGÀY ${h(z[0].toUpperCase())}</small>
      <strong>${h(z[1])} · Ngày ${h(info.dayCanChi)}</strong>
      <span>12 con giáp Việt Nam · Địa Chi ngày từ lịch Rust</span></span>
    <span class="zodiac-sparkle" aria-hidden="true">✦</span></div>`;
}

const CACHE = new Map();
const tabNames = [
  {id:'calendar',title:'Lịch',icon:'calendar'}, {id:'events',title:'Sự kiện',icon:'bell'},
  {id:'convert',title:'Đổi ngày',icon:'refresh'}, {id:'good',title:'Tốt xấu',icon:'sparkles'},
  {id:'widget',title:'Tiện ích',icon:'widget'}
];
const cities=['Hà Nội','TP. Hồ Chí Minh','Đà Nẵng','Huế','Cần Thơ','Trà Vinh','Nha Trang'];
const widgetTypes=[
  ['hero','Ngày âm tinh hoa','Số ngày âm lớn, dương lịch và Can Chi','moon'],
  ['month','Lịch tháng','42 ô lịch · điều hướng tháng/năm','calendar'],
  ['agenda','Ngày âm & sự kiện','Ngày âm lớn và danh sách sự kiện','bell'],
  ['lunar','Âm lịch lớn','Ngày âm và Can Chi nổi bật','moon'],
  ['minimal','Chữ tinh giản','Ngày âm cỡ lớn, bố cục thoáng','moon'],
  ['weather','Thời tiết & âm lịch','Thời tiết đầy đủ và số âm lịch nổi bật','cloud'],
  ['classic','Cổ điển','Lịch truyền thống nền ngọc lục bảo, viền vàng','gift'],
  ['neon','Dạ quang âm lịch','Vòng trăng xanh ngọc, số âm lịch ánh vàng','sparkles'],
  ['week','Lịch tuần','7 ngày · lịch âm · đánh dấu','calendar'],
  ['month_pro','Vạn niên chi tiết','Số âm lịch và thông tin ngày đầy đủ','widget']
];
const widgetNames=Object.fromEntries(widgetTypes.map(t=>[t[0],t[1]]));
const purposes={c:'Cưới hỏi',k:'Khai trương',d:'Động thổ',x:'Xuất hành',n:'Nhập trạch'};
function todayVN(){
  const parts=new Intl.DateTimeFormat('en-US',{timeZone:'Asia/Ho_Chi_Minh',year:'numeric',month:'numeric',day:'numeric'}).formatToParts(new Date());
  const get=x=>Number(parts.find(p=>p.type===x)?.value||1);
  return {year:get('year'),month:get('month'),day:get('day')};
}
const TODAY=todayVN();
let lunarIconStyle = native && typeof AndroidApp.lunarIconStyle === 'function' ? AndroidApp.lunarIconStyle() : (localStorage.getItem('lunar-icon-style')||'jade');
const defaults={m1:true,ram:true,lead:1,reminderTime1:'08:00',reminderTime2:'19:00',reminderTime2Enabled:true,theme:'dark',appMaterial:'jade',widgetTheme:'jade',widgetStyle:'hero',widgetColor:'#126F60',widgetOpacity:94,widgetTransparent:false,widgetText:'auto',city:'Hà Nội'};
let stored = native ? parse(AndroidApp.loadState(),{}) : parse(localStorage.getItem('hyper-preview')||'{}',{});
let cfg = {...defaults,...(stored.cfg||{})};
let events=Array.isArray(stored.events)?stored.events.map(regularizeEvent).filter(Boolean).slice(0,1000):[];
const st={tab:'calendar',year:TODAY.year,month:TODAY.month,selected:{...TODAY},chosen:{...TODAY},from:iso(TODAY),goodStart:iso(TODAY),purpose:'c',filter:false,converted:null,permissions:{},weather:{},widgetPreviewYear:TODAY.year,widgetPreviewMonth:TODAY.month,toolView:'',utilityGroup:'lookup',widgetGroup:'samples',convertMode:'solar',eventSettingsOpen:false,toolDate:iso(TODAY),toolWeek:iso(TODAY),birthDate:'1990-07-01'};
function regularizeEvent(e){
  if(!e||typeof e!=='object')return null;
  const title=String(e.title||e.t||'').trim().slice(0,180);
  const calendar=e.calendar==='lunar'||e.k==='l'?'lunar':'solar';
  const day=Number(e.day??e.d),month=Number(e.month??e.m),year=Number(e.year??e.y??TODAY.year);
  if(!title||!Number.isInteger(day)||day<1||day>31||!Number.isInteger(month)||month<1||month>12)return null;
  if(calendar==='lunar'&&day>30)return null;
  const rawLeads=Array.isArray(e.leads)?e.leads:[e.lead??0];
  const leads=[...new Set(rawLeads.map(Number).filter(n=>Number.isInteger(n)&&n>=0&&n<=30))].sort((a,b)=>a-b).slice(0,12);
  if(!leads.length)return null;
  return {id:/^[a-zA-Z0-9_-]{1,70}$/.test(String(e.id))?String(e.id):'e'+Math.random().toString(36).slice(2),
    title,calendar,day,month,year,repeat:calendar==='lunar'?true:Boolean(e.repeat??e.r),
    leap:['normal','leap','both'].includes(e.leap)?e.leap:'normal',lead:leads[0],leads};
}
function persist(){
  const val=JSON.stringify({version:2,events,cfg});
  if(native){const res=AndroidApp.saveState(val);if(res!=='ok'){toast(res);return false}}
  else localStorage.setItem('hyper-preview',val);
  return true;
}
function dateAdd(src,amount){
  const date=new Date(Date.UTC(src.year,src.month-1,src.day+amount,12));
  return {day:date.getUTCDate(),month:date.getUTCMonth()+1,year:date.getUTCFullYear()};
}
function dateFromIso(value){if(!/^\d{4}-\d\d-\d\d$/.test(String(value)))return null;
  const y=+value.slice(0,4),m=+value.slice(5,7),d=+value.slice(8,10);
  const dt=new Date(Date.UTC(y,m-1,d,12));
  return dt.getUTCFullYear()===y&&dt.getUTCMonth()+1===m&&dt.getUTCDate()===d?{year:y,month:m,day:d}:null;
}
function same(a,b){return a.year===b.year&&a.month===b.month&&a.day===b.day}
function demoDay(y,m,d){
  const dt=new Date(Date.UTC(y,m-1,d,12));if(dt.getUTCDate()!==d||dt.getUTCMonth()!==m-1)return null;
  let ld=d,lm=m,ly=y,leap=false;
  try{
    const arr=new Intl.DateTimeFormat('en-US-u-ca-chinese',{timeZone:'Asia/Ho_Chi_Minh',day:'numeric',month:'long',year:'numeric'}).formatToParts(dt);
    ld=Number(arr.find(x=>x.type==='day')?.value)||d;
    const mn=arr.find(x=>x.type==='month')?.value||String(m);
    lm=parseInt(mn,10)||m;leap=/bis/i.test(mn);
    ly=Number(arr.find(x=>x.type==='relatedYear')?.value)||y;
  }catch{}
  const names=['Giáp','Ất','Bính','Đinh','Mậu','Kỷ','Canh','Tân','Nhâm','Quý'];
  const chi=['Tý','Sửu','Dần','Mão','Thìn','Tỵ','Ngọ','Mùi','Thân','Dậu','Tuất','Hợi'];
  const wd=['Chủ nhật','Thứ hai','Thứ ba','Thứ tư','Thứ năm','Thứ sáu','Thứ bảy'][dt.getUTCDay()];
  return {solar:{day:d,month:m,year:y,weekday:wd,weekdayIndex:dt.getUTCDay()},
    lunar:{day:ld,month:lm,year:ly,leap,yearName:names[(ly+6)%10]+' '+chi[(ly+8)%12]},
    dayCanChi:'—',monthCanChi:'—',star:'—',hoangDao:false,truc:'—',score:0,label:'Tham khảo',
    suitable:'—',avoid:'—',suitableCodes:'',avoidCodes:'',tags:[],holiday:''};
}
function dayData(x){
  const key=iso(x);if(CACHE.has(key))return CACHE.get(key);
  const v=native?parse(AndroidApp.day(x.year,x.month,x.day),null):demoDay(x.year,x.month,x.day);
  if(CACHE.size>1000)CACHE.clear();CACHE.set(key,v);return v;
}
function monthData(y,m){
  const key=`month-${y}-${m}`;if(CACHE.has(key))return CACHE.get(key);
  const count=new Date(Date.UTC(y,m,0)).getUTCDate();
  const data=native?parse(AndroidApp.month(y,m),[]):Array.from({length:count},(_,i)=>demoDay(y,m,i+1));
  data.forEach(v=>{if(v?.solar)CACHE.set(iso(v.solar),v)});
  CACHE.set(key,data);return data;
}
function rangeData(start,length){
  if(native)return parse(AndroidApp.range(start.year,start.month,start.day,length),[]);
  return Array.from({length},(_,i)=>{const s=dateAdd(start,i);return dayData(s)});
}
function eventMatches(e,info){
  if(!info)return false;const s=info.solar,l=info.lunar;
  if(e.calendar==='solar')return e.day===s.day&&e.month===s.month&&(e.repeat||e.year===s.year);
  return e.day===l.day&&e.month===l.month&&(e.repeat||e.year===l.year)&&
    (e.leap==='both'||(e.leap==='leap')===l.leap);
}
function eventsOn(info){return events.filter(e=>eventMatches(e,info))}
function remindersNext(days=40){
  // One Rust recurrence engine drives preview AND Android AlarmManager scheduling.
  if(native){
    const plan=parse(AndroidApp.schedulePreview(JSON.stringify({version:2,events,cfg}),
      TODAY.year,TODAY.month,TODAY.day,Math.max(1,Math.min(100,days+1))),null);
    if(plan?.ok&&Array.isArray(plan.items))return plan.items;
  }
  const future=rangeData(TODAY,Math.min(days+30,90));let results=[];
  future.forEach((inf,idx)=>{
    if(!inf)return;const l=inf.lunar;
    const items=[];
    if(cfg.m1&&l.day===1)items.push({title:'Mùng 1 âm lịch',lead:+cfg.lead||0,icon:'moon'});
    if(cfg.ram&&l.day===15)items.push({title:'Ngày rằm',lead:+cfg.lead||0,icon:'moon'});
    for(const e of eventsOn(inf))for(const lead of e.leads||[e.lead||0])items.push({title:e.title,lead,icon:'bell'});
    items.forEach(e=>{const remaining=idx-(e.lead||0);if(remaining>=0&&remaining<=days)
      results.push({...e,remaining,actual:inf.solar,notifyDate:dateAdd(inf.solar,-e.lead)});
    });
  });
  return results.sort((a,b)=>a.remaining-b.remaining||a.title.localeCompare(b.title,'vi'));
}
let lastAppliedNativeTheme='';
function applyTheme(){
  const theme=cfg.theme==='auto'?(window.matchMedia('(prefers-color-scheme: dark)').matches?'dark':'light'):cfg.theme;
  document.documentElement.dataset.theme=theme;
  document.documentElement.dataset.material=cfg.appMaterial==='liquid'?'liquid':'jade';
  // Keep Android 17/HyperOS status-bar ink and safe-area surface in sync with
  // the in-app palette. Avoid redundant bridge calls on ordinary re-renders.
  if(native && theme!==lastAppliedNativeTheme && typeof AndroidApp.setAppTheme==='function'){
    AndroidApp.setAppTheme(theme==='light');lastAppliedNativeTheme=theme;
  }
  $('#theme-shortcut').innerHTML=ic(theme==='dark'?'sun':'moon');
}
function showTab(tab){st.tab=tab;render();$('#screen').scrollTop=0;}
function render(){
  applyTheme();
  $('#bottom-nav').innerHTML=tabNames.map(t=>`<button type="button" data-nav="${t.id}" class="${st.tab===t.id?'active':''}" aria-label="${t.title}" ${st.tab===t.id?'aria-current="page"':''}>${ic(t.icon)}<span>${t.title}</span></button>`).join('');
  const views={calendar:calendarScreen,events:eventsScreen,convert:convertScreen,good:goodScreen,widget:widgetScreen};
  $('#screen').innerHTML=`<div class="page page-${st.tab}">${views[st.tab]()}</div>`;
  if(st.tab==='widget'){syncWidgetPreviewCSS();}
  if(st.tab==='calendar')requestAnimationFrame(fitHomeMascot);
}
// Preserve the existing two-column lunar card. Float the image against the
// lower-right edge of the left lunar plate, but never on top of actual text.
function mascotInkRect(element){
  const range=document.createRange();
  range.selectNodeContents(element);
  return range.getBoundingClientRect();
}
// A small transparent pixel may enter a text bounding box without covering it.
// Check the actual mascot alpha rather than rejecting its entire transparent
// rectangular PNG; this allows a visibly larger mascot without obscuring ink.
const mascotAlphaCache=new WeakMap();
function mascotVisibleAt(img,rect,blocked){
  let mask=mascotAlphaCache.get(img);
  if(!mask && img.naturalWidth && img.naturalHeight){
    try{
      const cvs=document.createElement('canvas');
      cvs.width=img.naturalWidth;cvs.height=img.naturalHeight;
      const context=cvs.getContext('2d',{willReadFrequently:true});
      context.drawImage(img,0,0);
      mask={width:cvs.width,height:cvs.height,rgba:context.getImageData(0,0,cvs.width,cvs.height).data};
      mascotAlphaCache.set(img,mask);
    }catch{mask=null;}
  }
  const overlaps=(a,b)=>a.left<b.right+3&&a.right>b.left-3&&a.top<b.bottom+3&&a.bottom>b.top-3;
  for(const b of blocked){
    if(!overlaps(rect,b))continue;
    if(!mask)return true; // Conservative fallback for unusual WebViews.
    // Include three pixels of safety around text; sample the alpha at every
    // other physical pixel, with transparent margins ignored.
    const left=Math.max(rect.left,b.left-3),right=Math.min(rect.right,b.right+3);
    const top=Math.max(rect.top,b.top-3),bottom=Math.min(rect.bottom,b.bottom+3);
    for(let sy=top;sy<bottom;sy+=2){
      const py=Math.max(0,Math.min(mask.height-1,Math.floor((sy-rect.top)*mask.height/rect.height)));
      for(let sx=left;sx<right;sx+=2){
        const px=Math.max(0,Math.min(mask.width-1,Math.floor((sx-rect.left)*mask.width/rect.width)));
        if(mask.rgba[(py*mask.width+px)*4+3]>28)return true;
      }
    }
  }
  return false;
}
// Keep the original 2-column geometry. The mascot anchors to the lower-right
// of the lunar plate and grows LEFT, never into the solar/Can Chi text.
function fitHomeMascot(){
  const card=document.querySelector('[data-jade-hero]');
  const img=card?.querySelector('.hero-corner-mascot');
  if(!card||!img)return;
  const width=card.clientWidth,height=card.clientHeight;
  if(width<130||height<135){img.style.display='none';return;}
  const blocked=[...card.querySelectorAll('.hero-date-label,.hero-date strong,.hero-date small,.hero-solar-label,.hero-solar-day,.hero-year,.hero-facts span,.hero-weekday,.hero-holiday')]
    .map(mascotInkRect).filter(box=>box.width&&box.height);
  const plate=card.querySelector('.hero-date').getBoundingClientRect();
  const cardRect=card.getBoundingClientRect();
  const plateRight=plate.right-cardRect.left;
  const target=Math.min(96,width*.255,height*.44);
  const rightAnchors=[plateRight+13,plateRight+10,plateRight+7,plateRight+4];
  const bottomOffsets=[2,4,8,12];
  let best=null;
  for(let size=target;size>=28&&!best;size-=2){
    for(const right of rightAnchors){
      for(const bottom of bottomOffsets){
        img.style.width=size+'px';img.style.height='auto';
        img.style.left=(right-size)+'px';img.style.bottom=bottom+'px';
        img.style.display='block';
        const rect=img.getBoundingClientRect();
        if(rect.left<cardRect.left+4||rect.right>cardRect.right-4||rect.top<cardRect.top+4||rect.bottom>cardRect.bottom-4)continue;
        if(!mascotVisibleAt(img,rect,blocked)){
          best={size,right,bottom};break;
        }
      }
      if(best)break;
    }
  }
  if(best){
    img.style.width=best.size+'px';
    img.style.left=(best.right-best.size)+'px';
    img.style.bottom=best.bottom+'px';
    img.style.display='block';
  }else img.style.display='none';
  if(!img.complete)img.addEventListener('load',fitHomeMascot,{once:true});
}
window.addEventListener('resize',()=>requestAnimationFrame(fitHomeMascot));
function bannerUpcoming(){
  const next=remindersNext(4).slice(0,2);
  if(!next.length)return '';
  return next.map(r=>`<div class="remind-banner">${ic(r.icon)}<div class="grow"><b>${r.remaining===0?'Hôm nay':'Sắp đến'}</b> · <span>${h(r.title)}</span></div><span class="micro">${r.remaining===0?'Ngay hôm nay':`Còn ${r.remaining} ngày`}</span></div>`).join('');
}
function homeWeatherCard(){
  const w=st.weather||{};
  const fresh=w.city===cfg.city&&Number.isFinite(w.temperature)&&Number(w.updated)>0&&Date.now()-w.updated<6*3600_000;
  const number=(v,unit='',nonNegative=false)=>Number.isFinite(v)&&(nonNegative||v>=0)?`${Math.round(v)}${unit}`:'--';
  const temperature=fresh?number(w.temperature,'°C',true):'--°C';
  const sky=fresh?weatherDesc(w.code):'Chưa cập nhật thời tiết';
  return `<section class="card jade-weather" aria-label="Thời tiết tại ${h(cfg.city)}">
    <div class="jade-weather-main">${ic(fresh?weatherIconName(w.code,w.isDay):'cloud-sun','jade-weather-icon')}
      <div class="jade-weather-value"><strong>${h(temperature)}</strong><span>${h(cfg.city)}</span>
        <small>${h(sky)}</small></div></div>
    <div class="jade-weather-stats"><div><span>${ic('sun')} Cao / thấp</span><b>${fresh?number(w.max,'°',true):'--'} / ${fresh?number(w.min,'°',true):'--'}</b></div>
      <div><span>${ic('cloud')} Độ ẩm</span><b>${fresh?number(w.humidity,'%'):'--'}</b></div>
      <div><span>${ic('map')} Gió</span><b>${fresh?number(w.wind,' km/h'):'--'}</b></div></div>
    <button class="jade-weather-refresh" type="button" data-action="refresh-weather" aria-label="Cập nhật thời tiết">${ic('refresh')}</button>
  </section>`;
}
function calendarScreen(){
  const today=dayData(TODAY);if(!today)return '<div class="notice warn">Ngày nằm ngoài phạm vi hỗ trợ 1900–2100.</div>';
  const data=monthData(st.year,st.month);
  const first=(new Date(Date.UTC(st.year,st.month-1,1)).getUTCDay()+6)%7;
  const cells=Array.from({length:first},()=>'<div class="cal-day empty"></div>').join('') + data.map(info=>{
    const s=info.solar,l=info.lunar;const selected=same(s,st.selected);const current=same(s,TODAY);
    const marks=[
      l.day===1?'<span class="moon-marker new" aria-label="Mùng 1">🌙</span>':'',
      l.day===15?'<span class="moon-marker full" aria-label="Ngày rằm">🌕</span>':'',
      eventsOn(info).length||info.holiday?'<i class="mark red" aria-label="Có sự kiện"></i>':''
    ].join('');
    return `<button type="button" data-action="pick-day" data-date="${iso(s)}" class="cal-day ${selected&&!current?'picked':''} ${current?'today':''} ${s.weekdayIndex===0?'sunday':s.weekdayIndex===6?'saturday':''}" ${current?'aria-current="date"':''} aria-label="${s.day} tháng ${s.month}, âm lịch ${l.day}/${l.month}">
      <span class="solar">${s.day}</span><span class="lunar">${l.day===1?`${l.day}/${l.month}`:l.day}${l.leap?'n':''}</span><span class="marks">${marks}</span></button>`;
  }).join('');
  const l=today.lunar;
  return `<div class="jade-home-title"><span>${ic('sparkles')} TINH HOA NGÀY ÂM</span>
    <button type="button" data-action="today" class="jade-today-action">${ic('calendar')} Hôm nay</button></div>
    <section class="hero hero-v2" data-jade-hero="1" aria-label="Thông tin lịch âm dương hôm nay">
      <div class="hero-date"><div class="hero-date-label">ÂM LỊCH</div><strong>${l.day}</strong>
        <small>THÁNG ${l.month}${l.leap?' NHUẬN':''}</small></div>
      <div class="hero-info"><div class="hero-solar-label"><span class="hero-head-label">DƯƠNG LỊCH</span></div>
        <div class="hero-solar-day">${pad(TODAY.day)}/${pad(TODAY.month)}/${TODAY.year}</div>
        <div class="hero-weekday">${h(today.solar.weekday)}</div>
        <div class="hero-rule"></div><div class="hero-year">Năm ${h(l.yearName)}</div>
        <div class="hero-facts"><span>${ic('star','s')} Ngày ${h(today.dayCanChi)}</span>
          <span>${ic('moon','s')} Tháng ${h(today.monthCanChi)}</span>
          <span>${ic('sparkles','s')} Trực ${h(today.truc||'—')}</span>
          ${today.star&&today.star!=='—'?`<span>${ic('star','s')} Sao ${h(today.star)}</span>`:''}</div>
        ${today.holiday?`<span class="hero-holiday">${ic('gift','s')} ${h(today.holiday)}</span>`:''}</div>
      ${mascotImg(today,'hero-corner-mascot')}
    </section>
    ${homeWeatherCard()}
    ${ReferenceFeatures.dayMini(today)}
    ${bannerUpcoming()}
    <div class="hub-quick-links" aria-label="Thao tác thường dùng">
      <button data-nav="convert" type="button">${ic('refresh')} Đổi ngày</button>
      <button data-nav="good" type="button">${ic('sparkles')} Ngày tốt</button>
      <button data-nav="events" type="button">${ic('bell')} Nhắc lịch</button>
    </div>
    <div class="month-head"><div><strong>Tháng ${pad(st.month)} · ${st.year}</strong><small>Ngày dương và ngày âm cùng một nơi</small></div>
      <div class="arrow-set"><button class="icon-button" data-action="prev-month" aria-label="Tháng trước">${ic('chevron-left')}</button>
      <button class="icon-button" data-action="today" aria-label="Về hôm nay">${ic('calendar')}</button>
      <button class="icon-button" data-action="next-month" aria-label="Tháng sau">${ic('chevron-right')}</button></div></div>
    <div class="calendar-two"><div><div class="card month-card"><div class="weekdays">${['T2','T3','T4','T5','T6','T7','CN'].map((x,i)=>`<span class="${i===5?'saturday':i===6?'sunday':''}">${x}</span>`).join('')}</div><div class="days">${cells}</div></div>
      <div class="calendar-key"><span><span class="moon-marker new" aria-hidden="true">🌙</span>Mùng 1</span><span><span class="moon-marker full" aria-hidden="true">🌕</span>Rằm 15</span><span><i class="mark red"></i>Lễ / sự kiện</span></div></div>
      ${detailCard(dayData(st.selected),true)}</div>
    ${!native?'<div class="preview-warning">Bản xem thử trên trình duyệt. Cài ứng dụng Android để dùng lõi lịch Rust chính xác theo GMT+7.</div>':''}`;
}
function detailCard(x,actions=false){
  if(!x)return '<div class="card">Ngày không hợp lệ.</div>';
  const l=x.lunar,s=x.solar,eventsToday=eventsOn(x);
  return `<div class="card detail-card luxe-detail"><div class="detail-top"><div class="detail-lunar"><strong>${l.day}</strong><span>THÁNG ${l.month}${l.leap?' N':''}</span></div>
    <div class="grow"><h3>${h(s.weekday)}, ${pad(s.day)}/${pad(s.month)}/${s.year}</h3><p>Năm ${h(l.yearName)} · ${l.leap?'Tháng nhuận':'Tháng thường'}</p></div>${mascotImg(x,'detail-mascot')}</div>
    <div class="detail-pills"><span class="pill ${x.score>=2?'':'gold'}">${ic('sparkles')} ${h(x.label)}</span>
    <span class="pill ${x.hoangDao?'':'slate'}">${ic('star')} ${x.hoangDao?'Hoàng đạo':'Hắc đạo'}</span>${x.holiday?`<span class="pill gold">${ic('gift')} ${h(x.holiday)}</span>`:''}</div>
    <div class="detail-grid"><div class="detail-field"><div class="field-label">${ic('sun','s')} Can Chi ngày</div><strong>${h(x.dayCanChi)}</strong></div>
       <div class="detail-field"><div class="field-label">${ic('moon','s')} Can Chi tháng</div><strong>${h(x.monthCanChi)}</strong></div>
       <div class="detail-field"><div class="field-label">${ic('star','s')} Sao ngày</div><strong>${h(x.star)}</strong></div>
       <div class="detail-field"><div class="field-label">${ic('calendar','s')} Thập nhị trực</div><strong>Trực ${h(x.truc)}</strong></div></div>
    ${x.tags?.length?`<div class="detail-pills">${x.tags.map(t=>`<span class="pill red">${ic('info')} ${h(t)}</span>`).join('')}</div>`:''}
    <div class="detail-note">${ic('check')}<div><b>Nên tham khảo:</b> ${h(x.suitable)}</div></div>
    <div class="detail-note">${ic('info')}<div><b>Cần cân nhắc:</b> ${h(x.avoid)}</div></div>
    ${eventsToday.map(e=>`<div class="detail-note">${ic('gift')}<div><b>${h(e.title)}</b> · Sự kiện của bạn</div></div>`).join('')}
    ${actions?`<div class="detail-action"><button class="button ghost" data-action="view-selected">${ic('calendar')} Xem ngày</button><button class="button" data-action="add-event">${ic('plus')} Thêm sự kiện</button></div>`:''}
  </div>`;
}
function formatEvent(e){
  const base=`${e.day}/${e.month}`;
  const mode=e.calendar==='lunar'?'Âm lịch':'Dương lịch';
  const repeat=e.calendar==='lunar'||e.repeat?'· Hằng năm':'· Năm '+e.year;
  const leap=e.calendar==='lunar'?(e.leap==='leap'?' · Chỉ tháng nhuận':e.leap==='both'?' · Cả hai tháng':' · Tháng thường'):'';
  return `${mode} ${base} ${repeat}${leap} · ${(e.leads||[e.lead||0]).map(n=>n?'Trước '+n+' ngày':'Đúng ngày').join(' · ')}`;
}
function eventsScreen(){
  const upcoming=remindersNext(60).slice(0,12);
  return `<div class="page-heading events-heading"><div class="heading-copy"><span class="heading-kicker">✦ NHỮNG NGÀY ĐÁNG NHỚ</span><h1 class="page-title">${ic('bell')} Sự kiện & nhắc lịch</h1><p class="page-sub">Nâng niu kỷ niệm, nhắc đúng lúc — theo cả âm và dương lịch.</p></div><img src="luxe-icons/event.webp" alt="" class="heading-art"></div>
    <button class="button full" data-action="add-event">${ic('plus')} Tạo sự kiện mới</button>
    <div class="hub-quick-links events-quick-links"><button type="button" data-action="open-countdown">${ic('clock')} Đếm ngược sự kiện</button></div>
    <div class="section-head"><h2>${ic('heart')} Sự kiện của bạn</h2><span class="pill">${events.length} sự kiện</span></div>
    <div class="card event-ledger">${events.length?events.slice().sort((a,b)=>a.month-b.month||a.day-b.day).map(e=>`<div class="event-row">
        <div class="icon-circle ${e.calendar==='lunar'?'gold':''}">${ic(e.calendar==='lunar'?'moon':'calendar')}</div><div class="grow"><div class="event-name">${h(e.title)}</div>
        <div class="event-sub">${h(formatEvent(e))}</div></div>
        <button class="remove" data-action="delete-event" data-id="${h(e.id)}" aria-label="Xóa ${h(e.title)}">${ic('trash')}</button>
      </div>`).join(''):`<div class="empty-state"><div class="icon-circle">${ic('calendar')}</div><b>Chưa có sự kiện</b><p>Thêm ngày giỗ, sinh nhật hoặc công việc cần ghi nhớ.</p></div>`}</div>
    <div class="section-head"><h2>${ic('clock')} Sắp đến trong 60 ngày</h2></div>
    <div class="card upcoming-ledger">${upcoming.length?upcoming.map(r=>`<div class="event-row"><div class="icon-circle ${r.remaining<=2?'gold':''}">${ic(r.icon)}</div><div class="grow"><div class="event-name">${h(r.title)}</div>
      <div class="event-sub">${pad(r.actual.day)}/${pad(r.actual.month)}/${r.actual.year}${r.lead?' · Nhắc trước '+r.lead+' ngày':''}</div></div>
      <span class="pill ${r.remaining<=2?'gold':'slate'}">${r.remaining?'Còn '+r.remaining+' ngày':'Hôm nay'}</span></div>`).join(''):'<p class="muted" style="font-size:12px">Chưa có ngày nhắc trong 60 ngày tới.</p>'}</div>
    <details class="hub-disclosure" id="event-reminders-options" ${st.eventSettingsOpen?'open':''}><summary>${ic('settings')} Nhắc lịch, giờ báo & quyền thiết bị ${ic('chevron-right')}</summary>
      <div class="hub-disclosure-inner">
    <div class="section-head"><h2>${ic('moon')} Nhắc mùng 1 & rằm</h2></div>
    <div class="card flat lunar-reminders"><div class="switch-row"><div><b>${ic('moon')} Mùng 1 âm lịch</b><small>Nhắc ngày đầu tiên của tháng âm.</small></div><label class="switch"><input type="checkbox" data-cfg="m1" ${cfg.m1?'checked':''}><span></span></label></div>
      <div class="switch-row"><div><b>${ic('star')} Ngày rằm (15 âm)</b><small>Nhắc mỗi ngày 15 âm lịch, kể cả tháng nhuận.</small></div><label class="switch"><input type="checkbox" data-cfg="ram" ${cfg.ram?'checked':''}><span></span></label></div>
      <label class="field"><span>${ic('clock','s')} Thời gian báo trước</span><select data-cfg="lead">${[0,1,2,3,7].map(i=>`<option value="${i}" ${+cfg.lead===i?'selected':''}>${i?'Trước '+i+' ngày':'Đúng ngày'}</option>`).join('')}</select></label></div>
    <div class="section-head"><h2>${ic('clock')} Giờ thông báo trong ngày</h2></div>
    <div class="card notification-settings">
      <p class="micro">Mỗi mốc nhắc sẽ gửi thông báo vào các khung giờ bạn chọn, theo giờ Việt Nam.</p>
      <div class="field-grid two"><label class="field"><span>🔔 Giờ 1</span><input type="time" data-cfg="reminderTime1" value="${h(cfg.reminderTime1)}" required></label>
      <label class="field"><span>🌙 Giờ 2</span><input type="time" data-cfg="reminderTime2" value="${h(cfg.reminderTime2)}" ${cfg.reminderTime2Enabled?'':'disabled'}></label></div>
      <div class="switch-row"><div><b>${ic('bell')} Bật khung giờ thứ hai</b><small>Hai giờ trùng nhau sẽ chỉ nhắc một lần.</small></div>
        <label class="switch"><input type="checkbox" data-cfg="reminderTime2Enabled" ${cfg.reminderTime2Enabled?'checked':''}><span></span></label></div>
      <p class="tiny-line">Ví dụ: nhắc trước 7, 3 và 0 ngày sẽ có thông báo tại cả hai giờ đã chọn.</p>
    </div>
    <div class="card">${permissionRows()}</div>
      </div>
    </details>
    <div class="notice">${ic('info')} Android/HyperOS có thể hoãn báo thức nếu thiếu quyền chính xác, chặn thông báo hoặc hạn chế pin. Hãy cấp quyền và cho phép tự khởi động khi cần.</div>`;
}
function permissionRows(){
  return `<div class="settings-row"><div class="icon-circle">${ic('bell')}</div><div class="grow"><b>Quyền thông báo</b><small>${st.permissions.notifications?'Đã được cho phép':'Chưa được cho phép trên thiết bị'}</small></div>
    <button class="button tiny ${st.permissions.notifications?'ghost':''}" data-action="notify-permission">${st.permissions.notifications?'Cài đặt':'Cho phép'}</button></div>
    <div class="settings-row"><div class="icon-circle gold">${ic('clock')}</div><div class="grow"><b>Báo đúng giờ</b><small>${st.permissions.exact?'Có quyền đặt báo thức chính xác':'Đang dùng báo thức linh hoạt'}</small></div>
    <button class="button tiny ghost" data-action="exact-permission">${st.permissions.exact?'Đã bật':'Thiết lập'}</button></div>`;
}
function convertScreen(){
  const s=st.chosen,info=dayData(s);
  return `<div class="page-heading convert-heading"><div class="heading-copy"><span class="heading-kicker">✦ HAI DÒNG THỜI GIAN</span><h1 class="page-title">${ic('refresh')} Đổi âm – dương lịch</h1><p class="page-sub">Kết nối ngày dương và ngày âm với phép đổi lịch Việt chính xác.</p></div><img src="luxe-icons/month.webp" alt="" class="heading-art"></div>
    <div class="hub-convert-modes" role="group" aria-label="Chiều đổi lịch">
      <button type="button" class="${st.convertMode==='solar'?'active':''}" data-action="convert-mode" data-mode="solar" aria-pressed="${st.convertMode==='solar'}">${ic('sun')} Dương → âm</button>
      <button type="button" class="${st.convertMode==='lunar'?'active':''}" data-action="convert-mode" data-mode="lunar" aria-pressed="${st.convertMode==='lunar'}">${ic('moon')} Âm → dương</button>
    </div>
    ${st.convertMode==='solar'?`    <div class="section-head"><h2>${ic('sun')} Ngày dương → ngày âm</h2></div>
    <div class="card conversion-form solar-form"><label class="field"><span>${ic('calendar','s')} Chọn ngày dương lịch</span>
      <input id="solar-input" type="date" min="1900-01-01" max="2100-12-31" value="${iso(s)}"></label>
      <button class="button full" data-action="solar-convert">${ic('refresh')} Tra cứu ngày âm</button></div>
    ${detailCard(info)}`:`    <div class="section-head"><h2>${ic('moon')} Ngày âm → ngày dương</h2></div>
    <div class="card conversion-form lunar-form"><div class="field-grid"><label class="field"><span>Ngày âm</span><input id="lunar-day" type="number" min="1" max="30" value="${st.lDay||info?.lunar.day||1}"></label>
    <label class="field"><span>Tháng âm</span><input id="lunar-month" type="number" min="1" max="12" value="${st.lMonth||info?.lunar.month||1}"></label>
    <label class="field"><span>Năm âm</span><input id="lunar-year" type="number" min="1900" max="2100" value="${st.lYear||info?.lunar.year||TODAY.year}"></label></div>
    <label class="field"><span>${ic('moon','s')} Loại tháng âm</span><select id="lunar-leap"><option value="0">Tháng thường</option><option value="1">Tháng nhuận</option><option value="2">Tìm cả hai</option></select></label>
    <button class="button full" data-action="lunar-convert">${ic('arrow-right')} Đổi sang ngày dương</button></div>
    ${st.converted?`<div class="card conversion-result"><h3 class="conversion-result-title">${ic('check')} Kết quả chuyển đổi</h3>
      ${st.converted.dates?.length?st.converted.dates.map(d=>`<div class="result-row"><div class="result-date"><strong>${d.day}</strong><span>${pad(d.month)}/${d.year}</span></div>
      <div class="grow"><b>${pad(d.day)}/${pad(d.month)}/${d.year}</b><div class="micro">${d.leap?'Tháng âm nhuận':'Tháng âm thường'}</div></div>
      <button class="button tiny ghost" data-action="open-result" data-date="${iso(d)}">${ic('arrow-right')} Xem</button></div>`).join(''):'<div class="notice warn">Không tồn tại ngày âm tương ứng. Hãy kiểm tra ngày 30 ở tháng thiếu hoặc loại tháng nhuận.</div>'}</div>`:''}`}
    <div class="notice">${ic('info')} Ngày âm theo lịch Việt Nam, múi giờ UTC+7. Những năm ngoài 1900–2100 không được hỗ trợ trong phiên bản này.</div>`;
}
function goodScreen(){
  const start=dateFromIso(st.goodStart)||TODAY;
  const rows=rangeData(start,45).filter(Boolean);
  const filtered=st.filter?rows.filter(x=>x.score>=2&&!(x.avoidCodes||'').includes(st.purpose)&&(x.suitableCodes||'').includes(st.purpose)):rows;
  return `<div class="page-heading good-heading"><div class="heading-copy"><span class="heading-kicker">✦ TRI THỨC DÂN GIAN</span><h1 class="page-title">${ic('sparkles')} Xem ngày tốt xấu</h1><p class="page-sub">Xem Can Chi, Hoàng đạo và Thập nhị trực để tham khảo kế hoạch.</p></div><img src="luxe-icons/auspicious-star.webp" alt="" class="heading-art"></div>
    <div class="section-head"><h2>${ic('heart')} Chọn việc dự định</h2></div>
    <div class="choices purpose-choices">${Object.entries(purposes).map(([k,v])=>`<button class="choice ${st.purpose===k?'active':''}" data-action="purpose" data-purpose="${k}">${ic(k==='c'?'heart':k==='x'?'map':k==='d'?'settings':'star')} ${v}</button>`).join('')}</div>
    <div class="card flat good-filters"><label class="field"><span>${ic('calendar','s')} Xem từ ngày</span><input type="date" id="good-date" min="1900-01-01" max="2100-11-16" value="${st.goodStart}"></label>
      <div class="switch-row"><div><b>${ic('check')} Chỉ hiển thị ngày hợp</b><small>Lọc theo ${h(purposes[st.purpose])} và điểm tham khảo.</small></div>
      <label class="switch"><input type="checkbox" data-action="good-filter" ${st.filter?'checked':''}><span></span></label></div></div>
    <div class="section-head"><h2>${ic('list')} Trong 45 ngày tiếp theo</h2><span class="pill">${filtered.length} ngày</span></div>
    <div class="card good-results">${filtered.length?filtered.map(x=>`<div class="result-row">
      <div class="result-date"><strong>${pad(x.solar.day)}</strong><span>${pad(x.solar.month)}/${x.solar.year}</span></div>
      <div class="grow"><b>${h(x.solar.weekday)} · ${h(x.dayCanChi)}</b>
      <div class="micro">Âm lịch ${x.lunar.day}/${x.lunar.month}${x.lunar.leap?' nhuận':''} · Trực ${h(x.truc)}</div></div>
      <span class="pill ${x.score>=2?'':'gold'}">${h(x.label)}</span>
      <button class="icon-button" data-action="open-result" data-date="${iso(x.solar)}" aria-label="Xem ngày ${iso(x.solar)}">${ic('chevron-right')}</button>
      </div>`).join(''):'<div class="empty-state"><div class="icon-circle">'+ic('sparkles')+'</div><b>Không tìm thấy ngày hợp</b><p>Hãy bỏ bộ lọc hoặc đổi ngày bắt đầu.</p></div>'}</div>
    <div class="notice warn">${ic('info')} Đánh giá ngày tốt/xấu dựa trên quan niệm dân gian, không phải dự báo khoa học. Cách tính 12 trực theo tháng âm chỉ mang tính tham khảo; lịch tiết khí chuyên sâu có thể khác.</div>`;
}
function weatherIconName(code,isDay=1){
  code=Number(code);if(code===0)return isDay===0?'moon':'sun';if(code===1||code===2)return isDay===0?'cloud':'cloud-sun';
  if(code===45||code===48)return 'fog';if(code>=95&&code<=99)return 'cloud-lightning';
  if(code>=71&&code<=77||code>=85&&code<=86)return 'snow';
  if(code>=51&&code<=67||code>=80&&code<=82)return 'cloud-rain';return 'cloud';
}
// CSSOM properties are allowed by the strict local CSP; inline style= attributes are not.
function syncWidgetPreviewCSS(){
  const stage=$('.widget-stage');
  if(stage?.style){stage.style.setProperty('--wp-bg',stage.getAttribute('data-bg')||'rgba(18,111,96,.94)');
    stage.style.setProperty('--wp-accent',stage.getAttribute('data-accent')||'#126F60');
    // HTML style= is blocked by the local WebView CSP. Apply generated colours
    // through the CSSOM, not through an ignored inline attribute.
    stage.style.setProperty('--wp-top',stage.getAttribute('data-top')||'rgba(9,80,69,.94)');
    stage.style.setProperty('--wp-bottom',stage.getAttribute('data-bottom')||'rgba(4,41,43,.94)');
    stage.classList.toggle('outline-text',cfg.widgetTransparent||Number(cfg.widgetOpacity)<85); }
  document.querySelectorAll?.('[data-widget-color]').forEach(el=>{
    if(el?.style)el.style.backgroundColor=el.dataset.widgetColor;
  });
}
function widgetPreview(){
  const info=dayData(TODAY),weather=st.weather||{},type=cfg.widgetStyle||'hero';
  const valid=/^#[0-9a-fA-F]{6}$/.test(cfg.widgetColor||'')?cfg.widgetColor:'#126F60';
  const rgb=[1,3,5].map(i=>parseInt(valid.slice(i,i+2),16));
  const opacity=cfg.widgetTransparent?0:Math.max(0,Math.min(100,+cfg.widgetOpacity||0))/100;
  const bg=`rgba(${rgb.join(',')},${opacity})`;
  // Match the Android Canvas top/bottom gemstone shading and compare text
  // against both light and dark wallpaper composites for translucent widgets.
  const top=rgb.map((v,i)=>v*.62+[0,18,25][i]*.38);
  const bottom=rgb.map((v,i)=>v*.32+[0,13,20][i]*.68);
  const gamma=x=>{const v=x/255;return v<=.04045?v/12.92:((v+.055)/1.055)**2.4};
  const Y=a=>.2126*gamma(a[0])+.7152*gamma(a[1])+.0722*gamma(a[2]);
  const contrast=(a,b)=>{const u=Y(a),v=Y(b);return (Math.max(u,v)+.05)/(Math.min(u,v)+.05)};
  let worstWhite=Infinity,worstDark=Infinity;
  for(const col of [top,bottom]){
    const candidates=opacity>=1?[col]:[[255,255,255],[0,0,0]].map(base=>col.map((v,i)=>v*opacity+base[i]*(1-opacity)));
    for(const sample of candidates){
      worstWhite=Math.min(worstWhite,contrast(sample,[255,255,255]));
      worstDark=Math.min(worstDark,contrast(sample,[11,35,32]));
    }
  }
  const mid=top.map((v,i)=>(v+bottom[i])/2);
  let useLight=opacity===0||worstWhite>=worstDark;
  if(cfg.widgetTheme==='liquid' && opacity>0){
    // Frosted panels are backed by a measured light/dark scrim, not the raw wallpaper.
    const lightSurface=document.documentElement.dataset.theme==='light';
    const base=lightSurface?[226,244,244]:[21,51,66];
    const effective=Math.min(.90,opacity*.87);
    const candidates=[[255,255,255],[0,0,0]].map(w=>base.map((c,i)=>c*effective+w[i]*(1-effective)));
    const lowWhite=Math.min(...candidates.map(c=>contrast(c,[255,255,255])));
    const lowDark=Math.min(...candidates.map(c=>contrast(c,[11,35,32])));
    useLight=lightSurface?false:lowWhite>=lowDark;
  }
  if(cfg.widgetTheme!=='liquid'&&opacity>=.75&&contrast(mid,[255,255,255])>=4.5)useLight=true;
  const textMode=cfg.widgetText==='light'?'light':cfg.widgetText==='dark'?'dark':useLight?'light':'dark';
  const t=weather.city===cfg.city&&weather.updated&&Date.now()-weather.updated<6*3600_000&&Number.isFinite(+weather.temperature)?`${Math.round(weather.temperature)}°`:'--°';
  const desc=weatherDesc(weather.code);
  const lunar=`${info.lunar.day}/${info.lunar.month}${info.lunar.leap?' nhuận':''} · ${info.lunar.yearName}`;
  let inner='';
  if(type==='month'){
    const y=st.widgetPreviewYear,m=st.widgetPreviewMonth,days=monthData(y,m);
    const start=(new Date(Date.UTC(y,m-1,1)).getUTCDay()+6)%7;
    const dayCells=Array.from({length:start},()=>'<span class="wp-day empty"></span>').join('')+days.map(d=>{
      const date=d.solar,l=d.lunar,marks=[l.day===1?'m1':'',l.day===15?'ram':'',eventsOn(d).length||d.holiday?'event':''].filter(Boolean);
      return `<span class="wp-day ${same(date,TODAY)?'today':''} ${date.weekdayIndex===6?'sat':date.weekdayIndex===0?'sun':''}"><b>${date.day}</b><small>${l.day===1?'1/'+l.month:l.day}</small>${marks.map(mark=>mark==='event'?'<i class="wp-mark event"></i>':`<span class="wp-moon-marker ${mark==='ram'?'full':'new'}" aria-label="${mark==='ram'?'Rằm':'Mùng 1'}">${mark==='ram'?'🌕':'🌙'}</span>`).join('')}</span>`;
    }).join('');
    inner=`<div class="wp-month-title"><div><small>${type==='month_pro'?'LỊCH VẠN NIÊN':type==='agenda'?'LỊCH & SỰ KIỆN':'LỊCH THÁNG'}</small><strong>${pad(m)} / ${y}</strong></div><div class="wp-nav"><button data-action="widget-preview-shift" data-offset="-12" aria-label="Năm trước">«</button><button data-action="widget-preview-shift" data-offset="-1" aria-label="Tháng trước">‹</button><button data-action="widget-preview-reset" aria-label="Về hôm nay">⌂</button><button data-action="widget-preview-shift" data-offset="1" aria-label="Tháng sau">›</button><button data-action="widget-preview-shift" data-offset="12" aria-label="Năm sau">»</button></div></div>
      <div class="wp-month-grid">${['T2','T3','T4','T5','T6','T7','CN'].map((x,i)=>`<b class="wp-wd ${i===5?'sat':i===6?'sun':''}">${x}</b>`).join('')}${dayCells}</div>
      <div class="wp-legend"><span>🔴 Sự kiện</span><span>🟡 Rằm 15</span><span>🌙 Mùng 1</span></div>
      ${type==='agenda'?`<div class="wp-extra">${ic('bell')} ${h(remindersNext(31)[0]?.title||'Thêm sự kiện để hiện lịch nhắc')}</div>`:''}
      ${type==='month_pro'?`<div class="wp-extra">${ic(weatherIconName(weather.code,weather.isDay))} ${h(cfg.city)} · ${h(t)} · Ngày ${h(info.dayCanChi)}</div>`:''}`;
  }else if(type==='week'){
    const base=new Date(Date.UTC(TODAY.year,TODAY.month-1,TODAY.day));base.setUTCDate(base.getUTCDate()-((base.getUTCDay()+6)%7));
    const cards=Array.from({length:7},(_,i)=>{const d=new Date(base.getTime());d.setUTCDate(d.getUTCDate()+i);const s={year:d.getUTCFullYear(),month:d.getUTCMonth()+1,day:d.getUTCDate()},x=dayData(s);
      return `<span class="wp-week-day ${i===5?'sat':i===6?'sun':''} ${same(s,TODAY)?'today':''}"><small>${['T2','T3','T4','T5','T6','T7','CN'][i]}</small><b>${s.day}</b><small>${x.lunar.day}/${x.lunar.month}</small></span>`}).join('');
    inner=`<div class="wp-ref-header"><b class="wp-kicker">TUẦN NÀY</b><span class="wp-weather-pill">${ic(weatherIconName(weather.code,weather.isDay))}<strong>${h(t)} ${h(cfg.city)}</strong></span></div><div class="wp-week">${cards}</div><div class="wp-ref-foot"><span>Hôm nay: ${h(info.solar.weekday)}, <b>${pad(TODAY.day)}/${pad(TODAY.month)}/${TODAY.year}</b></span><b class="wp-day-label">${h(info.holiday||info.label)}</b></div>`;
  }else{
    // Lunar-first designs mirror the eight native Canvas compositions.
    // The month and week branches above intentionally remain unchanged.
    const l=info.lunar,day=pad(l.day),month=`TH\u00c1NG ${l.month}${l.leap?' NHU\u1eacN':''}`;
    const year=`N\u0103m ${h(l.yearName)}`,solar=`${pad(TODAY.day)}/${pad(TODAY.month)}/${TODAY.year}`;
    const canchi=h(info.dayCanChi),mcan=h(info.monthCanChi||'--');
    const good=`${info.hoangDao?'\u2605 Ho\u00e0ng \u0111\u1ea1o':'\u25c6 H\u1eafc \u0111\u1ea1o'} \u00b7 Tr\u1ef1c ${h(info.truc||'--')}`;
    const icon=name=>`<img class="luxe-mark" src="luxe-icons/${name}.webp" alt="" loading="lazy">`;
    const lunarBig=`<span class="wp-big-lunar">${day}</span>`;
    const lunarTag=`<span class="wp-lunar-tag">${month}</span>`;
    if(type==='hero'){
      inner=`<div class="wp-folio"><div class="wp-folio-date"><small>ÂM LỊCH</small>${lunarBig}${lunarTag}</div>
      <div class="wp-folio-facts"><div class="wp-hero-weather">${ic(weatherIconName(weather.code,weather.isDay))}<strong>${h(t)}</strong><span>${h(cfg.city)}<small>${h(desc)}</small></span></div>
      <div class="wp-hero-solar"><small>DƯƠNG LỊCH</small><strong>${solar}</strong></div><b>${year}</b>
      <span>Ngày ${canchi}</span><span>Tháng ${mcan}</span><em>${h(info.label)} · Trực ${h(info.truc||'--')}</em></div></div>`;
    }else if(type==='agenda'){
      const es=remindersNext(31).slice(0,3);
      inner=`<div class="wp-luxe-head">\u2726 NG\u00c0Y \u00c2M & S\u1ef0 KI\u1ec6N ${icon('event')}</div>
      <div class="wp-agenda-hero">${lunarBig}<div>${lunarTag}<strong>${year}</strong><span>\u2600 ${solar}</span><small>Ng\u00e0y ${canchi}</small></div></div>
      <div class="wp-agenda-list"><b>\u2726 S\u1ef0 KI\u1ec6N S\u1eaeP T\u1edaI</b>${es.length?es.map(e=>`<div>\u2022 ${h(e.title)}</div>`).join(''):`<div>\u2605 ${h(info.label)}</div><div>${good}</div><div>Sao ${h(info.star||'--')}</div>`}</div>
      <div class="wp-agenda-footer">${h(info.solar.weekday)}, ${solar}</div>`;
    }else if(type==='lunar'){
      inner=`<div class="wp-orbit">${icon('new-moon')}<small>L\u1ecaCH \u00c2M VI\u1ec6T NAM</small>${lunarBig}
      <b>${month} \u00b7 ${year}</b></div><div class="wp-orbit-foot"><b>${solar} \u2022 ${canchi}</b><span>\u2726 ${h(info.label)} \u00b7 Tr\u1ef1c ${h(info.truc||'--')}</span></div>`;
    }else if(type==='minimal'){
      inner=`<div class="wp-min-head">\u00c2M L\u1ecaCH / H\u00d4M NAY ${icon('month')}</div>
      <div class="wp-min-grid">${lunarBig}<div>${lunarTag}<b>${year}</b><small>Ng\u00e0y ${canchi}</small></div></div>
      <div class="wp-min-foot"><b>${h(info.solar.weekday)}, ${solar}</b><span>${good}</span></div>`;
    }else if(type==='weather'){
      const weatherAsset=!Number.isFinite(+weather.code)?'cloud':weather.code>=95?'storm':weather.code>=51?'rain':weather.code>=1?'cloud':'sun';
      inner=`<div class="wp-luxe-head">\u2601 TH\u1edcI TI\u1ebeT / ${h(cfg.city)} ${icon(weatherAsset)}</div>
      <div class="wp-weather-layout"><div class="wp-meteo"><div>${ic(weatherIconName(weather.code,weather.isDay))}<strong>${h(t)}</strong></div>
      <b>${h(desc)}</b><small>\u1ea8m ${h(weather.humidity??'--')}% \u00b7 Gi\u00f3 ${h(weather.wind??'--')} km/h</small></div>
      <div class="wp-weather-lunar"><small>\u00c2M L\u1ecaCH</small>${lunarBig}${lunarTag}</div></div>
      <div class="wp-weather-foot">${solar} \u00b7 ${year} \u00b7 Ng\u00e0y ${canchi}</div>`;
    }else if(type==='classic'){
      inner=`<div class="wp-classic-head">LỊCH VIỆT CỔ ĐIỂN</div>
      <div class="wp-classic-split"><div><small>NG\u00c0Y \u00c2M</small>${lunarBig}${lunarTag}</div>
      <div><small>D\u01af\u01a0NG L\u1ecaCH</small><strong>${pad(TODAY.day)}/${pad(TODAY.month)}</strong><span>${TODAY.year}</span><b>${year}</b></div></div>
      <div class="wp-classic-foot">\u2605 ${canchi} \u00b7 ${h(info.label)}<small>${good}</small></div>`;
    }else if(type==='neon'){
      inner=`<div class="wp-neon-head">ÂM LỊCH / ÁNH TRĂNG ${icon('auspicious-star')}</div>
      <div class="wp-neon-main"><div class="wp-neon-orbit">${lunarBig}<small>${month}</small></div>
      <div>${year}<strong>${solar}</strong><b>\u2726 Ng\u00e0y ${canchi}</b><em>${h(info.label)}</em></div></div>
      <div class="wp-neon-foot">CAN CHI TH\u00c1NG ${mcan} \u00b7 ${good}</div>`;
    }else if(type==='month_pro'){
      inner=`<div class="wp-luxe-head">\u2726 V\u1ea0N NI\u00caN / NG\u00c0Y \u00c2M ${icon('compass')}</div>
      <div class="wp-pro-hero"><div class="wp-pro-date"><small>\u00c2M L\u1ecaCH</small>${lunarBig}${lunarTag}</div>
      <div><small>\u2600 D\u01af\u01a0NG L\u1ecaCH</small><strong>${solar}</strong><b>${year}</b><span>Ng\u00e0y ${canchi}</span><span>Th\u00e1ng ${mcan}</span></div></div>
      <div class="wp-pro-facts"><b>${good}</b><span>\u2726 Sao ${h(info.star||'--')}</span><span>${h(info.holiday||'\u00c2m l\u1ecbch Vi\u1ec7t Nam')}</span></div>
      <div class="wp-pro-foot">${h(info.solar.weekday)}, ${solar}</div>`;
    }
  }
  // Use the same opacity on BOTH gradient stops as the native Canvas.
  const face=arr=>`rgba(${arr.map(v=>Math.round(v)).join(',')},${opacity})`;
  return `<div class="widget-stage ${h(type)} ${textMode} ${opacity===0?'transparent':''} ${cfg.widgetTheme==='liquid'?'liquid-glass':'jade-glass'}" data-bg="${bg}" data-accent="${valid}" data-top="${face(top)}" data-bottom="${face(bottom)}">${inner}${mascotForDay(info)&&!['month','week'].includes(type)?mascotImg(info,'wp-mascot-floating'):''}</div>`;
}
function dynamicLunarIconCard(){
  const lunar=dayData(TODAY)?.lunar;
  const name=String(lunar?.yearName||'Bính Ngọ').toUpperCase();
  const chi=name.split(/\s+/).at(-1);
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

function widgetScreen(){
  const weather=st.weather||{};
  const temp=weather.city===cfg.city&&weather.updated&&Date.now()-weather.updated<6*3600_000&&Number.isFinite(+weather.temperature)?`${Math.round(weather.temperature)}°C`:'--°C';
  return `<div class="page-heading widget-heading"><div class="heading-copy"><span class="heading-kicker">✦ KHÔNG GIAN CỦA BẠN</span><h1 class="page-title">${ic('widget')} Tiện ích & cá nhân hóa</h1><p class="page-sub">Tính năng được chia nhóm, thao tác nhanh, giữ phong cách xanh ngọc – vàng.</p></div><img src="luxe-icons/compass.webp" alt="" class="heading-art"></div>
    ${ReferenceFeatures.panel(st)}
    ${st.utilityGroup==='appearance'?`<section class="hub-widget-area" aria-label="Quản lý widget và giao diện">
      <div class="hub-widget-tabs" role="group" aria-label="Nhóm cài đặt giao diện">
        ${[['samples','Mẫu widget','layout'],['colors','Màu & thời tiết','sun'],['system','Ứng dụng & dữ liệu','settings']].map(([id,label,icon])=>`<button type="button" data-action="widget-group" data-group="${id}" class="${st.widgetGroup===id?'active':''}" aria-pressed="${st.widgetGroup===id}">${ic(icon)} <span>${label}</span></button>`).join('')}
      </div>
      ${st.widgetGroup==='samples'?`    <div class="section-head"><h2>${ic('star')} Xem trước widget</h2><span class="pill gold">${h(widgetNames[cfg.widgetStyle]||'Đồng hồ nổi bật')}</span></div>
    ${widgetPreview()}
    <div class="section-head"><h2>${ic('layout')} Chọn trong 10 mẫu</h2></div>
    <div class="widget-style-chooser card"><button class="icon-button" data-action="widget-style-step" data-delta="-1" aria-label="Mẫu trước">${ic('chevron-left')}</button>
      <label class="widget-style-select grow"><span>Kiểu widget</span><select id="widget-style-select" aria-label="Chọn mẫu widget">${widgetTypes.map(([id,name,desc],i)=>`<option value="${id}" ${cfg.widgetStyle===id?'selected':''}>${String(i+1).padStart(2,'0')} · ${h(name)}</option>`).join('')}</select>
      <small>${h(widgetTypes.find(t=>t[0]===cfg.widgetStyle)?.[2]||'')}</small></label>
      <button class="icon-button" data-action="widget-style-step" data-delta="1" aria-label="Mẫu tiếp theo">${ic('chevron-right')}</button></div>
    <button type="button" class="button full hub-primary" data-action="pin-widget">${ic('plus')} Thêm widget đã chọn vào màn hình</button>` : st.widgetGroup==='colors'?`    <div class="section-head"><h2>${ic('sun')} Màu nền & độ trong suốt</h2></div>
    <div class="card material-settings" aria-label="Chất liệu widget"><b>Chất liệu widget</b><p>Giữ 10 bố cục hiện có; chỉ thay chất liệu, phản chiếu và viền kính.</p>
    <div class="material-choices" role="group" aria-label="Chọn chất liệu widget">
    ${[['jade','Ngọc lục bảo','Nền ngọc trầm ấm'],['liquid','Liquid Glass 3D','Kính mờ · phản chiếu ánh sáng']].map(([id,label,sub])=>`<button type="button" data-action="set-widget-material" data-material="${id}" class="material-choice ${cfg.widgetTheme===id?'active':''}" aria-pressed="${cfg.widgetTheme===id}"><span class="material-gem ${id}"></span><b>${label}</b><small>${sub}</small></button>`).join('')}</div></div>
    <div class="card widget-controls luxe-controls"><button class="color-picker-open data-action="open-color-picker" type="button">
      <span class="color-picker-swatch" data-widget-color="${h(cfg.widgetColor)}"></span>
      <span class="grow"><b>Chọn màu từ bảng màu</b><small>Kéo bảng sắc độ, chọn màu và nhập HEX</small></span>
      <code>${h(cfg.widgetColor.toUpperCase())}</code>${ic('chevron-right')}</button>
    <label class="widget-opacity-label"><span>Độ đậm nền</span><strong id="widget-opacity-readout">${cfg.widgetTransparent?'0':cfg.widgetOpacity}%</strong></label>
    <input class="widget-opacity-range" type="range" min="0" max="100" step="1" data-cfg="widgetOpacity" value="${Number(cfg.widgetOpacity)}" ${cfg.widgetTransparent?'disabled':''}>
    <div class="switch-row"><div><b>${ic('sparkles')} Trong suốt hoàn toàn</b><small>Giữ chữ và biểu tượng, không vẽ nền màu.</small></div><label class="switch"><input data-cfg="widgetTransparent" type="checkbox" ${cfg.widgetTransparent?'checked':''}><span></span></label></div>
    <label class="field"><span>${ic('sun')} Màu chữ</span><select data-cfg="widgetText"><option value="auto" ${cfg.widgetText==='auto'?'selected':''}>Tự động theo màu nền</option><option value="light" ${cfg.widgetText==='light'?'selected':''}>Trắng</option><option value="dark" ${cfg.widgetText==='dark'?'selected':''}>Đậm</option></select></label></div>
    <div class="section-head"><h2>${ic('cloud')} Thời tiết thực tế</h2></div>
    <div class="card"><div class="city-row"><label class="field"><span>${ic('map','s')} Thành phố</span><select data-cfg="city">${cities.map(c=>`<option value="${h(c)}" ${cfg.city===c?'selected':''}>${h(c)}</option>`).join('')}</select></label>
    <button class="icon-button" data-action="refresh-weather" aria-label="Cập nhật thời tiết">${ic('refresh')}</button></div>
    <div class="weather-data-grid"><div><b>${h(temp)}</b><small>${h(weatherDesc(weather.code))}</small></div><div><b>${weather.humidity??'--'}%</b><small>Độ ẩm</small></div><div><b>${weather.wind??'--'}</b><small>Gió km/h</small></div><div><b>${weather.max??'--'}°</b><small>Nhiệt độ cao</small></div></div>
    <div class="tiny-line">${ic('clock')} ${weather.updated?`Cập nhật: ${h(new Date(weather.updated).toLocaleString('vi-VN'))}`:'Chưa có bản tin thời tiết.'}</div>
    <div class="tiny-line">${ic('shield')} Không dùng GPS. Thời tiết từ Open-Meteo; cập nhật định kỳ, có thể trễ do giới hạn pin.</div></div>
    <div class="stack"><button class="button full material-apply" data-action="sync-widget-material">${ic('sparkles')} Áp dụng chất liệu đang chọn cho ứng dụng & widget</button>
    <button class="button full reference-preset" data-action="widget-reference-preset">${ic('sparkles')} Áp dụng giao diện nổi bật như ảnh mẫu</button>
    <div class="widget-preset-help">Nền xanh ngọc đậm 100%, số âm lịch vàng sáng, chữ trắng rõ ràng. Tự cập nhật cả widget đã cài, giữ nguyên kiểu và kích thước.</div>
    <button class="button ghost full" data-action="widget-apply-all">${ic('refresh')} Áp dụng màu & chất liệu cho các widget đã cài</button></div>
    <div class="notice">${ic('info')} Mẫu lịch tháng có nút « / ‹ / ⌂ / › / » để lùi năm, lùi tháng, trở về hôm nay, tiến tháng và tiến năm. Tô màu hôm nay; Thứ bảy, Chủ nhật, rằm, mùng 1 và ngày có sự kiện dùng ký hiệu riêng. Kéo widget lớn hơn để xem đủ 6 hàng ngày.</div>`:`    <div class="section-head"><h2>${ic('settings')} Giao diện ứng dụng</h2></div>
    <div class="card"><div class="choices">${[['auto','Tự động','sparkles'],['light','Sáng','sun'],['dark','Tối','moon']].map(([id,name,i])=>`<button class="choice ${cfg.theme===id?'active':''}" data-action="app-theme" data-theme="${id}">${ic(i)} ${name}</button>`).join('')}</div></div>
    <div class="card material-settings"><b>Chất liệu trong ứng dụng</b><p>Giao diện kính mờ hỗ trợ cả theme sáng và tối, tăng độ rõ của chữ trên nền kính.</p>
    <div class="material-choices" role="group" aria-label="Chọn chất liệu ứng dụng">
    ${[['jade','Ngọc lục bảo','Giữ giao diện hiện tại'],['liquid','Liquid Glass 3D','Kính mờ · phản chiếu 3D']].map(([id,label,sub])=>`<button type="button" data-action="set-app-material" data-material="${id}" class="material-choice ${cfg.appMaterial===id?'active':''}" aria-pressed="${cfg.appMaterial===id}"><span class="material-gem ${id}"></span><b>${label}</b><small>${sub}</small></button>`).join('')}</div>
    <button type="button" class="button full material-apply" data-action="sync-material">${ic('sparkles')} Đồng bộ chất liệu này cho ứng dụng và 10 widget</button></div>
    ${dynamicLunarIconCard()}
    <div class="section-head"><h2>${ic('shield')} Dữ liệu & thiết bị</h2></div>
    <div class="card"><div class="settings-row"><div class="icon-circle">${ic('download')}</div><div class="grow"><b>Sao lưu sự kiện</b><small>Xuất dữ liệu JSON do bạn quản lý.</small></div><button class="button tiny ghost" data-action="export">${ic('download')} Xuất</button></div>
      <div class="settings-row"><div class="icon-circle gold">${ic('upload')}</div><div class="grow"><b>Khôi phục sự kiện</b><small>Nhập tệp sao lưu Hyper Lịch Âm.</small></div><button class="button tiny ghost" data-action="import">${ic('upload')} Nhập</button></div>
      <div class="settings-row"><div class="icon-circle">${ic('settings')}</div><div class="grow"><b>Tùy chọn hệ thống</b><small>Thông báo, pin và tự khởi động.</small></div><button class="button tiny ghost" data-action="settings">Mở</button></div></div>
    <div class="notice warn">${ic('info')} Mỗi mẫu widget được liệt kê riêng trong trình chọn widget của HyperOS, có tên và ảnh xem trước. Nút Áp dụng chỉ cập nhật màu và độ trong suốt, không tự đổi bố cục widget đã cài. Mỗi lịch tháng lưu tháng đang xem độc lập. HyperOS có thể hạn chế thời điểm cập nhật thời tiết; chạm biểu tượng làm mới hoặc mở ứng dụng khi cần.</div>`}
    </section>`:''}`;
}
// Compact HSV picker matching the Android-like square/hue/HEX controls.
// No predefined swatches: every widget HEX is chosen from this continuous spectrum.
const picker={h:155,s:.82,v:.60,original:'#126F60',drag:''};
function hsvToHex(hue,sat,val){
  const C=val*sat,X=C*(1-Math.abs((hue/60)%2-1)),m=val-C;
  const t=hue<60?[C,X,0]:hue<120?[X,C,0]:hue<180?[0,C,X]:hue<240?[0,X,C]:hue<300?[X,0,C]:[C,0,X];
  return '#'+t.map(n=>Math.round((n+m)*255).toString(16).padStart(2,'0')).join('').toUpperCase();
}
function hexToHsv(hex){
  if(!/^#[0-9a-f]{6}$/i.test(hex))return null;
  const [r,g,b]=[1,3,5].map(n=>parseInt(hex.slice(n,n+2),16)/255),hi=Math.max(r,g,b),lo=Math.min(r,g,b),delta=hi-lo;
  let hue=0;if(delta>0){if(hi===r)hue=60*((g-b)/delta%6);else if(hi===g)hue=60*((b-r)/delta+2);else hue=60*((r-g)/delta+4);}
  return {h:(hue+360)%360,s:hi===0?0:delta/hi,v:hi};
}
function updatePicker(updateHex=true){
  const hex=hsvToHex(picker.h,picker.s,picker.v);
  $('#picker-sv').style.setProperty('--picker-hue',`hsl(${picker.h} 100% 50%)`);
  const point=$('#picker-point');point.style.left=`${picker.s*100}%`;point.style.top=`${(1-picker.v)*100}%`;
  $('#picker-hue-point').style.left=`${picker.h/360*100}%`;
  $('#picker-original').style.backgroundColor=picker.original;
  $('#picker-current').style.backgroundColor=hex;
  if(updateHex)$('#picker-hex').value=hex;
  $('#picker-hex').classList.remove('invalid');
}
function openColorPicker(){
  picker.original=/^#[0-9a-f]{6}$/i.test(cfg.widgetColor)?cfg.widgetColor:'#126F60';
  Object.assign(picker,hexToHsv(picker.original));
  $('#color-modal').classList.add('active');$('#color-modal').setAttribute('aria-hidden','false');updatePicker();
}
function closeColorPicker(){
  picker.drag='';$('#color-modal').classList.remove('active');$('#color-modal').setAttribute('aria-hidden','true');
}
function movePicker(id,e){
  const rect=e.currentTarget.getBoundingClientRect();
  if(id==='picker-hue')picker.h=Math.max(0,Math.min(359.999,(e.clientX-rect.left)/rect.width*360));
  else {picker.s=Math.max(0,Math.min(1,(e.clientX-rect.left)/rect.width));picker.v=1-Math.max(0,Math.min(1,(e.clientY-rect.top)/rect.height));}
  updatePicker();
}
['picker-sv','picker-hue'].forEach(id=>{
  const target=document.getElementById(id);
  target.addEventListener('pointerdown',e=>{picker.drag=id;target.setPointerCapture?.(e.pointerId);movePicker(id,e);});
  target.addEventListener('pointermove',e=>{if(picker.drag===id)movePicker(id,e);});
  const release=()=>picker.drag='';target.addEventListener('pointerup',release);target.addEventListener('pointercancel',release);
});
$('#picker-hex').addEventListener('input',e=>{
  const hex=e.target.value.trim(),hsv=hexToHsv(hex);
  if(hsv){Object.assign(picker,hsv);updatePicker(false);}
  else e.target.classList.add('invalid');
});
$('#picker-close').addEventListener('click',closeColorPicker);
$('#picker-cancel').addEventListener('click',closeColorPicker);
$('#picker-apply').addEventListener('click',()=>{
  const hex=$('#picker-hex').value.trim();if(!hexToHsv(hex)){toast('Mã HEX không hợp lệ (ví dụ #126F60)');return;}
  cfg.widgetColor=hex.toUpperCase();if(persist()){closeColorPicker();render();}
});
$('#color-modal').addEventListener('click',e=>{if(e.target.id==='color-modal')closeColorPicker();});
function weatherDesc(c){
  c=Number(c);if(c===0)return 'Trời quang';if(c===1||c===2)return 'Ít mây';if(c===3)return 'Nhiều mây';
  if(c===45||c===48)return 'Sương mù';if(c>=51&&c<=57)return 'Mưa phùn';
  if((c>=61&&c<=67)||(c>=80&&c<=82))return 'Có mưa';if((c>=71&&c<=77)||(c>=85&&c<=86))return 'Có tuyết';if(c>=95&&c<=99)return 'Dông';return 'Chưa rõ tình trạng';
}
function toast(message){let el=$('#toast');el.textContent=message;el.classList.add('show');clearTimeout(toast._timer);toast._timer=setTimeout(()=>el.classList.remove('show'),3000);}
function openEventModal(){
  const x=dayData(st.selected)?.lunar ||{day:1,month:1,year:TODAY.year};
  $('#modal').innerHTML=`<div class="sheet" role="dialog" aria-modal="true" aria-label="Thêm sự kiện">
    <div class="sheet-handle"></div><div class="sheet-title">${ic('plus')} Sự kiện mới<button class="icon-button" type="button" data-action="close-modal" aria-label="Đóng">✕</button></div>
    <form id="event-form"><label class="field"><span>${ic('gift','s')} Tên sự kiện</span><input name="title" type="text" placeholder="Ví dụ: Giỗ ông nội, sinh nhật mẹ" maxlength="180" required></label>
      <label class="field"><span>${ic('calendar','s')} Loại ngày</span><select name="calendar" id="event-kind"><option value="solar">Dương lịch</option><option value="lunar">Âm lịch hằng năm</option></select></label>
      <div id="event-solar"><label class="field"><span>Ngày dương</span><input name="solarDate" type="date" value="${iso(st.selected)}" min="1900-01-01" max="2100-12-31"></label>
        <div class="switch-row"><div><b>${ic('refresh')} Lặp lại mỗi năm</b><small>Dành cho sinh nhật, ngày kỷ niệm.</small></div><label class="switch"><input name="repeat" type="checkbox"><span></span></label></div></div>
      <div id="event-lunar" class="hidden"><div class="field-grid two"><label class="field"><span>Ngày âm</span><input name="lunarDay" type="number" min="1" max="30" value="${x.day}"></label>
       <label class="field"><span>Tháng âm</span><input name="lunarMonth" type="number" min="1" max="12" value="${x.month}"></label></div>
       <label class="field"><span>Xử lý tháng nhuận</span><select name="leap"><option value="normal">Chỉ tháng thường</option><option value="leap">Chỉ tháng nhuận</option><option value="both">Cả tháng thường và nhuận</option></select>
        <small class="field-help">Ngày âm không tồn tại trong một năm sẽ tự được bỏ qua.</small></label></div>
      <fieldset class="reminder-leads"><legend>${ic('bell','s')} Chọn nhiều mốc nhắc trước</legend>
        <div class="lead-options">${[0,1,2,3,7,14,30].map(i=>`<label class="lead-option"><input type="checkbox" name="leads" value="${i}" ${i===0?'checked':''}><span>${i?'Trước '+i+' ngày':'Đúng ngày'}</span></label>`).join('')}</div>
        <small class="field-help">Chọn một hoặc nhiều mốc. Mỗi mốc được nhắc theo giờ đã đặt ở tab Sự kiện.</small>
      </fieldset>
      <div class="form-footer"><button type="button" class="button ghost" data-action="close-modal">Hủy</button><button class="button" type="submit">${ic('check')} Lưu sự kiện</button></div></form></div>`;
  $('#modal').classList.add('active');$('#modal').setAttribute('aria-hidden','false');
  setTimeout(()=>$('#event-form input[name=title]')?.focus(),50);
}
function closeModal(){$('#modal').classList.remove('active');$('#modal').setAttribute('aria-hidden','true');$('#modal').innerHTML='';}
function saveEvent(form){
  const f=new FormData(form),title=String(f.get('title')||'').trim();
  if(!title||title.length>180){toast('Tên sự kiện chưa hợp lệ');return;}
  if(events.length>=1000){toast('Tối đa 1000 sự kiện');return;}
  const lunar=f.get('calendar')==='lunar';
  let day,month,year,repeat;
  if(lunar){day=Number(f.get('lunarDay'));month=Number(f.get('lunarMonth'));year=TODAY.year;repeat=true;}
  else {const date=dateFromIso(f.get('solarDate'));if(!date){toast('Ngày dương không hợp lệ');return;}({day,month,year}=date);repeat=f.get('repeat')==='on';}
  if(!Number.isInteger(day)||day<1||day>(lunar?30:31)||!Number.isInteger(month)||month<1||month>12){toast('Ngày âm không hợp lệ');return;}
  const leads=[...new Set(f.getAll('leads').map(Number))].filter(n=>Number.isInteger(n)&&n>=0&&n<=30).sort((a,b)=>a-b);
  if(!leads.length){toast('Hãy chọn ít nhất một mốc nhắc trước');return;}
  const id='e'+Date.now().toString(36)+Math.random().toString(36).slice(2,7);
  events.push({id,title,calendar:lunar?'lunar':'solar',day,month,year,repeat,leap:lunar?String(f.get('leap')||'normal'):'normal',lead:leads[0],leads});
  if(!persist()){events.pop();return;}
  closeModal();render();toast('Đã thêm sự kiện');
}
function handleAction(el){
  const a=el.dataset.action;
  if(a==='utility-group') {
    const group=el.dataset.group;
    if(['lookup','personal','appearance'].includes(group)){st.utilityGroup=group;st.toolView='';render();$('#screen').scrollTop=0;}
    return;
  }
  if(a==='widget-group') {
    if(['samples','colors','system'].includes(el.dataset.group)){st.widgetGroup=el.dataset.group;render();$('#screen').scrollTop=0;}
    return;
  }
  if(a==='convert-mode') {
    if(['solar','lunar'].includes(el.dataset.mode)){st.convertMode=el.dataset.mode;render();}
    return;
  }
  if(a==='open-countdown') {st.tab='widget';st.utilityGroup='personal';st.toolView='countdown';render();$('#screen').scrollTop=0;return;}
  if(a==='ref-tool') { st.toolView=el.dataset.tool||'';render();$('#screen').scrollTop=0;return; }
  if(a==='ref-week-shift') {
    const d=dateFromIso(st.toolWeek)||TODAY;
    const shifted=dateAdd(d,Number(el.dataset.delta||0));
    if(shifted.year>=1900&&shifted.year<=2100){st.toolWeek=iso(shifted);render();}
    return;
  }
  if(a==='ref-open-date') {
    const d=dateFromIso(el.dataset.date);
    if(d){st.year=d.year;st.month=d.month;st.selected=d;showTab('calendar');}
    return;
  }
  if(a==='ref-save-journal') {
    toast(ReferenceFeatures.saveJournal(st)?'Đã lưu nhật ký trên thiết bị':'Không lưu được nhật ký');render();return;
  }
  if(a==='ref-delete-journal') {
    if(window.confirm('Xóa ghi chú ngày này?')){
      toast(ReferenceFeatures.deleteJournal(st)?'Đã xóa ghi chú':'Không xóa được ghi chú');render();
    }return;
  }
  if(a==='prev-month'||a==='next-month'){
    let n=a==='prev-month'?-1:1;
    const d=dateAdd({day:1,month:st.month,year:st.year},n===1?32:-1);
    if(d.year<1900||d.year>2100)return;
    st.year=d.year;st.month=d.month;
    st.selected={year:d.year,month:d.month,day:Math.min(st.selected.day,new Date(Date.UTC(d.year,d.month,0)).getUTCDate())};render();return;
  }
  if(a==='today'){st.year=TODAY.year;st.month=TODAY.month;st.selected={...TODAY};render();return;}
  if(a==='pick-day'){const s=dateFromIso(el.dataset.date);if(s){st.selected=s;render()}return;}
  if(a==='view-selected'){st.chosen={...st.selected};st.tab='convert';st.convertMode='solar';render();return;}
  if(a==='add-event'){openEventModal();return;}
  if(a==='close-modal'){closeModal();return;}
  if(a==='delete-event'){const id=el.dataset.id;
    if(window.confirm('Xóa sự kiện này?')){events=events.filter(e=>e.id!==id);persist();render();toast('Đã xóa sự kiện');}return;}
  if(a==='solar-convert'){const d=dateFromIso($('#solar-input')?.value);if(!d){toast('Ngày dương không hợp lệ');return;}st.chosen=d;st.converted=null;render();return;}
  if(a==='lunar-convert'){
    const d=Number($('#lunar-day').value),m=Number($('#lunar-month').value),y=Number($('#lunar-year').value),l=Number($('#lunar-leap').value);
    if(!Number.isInteger(d)||d<1||d>30||!Number.isInteger(m)||m<1||m>12||!Number.isInteger(y)||y<1900||y>2100){toast('Ngày âm không hợp lệ');return;}
    st.lDay=d;st.lMonth=m;st.lYear=y;
    st.converted=native?parse(AndroidApp.convert(d,m,y,l),{dates:[]}):{dates:[]};render();
    if(!native)toast('Chức năng đổi âm sang dương cần lõi Rust trên Android');return;
  }
  if(a==='open-result'){const d=dateFromIso(el.dataset.date);if(d){st.chosen=d;st.tab='convert';st.convertMode='solar';st.converted=null;render();$('#screen').scrollTop=0;}return;}
  if(a==='purpose'){st.purpose=el.dataset.purpose;render();return;}
  if(a==='app-theme'){cfg.theme=el.dataset.theme;persist();render();return;}
  if(a==='widget-style'){cfg.widgetStyle=el.dataset.style;persist();render();return;}
  if(a==='widget-style-step'){
    const i=widgetTypes.findIndex(t=>t[0]===cfg.widgetStyle),count=widgetTypes.length;
    cfg.widgetStyle=widgetTypes[((i+Number(el.dataset.delta||1))%count+count)%count][0];persist();render();return;
  }
  if(a==='open-color-picker'){openColorPicker();return;}
  if(a==='widget-preview-shift'){
    const delta=Number(el.dataset.offset),d=new Date(Date.UTC(st.widgetPreviewYear,st.widgetPreviewMonth-1+delta,1));
    if(d.getUTCFullYear()>=1900&&d.getUTCFullYear()<=2100){st.widgetPreviewYear=d.getUTCFullYear();st.widgetPreviewMonth=d.getUTCMonth()+1;render()}return;
  }
  if(a==='widget-preview-reset'){st.widgetPreviewYear=TODAY.year;st.widgetPreviewMonth=TODAY.month;render();return;}
  if(a==='cycle-theme'){cfg.theme=cfg.theme==='auto'?'light':cfg.theme==='light'?'dark':'auto';persist();render();return;}
  if(a==='notify-permission'){if(native){if(st.permissions.notifications)AndroidApp.openAppSettings();else AndroidApp.requestNotifications();}else toast('Chỉ dùng được khi cài trên Android');return;}
  if(a==='exact-permission'){if(native){if(st.permissions.exact)toast('Đã có quyền báo đúng giờ');else AndroidApp.requestExactAlarm();}else toast('Chỉ dùng được khi cài trên Android');return;}
  if(a==='set-widget-material'){cfg.widgetTheme=el.dataset.material==='liquid'?'liquid':'jade';cfg.widgetText='auto';if(persist()){render();toast('Đã chọn chất liệu widget; chạm Áp dụng để cập nhật widget đã cài');}return;}
  if(a==='set-app-material'){cfg.appMaterial=el.dataset.material==='liquid'?'liquid':'jade';if(persist())render();return;}
  if(a==='sync-widget-material'){cfg.appMaterial=cfg.widgetTheme==='liquid'?'liquid':'jade';cfg.widgetText='auto';if(!persist())return;
    if(native)AndroidApp.applyWidgetStyles();render();toast('Đã áp dụng chất liệu cho ứng dụng và widget');return;}
  if(a==='sync-material'){cfg.widgetTheme=cfg.appMaterial==='liquid'?'liquid':'jade';cfg.widgetText='auto';if(!persist())return;
    if(native)AndroidApp.applyWidgetStyles();render();toast('Đã đồng bộ chất liệu và màu chữ tự động');return;}
  if(a==='widget-reference-preset'){
    cfg.widgetColor='#087564';cfg.widgetOpacity=100;cfg.widgetTransparent=false;cfg.widgetText='auto';cfg.widgetTheme='jade';
    if(!persist())return;
    if(native)AndroidApp.applyWidgetStyles();
    render();toast('Đã chọn nền ngọc nổi bật và đồng bộ widget');return;
  }
  if(a==='widget-apply-all'){if(!persist())return;if(native){AndroidApp.applyWidgetStyles();toast('Đã đồng bộ màu, chất liệu và độ tương phản với widget đã cài');}else toast('Chỉ dùng trên Android');return;}
  if(a==='lunar-icon-style'){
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
  if(a==='pin-widget'){if(native){AndroidApp.pinWidget();}else toast('Widget chỉ có trong ứng dụng Android');return;}
  if(a==='refresh-weather'){if(native){AndroidApp.refreshWeather();toast('Đang làm mới thời tiết');}else toast('Chỉ cập nhật trên điện thoại Android');return;}
  if(a==='export'){const backup=JSON.stringify({format:'hyperlicham-backup',version:2,exportedAt:new Date().toISOString(),events,cfg},null,2);
    if(native){AndroidApp.exportData(backup);}else{const blob=new Blob([backup],{type:'application/json'});const u=URL.createObjectURL(blob);const link=document.createElement('a');link.href=u;link.download='hyper-lich-am-backup.json';link.click();setTimeout(()=>URL.revokeObjectURL(u),1000)}return;}
  if(a==='import'){if(native){AndroidApp.importData();}else toast('Hãy nhập tệp JSON trên ứng dụng Android');return;}
  if(a==='settings'){if(native){AndroidApp.openAppSettings();}else toast('Thiết lập hệ thống chỉ có trên Android');return;}
}
document.addEventListener('click',e=>{
  if(e.target.closest('#event-reminders-options > summary'))st.eventSettingsOpen=!st.eventSettingsOpen;
  const nav=e.target.closest('[data-nav]');if(nav){showTab(nav.dataset.nav);return;}
  const action=e.target.closest('[data-action]');if(action&&action.type!=='checkbox'){handleAction(action)}
  if(e.target.id==='modal')closeModal();
});
document.addEventListener('change',e=>{
  const target=e.target;
  if(target.dataset.action==='ref-pick-date') {
    const d=dateFromIso(target.value);if(d){st.toolDate=iso(d);render();}
    else toast('Ngày không hợp lệ');return;
  }
  if(target.dataset.action==='ref-birth-date') {
    const d=dateFromIso(target.value);if(d){st.birthDate=iso(d);render();}
    else toast('Ngày sinh không hợp lệ');return;
  }
  if(target.id==='widget-style-select'){cfg.widgetStyle=widgetNames[target.value]?target.value:'hero';persist();render();return;}
  if(target.id==='event-kind'){const isL=target.value==='lunar';$('#event-solar')?.classList.toggle('hidden',isL);$('#event-lunar')?.classList.toggle('hidden',!isL);return;}
  if(target.dataset.cfg){const key=target.dataset.cfg;
    if((key==='reminderTime1'||key==='reminderTime2')&&!/^([01]\d|2[0-3]):[0-5]\d$/.test(target.value)){toast('Giờ không hợp lệ');render();return;}
    cfg[key]=target.type==='checkbox'?target.checked:['lead','widgetOpacity'].includes(key)?Number(target.value):target.value;
    persist();if(key==='city'&&native){AndroidApp.refreshWeather()}render();return;}
  if(target.dataset.action==='good-filter'){st.filter=target.checked;render();return;}
  if(target.id==='good-date'){const d=dateFromIso(target.value);if(d){st.goodStart=iso(d);render()}else toast('Ngày không hợp lệ');return;}
});
document.addEventListener('submit',e=>{if(e.target.id==='event-form'){e.preventDefault();saveEvent(e.target);}});
window.hyperImportData=function(json){
  try{
    const obj=JSON.parse(json);
    const legacy=Array.isArray(obj.ev);
    if((!legacy && obj.format!=='hyperlicham-backup') || !Array.isArray(legacy?obj.ev:obj.events) || (legacy?obj.ev:obj.events).length>1000){throw Error('Sai định dạng');}
    const validated=native?parse(AndroidApp.normalizeState(json),null):null;
    if(native&&(!validated?.ok||!validated.state))throw Error(validated?.error||'Dữ liệu không hợp lệ');
    const clean=native?validated.state.events:(legacy?obj.ev:obj.events).map(regularizeEvent).filter(Boolean);
    if(!window.confirm(`Nhập ${clean.length} sự kiện và thay dữ liệu hiện tại?`))return;
    const oldEvents=events,oldCfg=cfg;
    events=clean;cfg={...defaults,...(native?validated.state.cfg:(obj.cfg||{}))};
    cfg.city=cities.includes(cfg.city)?cfg.city:'Hà Nội';
    cfg.widgetStyle=widgetNames[cfg.widgetStyle]?cfg.widgetStyle:'hero';
    cfg.widgetColor=/^#[0-9a-fA-F]{6}$/.test(cfg.widgetColor)?cfg.widgetColor:'#126F60';
    cfg.widgetOpacity=Math.max(0,Math.min(100,Number(cfg.widgetOpacity??94)));
    cfg.widgetTransparent=Boolean(cfg.widgetTransparent);
    cfg.widgetText=['auto','light','dark'].includes(cfg.widgetText)?cfg.widgetText:'auto';
    cfg.widgetTheme=cfg.widgetTheme==='liquid'?'liquid':'jade';
    cfg.appMaterial=cfg.appMaterial==='liquid'?'liquid':'jade';
    cfg.theme=['light','dark','auto'].includes(cfg.theme)?cfg.theme:'auto';
    cfg.lead=[0,1,2,3,7].includes(+cfg.lead)?Number(cfg.lead):1;
    cfg.reminderTime1=/^([01]\d|2[0-3]):[0-5]\d$/.test(cfg.reminderTime1)?cfg.reminderTime1:'08:00';
    cfg.reminderTime2=/^([01]\d|2[0-3]):[0-5]\d$/.test(cfg.reminderTime2)?cfg.reminderTime2:'19:00';
    cfg.reminderTime2Enabled=Boolean(cfg.reminderTime2Enabled);
    if(!persist()){events=oldEvents;cfg=oldCfg;return;}
    render();toast(`Đã khôi phục ${clean.length} sự kiện`);
  }catch(err){toast('Tệp sao lưu không hợp lệ');}
};
window.hyperNativeMessage=toast;
window.hyperAppResumed=()=>{
  if(native){st.permissions=parse(AndroidApp.permissions(),{});st.weather=parse(AndroidApp.weather(),{});}
  if(st.tab==='events'||st.tab==='widget'||st.tab==='calendar')render();
};
window.hyperBack=()=>{if($('#color-modal').classList.contains('active'))closeColorPicker();else if($('#modal').classList.contains('active'))closeModal();else if(st.tab==='widget'&&st.toolView){st.toolView='';render();}
  else if(st.tab==='widget'&&st.utilityGroup!=='lookup'){st.utilityGroup='lookup';render();}
  else if(st.tab==='convert'&&st.convertMode!=='solar'){st.convertMode='solar';render();}
  else if(st.tab!=='calendar')showTab('calendar');else toast('Bạn đang ở trang lịch');};
window.matchMedia('(prefers-color-scheme: dark)').addEventListener?.('change',()=>{if(cfg.theme==='auto')applyTheme()});
window.hyperAppResumed();render();setInterval(()=>{
  if(st.tab==='widget'||st.tab==='calendar'){
    if(native){const next=parse(AndroidApp.weather(),{});
      if(next.updated && next.updated!==st.weather?.updated){st.weather=next;render();}}
  }
},25000);
