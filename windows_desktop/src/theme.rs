use egui::{Color32, Rounding, Stroke, TextStyle, Vec2, Visuals};

use crate::models::{tr, AccentTheme, AppLanguage, DesktopThemeMode};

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
    #[allow(dead_code)]
    pub fn for_mode(mode: DesktopThemeMode) -> Self {
        Self::for_mode_alert_and_accent(mode, SpendingAlertSeverity::Normal, AccentTheme::Cherry)
    }

    #[allow(dead_code)]
    pub fn for_mode_and_alert(mode: DesktopThemeMode, alert: SpendingAlertSeverity) -> Self {
        Self::for_mode_alert_and_accent(mode, alert, AccentTheme::Cherry)
    }

    pub fn for_mode_alert_and_accent(
        mode: DesktopThemeMode,
        alert: SpendingAlertSeverity,
        accent: AccentTheme,
    ) -> Self {
        let mut base = match mode {
            // Android Theme.kt Dark Mode -> 60% Jet Black + 30% Smoke Grey + 10% Jet Grey (Pure Neutral)
            DesktopThemeMode::Dark => Self {
                is_dark: true,
                canvas: Color32::from_rgb(0x05, 0x05, 0x06),
                card: Color32::from_rgb(0x1A, 0x1A, 0x1C),
                card_low: Color32::from_rgb(0x0C, 0x0C, 0x0D),
                card_high: Color32::from_rgb(0x2C, 0x2C, 0x30),
                input_bg: Color32::from_rgb(0x10, 0x10, 0x13),
                border: Color32::from_rgb(0x32, 0x32, 0x36),
                border_soft: Color32::from_rgb(0x25, 0x25, 0x29),
                ink: Color32::from_rgb(0xF6, 0xF6, 0xF7),
                ink_muted: Color32::from_rgb(0xB8, 0xB8, 0xBE),
                hero_start: Color32::from_rgb(0x1F, 0x21, 0x27),
                hero_end: Color32::from_rgb(0x9E, 0x19, 0x38),
                cherry: Color32::from_rgb(0xE8, 0x35, 0x58),
                cherry_soft: Color32::from_rgb(0x34, 0x13, 0x1D),
                emerald: Color32::from_rgb(0x6A, 0xD8, 0xA7),
                emerald_soft: Color32::from_rgb(0x11, 0x22, 0x1A),
                emerald_border: Color32::from_rgb(0x21, 0x53, 0x3D),
                amber: Color32::from_rgb(0xEC, 0xC3, 0x74),
                amber_soft: Color32::from_rgb(0x24, 0x1D, 0x10),
                amber_border: Color32::from_rgb(0x5A, 0x44, 0x1C),
                crimson: Color32::from_rgb(0xF2, 0x8C, 0x98),
                crimson_soft: Color32::from_rgb(0x26, 0x14, 0x17),
                crimson_border: Color32::from_rgb(0x5E, 0x23, 0x2B),
                neutral_active: Color32::from_rgb(0xF2, 0xF2, 0xF4),
                neutral_soft: Color32::from_rgb(0x22, 0x22, 0x25),
                neutral_border: Color32::from_rgb(0x38, 0x38, 0x3C),
                dial_track: Color32::from_rgb(0x24, 0x24, 0x28),
                dial_tick_off: Color32::from_rgb(0x34, 0x34, 0x3A),
            },
            // Android Theme.kt Light Mode -> Porcelain Pearl Canvas + Pure Snow White Cards
            DesktopThemeMode::Light => Self {
                is_dark: false,
                canvas: Color32::from_rgb(0xF3, 0xF5, 0xF9),
                card: Color32::from_rgb(0xFF, 0xFF, 0xFF),
                card_low: Color32::from_rgb(0xED, 0xF1, 0xF7),
                card_high: Color32::from_rgb(0xD9, 0xE0, 0xEC),
                input_bg: Color32::from_rgb(0xF8, 0xFA, 0xFC),
                border: Color32::from_rgb(0xD8, 0xDF, 0xE9),
                border_soft: Color32::from_rgb(0xE4, 0xE9, 0xF2),
                ink: Color32::from_rgb(0x0A, 0x0F, 0x1A),
                ink_muted: Color32::from_rgb(0x42, 0x4B, 0x5E),
                hero_start: Color32::from_rgb(0x1F, 0x21, 0x27),
                hero_end: Color32::from_rgb(0x9E, 0x19, 0x38),
                cherry: Color32::from_rgb(0xD8, 0x1B, 0x47),
                cherry_soft: Color32::from_rgb(0xFD, 0xE8, 0xED),
                emerald: Color32::from_rgb(0x1B, 0x6B, 0x50),
                emerald_soft: Color32::from_rgb(0xE7, 0xF2, 0xED),
                emerald_border: Color32::from_rgb(0x8B, 0xCB, 0xB2),
                amber: Color32::from_rgb(0x8C, 0x5A, 0x1E),
                amber_soft: Color32::from_rgb(0xF7, 0xEF, 0xE3),
                amber_border: Color32::from_rgb(0xDF, 0xBD, 0x8C),
                crimson: Color32::from_rgb(0xB8, 0x3B, 0x48),
                crimson_soft: Color32::from_rgb(0xF7, 0xEC, 0xEE),
                crimson_border: Color32::from_rgb(0xE5, 0xAB, 0xB2),
                neutral_active: Color32::from_rgb(0x16, 0x1C, 0x2B),
                neutral_soft: Color32::from_rgb(0xE6, 0xEC, 0xF6),
                neutral_border: Color32::from_rgb(0xC8, 0xD2, 0xE3),
                dial_track: Color32::from_rgb(0xD9, 0xE0, 0xEC),
                dial_tick_off: Color32::from_rgb(0xC5, 0xD0, 0xE0),
            },
        };

        match (mode, alert) {
            (_, SpendingAlertSeverity::Normal) => {}
            (DesktopThemeMode::Light, SpendingAlertSeverity::Warning) => {
                base.canvas = Color32::from_rgb(0xF4, 0xE7, 0xD2);
                base.card = Color32::from_rgb(0xFF, 0xFA, 0xF0);
                base.border = Color32::from_rgb(0xD4, 0xB4, 0x83);
                base.hero_start = Color32::from_rgb(0x29, 0x1D, 0x0F);
                base.hero_end = Color32::from_rgb(0xB3, 0x5B, 0x09);
            }
            (DesktopThemeMode::Dark, SpendingAlertSeverity::Warning) => {
                base.canvas = Color32::from_rgb(0x12, 0x0C, 0x05);
                base.card = Color32::from_rgb(0x21, 0x18, 0x0D);
                base.border = Color32::from_rgb(0x5D, 0x42, 0x20);
                base.hero_start = Color32::from_rgb(0x29, 0x1D, 0x0F);
                base.hero_end = Color32::from_rgb(0xB3, 0x5B, 0x09);
            }
            (DesktopThemeMode::Light, SpendingAlertSeverity::Critical) => {
                base.canvas = Color32::from_rgb(0xEE, 0xD9, 0xDC);
                base.card = Color32::from_rgb(0xFD, 0xF2, 0xF3);
                base.border = Color32::from_rgb(0xC9, 0x7B, 0x86);
                base.hero_start = Color32::from_rgb(0x24, 0x0F, 0x14);
                base.hero_end = Color32::from_rgb(0xC2, 0x12, 0x36);
            }
            (DesktopThemeMode::Dark, SpendingAlertSeverity::Critical) => {
                base.canvas = Color32::from_rgb(0x14, 0x06, 0x09);
                base.card = Color32::from_rgb(0x24, 0x0E, 0x13);
                base.border = Color32::from_rgb(0x69, 0x23, 0x30);
                base.hero_start = Color32::from_rgb(0x24, 0x0F, 0x14);
                base.hero_end = Color32::from_rgb(0xC2, 0x12, 0x36);
            }
        }
        // Apply customizable accent theme (when no spending alert overrides the hero palette)
        if alert == SpendingAlertSeverity::Normal {
            match (mode, accent) {
                (_, AccentTheme::Cherry) => {}
                (DesktopThemeMode::Dark, AccentTheme::Emerald) => {
                    base.cherry = Color32::from_rgb(0x10, 0xB9, 0x81);
                    base.cherry_soft = Color32::from_rgb(0x0D, 0x2B, 0x22);
                    base.hero_end = Color32::from_rgb(0x06, 0x7A, 0x57);
                }
                (DesktopThemeMode::Light, AccentTheme::Emerald) => {
                    base.cherry = Color32::from_rgb(0x05, 0x96, 0x69);
                    base.cherry_soft = Color32::from_rgb(0xE6, 0xF7, 0xF1);
                    base.hero_end = Color32::from_rgb(0x06, 0x7A, 0x57);
                }
                (DesktopThemeMode::Dark, AccentTheme::Sapphire) => {
                    base.cherry = Color32::from_rgb(0x3B, 0x82, 0xF6);
                    base.cherry_soft = Color32::from_rgb(0x11, 0x21, 0x3D);
                    base.hero_end = Color32::from_rgb(0x1D, 0x4E, 0xD8);
                }
                (DesktopThemeMode::Light, AccentTheme::Sapphire) => {
                    base.cherry = Color32::from_rgb(0x25, 0x63, 0xEB);
                    base.cherry_soft = Color32::from_rgb(0xE8, 0xF0, 0xFE);
                    base.hero_end = Color32::from_rgb(0x1E, 0x40, 0xAF);
                }
                (DesktopThemeMode::Dark, AccentTheme::Amber) => {
                    base.cherry = Color32::from_rgb(0xF5, 0x9E, 0x0B);
                    base.cherry_soft = Color32::from_rgb(0x2E, 0x20, 0x09);
                    base.hero_end = Color32::from_rgb(0xB4, 0x53, 0x09);
                }
                (DesktopThemeMode::Light, AccentTheme::Amber) => {
                    base.cherry = Color32::from_rgb(0xD9, 0x77, 0x06);
                    base.cherry_soft = Color32::from_rgb(0xFE, 0xF3, 0xC7);
                    base.hero_end = Color32::from_rgb(0xB4, 0x53, 0x09);
                }
                (DesktopThemeMode::Dark, AccentTheme::Violet) => {
                    base.cherry = Color32::from_rgb(0xA8, 0x55, 0xF7);
                    base.cherry_soft = Color32::from_rgb(0x24, 0x13, 0x38);
                    base.hero_end = Color32::from_rgb(0x6D, 0x28, 0xD9);
                }
                (DesktopThemeMode::Light, AccentTheme::Violet) => {
                    base.cherry = Color32::from_rgb(0x7C, 0x3A, 0xED);
                    base.cherry_soft = Color32::from_rgb(0xF1, 0xEA, 0xFE);
                    base.hero_end = Color32::from_rgb(0x5B, 0x21, 0xB6);
                }
            }
        }
        base
    }
}

#[allow(dead_code)]
pub fn apply_theme(ctx: &egui::Context, p: Palette) {
    apply_theme_with_density(ctx, p, false);
}

/// Computes the target UI/font zoom factor from the OS-reported window width (at 1x zoom)
/// combined with the user's Windows system text scale preference (`UiScaleMode`).
/// Uses `screen_rect * zoom_factor` so updating `zoom_factor` never creates a feedback loop.
pub fn compute_window_scale(ctx: &egui::Context, mode: crate::models::UiScaleMode) -> f32 {
    if let Some(fixed) = mode.fixed_factor() {
        return fixed.clamp(0.80, 1.50);
    }

    let current_zoom = ctx.zoom_factor().max(0.5);
    let inner_size = ctx.input(|i| {
        i.viewport().inner_rect.map(|r| r.size()).unwrap_or_else(|| {
            let sr = i.screen_rect();
            Vec2::new(sr.width() * current_zoom, sr.height() * current_zoom)
        })
    });
    let base_w = inner_size.x.max(480.0);
    let base_h = inner_size.y.max(400.0);

    // Responsive curve calibrated to Windows display logical sizes (already adjusted by Windows DPI 100%-200%):
    //   540px  -> 0.86x (compact split/snap window)
    //   960px  -> 0.94x (half-screen / small laptop)
    //  1280px  -> 1.00x (native Windows desktop reference)
    //  1600px  -> 1.08x (wide 1080p/1440p monitor)
    //  1920px+ -> 1.15x (full-HD / 4K maximized)
    let w_scale = if base_w <= 1280.0 {
        let t = ((base_w - 540.0) / (1280.0 - 540.0)).clamp(0.0, 1.0);
        0.86 + t * 0.14
    } else {
        let t = ((base_w - 1280.0) / (2100.0 - 1280.0)).clamp(0.0, 1.0);
        1.00 + t * 0.18
    };
    let h_scale = if base_h < 680.0 {
        let t = ((base_h - 460.0) / (680.0 - 460.0)).clamp(0.0, 1.0);
        0.88 + t * 0.12
    } else {
        1.18
    };

    // Optional Windows accessibility text-scale hint (HKCU\Software\Microsoft\Accessibility\TextScaleFactor)
    // stays 1.0 on default Windows systems and tracks user Settings -> Accessibility -> Text size.
    let os_text_scale = windows_text_scale_factor();
    (w_scale.min(h_scale) * os_text_scale).clamp(0.82, 1.45)
}

#[cfg(target_os = "windows")]
fn windows_text_scale_factor() -> f32 {
    // Query Windows DPI / accessibility cleanly using a cached registry/env read at startup
    use std::sync::OnceLock;
    static FACTOR: OnceLock<f32> = OnceLock::new();
    *FACTOR.get_or_init(|| {
        // Fallback 1.0 unless Windows Accessibility text scale is explicitly raised
        #[link(name = "advapi32")]
        extern "system" {
            fn RegGetValueW(
                hkey: isize,
                subkey: *const u16,
                value: *const u16,
                flags: u32,
                pdw_type: *mut u32,
                pv_data: *mut u8,
                pcb_data: *mut u32,
            ) -> i32;
        }
        const HKEY_CURRENT_USER: isize = 0x80000001u32 as i32 as isize;
        const RRF_RT_REG_DWORD: u32 = 0x00000010;
        let subkey: Vec<u16> = "Software\\Microsoft\\Accessibility\0".encode_utf16().collect();
        let val: Vec<u16> = "TextScaleFactor\0".encode_utf16().collect();
        let mut pct: u32 = 100;
        let mut size: u32 = std::mem::size_of::<u32>() as u32;
        let mut kind: u32 = 0;
        let status = unsafe {
            RegGetValueW(
                HKEY_CURRENT_USER,
                subkey.as_ptr(),
                val.as_ptr(),
                RRF_RT_REG_DWORD,
                &mut kind,
                (&mut pct as *mut u32).cast::<u8>(),
                &mut size,
            )
        };
        if status == 0 && (100..=225).contains(&pct) {
            // Apply gently so desktop layout remains crisp and never overflows at high OS text sizes
            let raw = (pct as f32) / 100.0;
            (1.0 + (raw - 1.0) * 0.55).clamp(1.0, 1.35)
        } else {
            1.0
        }
    })
}

#[cfg(not(target_os = "windows"))]
fn windows_text_scale_factor() -> f32 {
    1.0
}

pub fn apply_window_scale(ctx: &egui::Context, mode: crate::models::UiScaleMode) {
    let target = compute_window_scale(ctx, mode);
    let current = ctx.zoom_factor();
    if (target - current).abs() > 0.015 {
        ctx.set_zoom_factor(target);
    }
}

pub fn apply_theme_with_density(ctx: &egui::Context, p: Palette, compact: bool) {
    ctx.style_mut(|style| {
        // Generous desktop spacing & comfortable Windows 11-grade control targets
        if compact {
            style.spacing.item_spacing = Vec2::new(7.5, 7.5);
            style.spacing.button_padding = Vec2::new(11.0, 6.5);
            style.spacing.interact_size = Vec2::new(36.0, 30.0);
        } else {
            style.spacing.item_spacing = Vec2::new(10.0, 10.0);
            style.spacing.button_padding = Vec2::new(14.0, 8.5);
            style.spacing.interact_size = Vec2::new(40.0, 34.0);
        }
        style.spacing.menu_margin = egui::Margin::same(8.0);
        style.spacing.window_margin = egui::Margin::same(18.0);
        style.spacing.text_edit_width = 190.0;
        style.spacing.combo_height = 240.0;
        style.spacing.scroll.bar_width = 8.0;
        style.spacing.scroll.floating = true;

        style.text_styles.insert(
            TextStyle::Small,
            egui::FontId::new(12.0, egui::FontFamily::Proportional),
        );
        style.text_styles.insert(
            TextStyle::Body,
            egui::FontId::new(13.5, egui::FontFamily::Proportional),
        );
        style.text_styles.insert(
            TextStyle::Button,
            egui::FontId::new(12.5, egui::FontFamily::Name(crate::ui_kit::FONT_SEMIBOLD.into())),
        );
        style.text_styles.insert(
            TextStyle::Heading,
            egui::FontId::new(20.5, egui::FontFamily::Name(crate::ui_kit::FONT_BOLD.into())),
        );
        style.text_styles.insert(
            TextStyle::Monospace,
            egui::FontId::new(13.0, egui::FontFamily::Monospace),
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
        visuals.window_rounding = Rounding::same(18.0);
        visuals.window_stroke = Stroke::new(1.0_f32, p.border);
        visuals.menu_rounding = Rounding::same(14.0);
        visuals.popup_shadow.color =
            Color32::from_rgba_unmultiplied(0, 0, 0, if p.is_dark { 130 } else { 36 });

        visuals.text_cursor.stroke = Stroke::new(1.8_f32, p.cherry);
        visuals.selection.bg_fill =
            Color32::from_rgba_unmultiplied(p.cherry.r(), p.cherry.g(), p.cherry.b(), 70);
        visuals.selection.stroke = Stroke::new(1.2_f32, p.cherry);

        // Non-interactive labels/separators cleanly avoid boxy borders
        visuals.widgets.noninteractive.bg_fill = p.card;
        visuals.widgets.noninteractive.weak_bg_fill = p.card_low;
        visuals.widgets.noninteractive.bg_stroke = Stroke::new(1.0_f32, p.border_soft);
        visuals.widgets.noninteractive.fg_stroke = Stroke::new(1.0_f32, p.ink);
        visuals.widgets.noninteractive.rounding = Rounding::same(12.0);

        // Buttons & inputs default state
        visuals.widgets.inactive.bg_fill = p.card_high;
        visuals.widgets.inactive.weak_bg_fill = p.card_high;
        visuals.widgets.inactive.bg_stroke = Stroke::new(1.0_f32, p.border);
        visuals.widgets.inactive.fg_stroke = Stroke::new(1.0_f32, p.ink);
        visuals.widgets.inactive.rounding = Rounding::same(12.0);

        // Hover state (Pure Neutral Jet Grey in Dark mode, Porcelain slate in Light)
        visuals.widgets.hovered.bg_fill = if p.is_dark {
            Color32::from_rgb(0x36, 0x36, 0x3B)
        } else {
            Color32::from_rgb(0xCC, 0xD4, 0xE3)
        };
        visuals.widgets.hovered.weak_bg_fill = visuals.widgets.hovered.bg_fill;
        visuals.widgets.hovered.bg_stroke = Stroke::new(1.0_f32, p.ink_muted);
        visuals.widgets.hovered.fg_stroke = Stroke::new(1.0_f32, p.ink);
        visuals.widgets.hovered.rounding = Rounding::same(12.0);

        // Active / pressed state
        visuals.widgets.active.bg_fill = p.cherry;
        visuals.widgets.active.weak_bg_fill = p.cherry;
        visuals.widgets.active.bg_stroke = Stroke::new(1.0_f32, p.cherry);
        visuals.widgets.active.fg_stroke = Stroke::new(1.0_f32, Color32::WHITE);
        visuals.widgets.active.rounding = Rounding::same(12.0);

        visuals.widgets.open.bg_fill = p.card_high;
        visuals.widgets.open.bg_stroke = Stroke::new(1.0_f32, p.cherry);
        visuals.widgets.open.fg_stroke = Stroke::new(1.0_f32, p.ink);
        visuals.widgets.open.rounding = Rounding::same(12.0);

        style.visuals = visuals;
    });
}

pub fn card_frame(p: Palette) -> egui::Frame {
    egui::Frame::none()
        .fill(p.card)
        .stroke(Stroke::new(1.0_f32, p.border))
        .rounding(Rounding::same(20.0))
        .inner_margin(egui::Margin::same(20.0))
}

pub fn recessed_frame(p: Palette) -> egui::Frame {
    egui::Frame::none()
        .fill(p.card_low)
        .stroke(Stroke::new(1.0_f32, p.border_soft))
        .rounding(Rounding::same(14.0))
        .inner_margin(egui::Margin::symmetric(14.0, 11.0))
}
