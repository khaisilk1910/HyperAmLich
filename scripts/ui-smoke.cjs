/** DOM-free smoke test; validates UI rendering, event normalization and HSV state. */
const fs=require('fs'),vm=require('vm'),assert=require('node:assert/strict'),path=require('path');
const file=path.resolve(__dirname,'../android/app/src/main/assets/app.js');
const html=fs.readFileSync(path.resolve(__dirname,'../android/app/src/main/assets/index.html'),'utf8');
class Element{
  constructor(){this.innerHTML='';this.textContent='';this.dataset={};this.value='';this.style={setProperty(){},getPropertyValue(){return ''}};
    this.classList={add(){},remove(){},contains(){return false},toggle(){}};this.scrollTop=0;}
  setAttribute(){}focus(){}getAttribute(){return null}
  addEventListener(){}getBoundingClientRect(){return {left:0,top:0,width:200,height:200}}setPointerCapture(){}
}
const elements=new Map();
function get(s){if(!elements.has(s))elements.set(s,new Element());return elements.get(s)}
const document={documentElement:{dataset:{}},querySelector:get,getElementById:id=>get('#'+id),querySelectorAll(){return []},
  addEventListener(){},createElement(){return new Element()}};
const storage=new Map();const window={matchMedia(){return {matches:false,addEventListener(){}}},addEventListener(){},confirm(){return true}};
const ctx=vm.createContext({window,document,localStorage:{getItem:k=>storage.get(k)||null,setItem:(k,v)=>storage.set(k,v)},
 Date,Intl,Math,JSON,Number,String,Array,Map,Set,RegExp,console,setInterval(){},setTimeout(){return 1},clearTimeout(){},requestAnimationFrame(){},
 URL,Blob,crypto:require('node:crypto').webcrypto});
const extraFile=path.resolve(__dirname,'../android/app/src/main/assets/reference-features.js');
vm.runInContext(fs.readFileSync(extraFile,'utf8'),ctx,{filename:extraFile});
vm.runInContext(fs.readFileSync(file,'utf8'),ctx,{filename:file});
const evalJS=s=>vm.runInContext(s,ctx);
assert(html.includes('Content-Security-Policy'));
assert(html.includes('picker-sv')&&html.includes('picker-hue')&&html.includes('picker-hex'));
assert(get('#screen').innerHTML.includes('hero-v2'));
assert(!get('#screen').innerHTML.includes('Giữ trọn nhịp sống Việt'));
assert.equal((get('#bottom-nav').innerHTML.match(/data-nav=/g)||[]).length,5);
evalJS('showTab("events")');
assert(get('#screen').innerHTML.includes('Sự kiện & nhắc lịch'));
assert(get('#screen').innerHTML.includes('data-cfg="reminderTime1"'));
assert(get('#screen').innerHTML.includes('data-cfg="reminderTime2"'));
evalJS('events.push(regularizeEvent({id:"safe",title:"<img src=x onerror=alert(1)>",calendar:"lunar",day:15,month:8,leads:[0,3,7]}));render()');
assert(get('#screen').innerHTML.includes('&lt;img src=x onerror=alert(1)&gt;'));
assert(!get('#screen').innerHTML.includes('<img src=x onerror=alert(1)>'));
assert.equal(evalJS('events[0].leads.length'),3);
assert.equal(evalJS('regularizeEvent({title:"Old",calendar:"lunar",day:1,month:1,lead:7}).leads[0]'),7);
// v0.6.8 groups the widget catalog behind two explicit navigation levels.
// Verify the default utility group first, then navigate to each widget subtab.
for(const tab of ['calendar','convert','good','widget']){
  evalJS(`showTab('${tab}')`);
  assert(get('#screen').innerHTML.length>100,tab);
}
assert(get('#screen').innerHTML.includes('data-action="utility-group"'));
assert(get('#screen').innerHTML.includes('data-group="appearance"'));
assert(!get('#screen').innerHTML.includes('id="widget-style-select"'),
  'Widget configuration must not render in the default lookup group');

evalJS('handleAction({dataset:{action:"utility-group",group:"appearance"}})');
assert.equal(evalJS('st.utilityGroup'),'appearance');
assert.equal(evalJS('st.widgetGroup'),'samples');
let widgetHTML=get('#screen').innerHTML;
assert.equal((widgetHTML.match(/<option value="(?:hero|month|agenda|lunar|minimal|weather|classic|neon|week|month_pro|forecast)"/g)||[]).length,11);
assert(widgetHTML.includes('id="widget-style-select"'));
assert(widgetHTML.includes('data-action="widget-style-step"'));
assert(widgetHTML.includes('data-action="pin-widget"'));
assert(widgetHTML.includes('data-group="colors"'));
assert(widgetHTML.includes('data-group="system"'));
assert(!widgetHTML.includes('class="widget-color'));

evalJS('cfg.widgetStyle="month";render()');
assert(get('#screen').innerHTML.includes('wp-month-grid'));
assert(get('#screen').innerHTML.includes('data-offset="-12"'));
assert(get('#screen').innerHTML.includes('data-offset="12"'));
evalJS('cfg.widgetStyle="month_pro";render()');
assert(get('#screen').innerHTML.includes('wp-pro-hero'));
assert(!get('#screen').innerHTML.includes('wp-live-clock'));
evalJS('cfg.widgetStyle="hero";cfg.widgetColor="#E3F4ED";cfg.widgetOpacity=0;cfg.widgetTransparent=true;render()');
assert(get('#screen').innerHTML.includes('rgba(227,244,237,0)'));

// Options moved to a separate nested view; validate them where they are actually rendered.
evalJS('handleAction({dataset:{action:"widget-group",group:"colors"}})');
assert.equal(evalJS('st.widgetGroup'),'colors');
widgetHTML=get('#screen').innerHTML;
assert(widgetHTML.includes('data-action="open-color-picker"'));
assert(widgetHTML.includes('data-cfg="widgetOpacity"'));
assert(widgetHTML.includes('data-cfg="widgetTransparent"'));
assert(widgetHTML.includes('data-action="widget-apply-all"'));
assert(widgetHTML.includes('data-action="widget-reference-preset"'));
assert(widgetHTML.includes('data-cfg="city"'));

evalJS('handleAction({dataset:{action:"widget-group",group:"system"}})');
assert.equal(evalJS('st.widgetGroup'),'system');
widgetHTML=get('#screen').innerHTML;
assert(widgetHTML.includes('data-action="app-theme"'));
assert(widgetHTML.includes('data-action="export"'));
assert(widgetHTML.includes('data-action="import"'));
assert(widgetHTML.includes('data-action="settings"'));
assert(!widgetHTML.includes('id="widget-style-select"'),
  'Other widget settings must not render the hidden catalog');
// Keep the HSV tests independent of the selected group.
assert.equal(evalJS('hsvToHex(0,1,1)'),'#FF0000');
assert.equal(evalJS('hsvToHex(120,1,1)'),'#00FF00');
assert.equal(evalJS('hsvToHex(240,1,1)'),'#0000FF');
assert.equal(evalJS('hexToHsv("#84430F").h>0'),true);
evalJS('openColorPicker()');assert.equal(get('#picker-hex').value,'#E3F4ED');
console.log('PASS: 5 tabs, grouped widget navigation (samples/colors/system), 11 styles, reminders, HSV, opacity, escaping.');
