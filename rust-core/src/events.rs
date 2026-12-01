//! Shared event validation, recurrence, and notification planning.
//! This entire domain layer lives in Rust; Android remains the sole owner of
//! AlarmManager, JobScheduler, runtime permissions, RemoteViews, and Intents.
use crate::{date_from_jd, days_in_month, solar_to_lunar, Lunar, Solar};
use serde_json::{json, Value};
use std::collections::{BTreeMap, HashSet};

const MAX_BYTES: usize = 262_144;
const MAX_EVENTS: usize = 1_000;
const MAX_TITLE_CHARS: usize = 180;
const CITIES: [&str; 7] = ["Hà Nội", "TP. Hồ Chí Minh", "Đà Nẵng", "Huế", "Cần Thơ", "Trà Vinh", "Nha Trang"];

fn first_i32(v: &Value, a: &str, b: &str, default: i32) -> i32 {
    v.get(a).or_else(|| v.get(b)).and_then(Value::as_i64)
        .and_then(|n| i32::try_from(n).ok()).unwrap_or(default)
}
fn first_string<'a>(v: &'a Value, a: &str, b: &str) -> &'a str {
    v.get(a).or_else(|| v.get(b)).and_then(Value::as_str).unwrap_or("")
}
fn bool_field(v: &Value, a: &str, b: &str, default: bool) -> bool {
    v.get(a).or_else(|| v.get(b)).and_then(Value::as_bool).unwrap_or(default)
}
fn normalize_event(v: &Value, index: usize, used: &mut HashSet<String>) -> Result<Value, String> {
    if !v.is_object() { return Err(format!("Sự kiện {} không phải đối tượng", index + 1)); }
    let title = first_string(v, "title", "t").trim();
    if title.is_empty() || title.chars().count() > MAX_TITLE_CHARS || title.chars().any(|ch| ch.is_control()) {
        return Err(format!("Tên sự kiện {} không hợp lệ", index + 1));
    }
    let calendar = match first_string(v, "calendar", "k") {
        "lunar" | "l" => "lunar", "solar" | "s" | "" => "solar",
        _ => return Err(format!("Loại lịch sự kiện {} không hợp lệ", index + 1)),
    };
    let day = first_i32(v, "day", "d", -1);
    let month = first_i32(v, "month", "m", -1);
    let year = first_i32(v, "year", "y", 2026);
    // Version 3 permits multiple reminders for one recurrence. Version 2 `lead`
    // is migrated without altering the date or losing existing notifications.
    let mut leads: Vec<i32> = if let Some(raw) = v.get("leads") {
        let arr = raw.as_array().ok_or_else(|| format!("Mốc nhắc sự kiện {} không hợp lệ",index+1))?;
        if arr.is_empty() || arr.len()>12 { return Err(format!("Cần 1–12 mốc nhắc sự kiện {}",index+1)); }
        let mut values=Vec::new();
        for x in arr {
            let num=x.as_i64().ok_or_else(|| format!("Mốc nhắc sự kiện {} phải là số nguyên",index+1))?;
            if !(0..=30).contains(&num) { return Err(format!("Mốc nhắc sự kiện {} vượt giới hạn",index+1)); }
            values.push(num as i32);
        }
        values
    } else { vec![first_i32(v,"lead","lead",0)] };
    leads.sort_unstable();leads.dedup();
    if leads.is_empty() || leads.len()>12 || leads.iter().any(|x| !(0..=30).contains(x)) {
        return Err(format!("Mốc nhắc sự kiện {} không hợp lệ", index+1));
    }
    let lead=leads[0];
    let repeat = bool_field(v, "repeat", "r", calendar == "lunar");
    if !(1900..=2100).contains(&year) || !(1..=12).contains(&month) || !(0..=30).contains(&lead) {
        return Err(format!("Ngày, năm hoặc hạn nhắc sự kiện {} không hợp lệ", index + 1));
    }
    if calendar == "lunar" {
        if !(1..=30).contains(&day) {
            return Err(format!("Ngày âm sự kiện {} không hợp lệ", index + 1));
        }
    } else {
        // Yearly recurring February 29 is valid and occurs only in leap years.
        let check_year = if repeat { 2024 } else { year };
        if day < 1 || day > days_in_month(check_year, month) {
            return Err(format!("Ngày dương sự kiện {} không hợp lệ", index + 1));
        }
    }
    let leap = match v.get("leap").and_then(Value::as_str).unwrap_or("normal") {
        "normal" => "normal", "leap" if calendar == "lunar" => "leap",
        "both" if calendar == "lunar" => "both", _ => "normal",
    };
    let raw_id = v.get("id").and_then(Value::as_str).unwrap_or("");
    let mut id = if raw_id.len() <= 70 && !raw_id.is_empty()
        && raw_id.bytes().all(|c| c.is_ascii_alphanumeric() || c == b'_' || c == b'-') {
        raw_id.to_owned()
    } else { format!("migrated_{}", index + 1) };
    if !used.insert(id.clone()) {
        id = format!("migrated_{}", index + 1);
        while !used.insert(id.clone()) { id.push('_'); }
    }
    Ok(json!({"id":id,"title":title,"calendar":calendar,"day":day,
        "month":month,"year":year,"repeat":repeat,"leap":leap,"lead":lead,"leads":leads}))
}

/// Normalizes BOTH version-2 native backups and old `ev`/`t`/`k` backups.
/// Avoids silently dropping malformed entries during an import.
pub fn normalize(raw: &str) -> Result<Value, String> {
    if raw.len() > MAX_BYTES { return Err("Dữ liệu quá lớn (tối đa 256 KB)".into()); }
    let input: Value = serde_json::from_str(raw).map_err(|_| "JSON không hợp lệ".to_owned())?;
    if !input.is_object() { return Err("Cấu trúc sao lưu không hợp lệ".into()); }
    let empty = Vec::new();
    let candidate = input.get("events").or_else(|| input.get("ev"));
    let raw_events = match candidate {
        Some(Value::Array(events)) => events,
        None if input.as_object().is_some_and(|obj| obj.is_empty()) => &empty,
        _ => return Err("Thiếu danh sách sự kiện".into()),
    };
    if raw_events.len() > MAX_EVENTS { return Err("Tối đa 1000 sự kiện".into()); }
    let mut seen = HashSet::new();
    let mut events = Vec::with_capacity(raw_events.len());
    for (i, item) in raw_events.iter().enumerate() {
        events.push(normalize_event(item, i, &mut seen)?);
    }
    let cfg = input.get("cfg").unwrap_or(&Value::Null);
    // Migration keeps legacy widgetTheme but new widgets use editable palettes and ten layouts.
    let widget_theme = cfg.get("widgetTheme").and_then(Value::as_str).unwrap_or("glass");
    let widget_theme = if ["glass", "jade", "dark", "classic", "clear", "liquid"].contains(&widget_theme) { widget_theme } else { "jade" };
    let app_material = cfg.get("appMaterial").and_then(Value::as_str).unwrap_or("jade");
    let app_material = if ["jade", "liquid"].contains(&app_material) {app_material} else {"jade"};
    let widget_style = cfg.get("widgetStyle").and_then(Value::as_str).unwrap_or("hero");
    let widget_style = if ["hero", "month", "agenda", "lunar", "minimal", "weather",
            "classic", "neon", "week", "month_pro"].contains(&widget_style) { widget_style } else { "hero" };
    let widget_color = cfg.get("widgetColor").and_then(Value::as_str).unwrap_or("#126F60");
    let widget_color = if widget_color.len()==7 && widget_color.as_bytes()[0] == b'#'
            && widget_color.as_bytes()[1..].iter().all(u8::is_ascii_hexdigit){ widget_color } else { "#126F60" };
    let widget_opacity=cfg.get("widgetOpacity").and_then(Value::as_i64).unwrap_or(94).clamp(0,100);
    let widget_transparent=cfg.get("widgetTransparent").and_then(Value::as_bool).unwrap_or(false);
    let widget_text=cfg.get("widgetText").and_then(Value::as_str).unwrap_or("auto");
    let widget_text=if ["auto", "light", "dark"].contains(&widget_text) {widget_text} else {"auto"};
    let theme = cfg.get("theme").and_then(Value::as_str).unwrap_or("auto");
    let theme = if ["auto", "light", "dark"].contains(&theme) { theme } else { "auto" };
    let city = cfg.get("city").and_then(Value::as_str).unwrap_or("Hà Nội");
    let city = if CITIES.contains(&city) { city } else { "Hà Nội" };
    let lead = cfg.get("lead").and_then(Value::as_i64).unwrap_or(1).clamp(0,7);
    let time1=normalize_time(cfg.get("reminderTime1").and_then(Value::as_str),"08:00");
    let time2=normalize_time(cfg.get("reminderTime2").and_then(Value::as_str),"19:00");
    let time2_enabled=cfg.get("reminderTime2Enabled").and_then(Value::as_bool).unwrap_or(true);
    Ok(json!({"version":2,"events":events,"cfg":{
        "m1":cfg.get("m1").and_then(Value::as_bool).unwrap_or(true),
        "ram":cfg.get("ram").and_then(Value::as_bool).unwrap_or(true),
        "lead":lead,"theme":theme,"appMaterial":app_material,"widgetTheme":widget_theme,"city":city,
        "widgetStyle":widget_style,"widgetColor":widget_color,"widgetOpacity":widget_opacity,
        "widgetTransparent":widget_transparent,"widgetText":widget_text,
        "reminderTime1":time1,"reminderTime2":time2,"reminderTime2Enabled":time2_enabled
    }}))
}
fn normalize_time(candidate: Option<&str>, fallback: &str) -> String {
    let Some(input)=candidate else {return fallback.into()};
    let bytes=input.as_bytes();
    if bytes.len()!=5 || bytes[2]!=b':' ||
        !bytes[0..2].iter().chain(bytes[3..5].iter()).all(u8::is_ascii_digit) {
        return fallback.into();
    }
    let hour=input[0..2].parse::<u8>().unwrap_or(255);
    let minute=input[3..5].parse::<u8>().unwrap_or(255);
    if hour>23 || minute>59 {return fallback.into()}
    format!("{hour:02}:{minute:02}")
}
fn schedule_for_state(state: &Value, start: Solar, horizon: i32) -> Result<Value, String> {
    if !start.valid() || !(1..=100).contains(&horizon) { return Err("Ngày bắt đầu hoặc thời hạn không hợp lệ".into()); }
    let events = state["events"].as_array().ok_or("Thiếu dữ liệu sự kiện")?;
    let cfg = &state["cfg"];
    let m1 = cfg["m1"].as_bool().unwrap_or(true);
    let ram = cfg["ram"].as_bool().unwrap_or(true);
    let default_lead = cfg["lead"].as_i64().unwrap_or(1).clamp(0,7) as i32;
    let mut by_day: BTreeMap<i32, Vec<String>> = BTreeMap::new();
    let mut items: Vec<Value> = Vec::new();
    for off in 0..(horizon + 30) {
        let solar = date_from_jd(start.jd() + i64::from(off));
        let Some(lunar) = solar_to_lunar(solar) else { break; };
        let mut add = |title: &str, lead: i32, icon: &str| {
            let remaining = off - lead;
            if !(0..horizon).contains(&remaining) { return; }
            let notify = date_from_jd(solar.jd() - i64::from(lead));
            let id = notify.year * 10_000 + notify.month * 100 + notify.day;
            let prefix = if lead == 0 { "Hôm nay: ".to_owned() }
                else { format!("Còn {lead} ngày: ") };
            let emoji=match icon {"moon" => if title.contains("rằm"){"🌕"}else{"🌙"},_=>"🎁"};
            by_day.entry(id).or_default().push(format!("{emoji} {prefix}{title}"));
            items.push(json!({"title":title,"lead":lead,"remaining":remaining,
                "actual":{"year":solar.year,"month":solar.month,"day":solar.day},
                "notifyDate":{"year":notify.year,"month":notify.month,"day":notify.day},
                "icon":icon}));
        };
        if m1 && lunar.day == 1 { add("Mùng 1 âm lịch", default_lead, "moon"); }
        if ram && lunar.day == 15 { add("Ngày rằm (15 âm lịch)", default_lead, "moon"); }
        for e in events {
            if event_matches(e, solar, lunar) {
                if let Some(title) = e["title"].as_str() {
                    if let Some(leads)=e["leads"].as_array() {
                        for raw in leads { if let Some(lead)=raw.as_i64() { add(title,lead.clamp(0,30) as i32,"bell"); } }
                    } else { add(title,e["lead"].as_i64().unwrap_or(0).clamp(0,30) as i32,"bell"); }
                }
            }
        }
    }
    items.sort_by(|a,b| {
        a["remaining"].as_i64().cmp(&b["remaining"].as_i64())
            .then_with(|| a["title"].as_str().cmp(&b["title"].as_str()))
    });
    // Keep Intent extras below OEM Binder limits for unusually busy dates.
    let first=cfg["reminderTime1"].as_str().unwrap_or("08:00");
    let second=cfg["reminderTime2"].as_str().unwrap_or("19:00");
    let mut times=vec![first.to_string()];
    if cfg["reminderTime2Enabled"].as_bool().unwrap_or(true) && second!=first {
        times.push(second.to_string());
    }
    times.sort();
    let mut alarms=Vec::new();
    for (day_id,lines) in by_day {
        const MAX_LINES:usize=12;
        let mut visible=lines.iter().take(MAX_LINES).cloned().collect::<Vec<_>>();
        if lines.len()>MAX_LINES {
            visible.push(format!("… và {} sự kiện khác (mở ứng dụng để xem)",lines.len()-MAX_LINES));
        }
        for (slot,time) in times.iter().enumerate() {
            let hour=time[0..2].parse::<i32>().unwrap_or(8);
            let minute=time[3..5].parse::<i32>().unwrap_or(0);
            alarms.push(json!({"id":day_id*10+(slot as i32)+1,
                "year":day_id/10_000,"month":(day_id/100)%100,"day":day_id%100,
                "hour":hour,"minute":minute,"time":time,
                "heading":"🌙 Hyper Lịch Âm · Nhắc sự kiện",
                "subtitle":format!("⏰ {} · {} nội dung",time,lines.len()),
                "text":visible.join("\n")}));
        }
    }
    Ok(json!({"ok":true,"alarms":alarms,"items":items}))
}
fn event_matches(e: &Value, s: Solar, l: Lunar) -> bool {
    let day = e["day"].as_i64().unwrap_or(-1);
    let month = e["month"].as_i64().unwrap_or(-1);
    if e["calendar"] == "lunar" {
        let policy = e["leap"].as_str().unwrap_or("normal");
        let matching_leap = match policy { "both"=>true, "leap"=>l.leap, _=>!l.leap };
        day == i64::from(l.day) && month == i64::from(l.month) && matching_leap
            && (e["repeat"].as_bool().unwrap_or(true) || e["year"].as_i64() == Some(i64::from(l.year)))
    } else {
        day == i64::from(s.day) && month == i64::from(s.month)
            && (e["repeat"].as_bool().unwrap_or(false) || e["year"].as_i64() == Some(i64::from(s.year)))
    }
}

pub fn normalize_result(raw: &str) -> String {
    match normalize(raw) {
        Ok(state) => json!({"ok":true,"state":state}).to_string(),
        Err(reason) => json!({"ok":false,"error":reason}).to_string(),
    }
}
pub fn schedule_result(raw: &str, y:i32, m:i32, d:i32, horizon:i32) -> String {
    match normalize(raw).and_then(|s| schedule_for_state(&s, Solar{day:d,month:m,year:y}, horizon)) {
        Ok(res) => res.to_string(), Err(reason) => json!({"ok":false,"error":reason}).to_string(),
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test] fn normalize_legacy() {
        let s = normalize(r#"{"ev":[{"t":"Sinh nhật","k":"l","d":15,"m":8,"y":2026}],"cfg":{}}"#).unwrap();
        assert_eq!(s["events"][0]["calendar"], "lunar");
        assert_eq!(s["events"][0]["title"], "Sinh nhật");
    }
    #[test] fn refuse_bad_date_and_control_chars() {
        assert!(normalize(r#"{"events":[{"title":"Sai","day":31,"month":2,"year":2026}]}"#).is_err());
        assert!(normalize(r#"{"events":[{"title":"Hi\u0000","day":1,"month":1,"year":2026}]}"#).is_err());
    }
    #[test] fn emoji_survives_rust_json() {
        let s=normalize(r#"{"events":[{"title":"Tết 🌙","calendar":"lunar","day":1,"month":1,"year":2026}]}"#).unwrap();
        assert_eq!(s["events"][0]["title"], "Tết 🌙");
    }
    #[test] fn leap_day_recurring_is_valid() {
        assert!(normalize(r#"{"events":[{"title":"Leap","calendar":"solar","day":29,"month":2,"year":2026,"repeat":true}]}"#).is_ok());
    }
    #[test] fn schedule_matches_known_lunar_new_year() {
        let raw=r#"{"events":[{"title":"Tết","calendar":"lunar","day":1,"month":1,"year":2026,"lead":1}],"cfg":{"m1":false,"ram":false}}"#;
        let obj:Value=serde_json::from_str(&schedule_result(raw,2026,2,15,6)).unwrap();
        assert_eq!(obj["ok"], true);
        assert_eq!(obj["alarms"][0]["id"],202602161);
        assert_eq!(obj["items"][0]["title"],"Tết");
    }
    #[test] fn multiple_leads_and_two_times_create_unique_alarms() {
        let raw=r#"{"events":[{"title":"Sinh nhật","calendar":"solar", "day":10,"month":12,"year":2026,"leads":[7,1,0]}],"cfg":{"m1":false,"ram":false,"reminderTime1":"07:20","reminderTime2":"21:45","reminderTime2Enabled":true}}"#;
        let data:Value=serde_json::from_str(&schedule_result(raw,2026,12,1,12)).unwrap();
        assert_eq!(data["ok"],true);
        assert_eq!(data["items"].as_array().unwrap().len(),3);
        assert_eq!(data["alarms"].as_array().unwrap().len(),6);
        assert_eq!(data["alarms"][0]["hour"],7);
        assert_eq!(data["alarms"][0]["minute"],20);
        assert_eq!(data["alarms"][1]["hour"],21);
        assert_eq!(data["alarms"][0]["id"],202612031);
        assert_eq!(data["alarms"][1]["id"],202612032);
    }
    #[test] fn legacy_single_lead_preserved_and_invalid_time_falls_back() {
        let clean=normalize(r#"{"events":[{"title":"Giỗ","calendar":"lunar","day":3,"month":5,"year":2026,"lead":7}],"cfg":{"reminderTime1":"32:66"}}"#).unwrap();
        assert_eq!(clean["events"][0]["leads"],json!([7]));
        assert_eq!(clean["cfg"]["reminderTime1"],"08:00");
    }
    #[test] fn lunar_leap_policy_only_matches_leap_month() {
        let raw=r#"{"events":[{"title":"Tháng hai nhuận","calendar":"lunar","day":1,"month":2,"year":2023,"leap":"leap"}],"cfg":{"m1":false,"ram":false}}"#;
        let v: Value=serde_json::from_str(&schedule_result(raw,2023,3,21,4)).unwrap();
        assert_eq!(v["items"][0]["notifyDate"]["day"],22);
        assert_eq!(v["items"][0]["notifyDate"]["month"],3);
        assert_eq!(v["items"][0]["title"],"Tháng hai nhuận");
        assert_eq!(v["items"][0]["actual"]["day"], 22);
        assert_eq!(v["items"][0]["actual"]["month"], 3);
        assert_eq!(v["items"].as_array().unwrap().len(), 1);
    }
    #[test] fn alarm_text_is_bounded() {
        let mut events=Vec::new();
        for n in 0..30 {events.push(json!({"id":format!("e{n}"),"title":format!("Sự kiện {n}"),
            "calendar":"solar","day":2,"month":1,"year":2027,"repeat":false,"lead":0}));}
        let state=json!({"events":events,"cfg":{"m1":false,"ram":false}}).to_string();
        let output:Value=serde_json::from_str(&schedule_result(&state,2027,1,1,3)).unwrap();
        let body=output["alarms"][0]["text"].as_str().unwrap();
        assert!(body.contains("18 sự kiện khác"));
    }
    #[test] fn widget_palette_and_style_round_trip() {
        let input=r##"{"events":[],"cfg":{"widgetStyle":"month_pro","widgetColor":"#DDBB66",
            "widgetOpacity":37,"widgetTransparent":true,"widgetText":"dark","city":"Trà Vinh"}}"##;
        let cfg=normalize(input).unwrap()["cfg"].clone();
        assert_eq!(cfg["widgetStyle"],"month_pro");
        assert_eq!(cfg["widgetColor"],"#DDBB66");
        assert_eq!(cfg["widgetOpacity"],37);
        assert_eq!(cfg["widgetTransparent"],true);
        assert_eq!(cfg["widgetText"],"dark");
    }
    #[test] fn widget_invalid_palettes_are_safely_replaced() {
        let input=r##"{"events":[],"cfg":{"widgetStyle":"<script>","widgetColor":"#GGGGGG",
            "widgetOpacity":500,"widgetText":"bad"}}"##;
        let cfg=normalize(input).unwrap()["cfg"].clone();
        assert_eq!(cfg["widgetStyle"],"hero");
        assert_eq!(cfg["widgetColor"],"#126F60");
        assert_eq!(cfg["widgetOpacity"],100);
        assert_eq!(cfg["widgetText"],"auto");
    }
    #[test] fn empty_config_no_events() {
        let s = schedule_result(r#"{"events":[],"cfg":{"m1":false,"ram":false}}"#,2026,11,27,30);
        let v: Value = serde_json::from_str(&s).unwrap();
        assert_eq!(v["alarms"].as_array().unwrap().len(), 0);
    }
}
