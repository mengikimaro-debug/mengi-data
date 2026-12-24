use egui::{Color32, FontData, FontDefinitions, FontFamily, Margin, Pos2, RichText, Rounding, Sense, Stroke, Vec2};

use crate::models::{
    format_compact_cents, format_money_cents, tr, AccentTheme, AppLanguage, NavTab,
    SettingsSection,
};
use crate::motion::{
    animated_fraction, draw_animated_bar, draw_hero_backdrop, draw_pulse_dot, lerp_color,
};
use crate::theme::Palette;

const PLUS_JAKARTA_TTF: &[u8] =
    include_bytes!("../../app/src/main/res/font/plus_jakarta_sans.ttf");
const INTER_TTF: &[u8] = include_bytes!("../../app/src/main/res/font/inter.ttf");
const JETBRAINS_MONO_TTF: &[u8] =
    include_bytes!("../../app/src/main/res/font/jetbrains_mono.ttf");
const APP_ICON_128_RGBA: &[u8] = include_bytes!("../assets/vaultledger_128.rgba");

pub const FONT_SEMIBOLD: &str = "semibold";
pub const FONT_BOLD: &str = "bold";
pub const FONT_MONO_BOLD: &str = "mono_bold";

#[inline]
pub fn font_regular(size: f32) -> egui::FontId {
    egui::FontId::new(size, FontFamily::Proportional)
}

#[inline]
pub fn font_semi(size: f32) -> egui::FontId {
    egui::FontId::new(size, FontFamily::Name(FONT_SEMIBOLD.into()))
}

#[inline]
pub fn font_bold(size: f32) -> egui::FontId {
    egui::FontId::new(size, FontFamily::Name(FONT_BOLD.into()))
}

#[inline]
pub fn font_mono(size: f32) -> egui::FontId {
    egui::FontId::new(size, FontFamily::Monospace)
}

#[inline]
pub fn font_mono_bold(size: f32) -> egui::FontId {
    egui::FontId::new(size, FontFamily::Name(FONT_MONO_BOLD.into()))
}

/// Crisp status pill with a painted vector indicator dot (avoids inconsistent Unicode bullet glyphs).
pub fn draw_dot_pill(
    ui: &mut egui::Ui,
    dot_color: Color32,
    text: &str,
    ink: Color32,
    bg: Color32,
    border: Color32,
) {
    egui::Frame::none()
        .fill(bg)
        .stroke(Stroke::new(1.0_f32, border))
        .rounding(Rounding::same(12.0))
        .inner_margin(Margin::symmetric(9.5, 3.5))
        .show(ui, |ui| {
            ui.horizontal(|ui| {
                ui.spacing_mut().item_spacing.x = 5.0;
                let (dot_r, _) = ui.allocate_exact_size(Vec2::splat(7.0), Sense::hover());
                ui.painter().circle_filled(dot_r.center(), 3.2, dot_color);
                ui.label(RichText::new(text).font(font_semi(11.0)).color(ink));
            });
        });
}

/// Renders a sleek, centered, window-responsive Popup View modal with dimmed click-outside backdrop,
/// subtle accent hairline header, crisp vector close button, and smooth scrollable body.
/// Returns `true` if the user requested closing the popup (clicking backdrop or the × button).
pub fn show_popup_modal(
    ctx: &egui::Context,
    id: &str,
    title: &str,
    subtitle: &str,
    max_width: f32,
    p: Palette,
    add_body: impl FnOnce(&mut egui::Ui),
) -> bool {
    let mut should_close = false;
    let screen = ctx.screen_rect();

    // Dimmed backdrop covering entire window (click outside to dismiss)
    egui::Area::new(egui::Id::new(id).with("backdrop"))
        .order(egui::Order::Middle)
        .fixed_pos(screen.min)
        .show(ctx, |ui| {
            let (rect, resp) = ui.allocate_exact_size(screen.size(), Sense::click());
            let dim_a = if p.is_dark { 155 } else { 96 };
            ui.painter()
                .rect_filled(rect, Rounding::ZERO, Color32::from_rgba_unmultiplied(8, 10, 16, dim_a));
            if resp.clicked() {
                should_close = true;
            }
        });

    let win_w = (screen.width() - 32.0).clamp(300.0, max_width);
    let max_body_h = (screen.height() - 150.0).clamp(180.0, 620.0);

    egui::Window::new(id)
        .id(egui::Id::new(id).with("win"))
        .title_bar(false)
        .collapsible(false)
        .resizable(false)
        .anchor(egui::Align2::CENTER_CENTER, Vec2::ZERO)
        .default_width(win_w)
        .max_size(Vec2::new(win_w, max_body_h + 110.0))
        .constrain_to(screen.shrink(12.0))
        .order(egui::Order::Foreground)
        .frame(
            egui::Frame::none()
                .fill(p.card)
                .stroke(Stroke::new(1.1_f32, p.border))
                .rounding(Rounding::same(20.0))
                .inner_margin(Margin::same(0.0)),
        )
        .show(ctx, |ui| {
            ui.set_width(win_w);
            ui.set_max_width(win_w);

            // Top subtle accent bar
            let (top_bar, _) = ui.allocate_exact_size(Vec2::new(win_w, 3.0), Sense::hover());
            ui.painter().rect_filled(
                egui::Rect::from_min_size(top_bar.min, Vec2::new(win_w, 3.0)),
                Rounding {
                    nw: 20.0,
                    ne: 20.0,
                    sw: 0.0,
                    se: 0.0,
                },
                p.cherry,
            );

            // Crisp header bar
            egui::Frame::none()
                .inner_margin(Margin::symmetric(20.0, 14.0))
                .show(ui, |ui| {
                    ui.set_width((win_w - 40.0).max(120.0));
                    ui.horizontal(|ui| {
                        ui.vertical(|ui| {
                            ui.set_max_width((win_w - 92.0).max(100.0));
                            ui.add(
                                egui::Label::new(
                                    RichText::new(title).font(font_bold(16.5)).color(p.ink),
                                )
                                .truncate(),
                            );
                            if !subtitle.is_empty() {
                                ui.add_space(1.0);
                                ui.add(
                                    egui::Label::new(
                                        RichText::new(subtitle).size(11.5).color(p.ink_muted),
                                    )
                                    .truncate(),
                                );
                            }
                        });
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            let (xr, xresp) = ui.allocate_exact_size(Vec2::splat(30.0), Sense::click());
                            let xbg = if xresp.hovered() { p.card_high } else { p.card_low };
                            let xbd = if xresp.hovered() { p.ink_muted } else { p.border_soft };
                            ui.painter().rect(xr, Rounding::same(9.0), xbg, Stroke::new(1.0_f32, xbd));
                            let xc = xr.center();
                            let xst = Stroke::new(1.6_f32, if xresp.hovered() { p.ink } else { p.ink_muted });
                            ui.painter().line_segment(
                                [Pos2::new(xc.x - 4.5, xc.y - 4.5), Pos2::new(xc.x + 4.5, xc.y + 4.5)],
                                xst,
                            );
                            ui.painter().line_segment(
                                [Pos2::new(xc.x + 4.5, xc.y - 4.5), Pos2::new(xc.x - 4.5, xc.y + 4.5)],
                                xst,
                            );
                            if xresp.clicked() {
                                should_close = true;
                            }
                        });
                    });
                });

            // Hairline divider
            let (div_r, _) = ui.allocate_exact_size(Vec2::new(win_w, 1.0), Sense::hover());
            ui.painter().rect_filled(div_r, Rounding::ZERO, p.border_soft);

            // Scrollable popup body
            egui::Frame::none()
                .inner_margin(Margin::symmetric(20.0, 16.0))
                .show(ui, |ui| {
                    ui.set_width((win_w - 40.0).max(120.0));
                    egui::ScrollArea::vertical()
                        .id_salt(egui::Id::new(id).with("scroll"))
                        .max_height(max_body_h)
                        .auto_shrink([false, true])
                        .show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            add_body(ui);
                        });
                });
        });

    should_close
}

pub fn app_viewport_icon() -> egui::IconData {
    egui::IconData {
        rgba: APP_ICON_128_RGBA.to_vec(),
        width: 128,
        height: 128,
    }
}

pub fn draw_app_brand_icon_in_rect(
    ctx: &egui::Context,
    painter: &egui::Painter,
    rect: egui::Rect,
    fallback_accent: Color32,
) {
    let tex_id_key = egui::Id::new("vaultledger_brand_icon_handle");
    let existing: Option<egui::TextureHandle> =
        ctx.data(|d| d.get_temp::<egui::TextureHandle>(tex_id_key));
    let tex = match existing {
        Some(handle) => handle,
        None => {
            let img = egui::ColorImage::from_rgba_unmultiplied([128, 128], APP_ICON_128_RGBA);
            let handle = ctx.load_texture(
                "vaultledger_brand_icon",
                img,
                egui::TextureOptions::LINEAR,
            );
            ctx.data_mut(|d| d.insert_temp(tex_id_key, handle.clone()));
            handle
        }
    };
    if tex.size()[0] > 0 {
        painter.image(
            tex.id(),
            rect,
            egui::Rect::from_min_max(Pos2::ZERO, Pos2::new(1.0, 1.0)),
            Color32::WHITE,
        );
    } else {
        painter.rect_filled(rect, Rounding::same(10.0), fallback_accent);
    }
}

pub fn draw_app_brand_icon(ui: &mut egui::Ui, size: f32, fallback_accent: Color32) {
    let (rect, _) = ui.allocate_exact_size(Vec2::splat(size), Sense::hover());
    draw_app_brand_icon_in_rect(ui.ctx(), ui.painter(), rect, fallback_accent);
}

/// Installs native Windows ClearType-hinted fonts (Segoe UI Regular/Semibold/Bold + Consolas Regular/Bold)
/// when running on Windows, with bundled Inter / Plus Jakarta Sans / JetBrains Mono and Windows Symbol/Emoji
/// fallbacks so every weight, tabular number, and glyph renders crisply without tofu boxes.
pub fn install_fonts(ctx: &egui::Context) {
    let mut fonts = FontDefinitions::default();

    fonts.font_data.insert(
        "plus_jakarta".to_owned(),
        FontData::from_static(PLUS_JAKARTA_TTF),
    );
    fonts
        .font_data
        .insert("inter_ui".to_owned(), FontData::from_static(INTER_TTF));
    fonts.font_data.insert(
        "jetbrains_mono".to_owned(),
        FontData::from_static(JETBRAINS_MONO_TTF),
    );

    let default_prop = fonts
        .families
        .get(&FontFamily::Proportional)
        .cloned()
        .unwrap_or_default();
    let default_mono = fonts
        .families
        .get(&FontFamily::Monospace)
        .cloned()
        .unwrap_or_default();

    let mut prop_chain = vec!["inter_ui".to_owned(), "plus_jakarta".to_owned()];
    prop_chain.extend(default_prop);
    let mut semi_chain = prop_chain.clone();
    let mut bold_chain = prop_chain.clone();

    let mut mono_chain = vec!["jetbrains_mono".to_owned()];
    mono_chain.extend(default_mono);
    let mut mono_bold_chain = mono_chain.clone();

    #[cfg(target_os = "windows")]
    {
        let mut try_load = |key: &str, path: &str| -> bool {
            if let Ok(bytes) = std::fs::read(path) {
                fonts
                    .font_data
                    .insert(key.to_owned(), FontData::from_owned(bytes));
                true
            } else {
                false
            }
        };

        // Native Windows Segoe UI gives razor-sharp ClearType weight separation (400 / 600 / 700)
        // and full Latin/Swahili/punctuation coverage.
        if try_load("win_segoe_reg", r"C:\Windows\Fonts\segoeui.ttf") {
            prop_chain.insert(0, "win_segoe_reg".to_owned());
        }
        if try_load("win_segoe_semi", r"C:\Windows\Fonts\seguisb.ttf") {
            semi_chain.insert(0, "win_segoe_semi".to_owned());
        } else if fonts.font_data.contains_key("win_segoe_reg") {
            semi_chain.insert(0, "win_segoe_reg".to_owned());
        }
        if try_load("win_segoe_bold", r"C:\Windows\Fonts\segoeuib.ttf") {
            bold_chain.insert(0, "win_segoe_bold".to_owned());
        } else if fonts.font_data.contains_key("win_segoe_semi") {
            bold_chain.insert(0, "win_segoe_semi".to_owned());
        } else if fonts.font_data.contains_key("win_segoe_reg") {
            bold_chain.insert(0, "win_segoe_reg".to_owned());
        }

        // Native Windows Consolas gives perfectly aligned tabular numbers for ledgers & KPIs.
        if try_load("win_consola_reg", r"C:\Windows\Fonts\consola.ttf") {
            mono_chain.insert(0, "win_consola_reg".to_owned());
        }
        if try_load("win_consola_bold", r"C:\Windows\Fonts\consolab.ttf") {
            mono_bold_chain.insert(0, "win_consola_bold".to_owned());
        } else if fonts.font_data.contains_key("win_consola_reg") {
            mono_bold_chain.insert(0, "win_consola_reg".to_owned());
        }

        // Fallback symbol & emoji fonts appended to EVERY family so glyphs never render as boxes.
        for (key, path) in [
            ("segoe_sym", r"C:\Windows\Fonts\seguisym.ttf"),
            ("segoe_emj", r"C:\Windows\Fonts\seguiemj.ttf"),
        ] {
            if try_load(key, path) {
                prop_chain.push(key.to_owned());
                semi_chain.push(key.to_owned());
                bold_chain.push(key.to_owned());
                mono_chain.push(key.to_owned());
                mono_bold_chain.push(key.to_owned());
            }
        }
    }

    fonts
        .families
        .insert(FontFamily::Proportional, prop_chain);
    fonts
        .families
        .insert(FontFamily::Name(FONT_SEMIBOLD.into()), semi_chain);
    fonts
        .families
        .insert(FontFamily::Name(FONT_BOLD.into()), bold_chain);
    fonts.families.insert(FontFamily::Monospace, mono_chain);
    fonts
        .families
        .insert(FontFamily::Name(FONT_MONO_BOLD.into()), mono_bold_chain);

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
                .font(font_semi(13.0))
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
        egui::Button::new(RichText::new(label).font(font_semi(12.5)).color(p.ink))
            .fill(p.card_high)
            .stroke(Stroke::new(1.0_f32, p.border))
            .rounding(Rounding::same(10.0))
            .min_size(Vec2::new(0.0, 35.0)),
    )
}

pub fn danger_button(ui: &mut egui::Ui, label: &str, p: Palette) -> egui::Response {
    ui.add(
        egui::Button::new(RichText::new(label).font(font_semi(12.5)).color(p.crimson))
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
        egui::Button::new(RichText::new(label).font(font_semi(11.5)).color(fg))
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
                    ui.add(
                        egui::Label::new(RichText::new(title).font(font_semi(12.5)).color(p.ink))
                            .truncate(),
                    );
                    if !subtitle.is_empty() {
                        ui.add(
                            egui::Label::new(RichText::new(subtitle).size(10.8).color(p.ink_muted))
                                .truncate(),
                        );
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
        egui::Button::new(RichText::new(label).font(font_semi(12.0)).color(fg))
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
        egui::Button::new(RichText::new(label).font(font_semi(12.0)).color(fg))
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
                .font(font_semi(11.0))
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
                .font(font_semi(11.0))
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
                .font(font_semi(11.0))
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
                .font(font_bold(if compact { 19.0 } else { 22.0 }))
                .color(p.ink),
        );
        if !subtitle.is_empty() {
            ui.add_space(2.0);
            ui.label(RichText::new(subtitle).size(12.2).color(p.ink_muted));
        }
    });
    ui.add_space(12.0);
}

pub fn card_header(ui: &mut egui::Ui, title: &str, subtitle: &str, p: Palette) {
    ui.vertical(|ui| {
        ui.label(RichText::new(title).font(font_bold(15.0)).color(p.ink));
        if !subtitle.is_empty() {
            ui.label(RichText::new(subtitle).size(11.8).color(p.ink_muted));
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
    let compact = ui.available_width() < 215.0;

    let inner = egui::Frame::none()
        .fill(bg)
        .stroke(Stroke::new(1.0_f32, border))
        .rounding(Rounding::same(16.0))
        .inner_margin(Margin::symmetric(15.0, 13.0))
        .show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                ui.spacing_mut().item_spacing.x = 6.0;
                let (dot, _) = ui.allocate_exact_size(Vec2::new(3.5, 12.0), Sense::hover());
                ui.painter().rect_filled(dot, Rounding::same(2.0), accent);
                ui.add(
                    egui::Label::new(
                        RichText::new(title)
                            .font(font_semi(if compact { 10.2 } else { 11.0 }))
                            .color(p.ink_muted),
                    )
                    .truncate(),
                );
            });
            ui.add_space(7.0);
            ui.add(
                egui::Label::new(
                    RichText::new(value)
                        .font(font_mono_bold(if compact { 16.5 } else { 19.0 }))
                        .color(p.ink),
                )
                .truncate(),
            );
            if show_meter {
                ui.add_space(8.0);
                let (bar_r, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 4.5), Sense::hover());
                draw_animated_bar(ui.painter(), bar_r, anim_frac, p.card_low, accent, now_t, 3.0);
            }
            if !sub.is_empty() {
                ui.add_space(if show_meter { 6.0 } else { 3.0 });
                ui.add(
                    egui::Label::new(RichText::new(sub).font(font_semi(11.0)).color(accent))
                        .truncate(),
                );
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
        if p.is_dark {
            Color32::from_rgb(0xFB, 0x71, 0x85)
        } else {
            Color32::from_rgb(0xE1, 0x00, 0x0A)
        }
    } else if low.contains("mixx") || low.contains("tigo") || low.contains("yas") {
        if p.is_dark {
            Color32::from_rgb(0x5B, 0x9B, 0xF8)
        } else {
            Color32::from_rgb(0x00, 0x43, 0x9C)
        }
    } else if low.contains("airtel") {
        p.crimson
    } else if low.contains("halo") {
        if p.is_dark {
            Color32::from_rgb(0xFF, 0x92, 0x3E)
        } else {
            Color32::from_rgb(0xEA, 0x58, 0x0C)
        }
    } else if low.contains("benki")
        || low.contains("bank")
        || low.contains("crdb")
        || low.contains("nmb")
        || low.contains("nbc")
    {
        if p.is_dark {
            Color32::from_rgb(0x6D, 0x9B, 0xFF)
        } else {
            Color32::from_rgb(0x1E, 0x56, 0xE0)
        }
    } else if low.contains("taslimu") || low.contains("cash") {
        p.emerald
    } else if low.contains("depends") {
        p.amber
    } else {
        p.neutral_active
    }
}

/// Official Tanzania Payment Brand vector squircle badge matching Android `PaymentBrandIcons.kt`.
pub fn draw_payment_brand_badge(
    painter: &egui::Painter,
    rect: egui::Rect,
    channel: &str,
    _is_dark: bool,
) {
    let w = rect.width().min(rect.height());
    let cr = w * 0.27;
    let c = rect.center();
    let low = channel.trim().to_ascii_lowercase();

    if low.contains("mpesa") || low.contains("m-pesa") {
        // Vodacom M-Pesa: Signature Red squircle + emerald swoosh bar + crisp "m-pesa"
        let bg = Color32::from_rgb(0xE1, 0x00, 0x0A);
        painter.rect_filled(rect, Rounding::same(cr), bg);
        let band = egui::Rect::from_min_max(
            Pos2::new(rect.left() + w * 0.14, rect.top() + w * 0.18),
            Pos2::new(rect.right() - w * 0.14, rect.top() + w * 0.42),
        );
        painter.rect_filled(band, Rounding::same(w * 0.09), Color32::from_rgb(0x27, 0xB1, 0x40));
        painter.circle_filled(
            Pos2::new(rect.right() - w * 0.24, rect.top() + w * 0.30),
            w * 0.08,
            Color32::WHITE,
        );
        painter.text(
            Pos2::new(c.x, rect.top() + w * 0.68),
            egui::Align2::CENTER_CENTER,
            "m-pesa",
            egui::FontId::proportional((w * 0.22).max(7.5)),
            Color32::WHITE,
        );
    } else if low.contains("mixx") || low.contains("tigo") || low.contains("yas") {
        // Mixx by Yas / Tigo Pesa: Royal Navy #00439C + Golden #FFD100 top arc + italic-style "Mixx"
        let bg = Color32::from_rgb(0x00, 0x43, 0x9C);
        painter.rect_filled(rect, Rounding::same(cr), bg);
        painter.circle_filled(
            Pos2::new(rect.right() - w * 0.22, rect.top() + w * 0.22),
            w * 0.17,
            Color32::from_rgb(0xFF, 0xD1, 0x00),
        );
        painter.circle_filled(
            Pos2::new(rect.right() - w * 0.26, rect.top() + w * 0.24),
            w * 0.10,
            bg,
        );
        painter.text(
            Pos2::new(c.x, rect.top() + w * 0.60),
            egui::Align2::CENTER_CENTER,
            "Mixx",
            egui::FontId::proportional((w * 0.27).max(8.5)),
            Color32::WHITE,
        );
    } else if low.contains("airtel") {
        // Airtel Money: Crimson #ED1C24 + dynamic white wave + "airtel"
        let bg = Color32::from_rgb(0xED, 0x1C, 0x24);
        painter.rect_filled(rect, Rounding::same(cr), bg);
        let st = Stroke::new((w * 0.085).max(1.6_f32), Color32::WHITE);
        painter.line_segment(
            [
                Pos2::new(rect.left() + w * 0.22, rect.top() + w * 0.44),
                Pos2::new(c.x + w * 0.04, rect.top() + w * 0.22),
            ],
            st,
        );
        painter.line_segment(
            [
                Pos2::new(c.x + w * 0.04, rect.top() + w * 0.22),
                Pos2::new(rect.right() - w * 0.22, rect.top() + w * 0.40),
            ],
            st,
        );
        painter.text(
            Pos2::new(c.x, rect.top() + w * 0.68),
            egui::Align2::CENTER_CENTER,
            "airtel",
            egui::FontId::proportional((w * 0.23).max(8.0)),
            Color32::WHITE,
        );
    } else if low.contains("halo") {
        // HaloPesa: Vivid Orange #FF7B1A + twin signal arcs + "halo"
        let bg = Color32::from_rgb(0xFF, 0x7B, 0x1A);
        painter.rect_filled(rect, Rounding::same(cr), bg);
        let st = Stroke::new((w * 0.07).max(1.4_f32), Color32::WHITE);
        painter.circle_stroke(Pos2::new(c.x, rect.top() + w * 0.34), w * 0.14, st);
        painter.line_segment(
            [
                Pos2::new(rect.left() + w * 0.22, rect.top() + w * 0.30),
                Pos2::new(rect.left() + w * 0.28, rect.top() + w * 0.20),
            ],
            st,
        );
        painter.line_segment(
            [
                Pos2::new(rect.right() - w * 0.22, rect.top() + w * 0.30),
                Pos2::new(rect.right() - w * 0.28, rect.top() + w * 0.20),
            ],
            st,
        );
        painter.text(
            Pos2::new(c.x, rect.top() + w * 0.70),
            egui::Align2::CENTER_CENTER,
            "halo",
            egui::FontId::proportional((w * 0.25).max(8.0)),
            Color32::WHITE,
        );
    } else if low.contains("crdb")
        || low.contains("nmb")
        || low.contains("nbc")
        || low.contains("benki")
        || low.contains("bank")
    {
        // Tanzania Bank / CRDB / NMB: Deep Sapphire + pediment roof + 3 pillars + gold base
        let bg = Color32::from_rgb(0x1E, 0x56, 0xE0);
        painter.rect_filled(rect, Rounding::same(cr), bg);
        let st = Stroke::new((w * 0.065).max(1.3_f32), Color32::WHITE);
        let apex = Pos2::new(c.x, rect.top() + w * 0.20);
        let rl = Pos2::new(rect.left() + w * 0.20, rect.top() + w * 0.38);
        let rr = Pos2::new(rect.right() - w * 0.20, rect.top() + w * 0.38);
        painter.line_segment([rl, apex], st);
        painter.line_segment([apex, rr], st);
        painter.line_segment([rl, rr], st);
        for dx in [-0.18_f32, 0.0, 0.18] {
            let px = c.x + w * dx;
            painter.line_segment(
                [Pos2::new(px, rect.top() + w * 0.42), Pos2::new(px, rect.bottom() - w * 0.28)],
                st,
            );
        }
        painter.rect_filled(
            egui::Rect::from_min_max(
                Pos2::new(rect.left() + w * 0.18, rect.bottom() - w * 0.24),
                Pos2::new(rect.right() - w * 0.18, rect.bottom() - w * 0.15),
            ),
            Rounding::same(1.5),
            Color32::from_rgb(0xF5, 0x9E, 0x0B),
        );
    } else if low.contains("lipa") {
        // Lipa Namba: Midnight slate + crisp QR corner blocks
        painter.rect_filled(rect, Rounding::same(cr), Color32::from_rgb(0x1E, 0x29, 0x3B));
        let st = Stroke::new((w * 0.065).max(1.3_f32), Color32::from_rgb(0x38, 0xBD, 0xF8));
        let sq = w * 0.22;
        for (ox, oy) in [(-0.20_f32, -0.20_f32), (0.04, -0.20), (-0.20, 0.04)] {
            painter.rect_stroke(
                egui::Rect::from_min_size(Pos2::new(c.x + w * ox, c.y + w * oy), Vec2::splat(sq)),
                Rounding::same(1.5),
                st,
            );
        }
        painter.rect_filled(
            egui::Rect::from_min_size(Pos2::new(c.x + w * 0.06, c.y + w * 0.06), Vec2::splat(w * 0.16)),
            Rounding::same(2.0),
            Color32::WHITE,
        );
    } else if low.contains("depends") {
        // Depends Reserve: Amber Gold + personal silhouette
        painter.rect_filled(rect, Rounding::same(cr), Color32::from_rgb(0xD9, 0x77, 0x06));
        painter.circle_filled(Pos2::new(c.x, rect.top() + w * 0.34), w * 0.12, Color32::WHITE);
        painter.rect_filled(
            egui::Rect::from_min_max(
                Pos2::new(c.x - w * 0.22, rect.top() + w * 0.52),
                Pos2::new(c.x + w * 0.22, rect.bottom() - w * 0.20),
            ),
            Rounding::same(w * 0.10),
            Color32::WHITE,
        );
    } else if low.contains("taslimu") || low.contains("cash") {
        // Taslimu (Cash): Emerald Banknote
        painter.rect_filled(rect, Rounding::same(cr), Color32::from_rgb(0x16, 0xA3, 0x4A));
        painter.rect_stroke(
            egui::Rect::from_center_size(c, Vec2::new(w * 0.64, w * 0.44)),
            Rounding::same(w * 0.08),
            Stroke::new((w * 0.06).max(1.2_f32), Color32::WHITE),
        );
        painter.circle_filled(c, w * 0.10, Color32::WHITE);
    } else if low.contains("kadi") || low.contains("card") {
        painter.rect_filled(rect, Rounding::same(cr), Color32::from_rgb(0x4F, 0x46, 0xE5));
        painter.rect_stroke(
            egui::Rect::from_center_size(c, Vec2::new(w * 0.64, w * 0.44)),
            Rounding::same(w * 0.08),
            Stroke::new((w * 0.06).max(1.2_f32), Color32::WHITE),
        );
        painter.line_segment(
            [Pos2::new(rect.left() + w * 0.22, c.y - w * 0.05), Pos2::new(rect.right() - w * 0.22, c.y - w * 0.05)],
            Stroke::new((w * 0.075).max(1.5_f32), Color32::WHITE),
        );
    } else if low.contains("hundi") || low.contains("cheque") {
        painter.rect_filled(rect, Rounding::same(cr), Color32::from_rgb(0x0D, 0x94, 0x88));
        let st = Stroke::new((w * 0.06).max(1.2_f32), Color32::WHITE);
        painter.line_segment([Pos2::new(rect.left() + w * 0.22, c.y - w * 0.10), Pos2::new(rect.right() - w * 0.22, c.y - w * 0.10)], st);
        painter.line_segment([Pos2::new(rect.left() + w * 0.22, c.y + w * 0.12), Pos2::new(rect.right() - w * 0.34, c.y + w * 0.12)], st);
    } else {
        painter.rect_filled(rect, Rounding::same(cr), Color32::from_rgb(0x33, 0x41, 0x55));
        let mono: String = channel
            .trim()
            .chars()
            .filter(|ch| ch.is_alphanumeric())
            .take(2)
            .collect::<String>()
            .to_uppercase();
        painter.text(
            c,
            egui::Align2::CENTER_CENTER,
            if mono.is_empty() { "CH" } else { &mono },
            egui::FontId::proportional((w * 0.34).max(10.0)),
            Color32::WHITE,
        );
    }
}

/// Reusable Android `HeroDashboardCard` banner (70% Smoke #1F2127 -> 30% Cherry #9E1938) for sub-dashboards.
#[allow(clippy::too_many_arguments)]
pub fn draw_sub_hero_card(
    ui: &mut egui::Ui,
    eyebrow: &str,
    headline: &str,
    caption: &str,
    progress_frac: Option<f32>,
    chips: &[(&str, String, Color32)],
    p: Palette,
) {
    let now_t = ui.ctx().input(|i| i.time);
    let bg_idx = ui.painter().add(egui::Shape::Noop);
    let subtle_border = Color32::from_rgba_unmultiplied(255, 255, 255, 36);
    let resp = egui::Frame::none()
        .fill(Color32::TRANSPARENT)
        .stroke(Stroke::new(1.0_f32, subtle_border))
        .rounding(Rounding::same(20.0))
        .inner_margin(Margin::symmetric(22.0, 18.0))
        .show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                let (dot_r, _) = ui.allocate_exact_size(Vec2::splat(9.0), Sense::hover());
                draw_pulse_dot(ui.painter(), dot_r.center(), 3.2, now_t, p.cherry);
                ui.label(
                    RichText::new(eyebrow)
                        .font(font_semi(11.0))
                        .color(Color32::from_rgb(0xC6, 0xCF, 0xDF)),
                );
            });
            ui.add_space(6.0);
            ui.horizontal_wrapped(|ui| {
                ui.vertical(|ui| {
                    ui.label(
                        RichText::new(headline)
                            .font(font_bold(27.0))
                            .color(Color32::WHITE),
                    );
                    if !caption.is_empty() {
                        ui.add_space(2.0);
                        ui.label(
                            RichText::new(caption)
                                .size(12.0)
                                .color(Color32::from_rgba_unmultiplied(255, 255, 255, 200)),
                        );
                    }
                });
                if !chips.is_empty() {
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        for (lbl, val, accent) in chips.iter().rev() {
                            egui::Frame::none()
                                .fill(Color32::from_rgba_unmultiplied(15, 17, 22, 168))
                                .stroke(Stroke::new(1.0_f32, Color32::from_rgba_unmultiplied(255, 255, 255, 42)))
                                .rounding(Rounding::same(12.0))
                                .inner_margin(Margin::symmetric(12.0, 7.0))
                                .show(ui, |ui| {
                                    ui.vertical(|ui| {
                                        ui.label(
                                            RichText::new(*lbl)
                                                .font(font_semi(10.0))
                                                .color(Color32::from_rgba_unmultiplied(220, 225, 235, 195)),
                                        );
                                        ui.label(
                                            RichText::new(val)
                                                .font(font_mono_bold(13.0))
                                                .color(*accent),
                                        );
                                    });
                                });
                        }
                    });
                }
            });
            if let Some(frac) = progress_frac {
                ui.add_space(10.0);
                let (bar_r, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 6.0), Sense::hover());
                draw_animated_bar(
                    ui.painter(),
                    bar_r,
                    frac.clamp(0.0, 1.0),
                    Color32::from_rgba_unmultiplied(0, 0, 0, 95),
                    Color32::from_rgb(0x6A, 0xD8, 0xA7),
                    now_t,
                    3.0,
                );
            }
        });
    let rect = resp.response.rect;
    ui.painter().set(
        bg_idx,
        build_hero_gradient_shape(rect, p.hero_start, p.hero_end, 20.0),
    );
    draw_hero_backdrop(ui.painter(), rect, now_t, p.hero_end);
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

/// Crisp Android `Icons.Rounded.*` matching procedural vector silhouettes (zero tofu fallback).
pub fn draw_nav_icon(
    painter: &egui::Painter,
    center: Pos2,
    s: f32,
    tab: NavTab,
    color: Color32,
) {
    let st = Stroke::new((s * 0.12).max(1.45_f32), color);
    let r = s * 0.45;
    match tab {
        NavTab::Dashboard => {
            // Android Icons.Rounded.Home: pitched roof + walls + doorway arch
            let peak = Pos2::new(center.x, center.y - r * 0.86);
            let eave_l = Pos2::new(center.x - r * 0.86, center.y - r * 0.06);
            let eave_r = Pos2::new(center.x + r * 0.86, center.y - r * 0.06);
            painter.line_segment([eave_l, peak], st);
            painter.line_segment([peak, eave_r], st);
            let wall_l = Pos2::new(center.x - r * 0.62, center.y + r * 0.80);
            let wall_r = Pos2::new(center.x + r * 0.62, center.y + r * 0.80);
            painter.line_segment([Pos2::new(wall_l.x, center.y - r * 0.18), wall_l], st);
            painter.line_segment([Pos2::new(wall_r.x, center.y - r * 0.18), wall_r], st);
            painter.line_segment([wall_l, wall_r], st);
            painter.rect_stroke(
                egui::Rect::from_min_max(
                    Pos2::new(center.x - r * 0.22, center.y + r * 0.24),
                    Pos2::new(center.x + r * 0.22, center.y + r * 0.80),
                ),
                Rounding { nw: 2.0, ne: 2.0, sw: 0.0, se: 0.0 },
                st,
            );
        }
        NavTab::Pipeline => {
            // Crisp 3-column Kanban board icon
            let bw = r * 0.42;
            let gap = r * 0.16;
            let heights = [r * 1.48, r * 1.04, r * 1.32];
            for (i, h) in heights.iter().enumerate() {
                let x = center.x + (i as f32 - 1.0) * (bw + gap);
                painter.rect_stroke(
                    egui::Rect::from_min_max(
                        Pos2::new(x - bw * 0.5, center.y - r * 0.74),
                        Pos2::new(x + bw * 0.5, center.y - r * 0.74 + *h),
                    ),
                    Rounding::same(1.8),
                    st,
                );
            }
        }
        NavTab::Wallet => {
            // Android Icons.Rounded.AccountBalanceWallet: wallet + side coin pocket + clasp dot
            painter.rect_stroke(
                egui::Rect::from_center_size(center, Vec2::new(s * 0.90, s * 0.72)),
                Rounding::same(3.0),
                st,
            );
            let clasp = egui::Rect::from_min_max(
                Pos2::new(center.x + r * 0.12, center.y - r * 0.26),
                Pos2::new(center.x + r * 0.98, center.y + r * 0.26),
            );
            painter.rect_stroke(clasp, Rounding::same(2.0), st);
            painter.circle_filled(Pos2::new(center.x + r * 0.42, center.y), s * 0.08, color);
        }
        NavTab::Transactions => {
            // Android Icons.Rounded.SwapHoriz: two opposing horizontal arrows
            let y1 = center.y - r * 0.36;
            let y2 = center.y + r * 0.36;
            painter.line_segment([Pos2::new(center.x - r * 0.76, y1), Pos2::new(center.x + r * 0.76, y1)], st);
            painter.line_segment([Pos2::new(center.x + r * 0.38, y1 - r * 0.28), Pos2::new(center.x + r * 0.78, y1)], st);
            painter.line_segment([Pos2::new(center.x + r * 0.38, y1 + r * 0.28), Pos2::new(center.x + r * 0.78, y1)], st);
            painter.line_segment([Pos2::new(center.x + r * 0.76, y2), Pos2::new(center.x - r * 0.76, y2)], st);
            painter.line_segment([Pos2::new(center.x - r * 0.38, y2 - r * 0.28), Pos2::new(center.x - r * 0.78, y2)], st);
            painter.line_segment([Pos2::new(center.x - r * 0.38, y2 + r * 0.28), Pos2::new(center.x - r * 0.78, y2)], st);
        }
        NavTab::Pending => {
            // Android Icons.Rounded.Schedule: clock ring + minute/hour hands
            painter.circle_stroke(center, r * 0.86, st);
            painter.line_segment([center, Pos2::new(center.x, center.y - r * 0.48)], st);
            painter.line_segment([center, Pos2::new(center.x + r * 0.40, center.y + r * 0.20)], st);
        }
        NavTab::Bills => {
            // Android Icons.Rounded.ReceiptLong: tall serrated receipt + line items
            let top = center.y - r * 0.88;
            let bot = center.y + r * 0.86;
            let l = center.x - r * 0.62;
            let rgt = center.x + r * 0.62;
            painter.line_segment([Pos2::new(l, top + r * 0.14), Pos2::new(l, bot)], st);
            painter.line_segment([Pos2::new(rgt, top + r * 0.14), Pos2::new(rgt, bot)], st);
            // Serrated top edge
            painter.line_segment([Pos2::new(l, top + r * 0.14), Pos2::new(center.x - r * 0.28, top)], st);
            painter.line_segment([Pos2::new(center.x - r * 0.28, top), Pos2::new(center.x, top + r * 0.16)], st);
            painter.line_segment([Pos2::new(center.x, top + r * 0.16), Pos2::new(center.x + r * 0.28, top)], st);
            painter.line_segment([Pos2::new(center.x + r * 0.28, top), Pos2::new(rgt, top + r * 0.14)], st);
            painter.line_segment([Pos2::new(l, bot), Pos2::new(rgt, bot)], st);
            for dy in [-r * 0.28, r * 0.06, r * 0.40] {
                painter.line_segment(
                    [Pos2::new(center.x - r * 0.34, center.y + dy), Pos2::new(center.x + r * 0.34, center.y + dy)],
                    st,
                );
            }
        }
        NavTab::Invoices => {
            // Android Icons.Rounded.Description: document sheet with folded corner + 3 lines
            let l = center.x - r * 0.66;
            let rgt = center.x + r * 0.66;
            let top = center.y - r * 0.86;
            let bot = center.y + r * 0.86;
            let fold = r * 0.40;
            painter.line_segment([Pos2::new(l, top), Pos2::new(rgt - fold, top)], st);
            painter.line_segment([Pos2::new(rgt - fold, top), Pos2::new(rgt, top + fold)], st);
            painter.line_segment([Pos2::new(rgt - fold, top), Pos2::new(rgt - fold, top + fold)], st);
            painter.line_segment([Pos2::new(rgt - fold, top + fold), Pos2::new(rgt, top + fold)], st);
            painter.line_segment([Pos2::new(rgt, top + fold), Pos2::new(rgt, bot)], st);
            painter.line_segment([Pos2::new(rgt, bot), Pos2::new(l, bot)], st);
            painter.line_segment([Pos2::new(l, bot), Pos2::new(l, top)], st);
            painter.line_segment([Pos2::new(l + r * 0.24, center.y - r * 0.14), Pos2::new(rgt - r * 0.24, center.y - r * 0.14)], st);
            painter.line_segment([Pos2::new(l + r * 0.24, center.y + r * 0.18), Pos2::new(rgt - r * 0.24, center.y + r * 0.18)], st);
            painter.line_segment([Pos2::new(l + r * 0.24, center.y + r * 0.50), Pos2::new(center.x + r * 0.12, center.y + r * 0.50)], st);
        }
        NavTab::Parties => {
            // Android Icons.Rounded.Groups: primary + secondary people silhouettes
            let p1 = Pos2::new(center.x - r * 0.22, center.y - r * 0.34);
            painter.circle_stroke(p1, r * 0.30, st);
            painter.line_segment([Pos2::new(p1.x - r * 0.58, center.y + r * 0.72), Pos2::new(p1.x - r * 0.36, center.y + r * 0.20)], st);
            painter.line_segment([Pos2::new(p1.x - r * 0.36, center.y + r * 0.20), Pos2::new(p1.x + r * 0.36, center.y + r * 0.20)], st);
            painter.line_segment([Pos2::new(p1.x + r * 0.36, center.y + r * 0.20), Pos2::new(p1.x + r * 0.58, center.y + r * 0.72)], st);
            let p2 = Pos2::new(center.x + r * 0.46, center.y - r * 0.24);
            painter.circle_stroke(p2, r * 0.22, st);
            painter.line_segment([Pos2::new(p2.x + r * 0.12, center.y + r * 0.22), Pos2::new(p2.x + r * 0.46, center.y + r * 0.66)], st);
        }
        NavTab::Analytics => {
            // Android Icons.Rounded.BarChart: 3 crisp vertical rounded bars
            let bw = r * 0.36;
            let base_y = center.y + r * 0.80;
            for (dx, h) in [(-r * 0.62, r * 0.82), (0.0, r * 1.54), (r * 0.62, r * 1.14)] {
                painter.rect_filled(
                    egui::Rect::from_min_max(
                        Pos2::new(center.x + dx - bw * 0.5, base_y - h),
                        Pos2::new(center.x + dx + bw * 0.5, base_y),
                    ),
                    Rounding::same(2.0),
                    color,
                );
            }
        }
        NavTab::Savings => {
            // Android Icons.Rounded.Savings: piggy bank body + coin slot + ear + short feet
            let body = egui::Rect::from_center_size(
                Pos2::new(center.x - r * 0.04, center.y + r * 0.08),
                Vec2::new(r * 1.46, r * 1.06),
            );
            painter.rect_stroke(body, Rounding::same(r * 0.48), st);
            // Coin slot on top
            painter.line_segment(
                [Pos2::new(center.x - r * 0.28, center.y - r * 0.64), Pos2::new(center.x + r * 0.20, center.y - r * 0.64)],
                st,
            );
            // Snout notch + ear + feet
            painter.circle_filled(Pos2::new(center.x + r * 0.34, center.y - r * 0.04), s * 0.06, color);
            painter.line_segment([Pos2::new(center.x - r * 0.40, body.bottom()), Pos2::new(center.x - r * 0.40, body.bottom() + r * 0.26)], st);
            painter.line_segment([Pos2::new(center.x + r * 0.30, body.bottom()), Pos2::new(center.x + r * 0.30, body.bottom() + r * 0.26)], st);
        }
        NavTab::NetworkFees => {
            // Android Icons.Rounded.Percent
            draw_flow_icon(painter, center, s, FlowIconKind::NetworkFee, color);
        }
        NavTab::Trash => {
            // Android Icons.Rounded.Delete: lid + handle + tapered bin body
            painter.line_segment([Pos2::new(center.x - r * 0.78, center.y - r * 0.50), Pos2::new(center.x + r * 0.78, center.y - r * 0.50)], st);
            painter.line_segment([Pos2::new(center.x - r * 0.26, center.y - r * 0.78), Pos2::new(center.x + r * 0.26, center.y - r * 0.78)], st);
            painter.rect_stroke(
                egui::Rect::from_min_max(
                    Pos2::new(center.x - r * 0.56, center.y - r * 0.50),
                    Pos2::new(center.x + r * 0.56, center.y + r * 0.82),
                ),
                Rounding::same(2.2),
                st,
            );
            painter.line_segment([Pos2::new(center.x - r * 0.20, center.y - r * 0.22), Pos2::new(center.x - r * 0.20, center.y + r * 0.54)], st);
            painter.line_segment([Pos2::new(center.x + r * 0.20, center.y - r * 0.22), Pos2::new(center.x + r * 0.20, center.y + r * 0.54)], st);
        }
        NavTab::Updates => {
            // Android Icons.Rounded.SystemUpdate: sleek rounded screen + inward download arrow
            painter.rect_stroke(
                egui::Rect::from_center_size(center, Vec2::new(s * 0.72, s * 0.92)),
                Rounding::same(2.6),
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x, center.y - r * 0.42), Pos2::new(center.x, center.y + r * 0.30)],
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x - r * 0.28, center.y + r * 0.04), Pos2::new(center.x, center.y + r * 0.34)],
                st,
            );
            painter.line_segment(
                [Pos2::new(center.x + r * 0.28, center.y + r * 0.04), Pos2::new(center.x, center.y + r * 0.34)],
                st,
            );
        }
        NavTab::Settings => {
            // Android Icons.Rounded.Settings: 6-tooth radial gear + bore hole
            painter.circle_stroke(center, r * 0.56, st);
            painter.circle_stroke(center, r * 0.22, st);
            for i in 0..6 {
                let ang = (i as f32) * std::f32::consts::FRAC_PI_3;
                let p_in = Pos2::new(center.x + (r * 0.62) * ang.cos(), center.y + (r * 0.62) * ang.sin());
                let p_out = Pos2::new(center.x + (r * 0.90) * ang.cos(), center.y + (r * 0.90) * ang.sin());
                painter.line_segment([p_in, p_out], Stroke::new((s * 0.16).max(2.0_f32), color));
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
                    font_mono(10.0),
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

/// Vibrant V45 floating glass dock circle with rich color tile, glossy sheen & active halo.
pub fn dock_tab_circle(
    ui: &mut egui::Ui,
    active: bool,
    tab: NavTab,
    accent: Color32,
    tooltip: &str,
    p: Palette,
) -> egui::Response {
    let ctx = ui.ctx().clone();
    let tid = ui.id().with("dock_icon").with(tooltip);
    let was_hv = ctx.data(|d| d.get_temp::<bool>(tid)).unwrap_or(false);
    let hv_t = ctx.animate_bool_with_time(tid.with("hv"), was_hv, 0.14);

    let (rect, resp) = ui.allocate_exact_size(Vec2::new(40.0, 44.0), Sense::click());
    let cy = rect.center().y - 2.5 - hv_t * 3.8;
    let center = Pos2::new(rect.center().x, cy);
    let radius = 16.5 + hv_t * 1.4;

    // Soft elevated drop shadow under the glossy circle
    ui.painter().circle_filled(
        Pos2::new(center.x, center.y + 3.0),
        radius,
        Color32::from_rgba_unmultiplied(0, 0, 0, if p.is_dark { 95 } else { 32 }),
    );

    // Rich vibrant color fill (slightly brighter on hover/active)
    let fill = if active {
        lerp_color(accent, Color32::WHITE, 0.10)
    } else {
        lerp_color(accent, Color32::BLACK, if p.is_dark { 0.12 - hv_t * 0.10 } else { 0.04 })
    };

    if active {
        ui.painter().circle_stroke(
            center,
            radius + 3.2,
            Stroke::new(
                1.7_f32,
                Color32::from_rgba_unmultiplied(255, 255, 255, if p.is_dark { 170 } else { 200 }),
            ),
        );
    }

    ui.painter().circle_filled(center, radius, fill);
    // Crisp glossy inner upper highlight ring (V45 glass feel)
    ui.painter().circle_stroke(
        center,
        radius,
        Stroke::new(
            1.0_f32,
            Color32::from_rgba_unmultiplied(255, 255, 255, if active { 150 } else { 78 }),
        ),
    );
    ui.painter().circle_filled(
        Pos2::new(center.x, center.y - radius * 0.36),
        radius * 0.44,
        Color32::from_rgba_unmultiplied(255, 255, 255, 26),
    );
    draw_nav_icon(ui.painter(), center, 15.0, tab, Color32::WHITE);

    if active {
        ui.painter().circle_filled(
            Pos2::new(rect.center().x, rect.bottom() - 2.0),
            2.6,
            if p.is_dark { Color32::WHITE } else { accent },
        );
    }

    ctx.data_mut(|d| d.insert_temp(tid, resp.hovered()));
    resp.on_hover_text(tooltip)
}

/// Subtle ambient studio glow painted behind floating glass dashboard cards (V45 Foyer aesthetic).
pub fn draw_ambient_glass_backdrop(painter: &egui::Painter, rect: egui::Rect, p: Palette) {
    let base_alpha_1 = if p.is_dark { 22u8 } else { 14u8 };
    let base_alpha_2 = if p.is_dark { 18u8 } else { 10u8 };
    let c1 = if p.is_dark {
        Color32::from_rgba_unmultiplied(0x3B, 0x82, 0xF6, base_alpha_1)
    } else {
        Color32::from_rgba_unmultiplied(0x60, 0xA5, 0xFA, base_alpha_1)
    };
    let c2 = Color32::from_rgba_unmultiplied(p.hero_end.r(), p.hero_end.g(), p.hero_end.b(), base_alpha_2);

    // Layered concentric ultra-soft radial sheen circles (zero texture cost, crisp at any DPI)
    let p1 = Pos2::new(rect.left() + rect.width() * 0.14, rect.top() + 90.0);
    let p2 = Pos2::new(rect.right() - rect.width() * 0.12, rect.bottom() - 120.0);
    for (center, col, max_r) in [(p1, c1, 320.0_f32), (p2, c2, 340.0_f32)] {
        for step in 0..3 {
            let frac = 1.0_f32 - (step as f32) * 0.28;
            let a = (col.a() as f32 * (0.45 + (step as f32) * 0.22)) as u8;
            let lc = Color32::from_rgba_unmultiplied(col.r(), col.g(), col.b(), a);
            painter.circle_filled(center, max_r * frac, lc);
        }
    }
}

/// Strips Windows-forbidden path characters (`\ / : * ? " < > |`) so PDF/HTML exports never fail.
pub fn sanitize_filename_stem(raw: &str) -> String {
    let mut out = String::with_capacity(raw.len());
    for ch in raw.trim().chars() {
        if matches!(ch, '\\' | '/' | ':' | '*' | '?' | '"' | '<' | '>' | '|') || ch.is_control() {
            out.push('-');
        } else {
            out.push(ch);
        }
    }
    let trimmed = out.trim().trim_matches('.').trim();
    if trimmed.is_empty() {
        "Document".to_string()
    } else {
        trimmed.to_string()
    }
}

pub fn accent_swatch_color(accent: AccentTheme, is_dark: bool) -> Color32 {
    match (accent, is_dark) {
        (AccentTheme::Cherry, true) => Color32::from_rgb(0xE8, 0x35, 0x58),
        (AccentTheme::Cherry, false) => Color32::from_rgb(0xD8, 0x1B, 0x47),
        (AccentTheme::Emerald, true) => Color32::from_rgb(0x10, 0xB9, 0x81),
        (AccentTheme::Emerald, false) => Color32::from_rgb(0x05, 0x96, 0x69),
        (AccentTheme::Sapphire, true) => Color32::from_rgb(0x3B, 0x82, 0xF6),
        (AccentTheme::Sapphire, false) => Color32::from_rgb(0x25, 0x63, 0xEB),
        (AccentTheme::Amber, true) => Color32::from_rgb(0xF5, 0x9E, 0x0B),
        (AccentTheme::Amber, false) => Color32::from_rgb(0xD9, 0x77, 0x06),
        (AccentTheme::Violet, true) => Color32::from_rgb(0xA8, 0x55, 0xF7),
        (AccentTheme::Violet, false) => Color32::from_rgb(0x7C, 0x3A, 0xED),
    }
}

/// Smooth animated Windows 11 / Material 3 pill toggle switch.
pub fn toggle_switch(
    ui: &mut egui::Ui,
    id_salt: &str,
    on: &mut bool,
    p: Palette,
) -> egui::Response {
    let desired = Vec2::new(46.0, 26.0);
    let (rect, resp) = ui.allocate_exact_size(desired, Sense::click());
    if resp.clicked() {
        *on = !*on;
    }
    let ctx = ui.ctx();
    let tid = ui.id().with("tgl").with(id_salt);
    let t = ctx.animate_bool_with_time(tid, *on, 0.16);
    let track_bg = lerp_color(p.card_high, p.cherry, t);
    let track_bd = lerp_color(p.border, p.cherry, t);
    let rounding = Rounding::same(13.0);
    ui.painter()
        .rect(rect, rounding, track_bg, Stroke::new(1.0_f32, track_bd));
    let pad = 3.0_f32;
    let r = (rect.height() - pad * 2.0) * 0.5;
    let x_off = rect.left() + pad + r;
    let x_on = rect.right() - pad - r;
    let cx = x_off + (x_on - x_off) * t;
    let thumb_col = if *on {
        Color32::WHITE
    } else if p.is_dark {
        Color32::from_rgb(0xD0, 0xD0, 0xD6)
    } else {
        Color32::WHITE
    };
    ui.painter()
        .circle_filled(Pos2::new(cx, rect.center().y), r, thumb_col);
    if !*on && !p.is_dark {
        ui.painter().circle_stroke(
            Pos2::new(cx, rect.center().y),
            r,
            Stroke::new(0.8_f32, p.border),
        );
    }
    resp
}

/// Crisp procedural vector icons for the categorized Settings workspace.
pub fn draw_settings_icon(
    painter: &egui::Painter,
    center: Pos2,
    s: f32,
    section: SettingsSection,
    color: Color32,
) {
    let st = Stroke::new((s * 0.12).max(1.45_f32), color);
    let r = s * 0.45;
    match section {
        SettingsSection::Business => {
            let body = egui::Rect::from_center_size(
                Pos2::new(center.x, center.y + r * 0.14),
                Vec2::new(r * 1.66, r * 1.18),
            );
            painter.rect_stroke(body, Rounding::same(2.4), st);
            painter.rect_stroke(
                egui::Rect::from_min_max(
                    Pos2::new(center.x - r * 0.36, body.top() - r * 0.34),
                    Pos2::new(center.x + r * 0.36, body.top()),
                ),
                Rounding {
                    nw: 2.0,
                    ne: 2.0,
                    sw: 0.0,
                    se: 0.0,
                },
                st,
            );
            painter.line_segment(
                [
                    Pos2::new(body.left(), body.center().y - r * 0.05),
                    Pos2::new(body.right(), body.center().y - r * 0.05),
                ],
                st,
            );
        }
        SettingsSection::Appearance => {
            painter.circle_stroke(center, r * 0.82, st);
            painter.circle_filled(Pos2::new(center.x - r * 0.32, center.y - r * 0.18), r * 0.17, color);
            painter.circle_filled(Pos2::new(center.x + r * 0.14, center.y - r * 0.36), r * 0.17, color);
            painter.circle_filled(Pos2::new(center.x + r * 0.34, center.y + r * 0.12), r * 0.17, color);
        }
        SettingsSection::Security => {
            let top = center.y - r * 0.86;
            let mid = center.y + r * 0.08;
            let bot = center.y + r * 0.88;
            let lx = center.x - r * 0.66;
            let rx = center.x + r * 0.66;
            painter.line_segment([Pos2::new(center.x, top), Pos2::new(rx, top + r * 0.32)], st);
            painter.line_segment([Pos2::new(rx, top + r * 0.32), Pos2::new(rx, mid)], st);
            painter.line_segment([Pos2::new(rx, mid), Pos2::new(center.x, bot)], st);
            painter.line_segment([Pos2::new(center.x, bot), Pos2::new(lx, mid)], st);
            painter.line_segment([Pos2::new(lx, mid), Pos2::new(lx, top + r * 0.32)], st);
            painter.line_segment([Pos2::new(lx, top + r * 0.32), Pos2::new(center.x, top)], st);
            painter.circle_filled(Pos2::new(center.x, center.y - r * 0.04), r * 0.18, color);
        }
        SettingsSection::Backup => {
            for dy in [-r * 0.42_f32, 0.0, r * 0.42] {
                let disc = egui::Rect::from_center_size(
                    Pos2::new(center.x, center.y + dy),
                    Vec2::new(r * 1.48, r * 0.48),
                );
                painter.rect_stroke(disc, Rounding::same(r * 0.24), st);
            }
        }
        SettingsSection::System => {
            for (idx, dy) in [-r * 0.48_f32, 0.0, r * 0.48].iter().enumerate() {
                let y = center.y + *dy;
                painter.line_segment(
                    [Pos2::new(center.x - r * 0.78, y), Pos2::new(center.x + r * 0.78, y)],
                    st,
                );
                let kx = match idx {
                    0 => center.x - r * 0.26,
                    1 => center.x + r * 0.32,
                    _ => center.x - r * 0.06,
                };
                painter.circle_filled(Pos2::new(kx, y), r * 0.22, color);
            }
        }
    }
}


