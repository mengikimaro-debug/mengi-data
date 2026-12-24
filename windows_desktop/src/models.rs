use serde::{Deserialize, Serialize};
use vaultledger_core::{FlowKind, Money};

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
    Pipeline,
    Wallet,
    Transactions,
    Pending,
    Analytics,
    Parties,
    Bills,
    Invoices,
    Savings,
    NetworkFees,
    Trash,
    Updates,
    Settings,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum SettingsSection {
    Business,
    Appearance,
    Security,
    Backup,
    System,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub enum AccentTheme {
    Cherry,
    Emerald,
    Sapphire,
    Amber,
    Violet,
}

impl AccentTheme {
    pub const ALL: &'static [AccentTheme] = &[
        AccentTheme::Cherry,
        AccentTheme::Emerald,
        AccentTheme::Sapphire,
        AccentTheme::Amber,
        AccentTheme::Violet,
    ];

    pub fn code(self) -> &'static str {
        match self {
            AccentTheme::Cherry => "cherry",
            AccentTheme::Emerald => "emerald",
            AccentTheme::Sapphire => "sapphire",
            AccentTheme::Amber => "amber",
            AccentTheme::Violet => "violet",
        }
    }

    pub fn from_code(raw: &str) -> Self {
        match raw.trim().to_ascii_lowercase().as_str() {
            "emerald" => AccentTheme::Emerald,
            "sapphire" | "blue" => AccentTheme::Sapphire,
            "amber" | "gold" => AccentTheme::Amber,
            "violet" | "purple" => AccentTheme::Violet,
            _ => AccentTheme::Cherry,
        }
    }

    pub fn label(self, lang: AppLanguage) -> &'static str {
        match self {
            AccentTheme::Cherry => tr(lang, "Cherry Nyekundu", "Hero Cherry"),
            AccentTheme::Emerald => tr(lang, "Zumaridi Kijani", "Emerald Mint"),
            AccentTheme::Sapphire => tr(lang, "Bluu Safira", "Sapphire Blue"),
            AccentTheme::Amber => tr(lang, "Dhahabu Amber", "Amber Gold"),
            AccentTheme::Violet => tr(lang, "Zambarau Violet", "Violet Pulse"),
        }
    }
}

/// Controls how UI & font sizes scale with the Windows window size and system display scale.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum UiScaleMode {
    Auto,
    S90,
    S100,
    S110,
    S125,
    S140,
}

impl UiScaleMode {
    pub fn all() -> [UiScaleMode; 6] {
        [
            UiScaleMode::Auto,
            UiScaleMode::S90,
            UiScaleMode::S100,
            UiScaleMode::S110,
            UiScaleMode::S125,
            UiScaleMode::S140,
        ]
    }

    pub fn code(self) -> &'static str {
        match self {
            UiScaleMode::Auto => "auto",
            UiScaleMode::S90 => "90",
            UiScaleMode::S100 => "100",
            UiScaleMode::S110 => "110",
            UiScaleMode::S125 => "125",
            UiScaleMode::S140 => "140",
        }
    }

    pub fn from_code(s: &str) -> Self {
        match s.trim().to_ascii_lowercase().as_str() {
            "90" => UiScaleMode::S90,
            "100" => UiScaleMode::S100,
            "110" => UiScaleMode::S110,
            "125" => UiScaleMode::S125,
            "140" => UiScaleMode::S140,
            _ => UiScaleMode::Auto,
        }
    }

    pub fn fixed_factor(self) -> Option<f32> {
        match self {
            UiScaleMode::Auto => None,
            UiScaleMode::S90 => Some(0.90),
            UiScaleMode::S100 => Some(1.00),
            UiScaleMode::S110 => Some(1.10),
            UiScaleMode::S125 => Some(1.25),
            UiScaleMode::S140 => Some(1.40),
        }
    }

    pub fn label(self, lang: AppLanguage) -> &'static str {
        match self {
            UiScaleMode::Auto => tr(lang, "Otomatiki (Window & System)", "Auto (Window & System)"),
            UiScaleMode::S90 => "90%",
            UiScaleMode::S100 => "100%",
            UiScaleMode::S110 => "110%",
            UiScaleMode::S125 => "125%",
            UiScaleMode::S140 => "140%",
        }
    }
}

pub const PAYMENT_CHANNELS: &[&str] = &[
    "Taslimu",
    "M-Pesa",
    "Tigo Pesa",
    "Airtel Money",
    "HaloPesa",
    "Benki",
];

pub const CURRENCIES: &[&str] = &["TZS", "KES", "UGX", "USD", "EUR", "GBP"];

fn default_flow_kind() -> String {
    "normal".to_string()
}

fn default_channel() -> String {
    "M-Pesa".to_string()
}

fn default_invoice_prefix() -> String {
    "MD".to_string()
}

#[derive(Debug, Clone, Default, Serialize, Deserialize)]
pub struct BusinessProfile {
    #[serde(default)]
    pub business_name: String,
    #[serde(default)]
    pub owner_name: String,
    #[serde(default)]
    pub tagline: String,
    #[serde(default)]
    pub phone: String,
    #[serde(default)]
    pub email: String,
    #[serde(default)]
    pub address: String,
    #[serde(default = "default_invoice_prefix")]
    pub invoice_prefix: String,
}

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
    #[serde(default)]
    pub is_household: bool,
    #[serde(default = "default_flow_kind")]
    pub flow_kind: String,
    #[serde(default)]
    pub reference: String,
    #[serde(default)]
    pub linked_id: Option<i64>,
    #[serde(default)]
    pub source: String,
}

impl TxnRecord {
    pub fn money(&self) -> Money {
        Money::from_cents(self.amount_cents as i128).non_negative()
    }

    pub fn parsed_flow_kind(&self) -> FlowKind {
        FlowKind::from_code(&self.flow_kind)
    }
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct PendingRecord {
    pub id: i64,
    pub is_income: bool,
    pub amount_cents: i64,
    #[serde(default)]
    pub paid_cents: i64,
    pub category: String,
    pub party: String,
    #[serde(default)]
    pub phone: String,
    #[serde(default)]
    pub location: String,
    pub expected_date: String,
    #[serde(default)]
    pub note: String,
    #[serde(default = "default_channel")]
    pub channel: String,
    #[serde(default)]
    pub linked_txn_id: Option<i64>,
}

impl PendingRecord {
    pub fn remaining_cents(&self) -> i64 {
        (self.amount_cents - self.paid_cents).max(0)
    }

    pub fn is_fully_paid(&self) -> bool {
        self.amount_cents > 0 && self.paid_cents >= self.amount_cents
    }

    pub fn is_partially_paid(&self) -> bool {
        self.paid_cents > 0 && !self.is_fully_paid()
    }

    pub fn is_overdue(&self, today_iso: &str) -> bool {
        !self.is_fully_paid()
            && !self.expected_date.trim().is_empty()
            && self.expected_date.as_str() < today_iso
    }
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct CategoryRecord {
    pub id: i64,
    pub name: String,
    pub is_income: bool,
    #[serde(default)]
    pub color_hex: String,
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
    #[serde(default)]
    pub is_household: bool,
    #[serde(default = "default_channel")]
    pub channel: String,
    #[serde(default)]
    pub linked_txn_id: Option<i64>,
}

impl BillRecord {
    pub fn money(&self) -> Money {
        Money::from_cents(self.amount_cents as i128).non_negative()
    }

    pub fn is_overdue(&self, today_iso: &str) -> bool {
        !self.paid && !self.due_date.trim().is_empty() && self.due_date.as_str() < today_iso
    }
}

fn default_qty_one() -> f64 {
    1.0
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct InvoiceItemRecord {
    #[serde(default)]
    pub id: i64,
    #[serde(default)]
    pub invoice_id: i64,
    pub description: String,
    #[serde(default = "default_qty_one")]
    pub quantity: f64,
    pub unit_price_cents: i64,
    #[serde(default)]
    pub is_labour: bool,
}

impl InvoiceItemRecord {
    pub fn line_total_cents(&self) -> i64 {
        (self.quantity.max(0.0) * (self.unit_price_cents.max(0) as f64)).round() as i64
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum InvoiceFilterMode {
    All,
    Due,
    Overdue,
    Paid,
}

#[derive(Debug, Clone)]
pub struct InvoiceLineDraft {
    pub description: String,
    pub quantity: String,
    pub unit_price: String,
    pub is_labour: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct InvoiceRecord {
    pub id: i64,
    pub number: String,
    pub customer: String,
    pub subtotal_cents: i64,
    #[serde(default)]
    pub labour_cents: i64,
    pub discount_cents: i64,
    pub vat_rate_pct: f64,
    pub total_cents: i64,
    pub paid_cents: i64,
    pub issue_date: String,
    pub due_date: String,
    #[serde(default)]
    pub notes: String,
    #[serde(default)]
    pub items: Vec<InvoiceItemRecord>,
}

impl InvoiceRecord {
    pub fn balance_cents(&self) -> i64 {
        (self.total_cents - self.paid_cents).max(0)
    }

    pub fn is_paid(&self) -> bool {
        self.balance_cents() == 0 && self.total_cents > 0
    }

    pub fn is_partial(&self) -> bool {
        self.paid_cents > 0 && !self.is_paid()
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
    #[serde(default = "default_channel")]
    pub channel: String,
    #[serde(default)]
    pub is_external: bool,
    #[serde(default)]
    pub linked_txn_id: Option<i64>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct NetworkFeeRecord {
    pub id: i64,
    pub channel: String,
    pub fee_cents: i64,
    pub note: String,
    pub date_iso: String,
    #[serde(default)]
    pub linked_txn_id: Option<i64>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct DeletedRecord {
    pub id: i64,
    pub entity_type: String,
    pub original_id: i64,
    pub title: String,
    pub subtitle: String,
    pub amount_cents: i64,
    pub payload_json: String,
    pub deleted_at: String,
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
    #[serde(default)]
    pub business_profile: BusinessProfile,
    #[serde(default)]
    pub transactions: Vec<TxnRecord>,
    #[serde(default)]
    pub pending_transactions: Vec<PendingRecord>,
    #[serde(default)]
    pub categories: Vec<CategoryRecord>,
    #[serde(default)]
    pub bills: Vec<BillRecord>,
    #[serde(default)]
    pub invoices: Vec<InvoiceRecord>,
    #[serde(default)]
    pub savings_goals: Vec<SavingsGoal>,
    #[serde(default)]
    pub savings_logs: Vec<SavingsLogRecord>,
    #[serde(default)]
    pub network_fees: Vec<NetworkFeeRecord>,
}

#[derive(Debug, Clone, Default)]
pub struct RestoreSummary {
    pub transactions: usize,
    pub bills: usize,
    pub invoices: usize,
    pub pending: usize,
    pub savings_goals: usize,
    pub savings_logs: usize,
    pub network_fees: usize,
}

pub fn default_categories() -> Vec<(&'static str, bool, &'static str)> {
    vec![
        ("Mauzo ya bidhaa", true, "#3FB984"),
        ("Huduma / Labour", true, "#57A6D9"),
        ("Malipo ya ankara", true, "#7FD9B3"),
        ("Mapato mengine", true, "#A2A6B4"),
        ("Chakula", false, "#EF5370"),
        ("Usafiri", false, "#E59A38"),
        ("Umeme & maji", false, "#57A6D9"),
        ("Kodi ya pango", false, "#D96A7E"),
        ("Internet & simu", false, "#9E9EA8"),
        ("Mishahara", false, "#C996FF"),
        ("Bili ya Nyumbani", false, "#3BB5AD"),
        ("Akiba", false, "#E0E2EC"),
        ("Makato ya mtandao", false, "#FF96A8"),
        ("Matumizi mengine", false, "#8E8E94"),
    ]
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
