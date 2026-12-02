'use strict';
/* New, original offline utilities inspired by the *categories* visible in the
   supplied Lịch Việt APK. UI inherits HyperLichAm jade/glass styles.
   Lunar/calendar/almanac answers ONLY come from the Rust-backed dayData API.
   No code, database, graphics or text is copied from the reference APK. */
const ReferenceFeatures = (() => {
  const tools = [
    ['terms','24 tiết khí','sun','Xuân phân · Đông chí'],
    ['hours','Giờ hoàng đạo','clock','6 khung giờ theo ngày'],
    ['weekly','Lịch tuần','calendar','Âm lịch từng ngày'],
    ['holidays','Lễ Tết','gift','Các mốc lễ trong năm'],
    ['countdown','Đếm ngược','bell','Sự kiện do bạn lưu'],
    ['zodiac','Con giáp & tuổi','star','Can Chi theo ngày sinh'],
    ['journal','Nhật ký tâm an','heart','Lưu cảm xúc trên máy']
  ];
  const moodOptions = ['Vui vẻ','Bình thường','Buồn','Lo lắng','Biết ơn'];
  const noteKey = 'hyperlicham-journal-v1';
  const nonempty = (value) => value !== undefined && value !== null && String(value).length>0;
  function formDate(x) { return `${x.year}-${pad(x.month)}-${pad(x.day)}`; }
  function formatted(x) { return `${pad(x.day)}/${pad(x.month)}/${x.year}`; }
  function labelLine(title, value, detail='') { return `<div class="ref-stat"><small>${h(title)}</small><b>${h(value)}</b>${detail?`<span>${h(detail)}</span>`:''}</div>`; }
  // Hour windows from Rust use HH:MM. In a 3-column mobile grid, show HH–HH
  // to prevent wrapping (e.g. 03:00–05:00 becomes 03–05).
  function briefHourRange(from,to){
    const short = value => { const m=/^(\d{1,2})(?::00)?$/.exec(String(value||'').trim());
      return m?String(m[1]).padStart(2,'0'):String(value||'—'); };
    return `${short(from)}–${short(to)}`;
  }
  function toolChooser(active='') {
    return `<div class="ref-tools-grid" aria-label="Danh sách tiện ích mở rộng">${tools.map(([id,name,icon,subtitle])=>
      `<button type="button" class="ref-tool ${active===id?'selected':''}" data-action="ref-tool" data-tool="${id}">
      <span class="ref-tool-icon">${ic(icon)}</span><span><b>${h(name)}</b><small>${h(subtitle)}</small></span></button>`).join('')}</div>`;
  }
  function dayMini(info) {
    if(!info)return '';
    const t=info.solarTerm;
    const hours=Array.isArray(info.goodHours)?info.goodHours:[];
    if(!t&&!hours.length)return `<div class="ref-availability">Thông tin tiết khí và giờ hoàng đạo dùng lõi Rust khi chạy trên Android.</div>`;
    return `<section class="ref-home-summary" aria-label="Tiết khí và giờ hoàng đạo">
      <div class="ref-mini"><span>${ic('sun')} TIẾT KHÍ</span><b>${h(t?.name||'Chưa có dữ liệu')}</b>
        <small>${t?.startsToday?'Bắt đầu hôm nay':t?.nextDate?`Tiếp: ${h(t.nextName)} · ${h(t.nextDate.split('-').reverse().join('/'))}`:''}</small></div>
      <div class="ref-mini ref-hours-home"><span>${ic('clock')} GIỜ HOÀNG ĐẠO</span>
        <div class="ref-hours-home-grid">${hours.length?hours.map(x=>`<span><b>${h(x.branch)}</b><small>${h(briefHourRange(x.from,x.to))}</small></span>`).join(''):'<small>Chưa có dữ liệu</small>'}</div></div></section>`;
  }
  function dayPicker(date, id='ref-date') {
    return `<label class="field ref-date-field"><span>${ic('calendar','s')} Ngày tra cứu</span>
      <input id="${id}" data-action="ref-pick-date" type="date" min="1900-01-01" max="2100-12-31" value="${formDate(date)}"></label>`;
  }
  function hoursScreen(st){
    const d=dateFromIso(st.toolDate)||TODAY, data=dayData(d);
    const hours=Array.isArray(data?.goodHours)?data.goodHours:[];
    return `<div class="ref-heading"><h2>${ic('clock')} Giờ hoàng đạo</h2><p>Bảng giờ dân gian theo địa chi của ngày, múi giờ Việt Nam.</p></div>
      ${dayPicker(d)}<div class="ref-info-slab"><span>${formatted(d)}</span><strong>Ngày ${h(data?.dayCanChi||'—')}</strong>
        <small>Đối chiếu truyền thống; không phải dự báo khoa học.</small></div>
      ${hours.length?`<div class="ref-hours-grid">${hours.map(x=>`<div class="ref-hour"><b>${h(x.branch)}</b><span>${h(briefHourRange(x.from,x.to))}</span></div>`).join('')}</div>`:
        '<div class="notice">Chưa có dữ liệu giờ hoàng đạo. Bản Android cần tải lõi Rust phiên bản mới.</div>'}
      ${data?.xungChi?`<div class="ref-footnote">Chi đối xung theo dân gian: ${h(data.xungChi)}.</div>`:''}`;
  }
  function termsScreen(){
    const info=dayData(TODAY), solar=info?.solarTerm;
    const days=rangeData(TODAY,90);
    const next=days.filter(d=>d?.solarTerm?.startsToday).slice(0,8);
    return `<div class="ref-heading"><h2>${ic('sun')} 24 tiết khí</h2><p>Ước tính ngày chuyển tiết theo kinh độ Mặt Trời, giờ Việt Nam (UTC+7).</p></div>
      <div class="ref-info-slab"><span>TIẾT KHÍ HIỆN TẠI</span><strong>${h(solar?.name||'Đang đợi lõi Rust')}</strong>
      <small>${solar?.startsToday?'Bắt đầu trong ngày hôm nay':solar?.nextDate?`Tiếp theo: ${h(solar.nextName)} · ${h(solar.nextDate)}`:'Chỉ khả dụng trong ứng dụng Android.'}</small></div>
      <div class="ref-list">${next.length?next.map(d=>`<div class="ref-row"><div class="ref-row-date">${pad(d.solar.day)}<small>${pad(d.solar.month)}/${d.solar.year}</small></div>
        <div class="grow"><b>${h(d.solarTerm.name)}</b><small>${h(d.solar.weekday)}</small></div>
        <button class="icon-button" data-action="ref-open-date" data-date="${formDate(d.solar)}" aria-label="Xem ${h(d.solarTerm.name)}">${ic('chevron-right')}</button></div>`).join(''):
        '<div class="notice">Cần lõi Rust để xem thời điểm tiết khí.</div>'}</div>
      <p class="ref-footnote">Ngày chuyển tiết có thể sai khác tối đa một ngày so với lịch thiên văn chính xác khi gần ranh giới nửa đêm; đây là phép tính gần đúng, không phải lịch thiên văn chuyên nghiệp.</p>`;
  }
  function weekScreen(st){
    let chosen=dateFromIso(st.toolWeek)||TODAY;
    const weekday=(new Date(Date.UTC(chosen.year,chosen.month-1,chosen.day)).getUTCDay()+6)%7;
    const monday=dateAdd(chosen,-weekday), daylist=Array.from({length:7},(_,i)=>dayData(dateAdd(monday,i)));
    return `<div class="ref-heading"><h2>${ic('calendar')} Lịch tuần</h2><p>Ngày dương và âm theo cùng lõi dữ liệu lịch Việt.</p></div>
      <div class="ref-week-actions"><button class="icon-button" data-action="ref-week-shift" data-delta="-7" aria-label="Tuần trước">${ic('chevron-left')}</button>
      <b>${formatted(monday)} – ${formatted(dateAdd(monday,6))}</b>
      <button class="icon-button" data-action="ref-week-shift" data-delta="7" aria-label="Tuần sau">${ic('chevron-right')}</button></div>
      <div class="ref-week-grid">${daylist.map((d,i)=>d?`<button type="button" class="ref-week-day ${same(d.solar,TODAY)?'today':''}" data-action="ref-open-date" data-date="${formDate(d.solar)}">
        <small>${['T2','T3','T4','T5','T6','T7','CN'][i]}</small><b>${pad(d.solar.day)}</b><span>${d.lunar.day===1?`${d.lunar.day}/${d.lunar.month}`:pad(d.lunar.day)}${d.lunar.leap?' N':''}</span></button>`:
        '<span class="ref-week-day">—</span>').join('')}</div>
      <p class="ref-footnote">Chạm một ngày để mở phần lịch và thông tin chi tiết.</p>`;
  }
  function scanDates(total, predicate) {
    const results=[];
    for(let offset=0;offset<total;offset+=90){
      const start=dateAdd(TODAY,offset);
      const count=Math.min(90,total-offset);
      const data=rangeData(start,count);
      for(const day of data){if(day&&predicate(day))results.push(day);}
    }
    return results;
  }
  function holidayScreen(){
    const days=scanDates(366, x=>Boolean(x.holiday));
    return `<div class="ref-heading"><h2>${ic('gift')} Lễ Tết</h2><p>Danh sách các mốc lễ phổ biến trong lõi lịch Rust, từ hôm nay trong 12 tháng.</p></div>
      <div class="ref-list">${days.map(x=>`<div class="ref-row"><div class="ref-row-date">${pad(x.solar.day)}<small>${pad(x.solar.month)}/${x.solar.year}</small></div>
      <div class="grow"><b>${h(x.holiday)}</b><small>Âm ${x.lunar.day}/${x.lunar.month} · ${h(x.solar.weekday)}</small></div>
      <button class="icon-button" data-action="ref-open-date" data-date="${formDate(x.solar)}" aria-label="Xem ngày ${formatted(x.solar)}">${ic('chevron-right')}</button></div>`).join('')||'<div class="notice">Không có ngày lễ trong phạm vi dữ liệu đã nạp.</div>'}</div>
      <p class="ref-footnote">Đây là danh sách ngày kỷ niệm phổ biến, không khẳng định ngày nghỉ theo luật; lịch nghỉ bù do cơ quan có thẩm quyền công bố riêng.</p>`;
  }
  function countdownScreen(){
    const records=[];
    scanDates(180,x=>eventsOn(x).length>0).forEach(d=>{
      eventsOn(d).forEach(e=>records.push({event:e,day:d,days:Math.round((Date.UTC(d.solar.year,d.solar.month-1,d.solar.day)-Date.UTC(TODAY.year,TODAY.month-1,TODAY.day))/86400000)}));
    });
    records.sort((a,b)=>a.days-b.days||a.event.title.localeCompare(b.event.title,'vi'));
    return `<div class="ref-heading"><h2>${ic('bell')} Đếm ngược sự kiện</h2><p>Đếm ngày đến các dịp bạn đã ghi trong mục Sự kiện — đúng quy tắc lặp âm/dương.</p></div>
      <div class="ref-list">${records.length?records.slice(0,24).map(r=>`<div class="ref-row"><div class="ref-row-date ref-count-number">${r.days}<small>ngày</small></div>
        <div class="grow"><b>${h(r.event.title)}</b><small>${formatted(r.day.solar)} · Âm ${r.day.lunar.day}/${r.day.lunar.month}</small></div></div>`).join(''):
        '<div class="notice">Không có sự kiện trong 180 ngày tới. Thêm sự kiện để bắt đầu đếm ngược.</div>'}</div>
      <button type="button" class="button full" data-action="add-event">${ic('plus')} Thêm sự kiện đếm ngược</button>`;
  }
  function westernSign(d,m){
    const cut=[[1,20,'Bảo Bình'],[2,19,'Song Ngư'],[3,21,'Bạch Dương'],[4,20,'Kim Ngưu'],[5,21,'Song Tử'],
      [6,21,'Cự Giải'],[7,23,'Sư Tử'],[8,23,'Xử Nữ'],[9,23,'Thiên Bình'],[10,23,'Bọ Cạp'],[11,22,'Nhân Mã'],[12,22,'Ma Kết']];
    const signs=cut.map(x=>x[2]);
    const idx=m-1;
    return d>=cut[idx][1]?signs[idx]:signs[(idx+11)%12];
  }
  function zodiacScreen(st){
    const birth=dateFromIso(st.birthDate)||TODAY;
    const info=dayData(birth);if(!info)return '<div class="notice">Ngày sinh nằm ngoài 1900–2100.</div>';
    const birthdayPassed=TODAY.month>birth.month||(TODAY.month===birth.month&&TODAY.day>=birth.day);
    const age=TODAY.year-birth.year-(birthdayPassed?0:1);
    const ageText=age>=0?`${age} tuổi dương lịch`:'Ngày sinh ở tương lai';
    const birthYearAnimal=mascotForDay({dayCanChi:info.lunar.yearName});
    const birthDayAnimal=mascotForDay(info);
    const mascotCard=(a,label)=>a?`<div class="ref-zodiac-animal"><img class="mascot-img" src="zodiac/${a[2]}.webp" alt="Linh vật ${h(a[1])}"><span><small>${label}</small><b>${h(a[1])} · ${h(a[0])}</b></span></div>`:'';

    return `<div class="ref-heading"><h2>${ic('star')} Con giáp & tuổi</h2><p>Tra tuổi âm theo chính ngày sinh (đặc biệt trước/sau Tết), không lấy năm dương làm năm âm.</p></div>
      <label class="field ref-date-field"><span>Ngày sinh dương lịch</span><input type="date" data-action="ref-birth-date" id="ref-birth-date" min="1900-01-01" max="2100-12-31" value="${formDate(birth)}"></label>
      <div class="ref-zodiac-pair">${mascotCard(birthYearAnimal,'CON GIÁP TUỔI ÂM')}${mascotCard(birthDayAnimal,'LINH VẬT NGÀY SINH')}</div>
      <div class="ref-info-slab"><span>CAN CHI NĂM ÂM</span><strong>${h(info.lunar.yearName)}</strong><small>Âm lịch ngày sinh: ${info.lunar.day}/${info.lunar.month}/${info.lunar.year}${info.lunar.leap?' nhuận':''}</small></div>
      <div class="ref-paired">${labelLine('Tuổi',''+ageText)}${labelLine('Can Chi ngày',info.dayCanChi)}${labelLine('Chi đối xung',info.xungChi||'—')}${labelLine('Cung hoàng đạo Tây',westernSign(birth.day,birth.month))}</div>
      <p class="ref-footnote">Can Chi và con giáp là dữ liệu lịch; các diễn giải vận mệnh chỉ mang tính văn hóa, không dự đoán cuộc sống cá nhân.</p>`;
  }
  function readJournal(){
    try {
      const obj=JSON.parse(localStorage.getItem(noteKey)||'{}');
      return obj&&typeof obj==='object'&&!Array.isArray(obj)?obj:{};
    } catch { return {}; }
  }
  function writeJournal(records){
    try {
      localStorage.setItem(noteKey,JSON.stringify(records)); return true;
    } catch { return false; }
  }
  function journalScreen(st){
    const chosen=dateFromIso(st.toolDate)||TODAY,date=formDate(chosen),items=readJournal();
    const item=items[date]||{mood:'Bình thường',text:''};
    return `<div class="ref-heading"><h2>${ic('heart')} Nhật ký tâm an</h2><p>Ghi cảm xúc riêng tư; dữ liệu chỉ lưu trên thiết bị này, chưa đồng bộ hoặc kèm bản sao lưu sự kiện.</p></div>
      ${dayPicker(chosen)}<div class="ref-journal-form">
      <label class="field"><span>Cảm xúc trong ngày</span><select id="ref-mood">${moodOptions.map(m=>`<option value="${h(m)}" ${item.mood===m?'selected':''}>${h(m)}</option>`).join('')}</select></label>
      <label class="field"><span>Ghi chú (tối đa 500 ký tự)</span><textarea id="ref-journal-text" maxlength="500" rows="5" placeholder="Hôm nay có điều gì đáng nhớ?">${h(item.text||'')}</textarea></label>
      <div class="ref-journal-actions"><button class="button" type="button" data-action="ref-save-journal">${ic('check')} Lưu nhật ký</button>
      ${items[date]?`<button class="button ghost" type="button" data-action="ref-delete-journal">${ic('trash')} Xóa</button>`:''}</div></div>
      <p class="ref-footnote">Ghi chú nằm trong bộ nhớ WebView của ứng dụng; xóa dữ liệu ứng dụng hoặc gỡ cài đặt sẽ mất ghi chú.</p>`;
  }
  function saveJournal(st){
    const date=formDate(dateFromIso(st.toolDate)||TODAY);
    const mood=document.querySelector('#ref-mood')?.value;
    const text=(document.querySelector('#ref-journal-text')?.value||'').trim();
    if(!moodOptions.includes(mood)||text.length>500)return false;
    const records=readJournal();
    if(text){records[date]={mood,text};}
    else delete records[date];
    const keys=Object.keys(records).sort();
    while(keys.length>366)delete records[keys.shift()];
    return writeJournal(records);
  }
  function deleteJournal(st){
    const date=formDate(dateFromIso(st.toolDate)||TODAY),records=readJournal();
    delete records[date];return writeJournal(records);
  }
  function panel(st){
    const group=['lookup','personal','appearance'].includes(st.utilityGroup)?st.utilityGroup:'lookup';
    const selected=tools.find(x=>x[0]===st.toolView);
    const active=selected && group!=='appearance'?selected[0]:'';
    const lookup=['terms','hours','weekly','holidays','zodiac'];
    const personal=['countdown','journal'];
    const choices=group==='lookup'?lookup:personal;
    const filtered=tools.filter(x=>choices.includes(x[0]));
    const nav=[['lookup','Tra cứu lịch','calendar'],['personal','Sự kiện & cá nhân','heart'],['appearance','Widget & giao diện','widget']];
    const headings={lookup:'Tra cứu âm dương & văn hóa',personal:'Kế hoạch và ghi chép cá nhân',appearance:'Widget, thời tiết & cài đặt'};
    const sub={lookup:'Tra tiết khí, giờ tốt, lịch tuần, lễ Tết và Can Chi tuổi.',personal:'Sự kiện, lịch nhắc, đếm ngược và nhật ký cá nhân.',appearance:'11 mẫu widget, màu nền, thời tiết, theme và sao lưu.'};
    const detail=active==='terms'?termsScreen():active==='hours'?hoursScreen(st):active==='weekly'?weekScreen(st):
      active==='holidays'?holidayScreen():active==='countdown'?countdownScreen():active==='zodiac'?zodiacScreen(st):
      active==='journal'?journalScreen(st):'';
    return `<section class="hub-groups" aria-label="Nhóm chức năng">
      <div class="hub-group-tabs" role="group" aria-label="Chọn nhóm tính năng">
        ${nav.map(([id,name,icon])=>`<button type="button" data-action="utility-group" data-group="${id}" class="${group===id?'active':''}" aria-pressed="${group===id}">${ic(icon)}<span>${name}</span></button>`).join('')}
      </div>
      <div class="hub-group-label"><h2>${ic(group==='lookup'?'calendar':group==='personal'?'heart':'widget')} ${headings[group]}</h2></div>
      ${group==='appearance'?'' : active?`<section class="card ref-view" aria-label="${h(selected[1])}">
        <button class="ref-back" type="button" data-action="ref-tool" data-tool="">${ic('chevron-left')} Tất cả tiện ích ${group==='lookup'?'tra cứu':'cá nhân'}</button>
        ${detail}</section>`:`<div class="ref-tools-grid hub-feature-grid" aria-label="Chức năng ${h(group)}">
        ${filtered.map(([id,name,icon,subtitle])=>`<button type="button" class="ref-tool" data-action="ref-tool" data-tool="${id}">
          <span class="ref-tool-icon">${ic(icon)}</span><span class="ref-tool-title"><b>${h(name)}</b></span>${ic('chevron-right','hub-card-arrow')}
        </button>`).join('')}
        </div>
        <div class="hub-related-links" aria-label="Tác vụ liên quan">
          ${group==='lookup'?`<button type="button" data-nav="convert">${ic('refresh')} Đổi âm–dương</button><button type="button" data-nav="good">${ic('sparkles')} Xem ngày tốt</button>`:
          `<button type="button" data-nav="events">${ic('bell')} Sự kiện & nhắc lịch</button><button type="button" data-action="add-event">${ic('plus')} Tạo sự kiện</button>`}
        </div>`}
    </section>`;
  }
  return {panel,dayMini,saveJournal,deleteJournal};
})();
