//! Signature VaultLedger motion engine for Windows x64 (`egui`).
//! Zero external dependencies — smooth easing curves, rolling counters,
//! breathing concentric hero backdrop, sonar status dot, and tab entrance fade.

use std::time::Duration;

use egui::{Color32, Painter, Pos2, Rect, Rounding, Shape, Stroke, Vec2};
use vaultledger_core::PeriodFilter;

use crate::models::NavTab;

#[inline]
pub fn ease_out_cubic(t: f32) -> f32 {
    let x = t.clamp(0.0, 1.0);
    1.0 - (1.0 - x).powi(3)
}

#[derive(Debug, Clone)]
pub struct MotionState {
    last_tab: NavTab,
    last_period: PeriodFilter,
    tab_switch_time: f64,
    pub display_balance: f64,
    pub display_in: f64,
    pub display_out: f64,
    initialized: bool,
}

impl MotionState {
    pub fn new(tab: NavTab, period: PeriodFilter) -> Self {
        Self {
            last_tab: tab,
            last_period: period,
            tab_switch_time: 0.0,
            display_balance: 0.0,
            display_in: 0.0,
            display_out: 0.0,
            initialized: false,
        }
    }

    /// Advances smooth balance counters and detects tab/period switches.
    pub fn tick(
        &mut self,
        ctx: &egui::Context,
        tab: NavTab,
        period: PeriodFilter,
        target_balance_cents: i64,
        target_in_cents: i64,
        target_out_cents: i64,
    ) -> (f64, f32) {
        let now = ctx.input(|i| i.time);
        let dt = ctx.input(|i| i.stable_dt).clamp(0.001, 0.05) as f64;

        if !self.initialized || tab != self.last_tab || period != self.last_period {
            if !self.initialized {
                self.display_balance = target_balance_cents as f64;
                self.display_in = target_in_cents as f64;
                self.display_out = target_out_cents as f64;
                self.initialized = true;
            }
            self.last_tab = tab;
            self.last_period = period;
            self.tab_switch_time = now;
        }

        let lerp_factor = (1.0 - (-10.0 * dt).exp()).clamp(0.0, 1.0);
        let b_diff = (target_balance_cents as f64) - self.display_balance;
        let i_diff = (target_in_cents as f64) - self.display_in;
        let o_diff = (target_out_cents as f64) - self.display_out;

        self.display_balance = if b_diff.abs() < 1.0 {
            target_balance_cents as f64
        } else {
            self.display_balance + b_diff * lerp_factor
        };
        self.display_in = if i_diff.abs() < 1.0 {
            target_in_cents as f64
        } else {
            self.display_in + i_diff * lerp_factor
        };
        self.display_out = if o_diff.abs() < 1.0 {
            target_out_cents as f64
        } else {
            self.display_out + o_diff * lerp_factor
        };

        let elapsed = (now - self.tab_switch_time).max(0.0) as f32;
        let enter_p = ease_out_cubic(elapsed / 0.34);

        let fast_animating = enter_p < 0.999
            || b_diff.abs() >= 1.0
            || i_diff.abs() >= 1.0
            || o_diff.abs() >= 1.0;

        if fast_animating {
            ctx.request_repaint_after(Duration::from_millis(16));
        } else {
            // Gentle low-CPU refresh for breathing pulse dot & satin hero sweep
            ctx.request_repaint_after(Duration::from_millis(33));
        }

        (now, enter_p)
    }

    pub fn animated_balance_cents(&self) -> i64 {
        self.display_balance.round() as i64
    }

    pub fn animated_in_cents(&self) -> i64 {
        self.display_in.round() as i64
    }

    pub fn animated_out_cents(&self) -> i64 {
        self.display_out.round() as i64
    }
}

/// Paints the breathing sonar pulse dot matching Android's `PulsingStatusDot`.
pub fn draw_pulse_dot(painter: &Painter, center: Pos2, radius: f32, time: f64, color: Color32) {
    let phase = ((time * 0.55) % 1.0) as f32;
    let eased = ease_out_cubic(phase);
    let ring_r = radius * (1.0 + eased * 1.45);
    let ring_a = ((1.0 - eased) * 110.0).clamp(0.0, 255.0) as u8;
    let ring_col = Color32::from_rgba_unmultiplied(color.r(), color.g(), color.b(), ring_a);
    painter.circle_filled(center, ring_r, ring_col);
    painter.circle_filled(center, radius, color);
}

/// Paints the signature VaultLedger executive hero backdrop:
/// - Breathing concentric architectural rings in top-right
/// - Slow diagonal satin light sweep gliding across the card
/// - Crisp top-edge specular hairline
pub fn draw_hero_backdrop(painter: &Painter, rect: Rect, time: f64, accent: Color32) {
    let clipped = painter.with_clip_rect(rect);
    let w = rect.width();
    let h = rect.height();
    if w <= 4.0 || h <= 4.0 {
        return;
    }

    let breath = (time as f32 * 1.15).sin() * 0.5 + 0.5;

    // 1. Gently breathing concentric rings in top-right corner
    let center = Pos2::new(rect.left() + w * 0.93, rect.top() + h * 0.16);
    let base_r = w.min(h) * (0.44 + breath * 0.045);
    for (idx, factor) in [0.56_f32, 0.92, 1.28].iter().enumerate() {
        let a = (20.0 * (1.0 - idx as f32 * 0.24) * (0.85 + breath * 0.30)) as u8;
        clipped.circle_stroke(
            center,
            base_r * factor,
            Stroke::new(1.0_f32, Color32::from_rgba_unmultiplied(255, 255, 255, a)),
        );
    }

    // 2. Soft Cherry ambient bloom anchored bottom-right
    let cherry_center = Pos2::new(rect.right() - 18.0, rect.bottom() - 8.0);
    let cherry_r = h * (0.82 + breath * 0.10);
    clipped.circle_filled(
        cherry_center,
        cherry_r,
        Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), 26),
    );

    // 3. Slow diagonal satin light ribbon sweeping across the hero card
    let sweep = ((time * 0.15) % 1.0) as f32;
    let cx = rect.left() + w * (-0.28 + sweep * 1.56);
    let band = w * 0.14;
    let skew = h * 0.38;
    let poly = vec![
        Pos2::new(cx - band + skew, rect.top()),
        Pos2::new(cx + band + skew, rect.top()),
        Pos2::new(cx + band - skew, rect.bottom()),
        Pos2::new(cx - band - skew, rect.bottom()),
    ];
    clipped.add(Shape::convex_polygon(
        poly,
        Color32::from_rgba_unmultiplied(255, 255, 255, 11),
        Stroke::NONE,
    ));

    // 4. Crisp top specular hairline
    let top_l = Pos2::new(rect.left() + 24.0, rect.top() + 1.0);
    let top_r = Pos2::new(rect.right() - 24.0, rect.top() + 1.0);
    clipped.line_segment(
        [top_l, top_r],
        Stroke::new(1.0_f32, Color32::from_rgba_unmultiplied(255, 255, 255, 36)),
    );
}

/// Paints a sleek vertical accent pill next to the active sidebar tab.
pub fn draw_active_nav_bar(painter: &Painter, row_rect: Rect, time: f64, accent: Color32) {
    let pulse = (time as f32 * 2.1).sin() * 0.5 + 0.5;
    let bar_h = row_rect.height() * 0.56;
    let bar_rect = Rect::from_min_size(
        Pos2::new(row_rect.left() + 2.0, row_rect.center().y - bar_h * 0.5),
        Vec2::new(3.5, bar_h),
    );
    let glow_a = (38.0 + pulse * 30.0) as u8;
    painter.rect_filled(
        bar_rect.expand(2.5),
        Rounding::same(4.0),
        Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), glow_a),
    );
    painter.rect_filled(bar_rect, Rounding::same(2.0), accent);
}
