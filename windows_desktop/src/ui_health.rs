use std::f32::consts::PI;

use egui::{Align2, Color32, FontId, Margin, Pos2, Rounding, Sense, Shape, Stroke, Vec2};

use crate::models::{
    tr, AppLanguage, BusinessHealthSnapshot, HealthGrade, InsightSeverity,
};
use crate::motion::draw_pulse_dot;
use crate::theme::Palette;

fn health_letter_grade(score: i32, is_empty: bool) -> &'static str {
    if is_empty {
        "—"
    } else if score >= 90 {
        "A+"
    } else if score >= 80 {
        "A"
    } else if score >= 70 {
        "B+"
    } else if score >= 60 {
        "B"
    } else if score >= 45 {
        "C"
    } else {
        "D"
    }
}

pub fn draw_business_health_card(
    ui: &mut egui::Ui,
    report: &BusinessHealthSnapshot,
    lang: AppLanguage,
    p: Palette,
    insights_expanded: &mut bool,
) {
    let (accent, soft_bg, border_col) = if report.is_empty {
        (p.ink_muted, p.card_low, p.border)
    } else {
        match report.grade {
            HealthGrade::Excellent => (p.emerald, p.emerald_soft, p.emerald_border),
            HealthGrade::Good => (p.neutral_active, p.neutral_soft, p.neutral_border),
            HealthGrade::Caution => (p.amber, p.amber_soft, p.amber_border),
            HealthGrade::Critical => (p.crimson, p.crimson_soft, p.crimson_border),
        }
    };

    let badge_text = if report.is_empty {
        tr(lang, "Tayari", "Ready")
    } else {
        report.grade.label(lang)
    };
    let letter = health_letter_grade(report.score, report.is_empty);

    let verdict = if report.is_empty {
        tr(
            lang,
            "Rekodi muamala kupata ramani",
            "Log an entry to map health",
        )
    } else {
        match report.grade {
            HealthGrade::Excellent => tr(
                lang,
                "Mtiririko imara na makusanyo safi",
                "Strong flow & steady collections",
            ),
            HealthGrade::Good => tr(
                lang,
                "Mwenendo mzuri — dumisha nidhamu",
                "Balanced pulse — stay consistent",
            ),
            HealthGrade::Caution => tr(
                lang,
                "Angalia gharama na madeni ya nje",
                "Watch burn & open receivables",
            ),
            HealthGrade::Critical => tr(
                lang,
                "Inahitaji hatua za haraka sasa",
                "Immediate cash attention needed",
            ),
        }
    };

    let target_score = (report.score as f32 / 100.0).clamp(0.0, 1.0);
    let target_m = if report.is_empty {
        0.0
    } else {
        (report.profit_margin_pct as f32 / 40.0).clamp(0.0, 1.0)
    };
    let target_c = if report.is_empty {
        0.0
    } else {
        (report.collection_rate_pct as f32 / 100.0).clamp(0.0, 1.0)
    };
    let target_r = if report.is_empty {
        0.0
    } else {
        (report.cash_runway_months as f32 / 6.0).clamp(0.0, 1.0)
    };

    let ctx = ui.ctx().clone();
    let score_p = ctx
        .animate_value_with_time(ui.id().with("bh_v2_score"), target_score, 0.58)
        .clamp(0.0, 1.0);
    let anim_m = ctx
        .animate_value_with_time(ui.id().with("bh_v2_m"), target_m, 0.55)
        .clamp(0.0, 1.0);
    let anim_c = ctx
        .animate_value_with_time(ui.id().with("bh_v2_c"), target_c, 0.60)
        .clamp(0.0, 1.0);
    let anim_r = ctx
        .animate_value_with_time(ui.id().with("bh_v2_r"), target_r, 0.65)
        .clamp(0.0, 1.0);
    let shown_score = (score_p * 100.0).round() as i32;
    let now_t = ctx.input(|i| i.time);

    let recessed_bg = p.card_low;
    let recessed_border = p.border_soft;
    let inactive_dot = p.dial_track;
    let stamp_fg = if p.is_dark {
        Color32::from_rgb(0x0D, 0x0F, 0x14)
    } else {
        Color32::WHITE
    };

    let frame = egui::Frame::none()
        .fill(p.card)
        .stroke(Stroke::new(1.0_f32, p.border))
        .rounding(Rounding::same(18.0))
        .inner_margin(Margin::same(20.0));

    let inner = frame.show(ui, |ui| {
        ui.set_width(ui.available_width());

        // Subtle architectural accent line at top left + ambient wash behind radar
        let full_rect = ui.max_rect();
        let bg_painter = ui.painter();
        let origin = Pos2::new(full_rect.right() - 78.0, full_rect.top() + 56.0);
        let wash_a = if p.is_dark { 24u8 } else { 18u8 };
        bg_painter.circle_filled(
            origin,
            96.0,
            Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), wash_a),
        );
        // Subtle architectural dot matrix on upper right
        let dot_col = if p.is_dark {
            Color32::from_rgba_unmultiplied(255, 255, 255, 11)
        } else {
            Color32::from_rgba_unmultiplied(0x16, 0x1C, 0x2B, 10)
        };
        let mut dy = full_rect.top() + 2.0;
        while dy < full_rect.top() + 130.0 {
            let mut dx = full_rect.left() + full_rect.width() * 0.56;
            while dx < full_rect.right() - 6.0 {
                bg_painter.circle_filled(Pos2::new(dx, dy), 1.0, dot_col);
                dx += 16.0;
            }
            dy += 16.0;
        }

        let avail_w = ui.available_width();
        let compact_card = avail_w < 380.0;

        // 1. TOP STAGE: Asymmetric Monumental Index + Live 3-Axis Radar Triangle (stacks cleanly when narrow)
        let draw_index = |ui: &mut egui::Ui| {
            ui.vertical(|ui| {
                if !compact_card {
                    ui.set_min_width((avail_w - 150.0).max(160.0));
                }

                // Micro-kicker with pulsing sonar dot
                ui.horizontal(|ui| {
                    let (dot_rect, _) = ui.allocate_exact_size(Vec2::splat(10.0), Sense::hover());
                    draw_pulse_dot(ui.painter(), dot_rect.center(), 3.6, now_t, accent);
                    ui.label(
                        egui::RichText::new(tr(lang, "FAHIRISI YA AFYA", "HEALTH INDEX"))
                            .size(10.5)
                            .strong()
                            .color(p.ink_muted),
                    );
                });

                ui.add_space(4.0);

                // Monumental score + geometric letter grade stamp + /100
                ui.horizontal(|ui| {
                    ui.label(
                        egui::RichText::new(format!("{shown_score}"))
                            .size(if compact_card { 40.0 } else { 48.0 })
                            .strong()
                            .color(p.ink),
                    );
                    ui.add_space(4.0);
                    ui.vertical(|ui| {
                        ui.add_space(8.0);
                        egui::Frame::none()
                            .fill(accent)
                            .stroke(Stroke::new(0.6_f32, border_col))
                            .rounding(Rounding::same(8.0))
                            .inner_margin(Margin::symmetric(8.0, 2.0))
                            .show(ui, |ui| {
                                ui.label(
                                    egui::RichText::new(letter)
                                        .size(12.0)
                                        .strong()
                                        .color(stamp_fg),
                                );
                            });
                        ui.add_space(2.0);
                        ui.label(
                            egui::RichText::new("/100")
                                .size(11.0)
                                .strong()
                                .color(p.ink_muted),
                        );
                    });
                });

                ui.add_space(2.0);
                ui.label(egui::RichText::new(verdict).size(12.0).color(p.ink_muted));
                ui.add_space(8.0);
                draw_pill_badge(ui, badge_text, accent, soft_bg, border_col);
            });
        };

        let radar_ring_col = if p.is_dark {
            Color32::from_rgb(0x3A, 0x3A, 0x40)
        } else {
            Color32::from_rgb(0xD0, 0xD8, 0xE5)
        };

        if compact_card {
            draw_index(ui);
            ui.add_space(10.0);
            ui.centered_and_justified(|ui| {
                draw_radar_triangle(
                    ui,
                    anim_m,
                    anim_c,
                    anim_r,
                    accent,
                    radar_ring_col,
                    p.card,
                    p.ink_muted,
                    report.is_empty,
                    now_t,
                    tr(lang, "F", "M"),
                    tr(lang, "M", "C"),
                    tr(lang, "U", "R"),
                );
            });
        } else {
            ui.horizontal(|ui| {
                draw_index(ui);
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    draw_radar_triangle(
                        ui,
                        anim_m,
                        anim_c,
                        anim_r,
                        accent,
                        radar_ring_col,
                        p.card,
                        p.ink_muted,
                        report.is_empty,
                        now_t,
                        tr(lang, "F", "M"),
                        tr(lang, "M", "C"),
                        tr(lang, "U", "R"),
                    );
                });
            });
        }

        ui.add_space(16.0);

        // 2. MIDDLE STAGE: 3 Responsive Bento Pillar Tiles with 5-Dot Signal Strength
        let margin_col = if report.is_empty {
            p.ink_muted
        } else if report.profit_margin_pct >= 20.0 {
            p.emerald
        } else if report.profit_margin_pct >= 0.0 {
            p.neutral_active
        } else {
            p.crimson
        };
        let collect_col = if report.is_empty {
            p.ink_muted
        } else if report.collection_rate_pct >= 85.0 {
            p.emerald
        } else if report.collection_rate_pct >= 55.0 {
            p.neutral_active
        } else {
            p.amber
        };
        let runway_col = if report.is_empty {
            p.ink_muted
        } else if report.cash_runway_months >= 3.0 {
            p.emerald
        } else if report.cash_runway_months >= 1.0 {
            p.neutral_active
        } else {
            p.amber
        };

        let tile_cols = if avail_w < 340.0 { 1 } else { 3 };
        let gap = ui.spacing().item_spacing.x;
        let tile_w = if tile_cols == 1 {
            avail_w
        } else {
            ((avail_w - gap * 2.0) / 3.0).max(88.0)
        };

        if tile_cols == 1 {
            draw_bento_pillar_tile(
                ui,
                tile_w,
                tr(lang, "FAIDA", "MARGIN"),
                &format!("{:.0}%", report.profit_margin_pct),
                if report.is_empty {
                    "—"
                } else if report.profit_margin_pct >= 20.0 {
                    tr(lang, "Juu", "Strong")
                } else if report.profit_margin_pct >= 0.0 {
                    tr(lang, "Wastani", "Fair")
                } else {
                    tr(lang, "Hasara", "Loss")
                },
                anim_m,
                margin_col,
                recessed_bg,
                recessed_border,
                inactive_dot,
                p,
            );
            ui.add_space(6.0);
            draw_bento_pillar_tile(
                ui,
                tile_w,
                tr(lang, "MAKUSANYO", "COLLECT"),
                &format!("{:.0}%", report.collection_rate_pct),
                if report.is_empty {
                    "—"
                } else if report.collection_rate_pct >= 85.0 {
                    tr(lang, "Safi", "High")
                } else if report.collection_rate_pct >= 55.0 {
                    tr(lang, "Wastani", "Fair")
                } else {
                    tr(lang, "Chini", "Low")
                },
                anim_c,
                collect_col,
                recessed_bg,
                recessed_border,
                inactive_dot,
                p,
            );
            ui.add_space(6.0);
            draw_bento_pillar_tile(
                ui,
                tile_w,
                tr(lang, "UHIMILIVU", "RUNWAY"),
                &format!("{:.1}m", report.cash_runway_months),
                if report.is_empty {
                    "—"
                } else if report.cash_runway_months >= 3.0 {
                    tr(lang, "Salama", "Safe")
                } else if report.cash_runway_months >= 1.0 {
                    tr(lang, "Wastani", "Fair")
                } else {
                    tr(lang, "Chini", "Low")
                },
                anim_r,
                runway_col,
                recessed_bg,
                recessed_border,
                inactive_dot,
                p,
            );
        } else {
            ui.horizontal(|ui| {
                draw_bento_pillar_tile(
                    ui,
                    tile_w,
                    tr(lang, "FAIDA", "MARGIN"),
                    &format!("{:.0}%", report.profit_margin_pct),
                    if report.is_empty {
                        "—"
                    } else if report.profit_margin_pct >= 20.0 {
                        tr(lang, "Juu", "Strong")
                    } else if report.profit_margin_pct >= 0.0 {
                        tr(lang, "Wastani", "Fair")
                    } else {
                        tr(lang, "Hasara", "Loss")
                    },
                    anim_m,
                    margin_col,
                    recessed_bg,
                    recessed_border,
                    inactive_dot,
                    p,
                );
                draw_bento_pillar_tile(
                    ui,
                    tile_w,
                    tr(lang, "MAKUSANYO", "COLLECT"),
                    &format!("{:.0}%", report.collection_rate_pct),
                    if report.is_empty {
                        "—"
                    } else if report.collection_rate_pct >= 85.0 {
                        tr(lang, "Safi", "High")
                    } else if report.collection_rate_pct >= 55.0 {
                        tr(lang, "Wastani", "Fair")
                    } else {
                        tr(lang, "Chini", "Low")
                    },
                    anim_c,
                    collect_col,
                    recessed_bg,
                    recessed_border,
                    inactive_dot,
                    p,
                );
                draw_bento_pillar_tile(
                    ui,
                    tile_w,
                    tr(lang, "UHIMILIVU", "RUNWAY"),
                    &format!("{:.1}m", report.cash_runway_months),
                    if report.is_empty {
                        "—"
                    } else if report.cash_runway_months >= 3.0 {
                        tr(lang, "Salama", "Safe")
                    } else if report.cash_runway_months >= 1.0 {
                        tr(lang, "Wastani", "Fair")
                    } else {
                        tr(lang, "Chini", "Low")
                    },
                    anim_r,
                    runway_col,
                    recessed_bg,
                    recessed_border,
                    inactive_dot,
                    p,
                );
            });
        }

        // 3. Compact Risk Alert Badges
        if report.overdue_bills_count > 0 || report.overdue_invoices_count > 0 {
            ui.add_space(12.0);
            ui.horizontal_wrapped(|ui| {
                if report.overdue_bills_count > 0 {
                    draw_pill_badge(
                        ui,
                        &format!(
                            "{} · {}",
                            tr(lang, "Bili", "Bills"),
                            report.overdue_bills_count
                        ),
                        p.crimson,
                        p.crimson_soft,
                        p.crimson_border,
                    );
                }
                if report.overdue_invoices_count > 0 {
                    draw_pill_badge(
                        ui,
                        &format!(
                            "{} · {}",
                            tr(lang, "Ankara", "Invoices"),
                            report.overdue_invoices_count
                        ),
                        p.amber,
                        p.amber_soft,
                        p.amber_border,
                    );
                }
            });
        }

        // 4. Editorial Insights Feed
        if !report.insights.is_empty() {
            ui.add_space(14.0);
            ui.horizontal(|ui| {
                ui.label(
                    egui::RichText::new(tr(lang, "USHAURI", "INSIGHTS"))
                        .size(10.5)
                        .strong()
                        .color(p.ink_muted),
                );
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    egui::Frame::none()
                        .fill(recessed_bg)
                        .stroke(Stroke::new(0.8_f32, recessed_border))
                        .rounding(Rounding::same(10.0))
                        .inner_margin(Margin::symmetric(8.0, 2.0))
                        .show(ui, |ui| {
                            ui.label(
                                egui::RichText::new(format!("{}", report.insights.len()))
                                    .size(11.0)
                                    .strong()
                                    .color(p.ink_muted),
                            );
                        });
                });
            });
            ui.add_space(8.0);

            let limit = if *insights_expanded || report.insights.len() <= 2 {
                report.insights.len()
            } else {
                2
            };
            for insight in report.insights.iter().take(limit) {
                let (bar_col, badge_bg) = match insight.severity {
                    InsightSeverity::Positive => (p.emerald, p.emerald_soft),
                    InsightSeverity::Info => (p.neutral_active, p.neutral_soft),
                    InsightSeverity::Warning => (p.amber, p.amber_soft),
                    InsightSeverity::Action => (p.crimson, p.crimson_soft),
                };
                let glyph = match insight.severity {
                    InsightSeverity::Positive => "↗",
                    InsightSeverity::Info => "i",
                    InsightSeverity::Warning => "!",
                    InsightSeverity::Action => "×",
                };
                egui::Frame::none()
                    .fill(recessed_bg)
                    .stroke(Stroke::new(0.9_f32, recessed_border))
                    .rounding(Rounding::same(14.0))
                    .inner_margin(Margin::symmetric(12.0, 9.0))
                    .show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal(|ui| {
                            let (badge_rect, _) =
                                ui.allocate_exact_size(Vec2::splat(28.0), Sense::hover());
                            ui.painter()
                                .rect_filled(badge_rect, Rounding::same(9.0), badge_bg);
                            ui.painter().text(
                                badge_rect.center(),
                                Align2::CENTER_CENTER,
                                glyph,
                                FontId::proportional(13.5),
                                bar_col,
                            );
                            ui.add_space(4.0);
                            ui.vertical(|ui| {
                                ui.label(
                                    egui::RichText::new(insight.title(lang))
                                        .size(13.0)
                                        .strong()
                                        .color(p.ink),
                                );
                                ui.label(
                                    egui::RichText::new(insight.detail(lang))
                                        .size(11.5)
                                        .color(p.ink_muted),
                                );
                            });
                        });
                    });
                ui.add_space(6.0);
            }

            if report.insights.len() > 2 {
                let hidden = report.insights.len() - 2;
                let btn_label = if *insights_expanded {
                    tr(lang, "Funga ▲", "Show less ▲").to_string()
                } else {
                    format!("+{} {} ▼", hidden, tr(lang, "zaidi", "more"))
                };
                if crate::ui_kit::secondary_button(ui, &btn_label, p).clicked() {
                    *insights_expanded = !*insights_expanded;
                }
            }
        }
    });

    // Crisp top-left accent hairline bar along the outer card edge
    let r = inner.response.rect;
    let bar_w = (r.width() * 0.34).max(40.0);
    ui.painter().line_segment(
        [
            Pos2::new(r.left() + 24.0, r.top() + 1.0),
            Pos2::new(r.left() + 24.0 + bar_w, r.top() + 1.0),
        ],
        Stroke::new(
            2.0_f32,
            Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), 170),
        ),
    );
}

#[allow(clippy::too_many_arguments)]
fn draw_radar_triangle(
    ui: &mut egui::Ui,
    margin_frac: f32,
    collect_frac: f32,
    runway_frac: f32,
    accent: Color32,
    ring_col: Color32,
    node_ring: Color32,
    muted_col: Color32,
    is_empty: bool,
    now_t: f64,
    top_label: &str,
    right_label: &str,
    left_label: &str,
) {
    let size = 136.0_f32;
    let (rect, _) = ui.allocate_exact_size(Vec2::splat(size), Sense::hover());
    let painter = ui.painter();

    let center = Pos2::new(rect.center().x, rect.center().y + 5.0);
    let max_r = (size - 38.0) * 0.50;
    let angles = [-PI * 0.5, PI / 6.0, 5.0 * PI / 6.0];
    let vertex = |angle: f32, scale: f32| -> Pos2 {
        Pos2::new(
            center.x + angle.cos() * max_r * scale,
            center.y + angle.sin() * max_r * scale,
        )
    };

    // Outer ambient circle
    painter.circle_stroke(
        center,
        max_r * 1.06,
        Stroke::new(
            0.8_f32,
            Color32::from_rgba_unmultiplied(ring_col.r(), ring_col.g(), ring_col.b(), 72),
        ),
    );

    // 3 concentric triangle grids
    for level in [0.36_f32, 0.68, 1.0] {
        let pts = vec![
            vertex(angles[0], level),
            vertex(angles[1], level),
            vertex(angles[2], level),
        ];
        let alpha = if level > 0.99 { 220u8 } else { 115u8 };
        let w = if level > 0.99 { 1.1_f32 } else { 0.8_f32 };
        painter.add(Shape::closed_line(
            pts,
            Stroke::new(
                w,
                Color32::from_rgba_unmultiplied(ring_col.r(), ring_col.g(), ring_col.b(), alpha),
            ),
        ));
    }

    // 3 radial spokes
    for a in angles {
        painter.line_segment(
            [center, vertex(a, 1.0)],
            Stroke::new(
                0.8_f32,
                Color32::from_rgba_unmultiplied(ring_col.r(), ring_col.g(), ring_col.b(), 140),
            ),
        );
    }

    let breath = (now_t as f32 * 1.8).sin() * 0.5 + 0.5;
    if !is_empty {
        // Rotating whisper-thin radar sweep arm
        let sweep_rad = ((now_t * 0.85) as f32) % (2.0 * PI);
        painter.line_segment(
            [center, vertex(sweep_rad, 1.0)],
            Stroke::new(
                1.3_f32,
                Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), 90),
            ),
        );

        let boost = breath * 0.03;
        let v0 = vertex(angles[0], (0.14 + margin_frac * 0.86 + boost).clamp(0.14, 1.0));
        let v1 = vertex(angles[1], (0.14 + collect_frac * 0.86 + boost).clamp(0.14, 1.0));
        let v2 = vertex(angles[2], (0.14 + runway_frac * 0.86 + boost).clamp(0.14, 1.0));

        painter.add(Shape::convex_polygon(
            vec![v0, v1, v2],
            Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), 72),
            Stroke::new(2.0_f32, accent),
        ));

        // Sonar ring on leading vertex
        let ring_a = ((1.0 - breath) * 95.0) as u8;
        painter.circle_filled(
            v0,
            4.5 + breath * 5.0,
            Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), ring_a),
        );

        for pt in [v0, v1, v2] {
            painter.circle_filled(pt, 4.6, node_ring);
            painter.circle_filled(pt, 3.0, accent);
        }
    } else {
        let pts = vec![
            vertex(angles[0], 0.46),
            vertex(angles[1], 0.46),
            vertex(angles[2], 0.46),
        ];
        painter.add(Shape::closed_line(
            pts,
            Stroke::new(
                1.2_f32,
                Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), 120),
            ),
        ));
        painter.circle_filled(
            center,
            2.5,
            Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), 120),
        );
    }

    // Crisp axis labels outside the 3 triangle points
    painter.text(
        Pos2::new(rect.center().x, rect.top() + 8.0),
        Align2::CENTER_CENTER,
        top_label,
        FontId::proportional(10.5),
        accent,
    );
    painter.text(
        Pos2::new(rect.left() + 10.0, rect.bottom() - 10.0),
        Align2::CENTER_CENTER,
        left_label,
        FontId::proportional(10.5),
        muted_col,
    );
    painter.text(
        Pos2::new(rect.right() - 10.0, rect.bottom() - 10.0),
        Align2::CENTER_CENTER,
        right_label,
        FontId::proportional(10.5),
        muted_col,
    );
}

#[allow(clippy::too_many_arguments)]
fn draw_bento_pillar_tile(
    ui: &mut egui::Ui,
    width: f32,
    label: &str,
    value: &str,
    status: &str,
    frac: f32,
    accent: Color32,
    bg: Color32,
    border: Color32,
    inactive_dot: Color32,
    p: Palette,
) {
    let lit = (frac.clamp(0.0, 1.0) * 5.0).round() as usize;
    egui::Frame::none()
        .fill(bg)
        .stroke(Stroke::new(1.0_f32, border))
        .rounding(Rounding::same(16.0))
        .inner_margin(Margin::symmetric(12.0, 11.0))
        .show(ui, |ui| {
            ui.set_min_width((width - 26.0).max(60.0));
            ui.set_max_width((width - 26.0).max(60.0));
            ui.horizontal(|ui| {
                let (bar_r, _) = ui.allocate_exact_size(Vec2::new(3.0, 10.0), Sense::hover());
                ui.painter().rect_filled(bar_r, Rounding::same(2.0), accent);
                ui.label(
                    egui::RichText::new(label)
                        .size(9.5)
                        .strong()
                        .color(p.ink_muted),
                );
            });
            ui.add_space(4.0);
            ui.label(
                egui::RichText::new(value)
                    .size(20.0)
                    .strong()
                    .color(p.ink),
            );
            ui.add_space(4.0);
            // 5-Dot Signal Strength Meter
            let dot_gap = 3.5_f32;
            let bar_w = ui.available_width().max(40.0);
            let seg_w = ((bar_w - dot_gap * 4.0) / 5.0).max(4.0);
            let (row_rect, _) = ui.allocate_exact_size(Vec2::new(bar_w, 4.5), Sense::hover());
            for i in 0..5usize {
                let sr = egui::Rect::from_min_size(
                    Pos2::new(row_rect.left() + i as f32 * (seg_w + dot_gap), row_rect.top()),
                    Vec2::new(seg_w, row_rect.height()),
                );
                let col = if i < lit { accent } else { inactive_dot };
                ui.painter().rect_filled(sr, Rounding::same(2.5), col);
            }
            ui.add_space(4.0);
            ui.label(egui::RichText::new(status).size(10.5).strong().color(accent));
        });
}

fn draw_pill_badge(ui: &mut egui::Ui, text: &str, ink: Color32, bg: Color32, border: Color32) {
    egui::Frame::none()
        .fill(bg)
        .stroke(Stroke::new(1.0_f32, border))
        .rounding(Rounding::same(14.0))
        .inner_margin(Margin::symmetric(10.0, 4.0))
        .show(ui, |ui| {
            ui.label(egui::RichText::new(text).size(11.0).strong().color(ink));
        });
}
