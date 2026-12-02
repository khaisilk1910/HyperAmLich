const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const code=fs.readFileSync('android/app/src/main/assets/reference-features.js','utf8');
const context=vm.createContext({ic:()=>'',h:x=>String(x),pad:x=>String(x).padStart(2,'0')});
vm.runInContext(code,context);
const html=vm.runInContext(`ReferenceFeatures.dayMini({solarTerm:{name:'Tiểu tuyết'},goodHours:[
  {branch:'Dần',from:'03:00',to:'05:00'},
  {branch:'Thìn',from:'07:00',to:'09:00'},
  {branch:'Tỵ',from:'09:00',to:'11:00'},
  {branch:'Thân',from:'15:00',to:'17:00'},
  {branch:'Dậu',from:'17:00',to:'19:00'},
  {branch:'Hợi',from:'21:00',to:'23:00'}
]})`,context);
for(const time of ['03–05','07–09','09–11','15–17','17–19','21–23'])assert(html.includes(time),time);
assert(!html.includes(':00'),'Home hours should have no :00');
assert((html.match(/<small>/g)||[]).length>=6,'must render six hour ranges');
console.log('PASS: home displays 6 hours as HH–HH without minutes');
