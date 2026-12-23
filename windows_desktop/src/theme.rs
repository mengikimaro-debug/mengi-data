use egui::{Color32, Rounding, Stroke, TextStyle, Vec2, Visuals};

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
            tr(
                lang,
                "HATARI: Salio la Wallet liko hasi!",
                "DANGER: Wallet balance is negative!",
            )
            .to_string()
        } else if safe_in == 0 {
            tr(
                lang,
                "HATARI: Matumizi makubwa bila mapato!",
                "DANGER: High spending with zero income!",
            )
            .to_string()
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
    pub input_bg: Color32,
    pub border: Color32,
    pub border_soft: Color32,
    pub ink: Color32,
    pub ink_muted: Color32,
    pub hero_start: Color32,
    pub hero_end: Color32,
    pub cherry: Color32,
    pub cherry_soft: Color32,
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
            // Obsidian Deep Windows 11 Dark Theme: ultra-crisp high-contrast text and luminous cards
            DesktopThemeMode::Dark => Self {
                is_dark: true,
                canvas: Color32::from_rgb(0x09, 0x0C, 0x15),
                card: Color32::from_rgb(0x13, 0x19, 0x26),
                card_low: Color32::from_rgb(0x0D, 0x11, 0x1A),
                card_high: Color32::from_rgb(0x1D, 0x26, 0x3B),
                input_bg: Color32::from_rgb(0x0B, 0x0F, 0x17),
                border: Color32::from_rgb(0x26, 0x32, 0x4D),
                border_soft: Color32::from_rgb(0x1C, 0x25, 0x38),
                ink: Color32::from_rgb(0xF8, 0xFA, 0xFC),
                ink_muted: Color32::from_rgb(0x94, 0xA3, 0xB8),
                hero_start: Color32::from_rgb(0x16, 0x1F, 0x33),
                hero_end: Color32::from_rgb(0xBE, 0x12, 0x3C),
                cherry: Color32::from_rgb(0xF4, 0x3F, 0x5E),
                cherry_soft: Color32::from_rgb(0x38, 0x13, 0x20),
                emerald: Color32::from_rgb(0x10, 0xB9, 0x81),
                emerald_soft: Color32::from_rgb(0x06, 0x28, 0x1E),
                emerald_border: Color32::from_rgb(0x13, 0x5E, 0x43),
                amber: Color32::from_rgb(0xF5, 0x9E, 0x0B),
                amber_soft: Color32::from_rgb(0x33, 0x22, 0x0A),
                amber_border: Color32::from_rgb(0x66, 0x44, 0x0E),
                crimson: Color32::from_rgb(0xFB, 0x71, 0x85),
                crimson_soft: Color32::from_rgb(0x38, 0x14, 0x1D),
                crimson_border: Color32::from_rgb(0x70, 0x22, 0x34),
                neutral_active: Color32::from_rgb(0xF1, 0xF5, 0xF9),
                neutral_soft: Color32::from_rgb(0x1B, 0x24, 0x36),
                neutral_border: Color32::from_rgb(0x33, 0x41, 0x55),
                dial_track: Color32::from_rgb(0x26, 0x32, 0x4D),
                dial_tick_off: Color32::from_rgb(0x2D, 0x3A, 0x56),
            },
            // Porcelain Light Windows 11 Light Theme: crisp white cards, slate borders, razor-sharp black ink
            DesktopThemeMode::Light => Self {
                is_dark: false,
                canvas: Color32::from_rgb(0xF1, 0xF5, 0xF9),
                card: Color32::from_rgb(0xFF, 0xFF, 0xFF),
                card_low: Color32::from_rgb(0xE2, 0xE8, 0xF0),
                card_high: Color32::from_rgb(0xCB, 0xD5, 0xE1),
                input_bg: Color32::from_rgb(0xF8, 0xFA, 0xFC),
                border: Color32::from_rgb(0xCB, 0xD5, 0xE1),
                border_soft: Color32::from_rgb(0xDC, 0xE2, 0xED),
                ink: Color32::from_rgb(0x0F, 0x17, 0x2A),
                ink_muted: Color32::from_rgb(0x47, 0x55, 0x69),
                hero_start: Color32::from_rgb(0x1E, 0x29, 0x3B),
                hero_end: Color32::from_rgb(0x9E, 0x19, 0x38),
                cherry: Color32::from_rgb(0xE1, 0x1D, 0x48),
                cherry_soft: Color32::from_rgb(0xFF, 0xE4, 0xE6),
                emerald: Color32::from_rgb(0x04, 0x78, 0x57),
                emerald_soft: Color32::from_rgb(0xDC, 0xFC, 0xE7),
                emerald_border: Color32::from_rgb(0x6E, 0xE7, 0xB7),
                amber: Color32::from_rgb(0xB4, 0x53, 0x09),
                amber_soft: Color32::from_rgb(0xFE, 0xF3, 0xC7),
                amber_border: Color32::from_rgb(0xF8, 0xAF, 0x3C),
                crimson: Color32::from_rgb(0xBE, 0x12, 0x3C),
                crimson_soft: Color32::from_rgb(0xFF, 0xE4, 0xE6),
                crimson_border: Color32::from_rgb(0xFA, 0xA5, 0xB5),
                neutral_active: Color32::from_rgb(0x0F, 0x17, 0x2A),
                neutral_soft: Color32::from_rgb(0xEA, 0xEE, 0xF4),
                neutral_border: Color32::from_rgb(0xBC, 0xC4, 0xD4),
                dial_track: Color32::from_rgb(0xD2, 0xDC, 0xEA),
                dial_tick_off: Color32::from_rgb(0xBF, 0xCB, 0xDE),
            },
        };

        match (mode, alert) {
            (_, SpendingAlertSeverity::Normal) => {}
            (DesktopThemeMode::Light, SpendingAlertSeverity::Warning) => {
                base.border = Color32::from_rgb(0xE2, 0xCE, 0xA8);
                base.hero_start = Color32::from_rgb(0x27, 0x1E, 0x14);
                base.hero_end = Color32::from_rgb(0xB4, 0x58, 0x09);
            }
            (DesktopThemeMode::Dark, SpendingAlertSeverity::Warning) => {
                base.border = Color32::from_rgb(0x3D, 0x31, 0x21);
                base.hero_start = Color32::from_rgb(0x23, 0x1C, 0x13);
                base.hero_end = Color32::from_rgb(0xB4, 0x58, 0x09);
            }
            (DesktopThemeMode::Light, SpendingAlertSeverity::Critical) => {
                base.border = Color32::from_rgb(0xE5, 0xB8, 0xC1);
                base.hero_start = Color32::from_rgb(0x26, 0x13, 0x19);
                base.hero_end = Color32::from_rgb(0xBE, 0x12, 0x3C);
            }
            (DesktopThemeMode::Dark, SpendingAlertSeverity::Critical) => {
                base.border = Color32::from_rgb(0x45, 0x23, 0x2C);
                base.hero_start = Color32::from_rgb(0x22, 0x12, 0x18);
                base.hero_end = Color32::from_rgb(0xBE, 0x12, 0x3C);
            }
        }
        base
    }
}

pub fn apply_theme(ctx: &egui::Context, p: Palette) {
    ctx.style_mut(|style| {
        // Generous desktop spacing & comfortable Windows 11-grade control targets
        style.spacing.item_spacing = Vec2::new(10.0, 10.0);
        style.spacing.button_padding = Vec2::new(14.0, 9.0);
        style.spacing.menu_margin = egui::Margin::same(8.0);
        style.spacing.window_margin = egui::Margin::same(18.0);
        style.spacing.interact_size = Vec2::new(40.0, 34.0);
        style.spacing.text_edit_width = 190.0;
        style.spacing.combo_height = 240.0;
        style.spacing.scroll.bar_width = 8.0;
        style.spacing.scroll.floating = true;

        style.text_styles.insert(
            TextStyle::Small,
            egui::FontId::new(12.5, egui::FontFamily::Proportional),
        );
        style.text_styles.insert(
            TextStyle::Body,
            egui::FontId::new(14.5, egui::FontFamily::Proportional),
        );
        style.text_styles.insert(
            TextStyle::Button,
            egui::FontId::new(14.0, egui::FontFamily::Proportional),
        );
        style.text_styles.insert(
            TextStyle::Heading,
            egui::FontId::new(21.0, egui::FontFamily::Proportional),
        );
        style.text_styles.insert(
            TextStyle::Monospace,
            egui::FontId::new(14.0, egui::FontFamily::Monospace),
        );

        let mut visuals = if p.is_dark {
            Visuals::dark()
        } else {
            Visuals::light()
        };
        visuals.panel_fill = p.canvas;
        visuals.window_fill = p.card;
        visuals.extreme_bg_color = p.input_bg;
        visuals.faint_bg_color = p.card_low;
        visuals.override_text_color = Some(p.ink);
        visuals.window_rounding = Rounding::same(16.0);
        visuals.window_stroke = Stroke::new(1.0_f32, p.border);
        visuals.menu_rounding = Rounding::same(12.0);
        visuals.popup_shadow.color =
            Color32::from_rgba_unmultiplied(0, 0, 0, if p.is_dark { 120 } else { 38 });

        visuals.text_cursor.stroke = Stroke::new(1.8_f32, p.cherry);
        visuals.selection.bg_fill =
            Color32::from_rgba_unmultiplied(p.cherry.r(), p.cherry.g(), p.cherry.b(), 70);
        visuals.selection.stroke = Stroke::new(1.2_f32, p.cherry);

        // Non-interactive labels/separators cleanly avoid boxy borders
        visuals.widgets.noninteractive.bg_fill = p.card;
        visuals.widgets.noninteractive.weak_bg_fill = p.card_low;
        visuals.widgets.noninteractive.bg_stroke = Stroke::new(1.0_f32, p.border_soft);
        visuals.widgets.noninteractive.fg_stroke = Stroke::new(1.0_f32, p.ink);
        visuals.widgets.noninteractive.rounding = Rounding::same(10.0);

        // Buttons & inputs default state
        visuals.widgets.inactive.bg_fill = p.card_high;
        visuals.widgets.inactive.weak_bg_fill = p.card_high;
        visuals.widgets.inactive.bg_stroke = Stroke::new(1.0_f32, p.border);
        visuals.widgets.inactive.fg_stroke = Stroke::new(1.0_f32, p.ink);
        visuals.widgets.inactive.rounding = Rounding::same(10.0);

        // Hover state
        visuals.widgets.hovered.bg_fill = if p.is_dark {
            Color32::from_rgb(0x28, 0x33, 0x4D)
        } else {
            Color32::from_rgb(0xDC, 0xE4, 0xF0)
        };
        visuals.widgets.hovered.weak_bg_fill = visuals.widgets.hovered.bg_fill;
        visuals.widgets.hovered.bg_stroke = Stroke::new(1.0_f32, p.ink_muted);
        visuals.widgets.hovered.fg_stroke = Stroke::new(1.0_f32, p.ink);
        visuals.widgets.hovered.rounding = Rounding::same(10.0);

        // Active / pressed state
        visuals.widgets.active.bg_fill = p.cherry;
        visuals.widgets.active.weak_bg_fill = p.cherry;
        visuals.widgets.active.bg_stroke = Stroke::new(1.0_f32, p.cherry);
        visuals.widgets.active.fg_stroke = Stroke::new(1.0_f32, Color32::WHITE);
        visuals.widgets.active.rounding = Rounding::same(10.0);

        visuals.widgets.open.bg_fill = p.card_high;
        visuals.widgets.open.bg_stroke = Stroke::new(1.0_f32, p.cherry);
        visuals.widgets.open.fg_stroke = Stroke::new(1.0_f32, p.ink);
        visuals.widgets.open.rounding = Rounding::same(10.0);

        style.visuals = visuals;
    });
}

pub fn card_frame(p: Palette) -> egui::Frame {
    egui::Frame::none()
        .fill(p.card)
        .stroke(Stroke::new(1.0_f32, p.border))
        .rounding(Rounding::same(18.0))
        .inner_margin(egui::Margin::same(20.0))
}

pub fn recessed_frame(p: Palette) -> egui::Frame {
    egui::Frame::none()
        .fill(p.card_low)
        .stroke(Stroke::new(1.0_f32, p.border_soft))
        .rounding(Rounding::same(12.0))
        .inner_margin(egui::Margin::symmetric(14.0, 11.0))
}
