//! Strict single-month period isolation matching VaultLedger's Kotlin `FormatUtils`.
//! No filter (`Day`, `Week`, `Month`, `LastMonth`) can ever include dates from another month.

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum PeriodFilter {
    Day,
    Week,
    Month,
    LastMonth,
    Months6,
    Year,
    All,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord)]
pub struct SimpleDate {
    pub year: i32,
    pub month: u32,
    pub day: u32,
}

impl SimpleDate {
    pub fn parse_iso(raw: &str) -> Option<Self> {
        let s = raw.trim();
        if s.len() < 10 {
            return None;
        }
        let bytes = s.as_bytes();
        if bytes[4] != b'-' || bytes[7] != b'-' {
            return None;
        }
        let year: i32 = s[0..4].parse().ok()?;
        let month: u32 = s[5..7].parse().ok()?;
        let day: u32 = s[8..10].parse().ok()?;
        if !(1..=12).contains(&month) {
            return None;
        }
        let max_day = days_in_month(year, month);
        if day < 1 || day > max_day {
            return None;
        }
        Some(Self { year, month, day })
    }

    pub fn month_key(self) -> (i32, u32) {
        (self.year, self.month)
    }

    pub fn previous_month_key(self) -> (i32, u32) {
        if self.month == 1 {
            (self.year - 1, 12)
        } else {
            (self.year, self.month - 1)
        }
    }

    pub fn minus_months(self, months: u32) -> Self {
        let total = self.year * 12 + (self.month as i32 - 1) - (months as i32);
        let new_year = total.div_euclid(12);
        let new_month = (total.rem_euclid(12) + 1) as u32;
        let clamped_day = self.day.min(days_in_month(new_year, new_month));
        Self {
            year: new_year,
            month: new_month,
            day: clamped_day,
        }
    }

    /// Clamps 7-day lookback to day 1 of the current month so `PeriodFilter::Week`
    /// never pulls previous-month records into the current month.
    pub fn week_start_clamped_to_month(self) -> Self {
        let start_day = if self.day > 7 { self.day - 7 } else { 1 };
        Self {
            year: self.year,
            month: self.month,
            day: start_day,
        }
    }
}

pub fn parse_month_key(raw: &str) -> Option<(i32, u32)> {
    let s = raw.trim();
    if s.len() < 7 || s.as_bytes()[4] != b'-' {
        return None;
    }
    let year: i32 = s[0..4].parse().ok()?;
    let month: u32 = s[5..7].parse().ok()?;
    if !(1..=12).contains(&month) {
        return None;
    }
    Some((year, month))
}

/// Ensures past-month selection always resolves to a completed month strictly before `reference`.
pub fn resolve_past_month_key(selected: Option<&str>, reference: SimpleDate) -> (i32, u32) {
    let current = reference.month_key();
    match selected.and_then(parse_month_key) {
        Some(key) if key < current => key,
        _ => reference.previous_month_key(),
    }
}

/// Strict single-month check for `Day`/`Week`/`Month`/`LastMonth`, plus multi-month `Months6`/`Year`/`All`.
pub fn is_date_in_period(
    iso_date: &str,
    period: PeriodFilter,
    selected_past_month: Option<&str>,
    reference: SimpleDate,
) -> bool {
    if period == PeriodFilter::All {
        return !iso_date.trim().is_empty();
    }
    let date = match SimpleDate::parse_iso(iso_date) {
        Some(d) => d,
        None => return false,
    };
    match period {
        PeriodFilter::Day => date == reference,
        PeriodFilter::Week => {
            let start = reference.week_start_clamped_to_month();
            date.month_key() == reference.month_key() && date >= start && date <= reference
        }
        PeriodFilter::Month => date.month_key() == reference.month_key(),
        PeriodFilter::LastMonth => {
            let target = resolve_past_month_key(selected_past_month, reference);
            date.month_key() == target
        }
        PeriodFilter::Months6 => {
            let start = reference.minus_months(6);
            date >= start && date <= reference
        }
        PeriodFilter::Year => date.year == reference.year,
        PeriodFilter::All => true,
    }
}

fn is_leap_year(year: i32) -> bool {
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
}

fn days_in_month(year: i32, month: u32) -> u32 {
    match month {
        1 | 3 | 5 | 7 | 8 | 10 | 12 => 31,
        4 | 6 | 9 | 11 => 30,
        2 if is_leap_year(year) => 29,
        2 => 28,
        _ => 30,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn week_clamps_to_current_month_and_excludes_future() {
        let ref_date = SimpleDate { year: 2026, month: 4, day: 3 };
        assert!(!is_date_in_period("2026-03-31", PeriodFilter::Week, None, ref_date));
        assert!(!is_date_in_period("2026-03-29", PeriodFilter::Week, None, ref_date));
        assert!(is_date_in_period("2026-04-01", PeriodFilter::Week, None, ref_date));
        assert!(is_date_in_period("2026-04-03", PeriodFilter::Week, None, ref_date));
        assert!(!is_date_in_period("2026-04-05", PeriodFilter::Week, None, ref_date));
    }

    #[test]
    fn last_month_rejects_current_and_future_keys() {
        let ref_date = SimpleDate { year: 2026, month: 1, day: 15 };
        assert_eq!(resolve_past_month_key(Some("2026-01"), ref_date), (2025, 12));
        assert_eq!(resolve_past_month_key(Some("2026-06"), ref_date), (2025, 12));
        assert_eq!(resolve_past_month_key(Some("2025-10"), ref_date), (2025, 10));
    }

    #[test]
    fn months6_year_and_all_behave_accurately() {
        let ref_date = SimpleDate { year: 2026, month: 3, day: 15 };
        assert!(is_date_in_period("2025-09-15", PeriodFilter::Months6, None, ref_date));
        assert!(!is_date_in_period("2025-09-14", PeriodFilter::Months6, None, ref_date));
        assert!(is_date_in_period("2026-01-01", PeriodFilter::Year, None, ref_date));
        assert!(!is_date_in_period("2025-12-31", PeriodFilter::Year, None, ref_date));
        assert!(is_date_in_period("2021-05-01", PeriodFilter::All, None, ref_date));
    }
}
