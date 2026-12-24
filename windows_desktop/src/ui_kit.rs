use egui::{Color32, FontData, FontDefinitions, FontFamily, Margin, Pos2, RichText, Rounding, Sense, Stroke, Vec2};

use crate::models::{format_compact_cents, format_money_cents, tr, AppLanguage, NavTab};
use crate::motion::{animated_fraction, draw_animated_bar, lerp_color};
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
            egui::Rect::from_min_max(Pos2::ZERO, Pos2::new(1.0, 1.0)),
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

/// Computes responsive column count given available width and ideal minimum column width.
#[inline]
pub fn responsive_cols(ui: &egui::Ui, min_col_width: f32, max_cols: usize) -> usize {
    let avail = ui.available_width();
    if min_col_width <= 1.0 {
        return 1;
    }
    ((avail / min_col_width).floor() as usize).clamp(1, max_cols.max(1))
}

/// Renders an equal-width responsive grid that automatically adapts from `max_cols` down to 1 column
/// as the Windows window is resized narrower, eliminating cramped/clipped layouts.
pub fn responsive_grid<T>(
    ui: &mut egui::Ui,
    items: &[T],
    min_col_width: f32,
    max_cols: usize,
    row_gap: f32,
    mut render_item: impl FnMut(&mut egui::Ui, usize, &T),
) {
    if items.is_empty() {
        return;
    }
    let cols_count = responsive_cols(ui, min_col_width, max_cols);
    for (chunk_idx, chunk) in items.chunks(cols_count).enumerate() {
        if chunk_idx > 0 {
            ui.add_space(row_gap);
        }
        ui.columns(cols_count, |cols| {
            for (offset, item) in chunk.iter().enumerate() {
                let global_idx = chunk_idx * cols_count + offset;
                render_item(&mut cols[offset], global_idx, item);
            }
        });
    }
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
        .min_size(Vec2::new(0.0, 35.0)),
    )
}

pub fn secondary_button(ui: &mut egui::Ui, label: &str, p: Palette) -> egui::Response {
    ui.add(
        egui::Button::new(RichText::new(label).size(13.0).strong().color(p.ink))
            .fill(p.card_high)
            .stroke(Stroke::new(1.0_f32, p.border))
            .rounding(Rounding::same(10.0))
            .min_size(Vec2::new(0.0, 35.0)),
    )
}

pub fn danger_button(ui: &mut egui::Ui, label: &str, p: Palette) -> egui::Response {
    ui.add(
        egui::Button::new(RichText::new(label).size(13.0).strong().color(p.crimson))
            .fill(p.crimson_soft)
            .stroke(Stroke::new(1.0_f32, p.crimson_border))
            .rounding(Rounding::same(10.0))
            .min_size(Vec2::new(0.0, 35.0)),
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

/// Interactive Bento Quick-Action tile with smooth hover glow & accent rail.
pub fn quick_action_tile(
    ui: &mut egui::Ui,
    id_salt: &str,
    glyph: &str,
    title: &str,
    subtitle: &str,
    accent: Color32,
    p: Palette,
) -> egui::Response {
    let ctx = ui.ctx().clone();
    let tid = ui.id().with(id_salt);
    let was_hovered = ctx.data(|d| d.get_temp::<bool>(tid)).unwrap_or(false);
    let hover_t = ctx.animate_bool_with_time(tid.with("hv"), was_hovered, 0.18);

    let bg = lerp_color(p.card, p.card_high, hover_t * 0.85);
    let bd = lerp_color(p.border, accent, hover_t * 0.70);

    let resp = egui::Frame::none()
        .fill(bg)
        .stroke(Stroke::new(1.0_f32, bd))
        .rounding(Rounding::same(14.0))
        .inner_margin(Margin::symmetric(13.0, 11.0))
        .show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                let (icon_r, _) = ui.allocate_exact_size(Vec2::splat(30.0), Sense::hover());
                let icon_bg = Color32::from_rgba_unmultiplied(
                    accent.r(),
                    accent.g(),
                    accent.b(),
                    if p.is_dark { 38 } else { 26 },
                );
                ui.painter().rect_filled(icon_r, Rounding::same(9.0), icon_bg);
                if id_salt.starts_with("qa_") {
                    draw_quick_action_icon(ui.painter(), icon_r.center(), 14.0, id_salt, accent);
                } else {
                    ui.painter().text(
                        icon_r.center(),
                        egui::Align2::CENTER_CENTER,
                        glyph,
                        egui::FontId::proportional(14.5),
                        accent,
                    );
                }
                ui.add_space(4.0);
                ui.vertical(|ui| {
                    ui.label(RichText::new(title).size(13.0).strong().color(p.ink));
                    if !subtitle.is_empty() {
                        ui.label(RichText::new(subtitle).size(11.0).color(p.ink_muted));
                    }
                });
            });
        })
        .response
        .interact(Sense::click());

    ctx.data_mut(|d| d.insert_temp(tid, resp.hovered()));
    resp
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
    let w = width.min(ui.available_width().max(110.0));
    ui.vertical(|ui| {
        ui.set_width(w);
        ui.label(
            RichText::new(label)
                .size(11.5)
                .strong()
                .color(p.ink_muted),
        );
        ui.add_space(2.0);
        ui.add(
            egui::TextEdit::singleline(buf)
                .desired_width(w)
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
    let w = width.min(ui.available_width().max(110.0));
    ui.vertical(|ui| {
        ui.set_width(w);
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
                .desired_width(w)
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
    let compact = ui.available_width() < 640.0;
    ui.vertical(|ui| {
        ui.label(
            RichText::new(title)
                .size(if compact { 19.5 } else { 22.5 })
                .strong()
                .color(p.ink),
        );
        if !subtitle.is_empty() {
            ui.add_space(2.0);
            ui.label(RichText::new(subtitle).size(12.5).color(p.ink_muted));
        }
    });
    ui.add_space(12.0);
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
    kpi_tile_animated(ui, title, title, value, sub, 0.0, false, accent, p);
}

#[allow(clippy::too_many_arguments)]
pub fn kpi_tile_animated(
    ui: &mut egui::Ui,
    id_salt: &str,
    title: &str,
    value: &str,
    sub: &str,
    meter_frac: f32,
    show_meter: bool,
    accent: Color32,
    p: Palette,
) {
    let ctx = ui.ctx().clone();
    let tid = ui.id().with("kpi").with(id_salt);
    let was_hovered = ctx.data(|d| d.get_temp::<bool>(tid)).unwrap_or(false);
    let hover_t = ctx.animate_bool_with_time(tid.with("hv"), was_hovered, 0.18);
    let now_t = ctx.input(|i| i.time);
    let anim_frac = ctx.animate_value_with_time(tid.with("bar"), meter_frac.clamp(0.0, 1.0), 0.55);

    let bg = lerp_color(p.card, p.card_high, hover_t * 0.45);
    let border = lerp_color(p.border, accent, hover_t * 0.55);
    let compact = ui.available_width() < 210.0;

    let inner = egui::Frame::none()
        .fill(bg)
        .stroke(Stroke::new(1.0_f32, border))
        .rounding(Rounding::same(16.0))
        .inner_margin(Margin::symmetric(16.0, 14.0))
        .show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                let (dot, _) = ui.allocate_exact_size(Vec2::new(4.0, 13.0), Sense::hover());
                ui.painter().rect_filled(dot, Rounding::same(2.0), accent);
                ui.label(
                    RichText::new(title)
                        .size(if compact { 10.5 } else { 11.5 })
                        .strong()
                        .color(p.ink_muted),
                );
            });
            ui.add_space(6.0);
            ui.label(
                RichText::new(value)
                    .size(if compact { 18.0 } else { 21.0 })
                    .strong()
                    .color(p.ink),
            );
            if show_meter {
                ui.add_space(7.0);
                let (bar_r, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 4.5), Sense::hover());
                draw_animated_bar(ui.painter(), bar_r, anim_frac, p.card_low, accent, now_t, 3.0);
            }
            if !sub.is_empty() {
                ui.add_space(if show_meter { 5.0 } else { 3.0 });
                ui.label(RichText::new(sub).size(11.5).color(accent));
            }
        });

    let hovered = inner.response.hovered();
    ctx.data_mut(|d| d.insert_temp(tid, hovered));

    // Crisp subtle accent hairline at top of card
    let r = inner.response.rect;
    let bar_w = (r.width() * 0.28).clamp(24.0, 68.0);
    ui.painter().line_segment(
        [
            Pos2::new(r.left() + 18.0, r.top() + 1.0),
            Pos2::new(r.left() + 18.0 + bar_w, r.top() + 1.0),
        ],
        Stroke::new(
            1.8_f32,
            Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), 145),
        ),
    );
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

/// Hardware-accelerated bilinear gradient rounded rectangle shape for Hero Cards.
pub fn build_hero_gradient_shape(
    rect: egui::Rect,
    top_left: Color32,
    bottom_right: Color32,
    rounding: f32,
) -> egui::Shape {
    if rect.width() <= 2.0 || rect.height() <= 2.0 {
        return egui::Shape::Noop;
    }
    let r = rounding.min(rect.width() * 0.5).min(rect.height() * 0.5).max(1.0);
    let mid_col = lerp_color(top_left, bottom_right, 0.40);
    let top_right = lerp_color(top_left, bottom_right, 0.34);
    let bottom_left = lerp_color(top_left, bottom_right, 0.64);

    let bilerp_col = |pos: Pos2| -> Color32 {
        let tx = ((pos.x - rect.left()) / rect.width()).clamp(0.0, 1.0);
        let ty = ((pos.y - rect.top()) / rect.height()).clamp(0.0, 1.0);
        let top = lerp_color(top_left, top_right, tx);
        let bot = lerp_color(bottom_left, bottom_right, tx);
        lerp_color(top, bot, ty)
    };

    let mut perimeter: Vec<Pos2> = Vec::with_capacity(28);
    let segs = 6usize;
    let corners = [
        (Pos2::new(rect.left() + r, rect.top() + r), std::f32::consts::PI, 1.5 * std::f32::consts::PI),
        (Pos2::new(rect.right() - r, rect.top() + r), 1.5 * std::f32::consts::PI, 2.0 * std::f32::consts::PI),
        (Pos2::new(rect.right() - r, rect.bottom() - r), 0.0, 0.5 * std::f32::consts::PI),
        (Pos2::new(rect.left() + r, rect.bottom() - r), 0.5 * std::f32::consts::PI, std::f32::consts::PI),
    ];
    for (center, start_a, end_a) in corners {
        for i in 0..=segs {
            let a = start_a + (end_a - start_a) * (i as f32 / segs as f32);
            perimeter.push(Pos2::new(center.x + r * a.cos(), center.y + r * a.sin()));
        }
    }

    let mut mesh = egui::Mesh::default();
    mesh.vertices.push(egui::epaint::Vertex {
        pos: rect.center(),
        uv: egui::epaint::WHITE_UV,
        color: mid_col,
    });
    for pt in &perimeter {
        mesh.vertices.push(egui::epaint::Vertex {
            pos: *pt,
            uv: egui::epaint::WHITE_UV,
            color: bilerp_col(*pt),
        });
    }
    let count = perimeter.len() as u32;
    for i in 1..=count {
        let next = if i == count { 1 } else { i + 1 };
        mesh.add_triangle(0, i, next);
    }
    egui::Shape::mesh(mesh)
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum FlowIconKind {
    Income,
    Expense,
    Transfer,
    BalanceSync,
    Savings,
    Depends,
    NetworkFee,
    Household,
}

pub fn draw_flow_icon(
    painter: &egui::Painter,
    center: Pos2,
    s: f32,
    kind: FlowIconKind,
    color: Color32,
) {
    let st = Stroke::new((s * 0.13).max(1.5), color);
    let r = s * 0.42;
    match kind {
        FlowIconKind::Income => {
            // Downward inward arrow into tray line
            painter.line_segment(
                [Pos2::new(center.x, center.y - r), Pos2::new(center.x, center.y + r * 0.65)],
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x - r * 0.48, center.y + r * 0.15), Pos2::new(center.x, center.y + r * 0.68)],
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x + r * 0.48, center.y + r * 0.15), Pos2::new(center.x, center.y + r * 0.68)],
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x - r * 0.72, center.y + r * 0.92), Pos2::new(center.x + r * 0.72, center.y + r * 0.92)],
                st,
            );
        }
        FlowIconKind::Expense => {
            // Upward outward arrow
            painter.line_segment(
                [Pos2::new(center.x, center.y + r * 0.92), Pos2::new(center.x, center.y - r * 0.68)],
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x - r * 0.50, center.y - r * 0.15), Pos2::new(center.x, center.y - r * 0.72)],
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x + r * 0.50, center.y - r * 0.15), Pos2::new(center.x, center.y - r * 0.72)],
                st,
            );
        }
        FlowIconKind::Transfer => {
            // Opposing horizontal arrows
            let y1 = center.y - r * 0.36;
            let y2 = center.y + r * 0.36;
            painter.line_segment([Pos2::new(center.x - r * 0.8, y1), Pos2::new(center.x + r * 0.75, y1)], st);
            painter.line_segment([Pos2::new(center.x + r * 0.38, y1 - r * 0.28), Pos2::new(center.x + r * 0.78, y1)], st);
            painter.line_segment([Pos2::new(center.x + r * 0.38, y1 + r * 0.28), Pos2::new(center.x + r * 0.78, y1)], st);
            painter.line_segment([Pos2::new(center.x + r * 0.8, y2), Pos2::new(center.x - r * 0.75, y2)], st);
            painter.line_segment([Pos2::new(center.x - r * 0.38, y2 - r * 0.28), Pos2::new(center.x - r * 0.78, y2)], st);
            painter.line_segment([Pos2::new(center.x - r * 0.38, y2 + r * 0.28), Pos2::new(center.x - r * 0.78, y2)], st);
        }
        FlowIconKind::BalanceSync => {
            // Circular sync arc
            painter.circle_stroke(center, r * 0.72, st);
            painter.circle_filled(Pos2::new(center.x + r * 0.55, center.y - r * 0.45), r * 0.24, color);
        }
        FlowIconKind::Savings => {
            // Diamond vault gem
            let pts = vec![
                Pos2::new(center.x, center.y - r * 0.85),
                Pos2::new(center.x + r * 0.80, center.y),
                Pos2::new(center.x, center.y + r * 0.85),
                Pos2::new(center.x - r * 0.80, center.y),
            ];
            painter.add(egui::Shape::convex_polygon(pts, Color32::TRANSPARENT, st));
        }
        FlowIconKind::Depends => {
            // Shield-like reserve dot
            painter.rect_stroke(
                egui::Rect::from_center_size(center, Vec2::splat(r * 1.4)),
                Rounding::same(3.0),
                st,
            );
            painter.circle_filled(center, r * 0.28, color);
        }
        FlowIconKind::NetworkFee => {
            painter.line_segment(
                [Pos2::new(center.x - r * 0.65, center.y + r * 0.65), Pos2::new(center.x + r * 0.65, center.y - r * 0.65)],
                st,
            );
            painter.circle_filled(Pos2::new(center.x - r * 0.52, center.y - r * 0.48), r * 0.24, color);
            painter.circle_filled(Pos2::new(center.x + r * 0.52, center.y + r * 0.48), r * 0.24, color);
        }
        FlowIconKind::Household => {
            // Crisp minimal roof + base
            painter.line_segment([Pos2::new(center.x - r * 0.82, center.y), Pos2::new(center.x, center.y - r * 0.78)], st);
            painter.line_segment([Pos2::new(center.x + r * 0.82, center.y), Pos2::new(center.x, center.y - r * 0.78)], st);
            painter.rect_stroke(
                egui::Rect::from_min_max(
                    Pos2::new(center.x - r * 0.55, center.y),
                    Pos2::new(center.x + r * 0.55, center.y + r * 0.76),
                ),
                Rounding::same(1.5),
                st,
            );
        }
    }
}

pub fn draw_quick_action_icon(
    painter: &egui::Painter,
    center: Pos2,
    s: f32,
    id_salt: &str,
    color: Color32,
) {
    let st = Stroke::new(1.6_f32, color);
    let r = s * 0.46;
    match id_salt {
        "qa_txn" => {
            painter.line_segment([Pos2::new(center.x - r, center.y), Pos2::new(center.x + r, center.y)], st);
            painter.line_segment([Pos2::new(center.x, center.y - r), Pos2::new(center.x, center.y + r)], st);
        }
        "qa_wallet" => draw_flow_icon(painter, center, s, FlowIconKind::Transfer, color),
        "qa_inv" => draw_nav_icon(painter, center, s, NavTab::Invoices, color),
        "qa_bills" => draw_nav_icon(painter, center, s, NavTab::Savings, color),
        "qa_pdf" => {
            // Document + bottom download bar
            painter.rect_stroke(
                egui::Rect::from_center_size(center, Vec2::new(s * 0.76, s * 0.92)),
                Rounding::same(2.0),
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x - r * 0.45, center.y - r * 0.30), Pos2::new(center.x + r * 0.45, center.y - r * 0.30)],
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x - r * 0.45, center.y + r * 0.15), Pos2::new(center.x + r * 0.45, center.y + r * 0.15)],
                st,
            );
        }
        _ => draw_nav_icon(painter, center, s, NavTab::Dashboard, color),
    }
}

/// Crisp procedural vector icons for every sidebar destination (zero font fallback / tofu artifacts).
pub fn draw_nav_icon(
    painter: &egui::Painter,
    center: Pos2,
    s: f32,
    tab: NavTab,
    color: Color32,
) {
    let st = Stroke::new((s * 0.115).max(1.45), color);
    let r = s * 0.45;
    match tab {
        NavTab::Dashboard => {
            // 2x2 Bento squares
            let box_sz = Vec2::splat(r * 0.76);
            let off = r * 0.48;
            for (dx, dy) in [(-off, -off), (off, -off), (-off, off), (off, off)] {
                painter.rect_stroke(
                    egui::Rect::from_center_size(Pos2::new(center.x + dx, center.y + dy), box_sz),
                    Rounding::same(2.0),
                    st,
                );
            }
        }
        NavTab::Wallet => {
            // Wallet body + clasp
            painter.rect_stroke(
                egui::Rect::from_center_size(center, Vec2::new(s * 0.92, s * 0.72)),
                Rounding::same(2.5),
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x + r * 0.25, center.y), Pos2::new(center.x + r * 0.95, center.y)],
                st,
            );
            painter.circle_filled(Pos2::new(center.x + r * 0.45, center.y), s * 0.08, color);
        }
        NavTab::Transactions => {
            // Crisp ledger lines with dots
            for dy in [-r * 0.56, 0.0, r * 0.56] {
                painter.circle_filled(Pos2::new(center.x - r * 0.68, center.y + dy), s * 0.075, color);
                painter.line_segment(
                    [Pos2::new(center.x - r * 0.34, center.y + dy), Pos2::new(center.x + r * 0.84, center.y + dy)],
                    st,
                );
            }
        }
        NavTab::Pending => {
            // Clock circle + hands
            painter.circle_stroke(center, r * 0.88, st);
            painter.line_segment([center, Pos2::new(center.x, center.y - r * 0.48)], st);
            painter.line_segment([center, Pos2::new(center.x + r * 0.42, center.y + r * 0.16)], st);
        }
        NavTab::Bills => {
            // Receipt card + check/lines
            painter.rect_stroke(
                egui::Rect::from_center_size(center, Vec2::new(s * 0.76, s * 0.90)),
                Rounding::same(2.0),
                st,
            );
            painter.line_segment([Pos2::new(center.x - r * 0.42, center.y - r * 0.28), Pos2::new(center.x + r * 0.42, center.y - r * 0.28)], st);
            painter.line_segment([Pos2::new(center.x - r * 0.42, center.y + r * 0.22), Pos2::new(center.x + r * 0.20, center.y + r * 0.22)], st);
        }
        NavTab::Invoices => {
            // Stacked invoice sheet
            painter.rect_stroke(
                egui::Rect::from_center_size(center, Vec2::new(s * 0.78, s * 0.90)),
                Rounding::same(2.0),
                st,
            );
            painter.line_segment([Pos2::new(center.x - r * 0.44, center.y - r * 0.36), Pos2::new(center.x + r * 0.44, center.y - r * 0.36)], st);
            painter.line_segment([Pos2::new(center.x - r * 0.44, center.y), Pos2::new(center.x + r * 0.44, center.y)], st);
            painter.line_segment([Pos2::new(center.x - r * 0.44, center.y + r * 0.36), Pos2::new(center.x + r * 0.12, center.y + r * 0.36)], st);
        }
        NavTab::Parties => {
            // Person avatar head + shoulders
            painter.circle_stroke(Pos2::new(center.x, center.y - r * 0.35), r * 0.36, st);
            painter.line_segment(
                [Pos2::new(center.x - r * 0.74, center.y + r * 0.78), Pos2::new(center.x - r * 0.50, center.y + r * 0.24)],
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x - r * 0.50, center.y + r * 0.24), Pos2::new(center.x + r * 0.50, center.y + r * 0.24)],
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x + r * 0.50, center.y + r * 0.24), Pos2::new(center.x + r * 0.74, center.y + r * 0.78)],
                st,
            );
        }
        NavTab::Analytics => {
            // 3 ascending chart bars
            let bw = r * 0.34;
            let base_y = center.y + r * 0.80;
            for (dx, h) in [(-r * 0.62, r * 0.78), (0.0, r * 1.48), (r * 0.62, r * 1.12)] {
                painter.rect_filled(
                    egui::Rect::from_min_max(
                        Pos2::new(center.x + dx - bw * 0.5, base_y - h),
                        Pos2::new(center.x + dx + bw * 0.5, base_y),
                    ),
                    Rounding::same(1.5),
                    color,
                );
            }
        }
        NavTab::Savings => {
            draw_flow_icon(painter, center, s, FlowIconKind::Savings, color);
        }
        NavTab::NetworkFees => {
            draw_flow_icon(painter, center, s, FlowIconKind::NetworkFee, color);
        }
        NavTab::Trash => {
            // Bin body + lid
            painter.line_segment([Pos2::new(center.x - r * 0.76, center.y - r * 0.55), Pos2::new(center.x + r * 0.76, center.y - r * 0.55)], st);
            painter.line_segment([Pos2::new(center.x - r * 0.28, center.y - r * 0.80), Pos2::new(center.x + r * 0.28, center.y - r * 0.80)], st);
            painter.rect_stroke(
                egui::Rect::from_min_max(
                    Pos2::new(center.x - r * 0.56, center.y - r * 0.55),
                    Pos2::new(center.x + r * 0.56, center.y + r * 0.82),
                ),
                Rounding::same(2.0),
                st,
            );
        }
        NavTab::Settings => {
            // Ring gear + 4 axial notches + center hole
            painter.circle_stroke(center, r * 0.62, st);
            painter.circle_filled(center, r * 0.20, color);
            for (dx, dy) in [(0.0, -r * 0.90), (0.0, r * 0.90), (-r * 0.90, 0.0), (r * 0.90, 0.0)] {
                painter.circle_filled(Pos2::new(center.x + dx, center.y + dy), s * 0.085, color);
            }
        }
    }
}

/// Interactive Animated Grouped Bar Chart (Income vs Expense across recent active dates).
pub fn draw_cashflow_bar_chart(
    ui: &mut egui::Ui,
    buckets: &[(String, i64, i64)],
    currency: &str,
    masked: bool,
    lang: AppLanguage,
    enter_p: f32,
    p: Palette,
) {
    crate::theme::card_frame(p).show(ui, |ui| {
        ui.set_width(ui.available_width());
        ui.horizontal(|ui| {
            card_header(
                ui,
                tr(lang, "Mwenendo wa Mapato na Matumizi", "Cashflow Trend (In vs Out)"),
                tr(lang, "Siku za hivi karibuni katika kipindi", "Recent active dates in period"),
                p,
            );
            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                ui.horizontal(|ui| {
                    let (dot_out, _) = ui.allocate_exact_size(Vec2::splat(8.0), Sense::hover());
                    ui.painter().circle_filled(dot_out.center(), 4.0, p.cherry);
                    ui.label(RichText::new(tr(lang, "Kutoka", "Out")).size(11.5).color(p.ink_muted));
                    ui.add_space(6.0);
                    let (dot_in, _) = ui.allocate_exact_size(Vec2::splat(8.0), Sense::hover());
                    ui.painter().circle_filled(dot_in.center(), 4.0, p.emerald);
                    ui.label(RichText::new(tr(lang, "Kuingia", "In")).size(11.5).color(p.ink_muted));
                });
            });
        });

        ui.add_space(10.0);

        if buckets.is_empty() {
            crate::theme::recessed_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.label(
                    RichText::new(tr(
                        lang,
                        "Hakuna miamala ya kutosha kuchora grafu katika kipindi hiki.",
                        "No activity in this period to chart yet.",
                    ))
                    .color(p.ink_muted),
                );
            });
            return;
        }

        let max_val = buckets
            .iter()
            .flat_map(|(_, inc, out)| [*inc, *out])
            .max()
            .unwrap_or(1)
            .max(1) as f32;

        let chart_h = 152.0_f32;
        let (rect, resp) = ui.allocate_exact_size(
            Vec2::new(ui.available_width(), chart_h),
            Sense::hover(),
        );
        let painter = ui.painter();
        let plot_top = rect.top() + 8.0;
        let plot_bot = rect.bottom() - 24.0;
        let plot_h = (plot_bot - plot_top).max(40.0);
        let plot_left = rect.left() + 6.0;
        let plot_right = rect.right() - 6.0;
        let plot_w = (plot_right - plot_left).max(60.0);

        // Subtle horizontal reference gridlines
        for step in 0..=3 {
            let frac = step as f32 / 3.0;
            let y = plot_bot - plot_h * frac;
            painter.line_segment(
                [Pos2::new(plot_left, y), Pos2::new(plot_right, y)],
                Stroke::new(if step == 0 { 1.1_f32 } else { 0.6_f32 }, p.border_soft),
            );
            if step == 3 && !masked {
                painter.text(
                    Pos2::new(plot_left, plot_top - 2.0),
                    egui::Align2::LEFT_TOP,
                    format_compact_cents(max_val as i64, currency),
                    egui::FontId::proportional(10.0),
                    p.ink_muted,
                );
            }
        }

        let ctx = ui.ctx().clone();
        let pointer_pos = resp.hover_pos();
        let slot_w = plot_w / (buckets.len() as f32);
        let bar_w = (slot_w * 0.28).clamp(7.0, 22.0);
        let pair_gap = (bar_w * 0.25).clamp(2.0, 6.0);
        let mut hovered_info: Option<(Pos2, &str, i64, i64)> = None;

        for (idx, (lbl, inc, out)) in buckets.iter().enumerate() {
            let cx = plot_left + slot_w * (idx as f32 + 0.5);
            let slot_rect = egui::Rect::from_min_max(
                Pos2::new(cx - slot_w * 0.46, plot_top),
                Pos2::new(cx + slot_w * 0.46, plot_bot),
            );
            let is_hv = pointer_pos.map(|pt| slot_rect.contains(pt)).unwrap_or(false);
            if is_hv {
                painter.rect_filled(
                    slot_rect,
                    Rounding::same(6.0),
                    Color32::from_rgba_unmultiplied(p.ink.r(), p.ink.g(), p.ink.b(), if p.is_dark { 14 } else { 10 }),
                );
                hovered_info = Some((Pos2::new(cx, plot_top), lbl.as_str(), *inc, *out));
            }

            let f_in = animated_fraction(&ctx, ui.id().with("chart_in").with(idx), (*inc as f32) / max_val, enter_p);
            let f_out = animated_fraction(&ctx, ui.id().with("chart_out").with(idx), (*out as f32) / max_val, enter_p);

            let h_in = (plot_h * f_in).max(if *inc > 0 { 4.0 } else { 0.0 });
            let h_out = (plot_h * f_out).max(if *out > 0 { 4.0 } else { 0.0 });

            if h_in > 0.5 {
                let r_in = egui::Rect::from_min_max(
                    Pos2::new(cx - pair_gap * 0.5 - bar_w, plot_bot - h_in),
                    Pos2::new(cx - pair_gap * 0.5, plot_bot),
                );
                painter.rect_filled(r_in, Rounding { nw: 4.0, ne: 4.0, sw: 1.0, se: 1.0 }, p.emerald);
            }
            if h_out > 0.5 {
                let r_out = egui::Rect::from_min_max(
                    Pos2::new(cx + pair_gap * 0.5, plot_bot - h_out),
                    Pos2::new(cx + pair_gap * 0.5 + bar_w, plot_bot),
                );
                painter.rect_filled(r_out, Rounding { nw: 4.0, ne: 4.0, sw: 1.0, se: 1.0 }, p.cherry);
            }

            painter.text(
                Pos2::new(cx, plot_bot + 13.0),
                egui::Align2::CENTER_CENTER,
                lbl,
                egui::FontId::proportional(10.5),
                if is_hv { p.ink } else { p.ink_muted },
            );
        }

        if let Some((anchor, lbl, inc, out)) = hovered_info {
            let summary_txt = if masked {
                "***  |  ***".to_string()
            } else {
                format!(
                    "+{}  |  -{}",
                    format_money_cents(inc, currency, false),
                    format_money_cents(out, currency, false),
                )
            };
            let tip_w = (summary_txt.len() as f32 * 6.8 + 26.0).clamp(160.0, 290.0);
            let tip_x = anchor.x.clamp(plot_left + tip_w * 0.5, plot_right - tip_w * 0.5);
            let tip_rect = egui::Rect::from_center_size(Pos2::new(tip_x, plot_top + 22.0), Vec2::new(tip_w, 44.0));
            painter.rect(tip_rect, Rounding::same(8.0), p.card_high, Stroke::new(1.0_f32, p.border));
            painter.text(
                Pos2::new(tip_rect.left() + 10.0, tip_rect.top() + 7.0),
                egui::Align2::LEFT_TOP,
                lbl,
                egui::FontId::proportional(10.5),
                p.ink,
            );
            painter.text(
                Pos2::new(tip_rect.left() + 10.0, tip_rect.top() + 22.0),
                egui::Align2::LEFT_TOP,
                summary_txt,
                egui::FontId::proportional(11.0),
                p.emerald,
            );
        }
    });
}

pub struct PipelineCardItem {
    pub title: String,
    pub subtitle: String,
    pub amount_text: String,
    pub date_tag: String,
    pub badge_accent: Color32,
    pub monogram: String,
    pub target_tab: NavTab,
}

pub struct PipelineColumn {
    pub dot_color: Color32,
    pub title: String,
    pub count: usize,
    pub total_text: String,
    pub empty_text: String,
    pub target_tab: NavTab,
    pub cards: Vec<PipelineCardItem>,
}

/// Kanban-style 4-column interactive business pipeline board matching modern desktop workspace UI.
pub fn draw_pipeline_board(
    ui: &mut egui::Ui,
    columns: &[PipelineColumn],
    p: Palette,
) -> Option<NavTab> {
    let mut clicked_tab: Option<NavTab> = None;
    let ctx = ui.ctx().clone();

    responsive_grid(ui, columns, 235.0, 4, 12.0, |col_ui, col_idx, col| {
        egui::Frame::none()
            .fill(p.card_low)
            .stroke(Stroke::new(1.0_f32, p.border_soft))
            .rounding(Rounding::same(16.0))
            .inner_margin(Margin::same(11.0))
            .show(col_ui, |ui| {
                ui.set_width(ui.available_width());

                // Column Header: Status dot + Title + Count + Right-aligned Total
                let hdr_resp = ui
                    .horizontal(|ui| {
                        let (dot_r, _) = ui.allocate_exact_size(Vec2::splat(10.0), Sense::hover());
                        ui.painter().circle_filled(dot_r.center(), 4.0, col.dot_color);
                        ui.label(RichText::new(&col.title).size(13.0).strong().color(p.ink));
                        ui.label(
                            RichText::new(format!("{}", col.count))
                                .size(12.0)
                                .strong()
                                .color(p.ink_muted),
                        );
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            ui.label(
                                RichText::new(&col.total_text)
                                    .size(12.0)
                                    .strong()
                                    .color(p.ink_muted),
                            );
                        });
                    })
                    .response
                    .interact(Sense::click());
                if hdr_resp.clicked() {
                    clicked_tab = Some(col.target_tab);
                }

                ui.add_space(8.0);

                if col.cards.is_empty() {
                    egui::Frame::none()
                        .fill(p.card)
                        .stroke(Stroke::new(0.8_f32, p.border_soft))
                        .rounding(Rounding::same(12.0))
                        .inner_margin(Margin::symmetric(12.0, 14.0))
                        .show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            ui.label(RichText::new(&col.empty_text).size(11.5).color(p.ink_muted));
                        });
                    return;
                }

                for (card_idx, item) in col.cards.iter().enumerate() {
                    let cid = ui.id().with("pipe_card").with(col_idx).with(card_idx);
                    let was_hv = ctx.data(|d| d.get_temp::<bool>(cid)).unwrap_or(false);
                    let hv_t = ctx.animate_bool_with_time(cid.with("hv"), was_hv, 0.16);
                    let bg = lerp_color(p.card, p.card_high, hv_t * 0.75);
                    let bd = lerp_color(p.border_soft, item.badge_accent, hv_t * 0.55);

                    let c_resp = egui::Frame::none()
                        .fill(bg)
                        .stroke(Stroke::new(1.0_f32, bd))
                        .rounding(Rounding::same(13.0))
                        .inner_margin(Margin::symmetric(11.0, 10.0))
                        .show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            ui.horizontal(|ui| {
                                // Vivid circular pastel icon badge
                                let (icon_r, _) = ui.allocate_exact_size(Vec2::splat(28.0), Sense::hover());
                                let badge_bg = Color32::from_rgba_unmultiplied(
                                    item.badge_accent.r(),
                                    item.badge_accent.g(),
                                    item.badge_accent.b(),
                                    if p.is_dark { 46 } else { 30 },
                                );
                                ui.painter().circle_filled(icon_r.center(), 14.0, badge_bg);
                                ui.painter().circle_stroke(
                                    icon_r.center(),
                                    14.0,
                                    Stroke::new(
                                        1.0_f32,
                                        Color32::from_rgba_unmultiplied(
                                            item.badge_accent.r(),
                                            item.badge_accent.g(),
                                            item.badge_accent.b(),
                                            95,
                                        ),
                                    ),
                                );
                                draw_nav_icon(
                                    ui.painter(),
                                    icon_r.center(),
                                    12.5,
                                    item.target_tab,
                                    item.badge_accent,
                                );
                                ui.add_space(4.0);
                                ui.vertical(|ui| {
                                    ui.add(
                                        egui::Label::new(
                                            RichText::new(&item.title)
                                                .size(12.5)
                                                .strong()
                                                .color(p.ink),
                                        )
                                        .truncate(),
                                    );
                                    if !item.subtitle.is_empty() {
                                        ui.add(
                                            egui::Label::new(
                                                RichText::new(&item.subtitle)
                                                    .size(11.0)
                                                    .color(p.ink_muted),
                                            )
                                            .truncate(),
                                        );
                                    }
                                });
                            });

                            ui.add_space(7.0);

                            // Bottom metadata row: Amount + Date tag + Monogram chip
                            ui.horizontal(|ui| {
                                ui.label(
                                    RichText::new(&item.amount_text)
                                        .size(12.0)
                                        .strong()
                                        .color(p.ink),
                                );
                                if !item.date_tag.is_empty() {
                                    ui.label(
                                        RichText::new(&item.date_tag)
                                            .size(10.5)
                                            .color(p.ink_muted),
                                    );
                                }
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    let (mono_r, _) = ui.allocate_exact_size(Vec2::splat(20.0), Sense::hover());
                                    ui.painter().circle_filled(
                                        mono_r.center(),
                                        10.0,
                                        Color32::from_rgba_unmultiplied(
                                            item.badge_accent.r(),
                                            item.badge_accent.g(),
                                            item.badge_accent.b(),
                                            if p.is_dark { 58 } else { 36 },
                                        ),
                                    );
                                    ui.painter().text(
                                        mono_r.center(),
                                        egui::Align2::CENTER_CENTER,
                                        &item.monogram,
                                        egui::FontId::proportional(9.5),
                                        item.badge_accent,
                                    );
                                });
                            });
                        })
                        .response
                        .interact(Sense::click());

                    ctx.data_mut(|d| d.insert_temp(cid, c_resp.hovered()));
                    if c_resp.clicked() {
                        clicked_tab = Some(item.target_tab);
                    }
                    if card_idx + 1 < col.cards.len() {
                        ui.add_space(7.0);
                    }
                }
            });
    });

    clicked_tab
}

/// Crisp circular utility button for top-right toolbar pills.
pub fn icon_circle_btn(
    ui: &mut egui::Ui,
    id_salt: &str,
    diameter: f32,
    fill: Color32,
    stroke: Color32,
    tooltip: &str,
    draw_inner: impl FnOnce(&egui::Painter, Pos2),
) -> egui::Response {
    let ctx = ui.ctx().clone();
    let tid = ui.id().with("cbtn").with(id_salt);
    let was_hv = ctx.data(|d| d.get_temp::<bool>(tid)).unwrap_or(false);
    let hv_t = ctx.animate_bool_with_time(tid.with("hv"), was_hv, 0.14);

    let (rect, resp) = ui.allocate_exact_size(Vec2::splat(diameter), Sense::click());
    let bg = lerp_color(fill, Color32::WHITE, hv_t * 0.08);
    ui.painter().circle_filled(rect.center(), diameter * 0.5, bg);
    ui.painter().circle_stroke(rect.center(), diameter * 0.5, Stroke::new(1.0_f32, stroke));
    draw_inner(ui.painter(), rect.center());
    ctx.data_mut(|d| d.insert_temp(tid, resp.hovered()));
    resp.on_hover_text(tooltip)
}

/// Vivid floating dock circular launcher button with active dot & smooth hover glow.
pub fn dock_tab_circle(
    ui: &mut egui::Ui,
    active: bool,
    tab: NavTab,
    bg_col: Color32,
    tooltip: &str,
    p: Palette,
) -> egui::Response {
    let ctx = ui.ctx().clone();
    let tid = ui.id().with("dock_icon").with(tooltip);
    let was_hv = ctx.data(|d| d.get_temp::<bool>(tid)).unwrap_or(false);
    let hv_t = ctx.animate_bool_with_time(tid.with("hv"), was_hv, 0.15);

    let (rect, resp) = ui.allocate_exact_size(Vec2::new(36.0, 42.0), Sense::click());
    let cy = rect.center().y - 2.0 - hv_t * 2.5;
    let center = Pos2::new(rect.center().x, cy);
    let radius = 16.0 + hv_t * 1.2;

    if active {
        ui.painter().circle_stroke(
            center,
            radius + 3.0,
            Stroke::new(1.5_f32, Color32::from_rgba_unmultiplied(bg_col.r(), bg_col.g(), bg_col.b(), 170)),
        );
    }
    ui.painter().circle_filled(center, radius, bg_col);
    draw_nav_icon(ui.painter(), center, 15.0, tab, Color32::WHITE);

    if active {
        ui.painter().circle_filled(
            Pos2::new(rect.center().x, rect.bottom() - 2.0),
            2.4,
            if p.is_dark { Color32::WHITE } else { bg_col },
        );
    }

    ctx.data_mut(|d| d.insert_temp(tid, resp.hovered()));
    resp.on_hover_text(tooltip)
}


