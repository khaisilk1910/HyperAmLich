//! Additional almanac data for the existing Rust calendar API.
//! Astronomical solar-term calculation is approximate at local VN day precision.
//! Auspicious hours are a *traditional* table indexed by the day's earthly branch.
//! No runtime I/O, user identifiers, proprietary data or app assets.
use super::{Solar, CHI, T};

const TERMS: [&str; 24] = [
    "Xuân phân", "Thanh minh", "Cốc vũ", "Lập hạ", "Tiểu mãn", "Mang chủng",
    "Hạ chí", "Tiểu thử", "Đại thử", "Lập thu", "Xử thử", "Bạch lộ",
    "Thu phân", "Hàn lộ", "Sương giáng", "Lập đông", "Tiểu tuyết", "Đại tuyết",
    "Đông chí", "Tiểu hàn", "Đại hàn", "Lập xuân", "Vũ thủy", "Kinh trập",
];
// Pairs of day branches Tý/Ngọ, Sửu/Mùi, ... Tỵ/Hợi.
const GOOD_HOURS: [[usize; 6]; 6] = [
    [0, 1, 3, 6, 8, 9],
    [2, 3, 5, 8, 10, 11],
    [0, 1, 4, 5, 7, 10],
    [0, 2, 3, 6, 7, 9],
    [2, 4, 5, 8, 9, 11],
    [1, 4, 6, 7, 10, 11],
];

pub(crate) fn hours_json(day_branch: usize) -> String {
    let parts = GOOD_HOURS[day_branch % 6].iter().map(|&branch| {
        let start = if branch == 0 { 23 } else { 2 * branch - 1 };
        let end = if branch == 0 { 1 } else { 2 * branch + 1 };
        format!(r#"{{"branch":"{}","from":"{:02}:00","to":"{:02}:00"}}"#,
            CHI[branch], start, end)
    }).collect::<Vec<_>>();
    format!("[{}]", parts.join(","))
}

// Apparent solar ecliptic longitude; low-precision Meeus/Ho Ngoc Duc polynomial.
// jd is a Julian date in UTC. Angle increases continuously in the tropical zodiac.
fn longitude_deg(jd: f64) -> f64 {
    let t = (jd - 2451545.0) / 36525.0;
    let m = (357.5291 + 35999.0503*t - 0.0001559*t*t - 0.00000048*t*t*t).to_radians();
    let l0 = 280.46645 + 36000.76983*t + 0.0003032*t*t;
    let delta = (1.9146 - 0.004817*t - 0.000014*t*t)*m.sin()
        + (0.019993 - 0.000101*t)*(2.0*m).sin()
        + 0.00029*(3.0*m).sin();
    (l0 + delta).rem_euclid(360.0)
}
fn sector_at_vietnam_midnight(jdn: i64) -> usize {
    let jd = jdn as f64 - 0.5 - T/24.0;
    (longitude_deg(jd) / 15.0).floor() as usize % 24
}

pub(crate) fn solar_term_json(solar: Solar) -> String {
    let first = sector_at_vietnam_midnight(solar.jd());
    let after = sector_at_vietnam_midnight(solar.jd()+1);
    // The date of a term transition is the civil date during which the Sun crosses 15 degrees.
    let starts_today = first != after;
    let active = if starts_today { after } else { first };
    let mut next_day = 0_i64;
    let mut next_idx = (active+1)%24;
    for offset in 1..=22_i64 {
        let a = sector_at_vietnam_midnight(solar.jd()+offset);
        let b = sector_at_vietnam_midnight(solar.jd()+offset+1);
        if a != b { next_day=offset;next_idx=b;break; }
    }
    let next = super::date_from_jd(solar.jd()+next_day);
    format!(r#"{{"name":"{}","startsToday":{},"nextName":"{}","nextDate":"{:04}-{:02}-{:02}","daysUntilNext":{}}}"#,
        TERMS[active], starts_today, TERMS[next_idx], next.year, next.month, next.day, next_day)
}

#[cfg(test)] mod tests {
    use super::*;
    #[test] fn six_good_hours_for_every_branch() {
        for day in 0..12 {
            let hours = hours_json(day);
            assert_eq!(hours.matches("\"branch\"").count(), 6);
            assert_eq!(hours_json(day), hours_json((day+6)%12));
        }
        assert!(hours_json(0).contains(r#""branch":"Tý","from":"23:00","to":"01:00""#));
    }
    #[test] fn solar_terms_seasonal_regression() {
        let spring=(18..=22).any(|d|solar_term_json(Solar{day:d,month:3,year:2026}).contains("\"startsToday\":true")
            && solar_term_json(Solar{day:d,month:3,year:2026}).contains("Xuân phân"));
        let winter=(20..=23).any(|d|solar_term_json(Solar{day:d,month:12,year:2026}).contains("\"startsToday\":true")
            && solar_term_json(Solar{day:d,month:12,year:2026}).contains("Đông chí"));
        assert!(spring && winter);
    }
}
