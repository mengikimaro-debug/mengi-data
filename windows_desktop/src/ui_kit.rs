use egui::{Color32, FontData, FontDefinitions, FontFamily, Margin, RichText, Rounding, Sense, Stroke, Vec2};

use crate::theme::Palette;

const PLUS_JAKARTA_TTF: &[u8] =
    include_bytes!("../../app/src/main/res/font/plus_jakarta_sans.ttf");
const JETBRAINS_MONO_TTF: &[u8] =
    include_bytes!("../../app/src/main/res/font/jetbrains_mono.ttf");
const APP_ICON_128_RGBA: &[u8] = include_bytes!("../assets/vaultledger_128.rgba");

pub fn app_viewport_icon() -> egui::IconData {
    egui::IconData {
        rgba: APP_ICON_128_RGBA.to_vec(),
        width: 128,
        height: 128,
    }
}

pub fn draw_app_brand_icon(ui: &mut egui::Ui, size: f32, fallback_accent: Color32) {
    let tex_id_key = egui::Id::new("vaultledger_brand_icon_handle");
    let existing: Option<egui::TextureHandle> =
        ui.ctx().data(|d| d.get_temp::<egui::TextureHandle>(tex_id_key));
    let tex = match existing {
        Some(handle) => handle,
        None => {
            let img = egui::ColorImage::from_rgba_unmultiplied([128, 128], APP_ICON_128_RGBA);
            let handle = ui.ctx().load_texture(
                "vaultledger_brand_icon",
                img,
                egui::TextureOptions::LINEAR,
            );
            ui.ctx()
                .data_mut(|d| d.insert_temp(tex_id_key, handle.clone()));
            handle
        }
    };
    let (rect, _) = ui.allocate_exact_size(Vec2::splat(size), Sense::hover());
    if tex.size()[0] > 0 {
        ui.painter().image(
            tex.id(),
            rect,
            egui::Rect::from_min_max(egui::Pos2::ZERO, egui::Pos2::new(1.0, 1.0)),
            Color32::WHITE,
        );
    } else {
        ui.painter().rect_filled(rect, Rounding::same(10.0), fallback_accent);
    }
}

/// Installs crisp bundled Plus Jakarta Sans (UI) & JetBrains Mono (figures)
/// plus optional Windows Segoe UI Symbol/Emoji fallback so icons never render as tofu boxes.
pub fn install_fonts(ctx: &egui::Context) {
    let mut fonts = FontDefinitions::default();

    fonts.font_data.insert(
        "plus_jakarta".to_owned(),
        FontData::from_static(PLUS_JAKARTA_TTF),
    );
    fonts.font_data.insert(
        "jetbrains_mono".to_owned(),
        FontData::from_static(JETBRAINS_MONO_TTF),
    );

    if let Some(fam) = fonts.families.get_mut(&FontFamily::Proportional) {
        fam.insert(0, "plus_jakarta".to_owned());
    }
    if let Some(fam) = fonts.families.get_mut(&FontFamily::Monospace) {
        fam.insert(0, "jetbrains_mono".to_owned());
    }

    #[cfg(target_os = "windows")]
    {
        for (key, path) in [
            ("segoe_sym", r"C:\Windows\Fonts\seguisym.ttf"),
            ("segoe_emj", r"C:\Windows\Fonts\seguiemj.ttf"),
        ] {
            if let Ok(bytes) = std::fs::read(path) {
                fonts
                    .font_data
                    .insert(key.to_owned(), FontData::from_owned(bytes));
                if let Some(fam) = fonts.families.get_mut(&FontFamily::Proportional) {
                    fam.push(key.to_owned());
                }
                if let Some(fam) = fonts.families.get_mut(&FontFamily::Monospace) {
                    fam.push(key.to_owned());
                }
            }
        }
    }

    ctx.set_fonts(fonts);
}

pub fn primary_button(ui: &mut egui::Ui, label: &str, p: Palette) -> egui::Response {
    ui.add(
        egui::Button::new(
            RichText::new(label)
                .size(13.5)
                .strong()
                .color(Color32::WHITE),
        )
        .fill(p.cherry)
        .stroke(Stroke::new(1.0_f32, p.cherry))
        .rounding(Rounding::same(10.0))
        .min_size(Vec2::new(0.0, 34.0)),
    )
}

pub fn secondary_button(ui: &mut egui::Ui, label: &str, p: Palette) -> egui::Response {
    ui.add(
        egui::Button::new(RichText::new(label).size(13.0).strong().color(p.ink))
            .fill(p.card_high)
            .stroke(Stroke::new(1.0_f32, p.border))
            .rounding(Rounding::same(10.0))
            .min_size(Vec2::new(0.0, 34.0)),
    )
}

pub fn danger_button(ui: &mut egui::Ui, label: &str, p: Palette) -> egui::Response {
    ui.add(
        egui::Button::new(RichText::new(label).size(13.0).strong().color(p.crimson))
            .fill(p.crimson_soft)
            .stroke(Stroke::new(1.0_f32, p.crimson_border))
            .rounding(Rounding::same(10.0))
            .min_size(Vec2::new(0.0, 34.0)),
    )
}

pub fn compact_action_btn(
    ui: &mut egui::Ui,
    label: &str,
    fg: Color32,
    bg: Color32,
    bd: Color32,
) -> egui::Response {
    ui.add(
        egui::Button::new(RichText::new(label).size(12.0).strong().color(fg))
            .fill(bg)
            .stroke(Stroke::new(1.0_f32, bd))
            .rounding(Rounding::same(8.0))
            .min_size(Vec2::new(28.0, 28.0)),
    )
}

pub fn seg_tray_frame(p: Palette) -> egui::Frame {
    egui::Frame::none()
        .fill(p.card_low)
        .stroke(Stroke::new(1.0_f32, p.border))
        .rounding(Rounding::same(12.0))
        .inner_margin(Margin::same(4.0))
}

pub fn seg_pill(ui: &mut egui::Ui, selected: bool, label: &str, p: Palette) -> egui::Response {
    let (bg, fg, bd) = if selected {
        (p.cherry, Color32::WHITE, p.cherry)
    } else {
        (Color32::TRANSPARENT, p.ink_muted, Color32::TRANSPARENT)
    };
    ui.add(
        egui::Button::new(RichText::new(label).size(12.5).strong().color(fg))
            .fill(bg)
            .stroke(Stroke::new(1.0_f32, bd))
            .rounding(Rounding::same(8.0))
            .min_size(Vec2::new(0.0, 28.0)),
    )
}

pub fn filter_chip(ui: &mut egui::Ui, selected: bool, label: &str, p: Palette) -> egui::Response {
    let (bg, fg, bd) = if selected {
        (p.neutral_active, if p.is_dark { Color32::from_rgb(0x0D, 0x0F, 0x14) } else { Color32::WHITE }, p.neutral_active)
    } else {
        (p.card_low, p.ink_muted, p.border)
    };
    ui.add(
        egui::Button::new(RichText::new(label).size(12.5).strong().color(fg))
            .fill(bg)
            .stroke(Stroke::new(1.0_f32, bd))
            .rounding(Rounding::same(16.0))
            .min_size(Vec2::new(0.0, 30.0)),
    )
}

pub fn labeled_input(
    ui: &mut egui::Ui,
    label: &str,
    buf: &mut String,
    width: f32,
    hint: &str,
    p: Palette,
) -> egui::Response {
    ui.vertical(|ui| {
        ui.set_width(width);
        ui.label(
            RichText::new(label)
                .size(11.5)
                .strong()
                .color(p.ink_muted),
        );
        ui.add_space(2.0);
        ui.add(
            egui::TextEdit::singleline(buf)
                .desired_width(width)
                .margin(Margin::symmetric(10.0, 7.0))
                .hint_text(RichText::new(hint).color(Color32::from_rgba_unmultiplied(
                    p.ink_muted.r(),
                    p.ink_muted.g(),
                    p.ink_muted.b(),
                    145,
                ))),
        )
    })
    .inner
}

pub fn labeled_password(
    ui: &mut egui::Ui,
    label: &str,
    buf: &mut String,
    width: f32,
    hint: &str,
    p: Palette,
) -> egui::Response {
    ui.vertical(|ui| {
        ui.set_width(width);
        ui.label(
            RichText::new(label)
                .size(11.5)
                .strong()
                .color(p.ink_muted),
        );
        ui.add_space(2.0);
        ui.add(
            egui::TextEdit::singleline(buf)
                .password(true)
                .desired_width(width)
                .margin(Margin::symmetric(10.0, 7.0))
                .hint_text(hint),
        )
    })
    .inner
}

pub fn labeled_slot<R>(
    ui: &mut egui::Ui,
    label: &str,
    p: Palette,
    add_contents: impl FnOnce(&mut egui::Ui) -> R,
) -> R {
    ui.vertical(|ui| {
        ui.label(
            RichText::new(label)
                .size(11.5)
                .strong()
                .color(p.ink_muted),
        );
        ui.add_space(2.0);
        add_contents(ui)
    })
    .inner
}

pub fn page_header(ui: &mut egui::Ui, title: &str, subtitle: &str, p: Palette) {
    ui.vertical(|ui| {
        ui.label(RichText::new(title).size(22.0).strong().color(p.ink));
        if !subtitle.is_empty() {
            ui.add_space(2.0);
            ui.label(RichText::new(subtitle).size(13.0).color(p.ink_muted));
        }
    });
    ui.add_space(14.0);
}

pub fn card_header(ui: &mut egui::Ui, title: &str, subtitle: &str, p: Palette) {
    ui.vertical(|ui| {
        ui.label(RichText::new(title).size(15.5).strong().color(p.ink));
        if !subtitle.is_empty() {
            ui.label(RichText::new(subtitle).size(12.0).color(p.ink_muted));
        }
    });
}

pub fn kpi_tile(
    ui: &mut egui::Ui,
    title: &str,
    value: &str,
    sub: &str,
    accent: Color32,
    p: Palette,
) {
    egui::Frame::none()
        .fill(p.card)
        .stroke(Stroke::new(1.0_f32, p.border))
        .rounding(Rounding::same(16.0))
        .inner_margin(Margin::symmetric(16.0, 14.0))
        .show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                let (dot, _) = ui.allocate_exact_size(Vec2::new(4.0, 13.0), Sense::hover());
                ui.painter().rect_filled(dot, Rounding::same(2.0), accent);
                ui.label(
                    RichText::new(title)
                        .size(12.0)
                        .strong()
                        .color(p.ink_muted),
                );
            });
            ui.add_space(6.0);
            ui.label(RichText::new(value).size(21.0).strong().color(p.ink));
            if !sub.is_empty() {
                ui.add_space(3.0);
                ui.label(RichText::new(sub).size(11.5).color(accent));
            }
        });
}

pub fn channel_accent(channel: &str, p: Palette) -> Color32 {
    let low = channel.to_ascii_lowercase();
    if low.contains("mpesa") || low.contains("m-pesa") {
        p.emerald
    } else if low.contains("mixx") || low.contains("tigo") || low.contains("yas") {
        Color32::from_rgb(0x38, 0xBD, 0xF8)
    } else if low.contains("airtel") {
        p.crimson
    } else if low.contains("halo") {
        p.amber
    } else if low.contains("benki") || low.contains("bank") || low.contains("crdb") || low.contains("nmb") {
        Color32::from_rgb(0x81, 0x8C, 0xF8)
    } else {
        p.neutral_active
    }
}
