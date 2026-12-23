use std::f32::consts::PI;

use egui::{Align2, Color32, FontId, Margin, Pos2, Rounding, Sense, Shape, Stroke, Vec2};

use crate::models::{
    tr, AppLanguage, BusinessHealthSnapshot, HealthGrade, InsightSeverity,
};
use crate::motion::draw_pulse_dot;
use crate::theme::{card_frame, Palette};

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

    card_frame(p).show(ui, |ui| {
        ui.set_width(ui.available_width());

        // 1. Minimal Header with breathing live status dot
        let now_t = ui.ctx().input(|i| i.time);
        ui.horizontal(|ui| {
            let (dot_rect, _) = ui.allocate_exact_size(Vec2::splat(10.0), Sense::hover());
            draw_pulse_dot(ui.painter(), dot_rect.center(), 4.0, now_t, accent);
            ui.label(
                egui::RichText::new(tr(lang, "Afya ya Biashara", "Business Health"))
                    .size(16.0)
                    .strong()
                    .color(p.ink),
            );
            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                ui.label(
                    egui::RichText::new("0–100")
                        .size(11.5)
                        .strong()
                        .color(p.ink_muted),
                );
            });
        });

        ui.add_space(10.0);

        // 2. Centered Architectural 37-Tick Precision Arc Dial
        let dial_size = Vec2::new(260.0, 152.0);
        let avail_w = ui.available_width();
        let (outer_rect, _) = ui.allocate_exact_size(Vec2::new(avail_w, dial_size.y), Sense::hover());
        let painter = ui.painter();
        let cx = outer_rect.center().x;
        let cy = outer_rect.top() + dial_size.y * 0.80;
        let radius = 92.0_f32;
        let start_deg = 172.0_f32;
        let total_sweep_deg = 196.0_f32;
        let target_progress = (report.score as f32 / 100.0).clamp(0.0, 1.0);
        let anim_id = ui.id().with("bh_dial_progress");
        let progress = ui
            .ctx()
            .animate_value_with_time(anim_id, target_progress, 0.55)
            .clamp(0.0, 1.0);
        let shown_score = (progress * 100.0).round() as i32;

        // 37 radial ticks
        let tick_count = 36;
        let tick_inner = radius + 11.0;
        for i in 0..=tick_count {
            let frac = i as f32 / tick_count as f32;
            let is_major = i % 9 == 0;
            let tick_outer = tick_inner + if is_major { 7.0 } else { 4.0 };
            let rad = (start_deg + total_sweep_deg * frac) * (PI / 180.0);
            let p1 = Pos2::new(cx + tick_inner * rad.cos(), cy + tick_inner * rad.sin());
            let p2 = Pos2::new(cx + tick_outer * rad.cos(), cy + tick_outer * rad.sin());
            let lit = frac <= progress && progress > 0.005;
            let col = if lit {
                accent
            } else {
                p.dial_tick_off
            };
            painter.line_segment([p1, p2], Stroke::new(if is_major { 2.0 } else { 1.2 }, col));
        }

        // Base neutral arc
        draw_arc_polyline(painter, cx, cy, radius, start_deg, total_sweep_deg, Stroke::new(10.0, p.dial_track));

        // Active sweep arc + endpoint bead
        let active_sweep = total_sweep_deg * progress;
        if active_sweep > 0.6 {
            let halo = Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), 32);
            draw_arc_polyline(painter, cx, cy, radius, start_deg, active_sweep, Stroke::new(16.0, halo));
            draw_arc_polyline(painter, cx, cy, radius, start_deg, active_sweep, Stroke::new(10.0, accent));

            let end_rad = (start_deg + active_sweep) * (PI / 180.0);
            let bead = Pos2::new(cx + radius * end_rad.cos(), cy + radius * end_rad.sin());
            painter.circle_filled(bead, 7.0, accent);
            painter.circle_filled(bead, 3.0, p.card);
        }

        // Centered bold animated score + /100
        let score_pos = Pos2::new(cx - 10.0, cy - 34.0);
        painter.text(
            score_pos,
            Align2::CENTER_CENTER,
            format!("{shown_score}"),
            FontId::proportional(46.0),
            p.ink,
        );
        painter.text(
            Pos2::new(cx + 34.0, cy - 22.0),
            Align2::LEFT_CENTER,
            "/100",
            FontId::proportional(13.0),
            p.ink_muted,
        );

        // Status badge pill inside arch opening
        let pill_rect = egui::Rect::from_center_size(Pos2::new(cx, cy + 4.0), Vec2::new(112.0, 26.0));
        painter.rect(pill_rect, Rounding::same(13.0), soft_bg, Stroke::new(1.0, border_col));
        painter.text(
            pill_rect.center(),
            Align2::CENTER_CENTER,
            badge_text,
            FontId::proportional(12.0),
            accent,
        );

        ui.add_space(12.0);

        // 3. Single Hairline-Divided 3-Column Metric Strip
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

        egui::Frame::none()
            .fill(p.card_low)
            .stroke(Stroke::new(1.0, p.border))
            .rounding(Rounding::same(16.0))
            .inner_margin(Margin::symmetric(12.0, 12.0))
            .show(ui, |ui| {
                ui.columns(3, |cols| {
                    draw_metric_col(
                        &mut cols[0],
                        tr(lang, "Faida", "Margin"),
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
                        margin_col,
                        p,
                    );
                    draw_metric_col(
                        &mut cols[1],
                        tr(lang, "Makusanyo", "Collected"),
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
                        collect_col,
                        p,
                    );
                    draw_metric_col(
                        &mut cols[2],
                        tr(lang, "Uhimilivu", "Runway"),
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
                        runway_col,
                        p,
                    );
                });
            });

        // 4. Compact Risk Badges (Only when overdue exist)
        if report.overdue_bills_count > 0 || report.overdue_invoices_count > 0 {
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                if report.overdue_bills_count > 0 {
                    draw_pill_badge(
                        ui,
                        &format!("{} · {}", tr(lang, "Bili", "Bills"), report.overdue_bills_count),
                        p.crimson,
                        p.crimson_soft,
                        p.crimson_border,
                    );
                }
                if report.overdue_invoices_count > 0 {
                    draw_pill_badge(
                        ui,
                        &format!("{} · {}", tr(lang, "Ankara", "Invoices"), report.overdue_invoices_count),
                        p.amber,
                        p.amber_soft,
                        p.amber_border,
                    );
                }
            });
        }

        // 5. Flat Vertical Accent-Bar Insights List
        if !report.insights.is_empty() {
            ui.add_space(14.0);
            ui.separator();
            ui.add_space(8.0);
            ui.horizontal(|ui| {
                ui.label(
                    egui::RichText::new(tr(lang, "USHAURI", "INSIGHTS"))
                        .size(11.0)
                        .strong()
                        .color(p.ink_muted),
                );
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    ui.label(
                        egui::RichText::new(format!("{}", report.insights.len()))
                            .size(11.5)
                            .strong()
                            .color(p.ink_muted),
                    );
                });
            });
            ui.add_space(6.0);

            let limit = if *insights_expanded || report.insights.len() <= 2 {
                report.insights.len()
            } else {
                2
            };
            for insight in report.insights.iter().take(limit) {
                let bar_col = match insight.severity {
                    InsightSeverity::Positive => p.emerald,
                    InsightSeverity::Info => p.neutral_active,
                    InsightSeverity::Warning => p.amber,
                    InsightSeverity::Action => p.crimson,
                };
                ui.horizontal(|ui| {
                    let (bar_rect, _) = ui.allocate_exact_size(Vec2::new(3.0, 34.0), Sense::hover());
                    ui.painter().rect_filled(bar_rect, Rounding::same(2.0), bar_col);
                    ui.add_space(6.0);
                    ui.vertical(|ui| {
                        ui.label(
                            egui::RichText::new(insight.title(lang))
                                .size(13.5)
                                .strong()
                                .color(p.ink),
                        );
                        ui.label(
                            egui::RichText::new(insight.detail(lang))
                                .size(12.0)
                                .color(p.ink_muted),
                        );
                    });
                });
                ui.add_space(6.0);
            }

            if report.insights.len() > 2 {
                let hidden = report.insights.len() - 2;
                let btn_label = if *insights_expanded {
                    tr(lang, "Funga ▲", "Less ▲").to_string()
                } else {
                    format!("+{} {} ▼", hidden, tr(lang, "zaidi", "more"))
                };
                if ui.button(btn_label).clicked() {
                    *insights_expanded = !*insights_expanded;
                }
            }
        }
    });
}

fn draw_metric_col(
    ui: &mut egui::Ui,
    label: &str,
    value: &str,
    status: &str,
    accent: Color32,
    p: Palette,
) {
    ui.vertical_centered(|ui| {
        ui.label(egui::RichText::new(label).size(11.0).color(p.ink_muted));
        ui.label(egui::RichText::new(value).size(18.0).strong().color(p.ink));
        ui.label(egui::RichText::new(status).size(10.5).strong().color(accent));
    });
}

fn draw_pill_badge(ui: &mut egui::Ui, text: &str, ink: Color32, bg: Color32, border: Color32) {
    egui::Frame::none()
        .fill(bg)
        .stroke(Stroke::new(1.0, border))
        .rounding(Rounding::same(14.0))
        .inner_margin(Margin::symmetric(10.0, 4.0))
        .show(ui, |ui| {
            ui.label(egui::RichText::new(text).size(11.5).strong().color(ink));
        });
}

fn draw_arc_polyline(
    painter: &egui::Painter,
    cx: f32,
    cy: f32,
    radius: f32,
    start_deg: f32,
    sweep_deg: f32,
    stroke: Stroke,
) {
    let steps = 48.max((sweep_deg / 3.0) as usize);
    let mut pts = Vec::with_capacity(steps + 1);
    for i in 0..=steps {
        let frac = i as f32 / steps as f32;
        let rad = (start_deg + sweep_deg * frac) * (PI / 180.0);
        pts.push(Pos2::new(cx + radius * rad.cos(), cy + radius * rad.sin()));
    }
    painter.add(Shape::line(pts, stroke));
}
