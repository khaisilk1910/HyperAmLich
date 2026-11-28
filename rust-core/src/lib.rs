//! Vietnamese lunar calendar. Time zone is fixed to UTC+07:00.
//! Astronomy follows the astronomical approximations popularized by Ho Ngoc Duc.
//! Day quality/auspiciousness is folk reference data, not a scientific prediction.
//! No dependencies, no filesystem, network, globals, unsafe calendar algorithms.
use std::{ffi::{CString, c_char}, f64::consts::PI};
mod events;
mod almanac;

const T: f64 = 7.0;
const CAN: [&str; 10] = ["Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý"];
const CHI: [&str; 12] = ["Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"];
const WD: [&str; 7] = ["Chủ nhật", "Thứ hai", "Thứ ba", "Thứ tư", "Thứ năm", "Thứ sáu", "Thứ bảy"];
const STAR: [(&str, bool); 12] = [
    ("Thanh Long", true), ("Minh Đường", true), ("Thiên Hình", false),
    ("Chu Tước", false), ("Kim Quỹ", true), ("Bảo Quang", true),
    ("Bạch Hổ", false), ("Ngọc Đường", true), ("Thiên Lao", false),
    ("Huyền Vũ", false), ("Tư Mệnh", true), ("Câu Trận", false)
];
// (12 trực, reference score, suitable activities, avoid activities).
const TRUC: [(&str, i32, &str, &str); 12] = [
    ("Kiến",0,"x","d"), ("Trừ",1,"n",""), ("Mãn",1,"kn",""),
    ("Bình",0,"x",""), ("Định",1,"ckn",""), ("Chấp",0,"d","x"),
    ("Phá",-1,"","ckdxn"), ("Nguy",-1,"","dxk"),
    ("Thành",1,"ckndx",""), ("Thu",0,"","x"),
    ("Khai",1,"kdcx",""), ("Bế",-1,"","kcxd")
];

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Solar { pub day:i32, pub month:i32, pub year:i32 }
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Lunar { pub day:i32, pub month:i32, pub year:i32, pub leap:bool }
impl Solar {
    pub fn valid(self) -> bool {
        (1900..=2100).contains(&self.year) && (1..=12).contains(&self.month)
           && self.day>=1 && self.day<=days_in_month(self.year,self.month)
    }
    pub fn jd(self) -> i64 { jd_from_date(self.day, self.month, self.year) }
}
fn days_in_month(y:i32, m:i32)->i32 {
    if m==2 { if y%4==0&&(y%100!=0||y%400==0){29}else{28} }
    else if [4,6,9,11].contains(&m){30}else{31}
}
fn jd_from_date(d:i32,m:i32,y:i32)->i64 {
    let a=(14-m).div_euclid(12);let yy=y+4800-a;let mm=m+12*a-3;
    (d+(153*mm+2)/5+365*yy+yy/4-yy/100+yy/400-32045) as i64
}
fn date_from_jd(jd:i64)->Solar {
    // Proleptic Gregorian inverse, valid well beyond supported 1900..2100 window.
    let a=jd+32044;
    let b=(4*a+3)/146097;
    let c=a-(146097*b)/4;
    let d=(4*c+3)/1461;
    let e=c-(1461*d)/4;
    let m=(5*e+2)/153;
    Solar{day:(e-(153*m+2)/5+1) as i32,month:(m+3-12*(m/10)) as i32,year:(100*b+d-4800+m/10) as i32}
}
fn moon(k:i64)->f64 {
    let t=k as f64/1236.85;let t2=t*t;let t3=t2*t;let rad=PI/180.0;
    let mut j=2415020.75933+29.53058868*k as f64+0.0001178*t2-0.000000155*t3;
    j+=0.00033*((166.56+132.87*t-0.009173*t2)*rad).sin();
    let m=359.2242+29.10535608*k as f64-0.0000333*t2-0.00000347*t3;
    let mp=306.0253+385.81691806*k as f64+0.0107306*t2+0.00001236*t3;
    let f=21.2964+390.67050646*k as f64-0.0016528*t2-0.00000239*t3;
    let mut c=(0.1734-0.000393*t)*(m*rad).sin()+0.0021*(2.0*m*rad).sin();
    // Meeus / Ho Ngoc Duc new-moon correction: the sin(2*Mpr) term is
    // POSITIVE. A negative sign moves the 2023 leap-2 month start to 21/03.
    c-=0.4068*(mp*rad).sin();
    c+=0.0161*(2.0*mp*rad).sin();
    c-=0.0004*(3.0*mp*rad).sin();
    c+=0.0104*(2.0*f*rad).sin()-0.0051*((m+mp)*rad).sin();
    c-=0.0074*((m-mp)*rad).sin();
    c+=0.0004*((2.0*f+m)*rad).sin();
    c-=0.0004*((2.0*f-m)*rad).sin();
    c-=0.0006*((2.0*f+mp)*rad).sin();
    c+=0.001*((2.0*f-mp)*rad).sin();
    c+=0.0005*((2.0*mp+m)*rad).sin();
    let dt=if t< -11.0 {0.001+0.000839*t+0.0002261*t2-0.00000845*t3-0.000000081*t*t3}
           else {-0.000278+0.000265*t+0.000262*t2};
    j+c-dt
}
fn new_moon_day(k:i64)->i64 {(moon(k)+0.5+T/24.0).floor() as i64}
fn sun_longitude(jd:i64)->i64 {
    let t=(jd as f64-2451545.5-T/24.0)/36525.0;let t2=t*t;
    let m=357.5291+35999.0503*t-0.0001559*t2-0.00000048*t*t2;
    let l0=280.46645+36000.76983*t+0.0003032*t2;
    let delta=(1.9146-0.004817*t-0.000014*t2)*(m*PI/180.0).sin()
        +(0.019993-0.000101*t)*(2.0*m*PI/180.0).sin()
        +0.00029*(3.0*m*PI/180.0).sin();
    let l=(l0+delta)*PI/180.0;
    (l.rem_euclid(2.0*PI)/PI*6.0).floor() as i64
}
fn lunar_month_11(y:i32)->i64 {
    let off=jd_from_date(31,12,y)-2415021;
    let k=(off as f64/29.530588853).floor() as i64;
    let mut nm=new_moon_day(k);
    if sun_longitude(nm)>=9{nm=new_moon_day(k-1)}
    nm
}
fn leap_month_offset(a:i64)->i64 {
    let k=((a as f64-2415021.076998695)/29.530588853+0.5).floor() as i64;
    let mut i=1;let mut arc=sun_longitude(new_moon_day(k+i));
    loop {
        let last=arc;i+=1;arc=sun_longitude(new_moon_day(k+i));
        if arc==last||i>=14{break}
    }
    i-1
}

pub fn solar_to_lunar(s:Solar)->Option<Lunar> {
    if !s.valid(){return None;}
    let dn=s.jd();let k=((dn as f64-2415021.076998695)/29.530588853).floor() as i64;
    let mut month_start=new_moon_day(k+1);
    if month_start>dn{month_start=new_moon_day(k);}
    let mut a=lunar_month_11(s.year);let mut b=a;
    let mut lunar_year;
    if a>=month_start{lunar_year=s.year;a=lunar_month_11(s.year-1);}
    else{lunar_year=s.year+1;b=lunar_month_11(s.year+1);}
    let lunar_day=(dn-month_start+1) as i32;
    let diff=((month_start-a) as f64/29.0).floor() as i32;
    let mut lunar_month=diff+11;let mut leap=false;
    if b-a>365 {
        let leap_off=leap_month_offset(a) as i32;
        if diff>=leap_off{
            lunar_month=diff+10;
            if diff==leap_off {leap=true;}
        }
    }
    if lunar_month>12{lunar_month-=12;}
    if lunar_month>=11&&diff<4{lunar_year-=1;}
    Some(Lunar{day:lunar_day,month:lunar_month,year:lunar_year,leap})
}

/// Direct inverse lookup: no arbitrary 400-day cutoff. A matching leap month is explicit.
pub fn lunar_to_solar(l:Lunar)->Option<Solar> {
    if !(1900..=2100).contains(&l.year)||!(1..=12).contains(&l.month)||!(1..=30).contains(&l.day){return None;}
    let (a,b)=if l.month<11 {(lunar_month_11(l.year-1),lunar_month_11(l.year))}
              else {(lunar_month_11(l.year),lunar_month_11(l.year+1))};
    let k=((a as f64-2415021.076998695)/29.530588853+0.5).floor() as i64;
    let mut off=(l.month-11).rem_euclid(12) as i64;
    if b-a>365 {
        let leap_off=leap_month_offset(a);
        let leap_month=(leap_off as i32-2).rem_euclid(12);
        if l.leap&&l.month!=leap_month{return None;}
        if l.leap||off>=leap_off{off+=1;}
    }else if l.leap{return None;}
    let month_start=new_moon_day(k+off);
    let s=date_from_jd(month_start+l.day as i64-1);
    if solar_to_lunar(s)==Some(l){Some(s)}else{None}
}

fn year_name(y:i32)->String{format!("{} {}",CAN[(y+6).rem_euclid(10) as usize],CHI[(y+8).rem_euclid(12) as usize])}
fn activity_names(s:&str)->String {
    let mut out=Vec::new();
    for c in s.chars(){out.push(match c {'c'=>"Cưới hỏi",'k'=>"Khai trương",'d'=>"Động thổ",'x'=>"Xuất hành",'n'=>"Nhập trạch",_=>""});}
    if out.is_empty(){"Không có".into()}else{out.join(", ")}
}
fn holiday(s:Solar,l:Lunar)->&'static str {
    match (s.day,s.month) {
        (1,1)=>return "Tết Dương lịch",(30,4)=>return "Ngày Giải phóng miền Nam",
        (1,5)=>return "Quốc tế Lao động",(2,9)=>return "Quốc khánh Việt Nam",
        (8,3)=>return "Quốc tế Phụ nữ",(20,10)=>return "Ngày Phụ nữ Việt Nam",
        (20,11)=>return "Ngày Nhà giáo Việt Nam",(22,12)=>return "Ngày thành lập Quân đội nhân dân Việt Nam",_=>()
    }
    if !l.leap {
        match (l.day,l.month){
            (1,1)=>"Tết Nguyên Đán",(2,1)=>"Mùng 2 Tết",(3,1)=>"Mùng 3 Tết",
            (15,1)=>"Tết Nguyên Tiêu",(10,3)=>"Giỗ Tổ Hùng Vương",
            (15,4)=>"Lễ Phật Đản (âm lịch)",(5,5)=>"Tết Đoan Ngọ",
            (15,7)=>"Lễ Vu Lan",(15,8)=>"Tết Trung Thu",
            (23,12)=>"Ông Công Ông Táo",_=>""
        }
    }else{""}
}
fn day_json_obj(s:Solar)->String {
    let Some(l)=solar_to_lunar(s) else{return "null".to_string()};
    let jd=s.jd();let cd=(jd+1).rem_euclid(12) as usize;
    let star_idx=((cd as i32 - ((l.month-1).rem_euclid(6)*2))+12).rem_euclid(12) as usize;
    let tr_idx=((cd as i32 - ((l.month+1).rem_euclid(12)))+12).rem_euclid(12) as usize;
    let star=STAR[star_idx];let tr=TRUC[tr_idx];
    let mut score=(if star.1{2}else{-1})+tr.1;
    let mut tags=Vec::new();
    if [3,7,13,18,22,27].contains(&l.day){score-=2;tags.push("Tam Nương");}
    if [5,14,23].contains(&l.day){score-=2;tags.push("Nguyệt Kỵ");}
    let label=if score>=3{"Rất tốt"}else if score>=2{"Tốt"}else if score>=0{"Bình thường"}else{"Cần cân nhắc"};
    let weekday=(jd+1).rem_euclid(7) as usize;
    let day_can_chi=format!("{} {}",CAN[(jd+9).rem_euclid(10) as usize], CHI[cd]);
    let month_can_chi=format!("{} {}",CAN[(l.year*12+l.month+3).rem_euclid(10) as usize],CHI[(l.month+1).rem_euclid(12) as usize]);
    let good_hours=almanac::hours_json(cd);
    let solar_term=almanac::solar_term_json(s);
    let xung_chi=CHI[(cd+6)%12];
    let tags_json=tags.iter().map(|x|format!("\"{}\"",x)).collect::<Vec<_>>().join(",");
    format!(concat!("{{\"solar\":{{\"day\":{},\"month\":{},\"year\":{},\"weekday\":\"{}\",\"weekdayIndex\":{}}},",
         "\"lunar\":{{\"day\":{},\"month\":{},\"year\":{},\"leap\":{},\"yearName\":\"{}\"}},",
         "\"dayCanChi\":\"{}\",\"monthCanChi\":\"{}\",\"star\":\"{}\",\"hoangDao\":{},",
         "\"truc\":\"{}\",\"score\":{},\"label\":\"{}\",\"suitable\":\"{}\",\"avoid\":\"{}\",",
         "\"suitableCodes\":\"{}\",\"avoidCodes\":\"{}\",\"tags\":[{}],\"holiday\":\"{}\",\"goodHours\":{},\"solarTerm\":{},\"xungChi\":\"{}\"}}"),
        s.day,s.month,s.year,WD[weekday],weekday,
        l.day,l.month,l.year,l.leap,year_name(l.year),
        day_can_chi,month_can_chi,star.0,star.1,tr.0,score,label,activity_names(tr.2),activity_names(tr.3),tr.2,tr.3,tags_json,holiday(s,l),good_hours,solar_term,xung_chi)
}
fn day_json(y:i32,m:i32,d:i32)->String{day_json_obj(Solar{day:d,month:m,year:y})}
fn month_json(y:i32,m:i32)->String {
    if !(1900..=2100).contains(&y)||!(1..=12).contains(&m){return "[]".into();}
    let mut rows=Vec::new();
    for d in 1..=days_in_month(y,m){rows.push(day_json(y,m,d));}
    format!("[{}]",rows.join(","))
}
fn convert_json(d:i32,m:i32,y:i32,mode:i32)->String {
    let mut out=Vec::new();
    for leap in [false,true] {
        if mode==0&&leap||mode==1&&!leap{continue;}
        if let Some(s)=lunar_to_solar(Lunar{day:d,month:m,year:y,leap}){
            out.push(format!("{{\"day\":{},\"month\":{},\"year\":{},\"leap\":{}}}",s.day,s.month,s.year,leap));
        }
    }
    format!("{{\"ok\":{},\"dates\":[{}]}}",!out.is_empty(),out.join(","))
}
fn range_json(y:i32,m:i32,d:i32,count:i32)->String {
    let first=Solar{day:d,month:m,year:y};
    if !first.valid()||!(1..=90).contains(&count){return "[]".into();}
    let mut out=Vec::new();
    for i in 0..count {
        let s=date_from_jd(first.jd()+i as i64);
        if s.valid(){out.push(day_json_obj(s));}
    }
    format!("[{}]",out.join(","))
}
fn return_c(s:String)->*mut c_char {
    CString::new(s).expect("generated JSON never contains NUL").into_raw()
}
/// JNI C shim owns the returned pointer and must call hyper_free_string once.
#[no_mangle]pub extern "C" fn hyper_day_json(y:i32,m:i32,d:i32)->*mut c_char{return_c(day_json(y,m,d))}
#[no_mangle]pub extern "C" fn hyper_month_json(y:i32,m:i32)->*mut c_char{return_c(month_json(y,m))}
#[no_mangle]pub extern "C" fn hyper_convert_json(d:i32,m:i32,y:i32,mode:i32)->*mut c_char{return_c(convert_json(d,m,y,mode))}
#[no_mangle]pub extern "C" fn hyper_range_json(y:i32,m:i32,d:i32,count:i32)->*mut c_char{return_c(range_json(y,m,d,count))}
#[no_mangle]pub unsafe extern "C" fn hyper_free_string(ptr:*mut c_char){if !ptr.is_null(){drop(CString::from_raw(ptr));}}

/// UTF-8 input as byte array (not JNI Modified UTF-8); emoji are preserved.
/// The C JNI shim checks length and lifetime of the borrowed Java byte array.
#[no_mangle]
pub unsafe extern "C" fn hyper_normalize_state_json(bytes:*const u8, len:usize)->*mut c_char {
    if bytes.is_null() || len>262_144 {return return_c(r#"{"ok":false,"error":"Dữ liệu quá lớn"}"#.to_string());}
    let src=std::slice::from_raw_parts(bytes,len);
    let json=match std::str::from_utf8(src) {Ok(v)=>events::normalize_result(v),Err(_)=>r#"{"ok":false,"error":"UTF-8 không hợp lệ"}"#.into()};
    return_c(json)
}
#[no_mangle]
pub unsafe extern "C" fn hyper_schedule_json(bytes:*const u8,len:usize,y:i32,m:i32,d:i32,horizon:i32)->*mut c_char {
    if bytes.is_null() || len>262_144 {return return_c(r#"{"ok":false,"error":"Dữ liệu quá lớn"}"#.to_string());}
    let src=std::slice::from_raw_parts(bytes,len);
    let json=match std::str::from_utf8(src) {Ok(v)=>events::schedule_result(v,y,m,d,horizon),Err(_)=>r#"{"ok":false,"error":"UTF-8 không hợp lệ"}"#.into()};
    return_c(json)
}

#[cfg(test)] mod tests{
    use super::*;
    #[test]fn tet_reference(){
        for (d,m,y) in [(22,1,2023),(10,2,2024),(29,1,2025),(17,2,2026),(6,2,2027)] {
            let l=solar_to_lunar(Solar{day:d,month:m,year:y}).unwrap();
            assert_eq!(l,Lunar{day:1,month:1,year:y,leap:false});
        }
    }
    // The March 2023 new moon occurs just after local midnight in Viet Nam.
    // A wrong sign on the second Moon-anomaly harmonic shifts it to 21 March
    // and falsely identifies February 2023 as lunar leap month 1.
    #[test]fn leap_february_2023_reference(){
        let before=solar_to_lunar(Solar{day:21,month:3,year:2023}).unwrap();
        assert_eq!(before,Lunar{day:30,month:2,year:2023,leap:false});
        let first=Solar{day:22,month:3,year:2023};
        let leap=Lunar{day:1,month:2,year:2023,leap:true};
        assert_eq!(solar_to_lunar(first),Some(leap));
        assert_eq!(lunar_to_solar(leap),Some(first));
        assert_eq!(solar_to_lunar(Solar{day:20,month:2,year:2023}),
                   Some(Lunar{day:1,month:2,year:2023,leap:false}));
    }
    #[test]fn year_end_no_400_day_limit(){
        let s=lunar_to_solar(Lunar{day:29,month:12,year:2026,leap:false}).unwrap();
        assert_eq!(s,Solar{day:5,month:2,year:2027});
    }
    #[test]fn roundtrip_all_days_2020_to_2030(){
        for year in 2020..=2030{for month in 1..=12{for day in 1..=days_in_month(year,month){
            let s=Solar{day,month,year};let l=solar_to_lunar(s).unwrap();
            assert_eq!(lunar_to_solar(l),Some(s),"{s:?} {l:?}");
        }}}
    }
    #[test]fn reject_invalid_days(){
        assert_eq!(solar_to_lunar(Solar{day:31,month:2,year:2026}),None);
        assert!(lunar_to_solar(Lunar{day:31,month:1,year:2026,leap:false}).is_none());
        assert_eq!(day_json(2026,2,31),"null");
    }
    #[test]fn gregorian_roundtrip(){for y in 1900..=2100{for m in 1..=12{let s=Solar{day:15,month:m,year:y}; assert_eq!(date_from_jd(s.jd()),s);}}}
    #[test]fn conversion_json_cases(){assert!(convert_json(29,12,2026,0).contains("\"day\":5,\"month\":2,\"year\":2027"));}
}
