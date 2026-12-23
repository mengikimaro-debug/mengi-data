use egui::{Color32, Rounding, Stroke, Visuals};

use crate::models::{tr, AppLanguage, DesktopThemeMode};

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum SpendingAlertSeverity {
    Normal,
    Warning,
    Critical,
}

#[derive(Debug, Clone)]
pub struct SpendingAlertInfo {
    pub severity: SpendingAlertSeverity,
    pub ratio_pct: i64,
    pub headline: String,
}

pub fn evaluate_spending_alert(
    real_outflow_cents: i64,
    operating_income_cents: i64,
    wallet_balance_cents: i64,
    is_past_month: bool,
    lang: AppLanguage,
) -> SpendingAlertInfo {
    let safe_out = real_outflow_cents.max(0);
    let safe_in = operating_income_cents.max(0);
    if safe_out == 0 && (is_past_month || wallet_balance_cents >= 0) {
        return SpendingAlertInfo {
            severity: SpendingAlertSeverity::Normal,
            ratio_pct: 0,
            headline: String::new(),
        };
    }

    let ratio_pct = if safe_out == 0 {
        0
    } else if safe_in == 0 {
        100
    } else {
        (((safe_out as f64) / (safe_in as f64)) * 100.0).round() as i64
    }
    .clamp(0, 999);

    let is_critical = (safe_out > 0 && safe_in == 0)
        || (safe_in > 0 && safe_out * 100 >= safe_in * 95)
        || (!is_past_month && wallet_balance_cents < 0);

    if is_critical {
        let headline = if !is_past_month && wallet_balance_cents < 0 && safe_out == 0 {
            tr(lang, "HATARI: Salio la Wallet liko hasi!", "DANGER: Wallet balance is negative!").to_string()
        } else if safe_in == 0 {
            tr(lang, "HATARI: Matumizi makubwa bila mapato!", "DANGER: High spending with zero income!").to_string()
        } else {
            match lang {
                AppLanguage::Sw => format!("HATARI: Matumizi makubwa ({ratio_pct}% ya mapato)!"),
                AppLanguage::En => format!("DANGER: Expenses too high ({ratio_pct}% of income)!"),
            }
        };
        return SpendingAlertInfo {
            severity: SpendingAlertSeverity::Critical,
            ratio_pct,
            headline,
        };
    }

    let is_warning = safe_in > 0 && safe_out * 100 >= safe_in * 70;
    if is_warning {
        let headline = match lang {
            AppLanguage::Sw => format!("TAHADHARI: Matumizi yanaongezeka ({ratio_pct}% ya mapato)"),
            AppLanguage::En => format!("WARNING: Spending is high ({ratio_pct}% of income)"),
        };
        return SpendingAlertInfo {
            severity: SpendingAlertSeverity::Warning,
            ratio_pct,
            headline,
        };
    }

    SpendingAlertInfo {
        severity: SpendingAlertSeverity::Normal,
        ratio_pct,
        headline: String::new(),
    }
}

#[derive(Debug, Clone, Copy)]
pub struct Palette {
    pub is_dark: bool,
    pub canvas: Color32,
    pub card: Color32,
    pub card_low: Color32,
    pub card_high: Color32,
    pub border: Color32,
    pub ink: Color32,
    pub ink_muted: Color32,
    pub hero_start: Color32,
    pub hero_end: Color32,
    pub cherry: Color32,
    pub emerald: Color32,
    pub emerald_soft: Color32,
    pub emerald_border: Color32,
    pub amber: Color32,
    pub amber_soft: Color32,
    pub amber_border: Color32,
    pub crimson: Color32,
    pub crimson_soft: Color32,
    pub crimson_border: Color32,
    pub neutral_active: Color32,
    pub neutral_soft: Color32,
    pub neutral_border: Color32,
    pub dial_track: Color32,
    pub dial_tick_off: Color32,
}

impl Palette {
    pub fn for_mode(mode: DesktopThemeMode) -> Self {
        Self::for_mode_and_alert(mode, SpendingAlertSeverity::Normal)
    }

    pub fn for_mode_and_alert(mode: DesktopThemeMode, alert: SpendingAlertSeverity) -> Self {
        let mut base = match mode {
            // Exact 60% Jet Black + 30% Smoke Grey + 10% Jet Grey (Pure Neutral, Zero Blue Tint)
            DesktopThemeMode::Dark => Self {
                is_dark: true,
                canvas: Color32::from_rgb(0x05, 0x05, 0x06),
                card: Color32::from_rgb(0x1A, 0x1A, 0x1C),
                card_low: Color32::from_rgb(0x0C, 0x0C, 0x0D),
                card_high: Color32::from_rgb(0x2C, 0x2C, 0x30),
                border: Color32::from_rgb(0x32, 0x32, 0x36),
                ink: Color32::from_rgb(0xF6, 0xF6, 0xF7),
                ink_muted: Color32::from_rgb(0xB8, 0xB8, 0xBE),
                hero_start: Color32::from_rgb(0x1F, 0x21, 0x27),
                hero_end: Color32::from_rgb(0x9E, 0x19, 0x38),
                cherry: Color32::from_rgb(0xE8, 0x48, 0x6A),
                emerald: Color32::from_rgb(0x4A, 0xDE, 0x9B),
                emerald_soft: Color32::from_rgb(0x14, 0x1C, 0x18),
                emerald_border: Color32::from_rgb(0x28, 0x42, 0x37),
                amber: Color32::from_rgb(0xE8, 0xB9, 0x68),
                amber_soft: Color32::from_rgb(0x20, 0x1C, 0x14),
                amber_border: Color32::from_rgb(0x42, 0x38, 0x26),
                crimson: Color32::from_rgb(0xF2, 0x6D, 0x85),
                crimson_soft: Color32::from_rgb(0x22, 0x15, 0x18),
                crimson_border: Color32::from_rgb(0x46, 0x28, 0x2F),
                neutral_active: Color32::from_rgb(0xE8, 0xE8, 0xEC),
                neutral_soft: Color32::from_rgb(0x24, 0x24, 0x28),
                neutral_border: Color32::from_rgb(0x3A, 0x3A, 0x40),
                dial_track: Color32::from_rgb(0x2A, 0x2A, 0x2E),
                dial_tick_off: Color32::from_rgb(0x2F, 0x2F, 0x34),
            },
            // Crisp Porcelain Pearl + Pure Snow White Light Mode
            DesktopThemeMode::Light => Self {
                is_dark: false,
                canvas: Color32::from_rgb(0xF3, 0xF5, 0xF9),
                card: Color32::from_rgb(0xFF, 0xFF, 0xFF),
                card_low: Color32::from_rgb(0xED, 0xF1, 0xF7),
                card_high: Color32::from_rgb(0xD9, 0xE0, 0xEC),
                border: Color32::from_rgb(0xD8, 0xDF, 0xE9),
                ink: Color32::from_rgb(0x0A, 0x0F, 0x1A),
                ink_muted: Color32::from_rgb(0x42, 0x4B, 0x5E),
                hero_start: Color32::from_rgb(0x1F, 0x21, 0x27),
                hero_end: Color32::from_rgb(0x9E, 0x19, 0x38),
                cherry: Color32::from_rgb(0xBE, 0x12, 0x3C),
                emerald: Color32::from_rgb(0x0E, 0x7A, 0x55),
                emerald_soft: Color32::from_rgb(0xEA, 0xF7, 0xF1),
                emerald_border: Color32::from_rgb(0xBE, 0xE3, 0xD2),
                amber: Color32::from_rgb(0xA6, 0x62, 0x0C),
                amber_soft: Color32::from_rgb(0xFC, 0xF3, 0xE3),
                amber_border: Color32::from_rgb(0xE8, 0xD1, 0xA3),
                crimson: Color32::from_rgb(0xB8, 0x29, 0x40),
                crimson_soft: Color32::from_rgb(0xFC, 0xEC, 0xEF),
                crimson_border: Color32::from_rgb(0xEB, 0xC3, 0xCB),
                neutral_active: Color32::from_rgb(0x16, 0x1C, 0x2B),
                neutral_soft: Color32::from_rgb(0xEB, 0xEF, 0xF6),
                neutral_border: Color32::from_rgb(0xCF, 0xD8, 0xE6),
                dial_track: Color32::from_rgb(0xE3, 0xE8, 0xF1),
                dial_tick_off: Color32::from_rgb(0xD5, 0xDC, 0xE8),
            },
        };

        match (mode, alert) {
            (_, SpendingAlertSeverity::Normal) => {}
            (DesktopThemeMode::Light, SpendingAlertSeverity::Warning) => {
                base.canvas = Color32::from_rgb(0xF4, 0xE7, 0xD2);
                base.card = Color32::from_rgb(0xFF, 0xFA, 0xF0);
                base.card_low = Color32::from_rgb(0xED, 0xDF, 0xCB);
                base.card_high = Color32::from_rgb(0xE3, 0xCC, 0xB0);
                base.border = Color32::from_rgb(0xD4, 0xB4, 0x83);
                base.hero_start = Color32::from_rgb(0x29, 0x1D, 0x0F);
                base.hero_end = Color32::from_rgb(0xB3, 0x5B, 0x09);
                base.cherry = Color32::from_rgb(0xB3, 0x5B, 0x09);
                base.neutral_active = Color32::from_rgb(0x8C, 0x49, 0x00);
            }
            (DesktopThemeMode::Dark, SpendingAlertSeverity::Warning) => {
                base.canvas = Color32::from_rgb(0x12, 0x0C, 0x05);
                base.card = Color32::from_rgb(0x21, 0x18, 0x0D);
                base.card_low = Color32::from_rgb(0x18, 0x11, 0x08);
                base.card_high = Color32::from_rgb(0x36, 0x27, 0x16);
                base.border = Color32::from_rgb(0x5D, 0x42, 0x20);
                base.hero_start = Color32::from_rgb(0x29, 0x1D, 0x0F);
                base.hero_end = Color32::from_rgb(0xB3, 0x5B, 0x09);
                base.cherry = Color32::from_rgb(0xE8, 0x9B, 0x3C);
                base.neutral_active = Color32::from_rgb(0xF4, 0xBF, 0x68);
            }
            (DesktopThemeMode::Light, SpendingAlertSeverity::Critical) => {
                base.canvas = Color32::from_rgb(0xEE, 0xD9, 0xDC);
                base.card = Color32::from_rgb(0xFD, 0xF2, 0xF3);
                base.card_low = Color32::from_rgb(0xEA, 0xCB, 0xCE);
                base.card_high = Color32::from_rgb(0xE1, 0xB8, 0xBD);
                base.border = Color32::from_rgb(0xC9, 0x7B, 0x86);
                base.hero_start = Color32::from_rgb(0x24, 0x0F, 0x14);
                base.hero_end = Color32::from_rgb(0xC2, 0x12, 0x36);
                base.cherry = Color32::from_rgb(0xC2, 0x12, 0x36);
                base.neutral_active = Color32::from_rgb(0x9E, 0x14, 0x2D);
            }
            (DesktopThemeMode::Dark, SpendingAlertSeverity::Critical) => {
                base.canvas = Color32::from_rgb(0x14, 0x06, 0x09);
                base.card = Color32::from_rgb(0x24, 0x0E, 0x13);
                base.card_low = Color32::from_rgb(0x1A, 0x09, 0x0D);
                base.card_high = Color32::from_rgb(0x3C, 0x1B, 0x22);
                base.border = Color32::from_rgb(0x69, 0x23, 0x30);
                base.hero_start = Color32::from_rgb(0x24, 0x0F, 0x14);
                base.hero_end = Color32::from_rgb(0xC2, 0x12, 0x36);
                base.cherry = Color32::from_rgb(0xF2, 0x4C, 0x6D);
                base.neutral_active = Color32::from_rgb(0xFF, 0xB2, 0xBD);
            }
        }
        base
    }
}

pub fn apply_theme(ctx: &egui::Context, p: Palette) {
    let mut visuals = if p.is_dark {
        Visuals::dark()
    } else {
        Visuals::light()
    };
    visuals.panel_fill = p.canvas;
    visuals.window_fill = p.card;
    visuals.extreme_bg_color = p.card_low;
    visuals.faint_bg_color = p.card_low;
    visuals.override_text_color = Some(p.ink);
    visuals.widgets.noninteractive.bg_fill = p.card;
    visuals.widgets.noninteractive.bg_stroke = Stroke::new(1.0_f32, p.border);
    visuals.widgets.noninteractive.fg_stroke = Stroke::new(1.0_f32, p.ink);
    visuals.widgets.inactive.bg_fill = p.card_high;
    visuals.widgets.inactive.bg_stroke = Stroke::new(1.0_f32, p.border);
    visuals.widgets.inactive.fg_stroke = Stroke::new(1.0_f32, p.ink);
    visuals.widgets.inactive.rounding = Rounding::same(10.0);
    visuals.widgets.hovered.bg_fill = p.card_high;
    visuals.widgets.hovered.bg_stroke = Stroke::new(1.0_f32, p.ink_muted);
    visuals.widgets.hovered.rounding = Rounding::same(10.0);
    visuals.widgets.active.bg_fill = p.neutral_active;
    visuals.widgets.active.fg_stroke = Stroke::new(
        1.0_f32,
        if p.is_dark {
            Color32::from_rgb(0x0A, 0x0A, 0x0B)
        } else {
            Color32::WHITE
        },
    );
    visuals.widgets.active.rounding = Rounding::same(10.0);
    ctx.set_visuals(visuals);
}

pub fn card_frame(p: Palette) -> egui::Frame {
    egui::Frame::none()
        .fill(p.card)
        .stroke(Stroke::new(1.0_f32, p.border))
        .rounding(Rounding::same(20.0))
        .inner_margin(egui::Margin::same(18.0))
}
