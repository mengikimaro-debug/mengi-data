use egui::{Color32, Rounding, Stroke, Visuals};

use crate::models::DesktopThemeMode;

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
        match mode {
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
        }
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
