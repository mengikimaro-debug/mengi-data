use serde::{Deserialize, Serialize};
use vaultledger_core::Money;

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub enum AppLanguage {
    Sw,
    En,
}

impl AppLanguage {
    pub fn code(self) -> &'static str {
        match self {
            AppLanguage::Sw => "sw",
            AppLanguage::En => "en",
        }
    }

    pub fn from_code(raw: &str) -> Self {
        if raw.eq_ignore_ascii_case("en") {
            AppLanguage::En
        } else {
            AppLanguage::Sw
        }
    }
}

pub fn tr<'a>(lang: AppLanguage, sw: &'a str, en: &'a str) -> &'a str {
    match lang {
        AppLanguage::Sw => sw,
        AppLanguage::En => en,
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub enum DesktopThemeMode {
    Dark,
    Light,
}

impl DesktopThemeMode {
    pub fn code(self) -> &'static str {
        match self {
            DesktopThemeMode::Dark => "dark",
            DesktopThemeMode::Light => "light",
        }
    }

    pub fn from_code(raw: &str) -> Self {
        if raw.eq_ignore_ascii_case("light") {
            DesktopThemeMode::Light
        } else {
            DesktopThemeMode::Dark
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum NavTab {
    Dashboard,
    Wallet,
    Transactions,
    Bills,
    Invoices,
    Savings,
    NetworkFees,
    Settings,
}

pub const PAYMENT_CHANNELS: &[&str] = &[
    "M-Pesa",
    "Tigo Pesa",
    "Airtel Money",
    "HaloPesa",
    "Bank",
    "Cash",
];

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct TxnRecord {
    pub id: i64,
    pub is_income: bool,
    pub amount_cents: i64,
    pub category: String,
    pub party: String,
    pub channel: String,
    pub note: String,
    pub date_iso: String,
    pub is_household: bool,
}

impl TxnRecord {
    pub fn money(&self) -> Money {
        Money::from_cents(self.amount_cents as i128).non_negative()
    }
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct BillRecord {
    pub id: i64,
    pub payee: String,
    pub category: String,
    pub amount_cents: i64,
    pub due_date: String,
    pub paid: bool,
    pub paid_date: String,
    pub is_household: bool,
    pub channel: String,
}

impl BillRecord {
    pub fn money(&self) -> Money {
        Money::from_cents(self.amount_cents as i128).non_negative()
    }
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct InvoiceRecord {
    pub id: i64,
    pub number: String,
    pub customer: String,
    pub subtotal_cents: i64,
    pub discount_cents: i64,
    pub vat_rate_pct: f64,
    pub total_cents: i64,
    pub paid_cents: i64,
    pub issue_date: String,
    pub due_date: String,
}

impl InvoiceRecord {
    pub fn balance_cents(&self) -> i64 {
        (self.total_cents - self.paid_cents).max(0)
    }

    pub fn is_paid(&self) -> bool {
        self.balance_cents() == 0 && self.total_cents > 0
    }

    pub fn is_overdue(&self, today_iso: &str) -> bool {
        !self.is_paid() && !self.due_date.is_empty() && self.due_date.as_str() < today_iso
    }
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct SavingsGoal {
    pub id: i64,
    pub title: String,
    pub target_cents: i64,
    pub created_at: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct SavingsLogRecord {
    pub id: i64,
    pub goal_id: i64,
    pub is_deposit: bool,
    pub amount_cents: i64,
    pub note: String,
    pub date_iso: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct NetworkFeeRecord {
    pub id: i64,
    pub channel: String,
    pub fee_cents: i64,
    pub note: String,
    pub date_iso: String,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum HealthGrade {
    Excellent,
    Good,
    Caution,
    Critical,
}

impl HealthGrade {
    pub fn label(self, lang: AppLanguage) -> &'static str {
        match self {
            HealthGrade::Excellent => tr(lang, "Imara Sana", "Excellent"),
            HealthGrade::Good => tr(lang, "Nzuri", "Healthy"),
            HealthGrade::Caution => tr(lang, "Angalizo", "Watch"),
            HealthGrade::Critical => tr(lang, "Hatua Haraka", "Action"),
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum InsightSeverity {
    Positive,
    Info,
    Warning,
    Action,
}

#[derive(Debug, Clone)]
pub struct InsightItem {
    pub title_sw: String,
    pub title_en: String,
    pub detail_sw: String,
    pub detail_en: String,
    pub severity: InsightSeverity,
}

impl InsightItem {
    pub fn title(&self, lang: AppLanguage) -> &str {
        tr(lang, &self.title_sw, &self.title_en)
    }
    pub fn detail(&self, lang: AppLanguage) -> &str {
        tr(lang, &self.detail_sw, &self.detail_en)
    }
}

#[derive(Debug, Clone)]
pub struct BusinessHealthSnapshot {
    pub score: i32,
    pub grade: HealthGrade,
    pub is_empty: bool,
    pub profit_margin_pct: f64,
    pub collection_rate_pct: f64,
    pub cash_runway_months: f64,
    pub overdue_bills_count: usize,
    pub overdue_invoices_count: usize,
    pub insights: Vec<InsightItem>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct BackupBundle {
    pub version: String,
    pub exported_at: String,
    pub currency: String,
    pub transactions: Vec<TxnRecord>,
    pub bills: Vec<BillRecord>,
    pub invoices: Vec<InvoiceRecord>,
    pub savings_goals: Vec<SavingsGoal>,
    pub savings_logs: Vec<SavingsLogRecord>,
    pub network_fees: Vec<NetworkFeeRecord>,
}

pub fn format_money_cents(cents: i64, currency: &str, masked: bool) -> String {
    if masked {
        return "••••••".to_string();
    }
    let negative = cents < 0;
    let abs = cents.unsigned_abs();
    let major = abs / 100;
    let minor = abs % 100;
    let major_str = with_commas(major);
    let sign = if negative { "-" } else { "" };
    if minor == 0 {
        format!("{sign}{currency} {major_str}")
    } else {
        format!("{sign}{currency} {major_str}.{minor:02}")
    }
}

pub fn format_compact_cents(cents: i64, currency: &str) -> String {
    let abs = (cents.unsigned_abs() as f64) / 100.0;
    let sign = if cents < 0 { "-" } else { "" };
    if abs >= 1_000_000.0 {
        format!("{sign}{currency} {:.1}M", abs / 1_000_000.0)
    } else if abs >= 1_000.0 {
        format!("{sign}{currency} {:.1}K", abs / 1_000.0)
    } else {
        format!("{sign}{currency} {:.0}", abs)
    }
}

pub fn parse_major_to_cents(raw: &str) -> Option<i64> {
    let cleaned: String = raw
        .trim()
        .chars()
        .filter(|c| c.is_ascii_digit() || *c == '.' || *c == '-')
        .collect();
    if cleaned.is_empty() {
        return None;
    }
    let parsed: f64 = cleaned.parse().ok()?;
    if !parsed.is_finite() || parsed < 0.0 {
        return None;
    }
    let cents = Money::from_major_f64(parsed).cents();
    Some(cents.clamp(0, i64::MAX as i128) as i64)
}

fn with_commas(n: u64) -> String {
    let s = n.to_string();
    let mut out = String::with_capacity(s.len() + s.len() / 3);
    for (i, ch) in s.chars().rev().enumerate() {
        if i > 0 && i % 3 == 0 {
            out.push(',');
        }
        out.push(ch);
    }
    out.chars().rev().collect()
}
