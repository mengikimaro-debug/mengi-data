use std::collections::BTreeMap;
use std::fs;

use chrono::{Datelike, Local};
use egui::{Color32, Margin, Pos2, Rounding, Sense, Stroke, Vec2};
use vaultledger_core::{
    compute_full_wallet_snapshot, is_date_in_period, is_depends_channel, parse_alert, FlowKind,
    FullWalletSnapshot, PeriodFilter, RichLedgerTxn, SavingsEntry, SimpleDate, DEPENDS_CHANNEL,
};

use crate::health::evaluate_business_health;
use crate::models::{
    format_compact_cents, format_money_cents, parse_major_to_cents, tr, AppLanguage, BillRecord,
    BusinessProfile, CategoryRecord, DeletedRecord, DesktopThemeMode, InvoiceRecord, NavTab,
    NetworkFeeRecord, PendingRecord, SavingsGoal, SavingsLogRecord, TxnRecord, PAYMENT_CHANNELS,
};
use crate::motion::{draw_hero_backdrop, draw_pulse_dot, MotionState};
use crate::storage::VaultStorage;
use crate::theme::{card_frame, recessed_frame, Palette};
use crate::ui_health::draw_business_health_card;
use crate::ui_kit::{
    card_header, channel_accent, compact_action_btn, filter_chip, install_fonts, kpi_tile,
    labeled_input, labeled_slot, page_header, primary_button, secondary_button, seg_pill,
    seg_tray_frame,
};
use crate::updater::UpdaterState;
use crate::views::{channel_picker, pill};

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub(crate) enum TxnFilterMode {
    All,
    Income,
    Expense,
    Household,
    Transfer,
    BalanceSync,
    Savings,
    Depends,
    NetworkFee,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub(crate) enum PendingFilter {
    All,
    Incoming,
    Outgoing,
    Unpaid,
    Partial,
    Paid,
    Overdue,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub(crate) enum WalletActionMode {
    Deposit,
    Withdraw,
    Household,
    Transfer,
    ToDepends,
    FromDepends,
    SpendDepends,
    BalanceSync,
}

pub struct VaultLedgerApp {
    pub(crate) store: VaultStorage,
    pub(crate) lang: AppLanguage,
    pub(crate) theme_mode: DesktopThemeMode,
    pub(crate) currency: String,
    pub(crate) profile: BusinessProfile,
    pub(crate) hide_amounts: bool,
    pub(crate) active_tab: NavTab,
    pub(crate) period: PeriodFilter,
    pub(crate) past_months: Vec<String>,
    pub(crate) selected_past_month: String,
    pub(crate) today: SimpleDate,
    pub(crate) today_iso: String,
    pub(crate) status_msg: Option<(String, bool)>,
    pub(crate) insights_expanded: bool,

    pub(crate) transactions: Vec<TxnRecord>,
    pub(crate) pending: Vec<PendingRecord>,
    pub(crate) categories: Vec<CategoryRecord>,
    pub(crate) bills: Vec<BillRecord>,
    pub(crate) invoices: Vec<InvoiceRecord>,
    pub(crate) savings_goals: Vec<SavingsGoal>,
    pub(crate) savings_logs: Vec<SavingsLogRecord>,
    pub(crate) network_fees: Vec<NetworkFeeRecord>,
    pub(crate) deleted_records: Vec<DeletedRecord>,

    // PIN Lock state
    pub(crate) pin_enabled: bool,
    pub(crate) app_locked: bool,
    pub(crate) pin_unlock_input: String,
    pub(crate) pin_unlock_err: String,
    pub(crate) pin_new_input: String,
    pub(crate) pin_confirm_input: String,
    pub(crate) pin_current_input: String,

    // Ledger (Transactions) state
    pub(crate) txn_search: String,
    pub(crate) txn_filter_mode: TxnFilterMode,
    pub(crate) txn_category_filter: Option<String>,
    txn_is_income: bool,
    txn_amount: String,
    txn_category: String,
    txn_party: String,
    txn_channel: String,
    txn_note: String,
    txn_date: String,
    txn_is_household: bool,
    txn_editing_id: Option<i64>,
    edit_is_income: bool,
    edit_amount: String,
    edit_category: String,
    edit_party: String,
    edit_channel: String,
    edit_note: String,
    edit_date: String,
    edit_is_household: bool,

    // Wallet state
    wallet_selected_channel: Option<String>,
    wallet_action_mode: WalletActionMode,
    w_amount: String,
    w_fee: String,
    w_from_channel: String,
    w_to_channel: String,
    w_note: String,
    w_date: String,
    sms_raw: String,
    sms_preview: Option<(String, i64, String)>,

    // Pending state
    pub(crate) p_filter: PendingFilter,
    pub(crate) p_search: String,
    pub(crate) p_is_income: bool,
    pub(crate) p_amount: String,
    pub(crate) p_paid: String,
    pub(crate) p_category: String,
    pub(crate) p_party: String,
    pub(crate) p_phone: String,
    pub(crate) p_location: String,
    pub(crate) p_expected_date: String,
    pub(crate) p_channel: String,
    pub(crate) p_note: String,
    pub(crate) p_pay_target_id: Option<i64>,
    pub(crate) p_pay_amount: String,

    // Analytics & Categories state
    pub(crate) analytics_income: bool,
    pub(crate) cat_name: String,
    pub(crate) cat_is_income: bool,
    pub(crate) cat_color: String,

    // Parties state
    pub(crate) party_search: String,

    // Bills state
    pub(crate) b_payee: String,
    pub(crate) b_category: String,
    pub(crate) b_amount: String,
    pub(crate) b_due: String,
    pub(crate) b_channel: String,
    pub(crate) b_is_household: bool,

    // Invoices state
    pub(crate) i_number: String,
    pub(crate) i_customer: String,
    pub(crate) i_subtotal: String,
    pub(crate) i_labour: String,
    pub(crate) i_discount: String,
    pub(crate) i_vat: String,
    pub(crate) i_paid: String,
    pub(crate) i_channel: String,
    pub(crate) i_issue: String,
    pub(crate) i_due: String,
    pub(crate) i_notes: String,
    pub(crate) i_pay_target_id: Option<i64>,
    pub(crate) i_pay_amount: String,
    pub(crate) i_pay_channel: String,

    // Savings state
    pub(crate) sg_title: String,
    pub(crate) sg_target: String,
    pub(crate) sl_goal_id: i64,
    pub(crate) sl_is_deposit: bool,
    pub(crate) sl_amount: String,
    pub(crate) sl_channel: String,
    pub(crate) sl_is_external: bool,
    pub(crate) sl_note: String,
    pub(crate) sl_date: String,

    // Network Fees state
    pub(crate) nf_channel: String,
    pub(crate) nf_amount: String,
    pub(crate) nf_note: String,
    pub(crate) nf_date: String,

    // GitHub Releases Windows Auto-Updater
    pub(crate) updater: UpdaterState,
    pub(crate) motion: MotionState,
}

impl VaultLedgerApp {
    pub fn new(cc: &eframe::CreationContext<'_>) -> Self {
        install_fonts(&cc.egui_ctx);

        let store = VaultStorage::open_default().expect("Failed to open VaultLedger SQLite database");
        let lang = store.load_language();
        let theme_mode = store.load_theme_mode();
        let currency = store.load_currency();
        let profile = store.load_profile();

        let now = Local::now();
        let today = SimpleDate {
            year: now.year(),
            month: now.month(),
            day: now.day(),
        };
        let today_iso = format!("{:04}-{:02}-{:02}", today.year, today.month, today.day);
        let past_months = build_past_months(today, 12);
        let selected_past_month = past_months
            .first()
            .cloned()
            .unwrap_or_else(|| format!("{:04}-{:02}", today.year, today.month));

        let pin_enabled = store.has_pin();

        let mut app = Self {
            store,
            lang,
            theme_mode,
            currency,
            profile,
            hide_amounts: false,
            active_tab: NavTab::Dashboard,
            period: PeriodFilter::Month,
            past_months,
            selected_past_month,
            today,
            today_iso: today_iso.clone(),
            status_msg: None,
            insights_expanded: false,

            transactions: Vec::new(),
            pending: Vec::new(),
            categories: Vec::new(),
            bills: Vec::new(),
            invoices: Vec::new(),
            savings_goals: Vec::new(),
            savings_logs: Vec::new(),
            network_fees: Vec::new(),
            deleted_records: Vec::new(),

            pin_enabled,
            app_locked: pin_enabled,
            pin_unlock_input: String::new(),
            pin_unlock_err: String::new(),
            pin_new_input: String::new(),
            pin_confirm_input: String::new(),
            pin_current_input: String::new(),

            txn_search: String::new(),
            txn_filter_mode: TxnFilterMode::All,
            txn_category_filter: None,
            txn_is_income: true,
            txn_amount: String::new(),
            txn_category: String::new(),
            txn_party: String::new(),
            txn_channel: "M-Pesa".into(),
            txn_note: String::new(),
            txn_date: today_iso.clone(),
            txn_is_household: false,
            txn_editing_id: None,
            edit_is_income: true,
            edit_amount: String::new(),
            edit_category: String::new(),
            edit_party: String::new(),
            edit_channel: "M-Pesa".into(),
            edit_note: String::new(),
            edit_date: today_iso.clone(),
            edit_is_household: false,

            wallet_selected_channel: None,
            wallet_action_mode: WalletActionMode::Deposit,
            w_amount: String::new(),
            w_fee: String::new(),
            w_from_channel: "M-Pesa".into(),
            w_to_channel: "Taslimu".into(),
            w_note: String::new(),
            w_date: today_iso.clone(),
            sms_raw: String::new(),
            sms_preview: None,

            p_filter: PendingFilter::All,
            p_search: String::new(),
            p_is_income: true,
            p_amount: String::new(),
            p_paid: String::new(),
            p_category: String::new(),
            p_party: String::new(),
            p_phone: String::new(),
            p_location: String::new(),
            p_expected_date: today_iso.clone(),
            p_channel: "M-Pesa".into(),
            p_note: String::new(),
            p_pay_target_id: None,
            p_pay_amount: String::new(),

            analytics_income: false,
            cat_name: String::new(),
            cat_is_income: false,
            cat_color: String::new(),

            party_search: String::new(),

            b_payee: String::new(),
            b_category: String::new(),
            b_amount: String::new(),
            b_due: today_iso.clone(),
            b_channel: "M-Pesa".into(),
            b_is_household: false,

            i_number: String::new(),
            i_customer: String::new(),
            i_subtotal: String::new(),
            i_labour: String::new(),
            i_discount: String::new(),
            i_vat: "18".into(),
            i_paid: String::new(),
            i_channel: "Benki".into(),
            i_issue: today_iso.clone(),
            i_due: today_iso.clone(),
            i_notes: String::new(),
            i_pay_target_id: None,
            i_pay_amount: String::new(),
            i_pay_channel: "M-Pesa".into(),

            sg_title: String::new(),
            sg_target: String::new(),
            sl_goal_id: 0,
            sl_is_deposit: true,
            sl_amount: String::new(),
            sl_channel: "M-Pesa".into(),
            sl_is_external: false,
            sl_note: String::new(),
            sl_date: today_iso.clone(),

            nf_channel: "M-Pesa".into(),
            nf_amount: String::new(),
            nf_note: String::new(),
            nf_date: today_iso,

            updater: UpdaterState::default(),
            motion: MotionState::new(NavTab::Dashboard, PeriodFilter::Month),
        };
        app.reload();
        app
    }

    pub(crate) fn reload(&mut self) {
        self.transactions = self.store.list_transactions().unwrap_or_default();
        self.pending = self.store.list_pending().unwrap_or_default();
        self.categories = self.store.list_categories().unwrap_or_default();
        self.bills = self.store.list_bills().unwrap_or_default();
        self.invoices = self.store.list_invoices().unwrap_or_default();
        self.savings_goals = self.store.list_savings_goals().unwrap_or_default();
        self.savings_logs = self.store.list_savings_logs().unwrap_or_default();
        self.network_fees = self.store.list_network_fees().unwrap_or_default();
        self.deleted_records = self.store.list_deleted_records().unwrap_or_default();
        self.pin_enabled = self.store.has_pin();
        self.profile = self.store.load_profile();
        self.currency = self.store.load_currency();
    }

    pub(crate) fn set_ok(&mut self, msg: impl Into<String>) {
        self.status_msg = Some((msg.into(), false));
    }

    pub(crate) fn set_err(&mut self, msg: impl Into<String>) {
        self.status_msg = Some((msg.into(), true));
    }

    pub(crate) fn wallet_snapshot(&self) -> FullWalletSnapshot {
        let rich: Vec<RichLedgerTxn> = self
            .transactions
            .iter()
            .map(|t| RichLedgerTxn {
                is_income: t.is_income,
                amount: t.money(),
                channel: t.channel.clone(),
                date_iso: t.date_iso.clone(),
                flow_kind: t.parsed_flow_kind(),
                is_household: t.is_household,
            })
            .collect();
        let s_entries: Vec<SavingsEntry> = self
            .savings_logs
            .iter()
            .map(|l| SavingsEntry {
                is_deposit: l.is_deposit,
                amount: vaultledger_core::Money::from_cents(l.amount_cents as i128).non_negative(),
                date_iso: l.date_iso.clone(),
            })
            .collect();
        compute_full_wallet_snapshot(
            &rich,
            &s_entries,
            self.period,
            Some(self.selected_past_month.as_str()),
            self.today,
        )
    }

    #[allow(clippy::too_many_arguments)]
    pub(crate) fn draw_hero_banner(
        &self,
        ui: &mut egui::Ui,
        eyebrow: &str,
        balance_cents: i64,
        in_cents: i64,
        out_cents: i64,
        depends_cents: i64,
        ledger_total_cents: i64,
        p: Palette,
    ) {
        let lang = self.lang;
        let currency = &self.currency;
        let masked = self.hide_amounts;
        let now_t = ui.ctx().input(|i| i.time);
        let use_rolled = self.wallet_selected_channel.is_none() || self.active_tab != NavTab::Wallet;
        let shown_bal = if use_rolled {
            self.motion.animated_balance_cents()
        } else {
            balance_cents
        };
        let shown_in = if use_rolled {
            self.motion.animated_in_cents()
        } else {
            in_cents
        };
        let shown_out = if use_rolled {
            self.motion.animated_out_cents()
        } else {
            out_cents
        };

        let subtle_border = Color32::from_rgba_unmultiplied(255, 255, 255, 34);
        let frame_resp = egui::Frame::none()
            .fill(p.hero_start)
            .stroke(Stroke::new(1.0_f32, subtle_border))
            .rounding(Rounding::same(20.0))
            .inner_margin(Margin::symmetric(24.0, 22.0))
            .show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    let (dot_rect, _) = ui.allocate_exact_size(Vec2::splat(10.0), Sense::hover());
                    draw_pulse_dot(ui.painter(), dot_rect.center(), 3.6, now_t, p.cherry);
                    ui.label(
                        egui::RichText::new(eyebrow)
                            .size(11.5)
                            .strong()
                            .color(Color32::from_rgb(0xC6, 0xCF, 0xDF)),
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        pill(
                            ui,
                            self.period_label(),
                            Color32::WHITE,
                            Color32::from_rgba_unmultiplied(p.hero_end.r(), p.hero_end.g(), p.hero_end.b(), 150),
                            Color32::from_rgba_unmultiplied(255, 255, 255, 60),
                        );
                    });
                });

                ui.add_space(8.0);
                ui.label(
                    egui::RichText::new(format_money_cents(shown_bal, currency, masked))
                        .size(36.0)
                        .strong()
                        .color(Color32::WHITE),
                );
                if depends_cents.abs() > 0 {
                    ui.add_space(4.0);
                    ui.label(
                        egui::RichText::new(format!(
                            "Ledger: {}  ·  Depends: {}",
                            format_money_cents(ledger_total_cents, currency, masked),
                            format_money_cents(depends_cents, currency, masked)
                        ))
                        .size(12.5)
                        .color(Color32::from_rgb(0xF6, 0xC9, 0x7A)),
                    );
                }
                ui.add_space(14.0);
                ui.horizontal_wrapped(|ui| {
                    pill(
                        ui,
                        &format!(
                            "↑ {}  {}",
                            tr(lang, "Kuingia", "In"),
                            format_money_cents(shown_in, currency, masked)
                        ),
                        Color32::from_rgb(0x6E, 0xE7, 0xB7),
                        Color32::from_rgba_unmultiplied(16, 42, 34, 210),
                        Color32::from_rgba_unmultiplied(52, 211, 153, 85),
                    );
                    pill(
                        ui,
                        &format!(
                            "↓ {}  {}",
                            tr(lang, "Kutoka", "Out"),
                            format_money_cents(shown_out, currency, masked)
                        ),
                        Color32::from_rgb(0xFD, 0xA4, 0xAF),
                        Color32::from_rgba_unmultiplied(48, 20, 29, 210),
                        Color32::from_rgba_unmultiplied(251, 113, 133, 85),
                    );
                });
            });

        // Subtle atmospheric hero sheen kept neatly inside card bounds
        let rect = frame_resp.response.rect;
        let bloom_r = (rect.height() * 0.48).min(88.0);
        let bloom_center = Pos2::new(rect.right() - bloom_r - 12.0, rect.center().y + 6.0);
        ui.painter().circle_filled(
            bloom_center,
            bloom_r,
            Color32::from_rgba_unmultiplied(p.hero_end.r(), p.hero_end.g(), p.hero_end.b(), 54),
        );
        draw_hero_backdrop(ui.painter(), rect, now_t, p.hero_end);
    }

    pub(crate) fn period_label(&self) -> &'static str {
        match self.period {
            PeriodFilter::Day => tr(self.lang, "Leo", "Today"),
            PeriodFilter::Week => tr(self.lang, "Wiki", "Week"),
            PeriodFilter::Month => tr(self.lang, "Mwezi Huu", "This Month"),
            PeriodFilter::LastMonth => tr(self.lang, "Mwezi Uliopita", "Past Month"),
            PeriodFilter::Months6 => tr(self.lang, "Miezi 6", "6 Months"),
            PeriodFilter::Year => tr(self.lang, "Mwaka Huu", "This Year"),
            PeriodFilter::All => tr(self.lang, "Muda Wote", "All Time"),
        }
    }

    pub(crate) fn draw_dashboard(&mut self, ui: &mut egui::Ui, snap: &FullWalletSnapshot, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;

        let biz_sub = if self.profile.business_name.trim().is_empty() {
            format!("{} · {}", self.period_label(), self.today_iso)
        } else {
            format!(
                "{} · {} · {}",
                self.profile.business_name.trim(),
                self.period_label(),
                self.today_iso
            )
        };
        page_header(
            ui,
            tr(lang, "Muhtasari wa Biashara", "Executive Overview"),
            &biz_sub,
            p,
        );

        self.draw_hero_banner(
            ui,
            tr(lang, "SALIO LA WALLET (KUTOKA LEDGER)", "WALLET BALANCE (FROM LEDGER)"),
            snap.wallet_balance.cents() as i64,
            snap.all_cash_in.cents() as i64,
            snap.all_cash_out.cents() as i64,
            snap.depends_balance.cents() as i64,
            snap.total_cash_with_depends.cents() as i64,
            p,
        );

        ui.add_space(16.0);

        // 3 Executive KPI Tiles
        let net_flow = (snap.operating_income.cents() - snap.real_expense_out.cents()) as i64;
        let open_pending_in: i64 = self
            .pending
            .iter()
            .filter(|x| x.is_income && !x.is_fully_paid())
            .map(|x| x.remaining_cents())
            .sum();
        let unpaid_bills: i64 = self
            .bills
            .iter()
            .filter(|b| !b.paid)
            .map(|b| b.amount_cents)
            .sum();

        ui.columns(3, |cols| {
            kpi_tile(
                &mut cols[0],
                tr(lang, "MTIRIRIKO HALISI", "NET OPERATING FLOW"),
                &format_money_cents(net_flow, &currency, masked),
                &format!(
                    "{}: {}",
                    tr(lang, "Kipindi", "Period"),
                    self.period_label()
                ),
                if net_flow >= 0 { p.emerald } else { p.crimson },
                p,
            );
            kpi_tile(
                &mut cols[1],
                tr(lang, "TUNADAI (ZINAZOSUBIRI)", "RECEIVABLES OPEN"),
                &format_money_cents(open_pending_in, &currency, masked),
                tr(lang, "Bonyeza Pending kuona", "Open Pending tab"),
                p.amber,
                p,
            );
            kpi_tile(
                &mut cols[2],
                tr(lang, "BILI AMBAZO HAZIJALIPWA", "UNPAID BILLS"),
                &format_money_cents(unpaid_bills, &currency, masked),
                &format!(
                    "{}: {}",
                    tr(lang, "Akiba", "Savings"),
                    format_compact_cents(snap.savings_deposits_out.cents() as i64, &currency)
                ),
                if unpaid_bills > 0 { p.crimson } else { p.emerald },
                p,
            );
        });

        ui.add_space(16.0);

        // 4-Segment Proportion Bar
        let inc = (snap.all_cash_in.cents().max(0)) as f32;
        let exp = (snap.real_expense_out.cents().saturating_sub(snap.household_out.cents()).max(0)) as f32;
        let home = (snap.household_out.cents().max(0)) as f32;
        let sav = (snap.savings_deposits_out.cents().max(0)) as f32;
        let sum = (inc + exp + home + sav).max(1.0);
        if inc + exp + home + sav > 0.0 {
            card_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    ui.label(
                        egui::RichText::new(tr(lang, "Mgawanyo wa Fedha", "Cash Flow Allocation"))
                            .size(14.5)
                            .strong()
                            .color(p.ink),
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        ui.label(
                            egui::RichText::new(self.period_label())
                                .size(12.0)
                                .color(p.ink_muted),
                        );
                    });
                });
                ui.add_space(10.0);
                let (rect, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 11.0), Sense::hover());
                ui.painter().rect_filled(rect, Rounding::same(6.0), p.card_low);
                let mut x = rect.left();
                for (val, col) in [
                    (inc, p.emerald),
                    (exp, p.crimson),
                    (home, p.amber),
                    (sav, p.neutral_active),
                ] {
                    let w = rect.width() * (val / sum);
                    if w > 1.0 {
                        let seg = egui::Rect::from_min_size(Pos2::new(x, rect.top()), Vec2::new(w, rect.height()));
                        ui.painter().rect_filled(seg, Rounding::same(5.0), col);
                        x += w;
                    }
                }
                ui.add_space(10.0);
                ui.horizontal_wrapped(|ui| {
                    pill(ui, &format!("● {} {}", tr(lang, "Mapato", "In"), format_compact_cents(inc as i64, &currency)), p.emerald, p.emerald_soft, p.emerald_border);
                    pill(ui, &format!("● {} {}", tr(lang, "Matumizi", "Out"), format_compact_cents(exp as i64, &currency)), p.crimson, p.crimson_soft, p.crimson_border);
                    pill(ui, &format!("● {} {}", tr(lang, "Nyumbani", "Home"), format_compact_cents(home as i64, &currency)), p.amber, p.amber_soft, p.amber_border);
                    pill(ui, &format!("● {} {}", tr(lang, "Akiba", "Savings"), format_compact_cents(sav as i64, &currency)), p.neutral_active, p.neutral_soft, p.neutral_border);
                });
            });
            ui.add_space(16.0);
        }

        // Pending Incoming Alert Banner
        if open_pending_in > 0 {
            egui::Frame::none()
                .fill(p.amber_soft)
                .stroke(Stroke::new(1.0_f32, p.amber_border))
                .rounding(Rounding::same(14.0))
                .inner_margin(Margin::symmetric(18.0, 12.0))
                .show(ui, |ui| {
                    ui.horizontal(|ui| {
                        ui.label(
                            egui::RichText::new(format!(
                                "{}: {}",
                                tr(lang, "Malipo yanayosubiriwa kuingia", "Pending incoming"),
                                format_money_cents(open_pending_in, &currency, masked)
                            ))
                            .size(13.5)
                            .strong()
                            .color(p.amber),
                        );
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            if secondary_button(ui, tr(lang, "Fungua →", "Open →"), p).clicked() {
                                self.active_tab = NavTab::Pending;
                            }
                        });
                    });
                });
            ui.add_space(14.0);
        }

        // Quick Actions Strip
        ui.horizontal_wrapped(|ui| {
            if primary_button(ui, tr(lang, "+ Rekodi Muamala", "+ New Entry"), p).clicked() {
                self.active_tab = NavTab::Transactions;
            }
            if secondary_button(ui, tr(lang, "Wallet & Transfer", "Wallet & Transfer"), p).clicked() {
                self.active_tab = NavTab::Wallet;
            }
            if secondary_button(ui, tr(lang, "Ankara Mpya", "New Invoice"), p).clicked() {
                self.active_tab = NavTab::Invoices;
            }
            if secondary_button(ui, tr(lang, "Bili", "Bills"), p).clicked() {
                self.active_tab = NavTab::Bills;
            }
            if secondary_button(ui, tr(lang, "Akiba", "Savings"), p).clicked() {
                self.active_tab = NavTab::Savings;
            }
            if secondary_button(ui, tr(lang, "Takwimu", "Analytics"), p).clicked() {
                self.active_tab = NavTab::Analytics;
            }
        });

        ui.add_space(16.0);

        let health = evaluate_business_health(
            &self.transactions,
            &self.bills,
            &self.invoices,
            &self.savings_logs,
            self.period,
            Some(self.selected_past_month.as_str()),
            self.today,
            &self.today_iso,
            &currency,
        );

        ui.columns(2, |cols| {
            draw_business_health_card(
                &mut cols[0],
                &health,
                lang,
                p,
                &mut self.insights_expanded,
            );

            card_frame(p).show(&mut cols[1], |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    card_header(
                        ui,
                        tr(lang, "Miamala ya Hivi Karibuni", "Recent Ledger"),
                        tr(lang, "Mtiririko wa hivi punde", "Latest activity"),
                        p,
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if secondary_button(ui, tr(lang, "Yote →", "View all →"), p).clicked() {
                            self.active_tab = NavTab::Transactions;
                        }
                    });
                });
                ui.add_space(10.0);
                let recent: Vec<&TxnRecord> = self
                    .transactions
                    .iter()
                    .filter(|t| {
                        is_date_in_period(
                            &t.date_iso,
                            self.period,
                            Some(self.selected_past_month.as_str()),
                            self.today,
                        )
                    })
                    .take(7)
                    .collect();
                if recent.is_empty() {
                    recessed_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.label(
                            egui::RichText::new(tr(
                                lang,
                                "Hakuna miamala katika kipindi hiki.",
                                "No entries in this period.",
                            ))
                            .color(p.ink_muted),
                        );
                    });
                }
                for t in recent {
                    let _ = self.draw_ledger_row(ui, t, p, false);
                }
            });
        });
    }

    pub(crate) fn draw_wallet(&mut self, ui: &mut egui::Ui, snap: &FullWalletSnapshot, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;

        page_header(
            ui,
            tr(lang, "Wallet & Transfer", "Wallet & Transfers"),
            tr(
                lang,
                "Dhibiti salio la mitandao yote, uhamisho wa ndani na SMS za benki.",
                "Track channel balances, internal transfers, Depends reserve, and SMS balance alerts.",
            ),
            p,
        );

        let active_ch = self.wallet_selected_channel.clone();
        let hero_bal = if let Some(ch) = &active_ch {
            snap.channel_balances.get(ch).map(|m| m.cents() as i64).unwrap_or(0)
        } else {
            snap.wallet_balance.cents() as i64
        };
        let hero_in = if let Some(ch) = &active_ch {
            snap.channel_in.get(ch).map(|m| m.cents() as i64).unwrap_or(0)
        } else {
            snap.all_cash_in.cents() as i64
        };
        let hero_out = if let Some(ch) = &active_ch {
            snap.channel_out.get(ch).map(|m| m.cents() as i64).unwrap_or(0)
        } else {
            snap.all_cash_out.cents() as i64
        };
        let hero_title = if let Some(ch) = &active_ch {
            format!("{} · {}", ch.to_uppercase(), tr(lang, "LEDGER", "LEDGER"))
        } else {
            tr(lang, "SALIO LA WALLET (KUTOKA LEDGER)", "WALLET BALANCE (FROM LEDGER)").to_string()
        };

        self.draw_hero_banner(
            ui,
            &hero_title,
            hero_bal,
            hero_in,
            hero_out,
            snap.depends_balance.cents() as i64,
            snap.total_cash_with_depends.cents() as i64,
            p,
        );

        ui.add_space(14.0);

        // Channel filter chips
        ui.horizontal_wrapped(|ui| {
            if filter_chip(
                ui,
                self.wallet_selected_channel.is_none(),
                tr(lang, "Akaunti Zote", "All Accounts"),
                p,
            )
            .clicked()
            {
                self.wallet_selected_channel = None;
            }
            for &ch in PAYMENT_CHANNELS {
                let active = self.wallet_selected_channel.as_deref() == Some(ch);
                if filter_chip(ui, active, ch, p).clicked() {
                    self.wallet_selected_channel = Some(ch.to_string());
                    self.w_from_channel = ch.to_string();
                }
            }
        });

        ui.add_space(10.0);

        // 3x2 Interactive Account Cards
        ui.columns(3, |cols| {
            for (idx, &ch) in PAYMENT_CHANNELS.iter().enumerate() {
                let bal = snap.channel_balances.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
                let cin = snap.channel_in.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
                let cout = snap.channel_out.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
                let fee = snap.channel_fees.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
                let cnt = *snap.channel_counts.get(ch).unwrap_or(&0);
                let accent = channel_accent(ch, p);
                let selected = self.wallet_selected_channel.as_deref() == Some(ch);
                let col_ui = &mut cols[idx % 3];

                let card_resp = egui::Frame::none()
                    .fill(if selected { p.card_high } else { p.card })
                    .stroke(Stroke::new(
                        if selected { 1.6_f32 } else { 1.0_f32 },
                        if selected { accent } else { p.border },
                    ))
                    .rounding(Rounding::same(16.0))
                    .inner_margin(Margin::symmetric(16.0, 14.0))
                    .show(col_ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal(|ui| {
                            let (bar, _) = ui.allocate_exact_size(Vec2::new(4.0, 16.0), Sense::hover());
                            ui.painter().rect_filled(bar, Rounding::same(2.0), accent);
                            ui.label(egui::RichText::new(ch).size(14.5).strong().color(p.ink));
                            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                pill(ui, &format!("{cnt} tx"), p.ink_muted, p.card_low, p.border_soft);
                            });
                        });
                        ui.add_space(6.0);
                        ui.label(
                            egui::RichText::new(format_money_cents(bal, &currency, masked))
                                .size(20.0)
                                .strong()
                                .color(if bal >= 0 { p.ink } else { p.crimson }),
                        );
                        ui.add_space(4.0);
                        ui.label(
                            egui::RichText::new(format!(
                                "↑ {}   ↓ {}{}",
                                format_compact_cents(cin, &currency),
                                format_compact_cents(cout, &currency),
                                if fee > 0 {
                                    format!("   ·   Ada {}", format_compact_cents(fee, &currency))
                                } else {
                                    String::new()
                                }
                            ))
                            .size(11.5)
                            .color(p.ink_muted),
                        );
                    });
                if card_resp.response.interact(Sense::click()).clicked() {
                    self.wallet_selected_channel = if selected { None } else { Some(ch.to_string()) };
                    self.w_from_channel = ch.to_string();
                }
                col_ui.add_space(10.0);
            }
        });

        ui.add_space(10.0);

        // Wallet Actions Card
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(
                ui,
                tr(lang, "Vitendo vya Wallet", "Wallet Actions"),
                tr(
                    lang,
                    "Kila hatua inaingia moja kwa moja kwenye Ledger",
                    "Every action writes cleanly to the single-source Ledger",
                ),
                p,
            );
            ui.add_space(12.0);
            seg_tray_frame(p).show(ui, |ui| {
                ui.horizontal_wrapped(|ui| {
                    let modes = [
                        (WalletActionMode::Deposit, tr(lang, "Weka", "Deposit")),
                        (WalletActionMode::Withdraw, tr(lang, "Toa", "Withdraw")),
                        (WalletActionMode::Household, tr(lang, "Nyumbani", "Household")),
                        (WalletActionMode::Transfer, tr(lang, "Hamisha", "Transfer")),
                        (WalletActionMode::ToDepends, tr(lang, "→ Depends", "→ Depends")),
                        (WalletActionMode::FromDepends, tr(lang, "Depends →", "Depends →")),
                        (WalletActionMode::SpendDepends, tr(lang, "Tumia Depends", "Spend Depends")),
                        (WalletActionMode::BalanceSync, tr(lang, "Salio Halisi", "Sync Balance")),
                    ];
                    for (m, lbl) in modes {
                        if seg_pill(ui, self.wallet_action_mode == m, lbl, p).clicked() {
                            self.wallet_action_mode = m;
                        }
                    }
                });
            });

            ui.add_space(12.0);
            ui.horizontal_wrapped(|ui| {
                match self.wallet_action_mode {
                    WalletActionMode::Transfer => {
                        labeled_slot(ui, tr(lang, "Kutoka", "From"), p, |ui| {
                            channel_picker(ui, "wf_ch", &mut self.w_from_channel);
                        });
                        labeled_slot(ui, tr(lang, "Kwenda", "To"), p, |ui| {
                            channel_picker(ui, "wt_ch", &mut self.w_to_channel);
                        });
                        labeled_input(ui, tr(lang, "Ada", "Fee"), &mut self.w_fee, 100.0, "0", p);
                    }
                    WalletActionMode::ToDepends | WalletActionMode::FromDepends => {
                        labeled_slot(ui, tr(lang, "Akaunti", "Account"), p, |ui| {
                            channel_picker(ui, "wd_ch", &mut self.w_from_channel);
                        });
                    }
                    WalletActionMode::SpendDepends => {
                        labeled_slot(ui, tr(lang, "Akaunti", "Account"), p, |ui| {
                            pill(ui, DEPENDS_CHANNEL, p.amber, p.amber_soft, p.amber_border);
                        });
                    }
                    _ => {
                        labeled_slot(ui, tr(lang, "Akaunti", "Account"), p, |ui| {
                            channel_picker(ui, "w_ch", &mut self.w_from_channel);
                        });
                    }
                }
                let amt_label = if self.wallet_action_mode == WalletActionMode::BalanceSync {
                    tr(lang, "Salio Halisi", "Real Balance")
                } else {
                    tr(lang, "Kiasi", "Amount")
                };
                labeled_input(ui, amt_label, &mut self.w_amount, 140.0, "50000", p);
                labeled_input(ui, tr(lang, "Tarehe", "Date"), &mut self.w_date, 120.0, "YYYY-MM-DD", p);
                labeled_input(
                    ui,
                    tr(lang, "Maelezo", "Note"),
                    &mut self.w_note,
                    220.0,
                    tr(lang, "Sababu fupi...", "Short description..."),
                    p,
                );
            });
            ui.add_space(10.0);
            if primary_button(ui, tr(lang, "Tekeleza Muamala", "Apply Wallet Action"), p).clicked() {
                if let Some(amt) = parse_major_to_cents(&self.w_amount) {
                    let d = if self.w_date.trim().is_empty() {
                        self.today_iso.clone()
                    } else {
                        self.w_date.trim().to_string()
                    };
                    let fee = parse_major_to_cents(&self.w_fee).unwrap_or(0);
                    let res = match self.wallet_action_mode {
                        WalletActionMode::Deposit if amt > 0 => self
                            .store
                            .add_transaction(&TxnRecord {
                                id: 0,
                                is_income: true,
                                amount_cents: amt,
                                category: "Mapato mengine".into(),
                                party: self.w_from_channel.clone(),
                                channel: self.w_from_channel.clone(),
                                note: self.w_note.trim().into(),
                                date_iso: d,
                                is_household: false,
                                flow_kind: "normal".into(),
                                reference: String::new(),
                                linked_id: None,
                                source: "wallet".into(),
                            })
                            .map(|_| ()),
                        WalletActionMode::Withdraw if amt > 0 => self
                            .store
                            .add_transaction(&TxnRecord {
                                id: 0,
                                is_income: false,
                                amount_cents: amt,
                                category: "Matumizi mengine".into(),
                                party: self.w_from_channel.clone(),
                                channel: self.w_from_channel.clone(),
                                note: self.w_note.trim().into(),
                                date_iso: d,
                                is_household: false,
                                flow_kind: "normal".into(),
                                reference: String::new(),
                                linked_id: None,
                                source: "wallet".into(),
                            })
                            .map(|_| ()),
                        WalletActionMode::Household if amt > 0 => self
                            .store
                            .add_transaction(&TxnRecord {
                                id: 0,
                                is_income: false,
                                amount_cents: amt,
                                category: "Bili ya Nyumbani".into(),
                                party: "Nyumbani".into(),
                                channel: self.w_from_channel.clone(),
                                note: self.w_note.trim().into(),
                                date_iso: d,
                                is_household: true,
                                flow_kind: "normal".into(),
                                reference: String::new(),
                                linked_id: None,
                                source: "wallet".into(),
                            })
                            .map(|_| ()),
                        WalletActionMode::Transfer if amt > 0 => self.store.record_wallet_transfer(
                            &self.w_from_channel,
                            &self.w_to_channel,
                            amt,
                            fee,
                            &self.w_note,
                            &d,
                        ),
                        WalletActionMode::ToDepends if amt > 0 => self.store.record_wallet_transfer(
                            &self.w_from_channel,
                            DEPENDS_CHANNEL,
                            amt,
                            0,
                            &self.w_note,
                            &d,
                        ),
                        WalletActionMode::FromDepends if amt > 0 => self.store.record_wallet_transfer(
                            DEPENDS_CHANNEL,
                            &self.w_from_channel,
                            amt,
                            0,
                            &self.w_note,
                            &d,
                        ),
                        WalletActionMode::SpendDepends if amt > 0 => self
                            .store
                            .add_transaction(&TxnRecord {
                                id: 0,
                                is_income: false,
                                amount_cents: amt,
                                category: "Depends".into(),
                                party: "Depends".into(),
                                channel: DEPENDS_CHANNEL.into(),
                                note: self.w_note.trim().into(),
                                date_iso: d,
                                is_household: false,
                                flow_kind: "depends_spend".into(),
                                reference: "DEP".into(),
                                linked_id: None,
                                source: "wallet".into(),
                            })
                            .map(|_| ()),
                        WalletActionMode::BalanceSync => self
                            .store
                            .reconcile_channel_balance(&self.w_from_channel, amt, &self.w_note, &d)
                            .map(|_| ()),
                        _ => Ok(()),
                    };
                    match res {
                        Ok(_) => {
                            self.w_amount.clear();
                            self.w_fee.clear();
                            self.w_note.clear();
                            self.reload();
                            self.set_ok(tr(lang, "Imerekodiwa kwenye Ledger & Wallet.", "Recorded to Ledger & Wallet."));
                        }
                        Err(e) => self.set_err(e.to_string()),
                    }
                } else {
                    self.set_err(tr(lang, "Weka kiasi sahihi.", "Enter a valid amount."));
                }
            }
        });

        ui.add_space(16.0);

        // SMS Paste Parser
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(
                ui,
                tr(lang, "Soma Ujumbe wa SMS (M-Pesa / Mixx / Airtel / Benki)", "Parse SMS Balance Alert"),
                tr(lang, "Bandika ujumbe wa muamala ili kusawazisha salio papo hapo", "Paste a mobile money or bank SMS alert to sync balance"),
                p,
            );
            ui.add_space(10.0);
            ui.add(
                egui::TextEdit::multiline(&mut self.sms_raw)
                    .desired_rows(3)
                    .desired_width(ui.available_width())
                    .margin(Margin::symmetric(12.0, 10.0))
                    .hint_text(tr(
                        lang,
                        "Bandika SMS ya M-Pesa, Mixx by Yas, Airtel Money, HaloPesa, CRDB au NMB hapa...",
                        "Paste M-Pesa, Mixx, Airtel Money, HaloPesa, CRDB or NMB balance alert here...",
                    )),
            );
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                if secondary_button(ui, tr(lang, "Chambua SMS", "Parse Alert"), p).clicked() {
                    if let Some(parsed) = parse_alert("", &self.sms_raw, 0) {
                        let norm_ch = if parsed.wallet_channel.eq_ignore_ascii_case("Bank") {
                            "Benki".to_string()
                        } else {
                            parsed.wallet_channel.to_string()
                        };
                        self.sms_preview = Some((
                            norm_ch,
                            parsed.balance.cents() as i64,
                            parsed.reference,
                        ));
                    } else {
                        self.sms_preview = None;
                        self.set_err(tr(
                            lang,
                            "Hakuna salio lililotambuliwa (OTP hupuuza).",
                            "No balance detected (OTP ignored).",
                        ));
                    }
                }
                if let Some((ch, cents, ref_code)) = self.sms_preview.clone() {
                    pill(
                        ui,
                        &format!(
                            "{ch}: {} {}",
                            format_money_cents(cents, &currency, masked),
                            if ref_code.is_empty() { String::new() } else { format!("({ref_code})") }
                        ),
                        p.emerald,
                        p.emerald_soft,
                        p.emerald_border,
                    );
                    if primary_button(ui, tr(lang, "Sawazisha Salio", "Sync Balance"), p).clicked() {
                        match self.store.reconcile_channel_balance(
                            &ch,
                            cents,
                            &format!("SMS {ref_code}"),
                            &self.today_iso,
                        ) {
                            Ok(_) => {
                                self.sms_raw.clear();
                                self.sms_preview = None;
                                self.reload();
                                self.set_ok(tr(
                                    lang,
                                    "Salio limesawazishwa kwenye Ledger.",
                                    "Balance synced to Ledger.",
                                ));
                            }
                            Err(e) => self.set_err(e.to_string()),
                        }
                    }
                }
            });
        });
    }

    pub(crate) fn draw_transactions(&mut self, ui: &mut egui::Ui, snap: &FullWalletSnapshot, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;

        page_header(
            ui,
            tr(lang, "Daftari la Miamala (Ledger)", "Ledger & Transactions"),
            tr(
                lang,
                "Rekodi, hariri, tafuta na hamisha miamala yote kutoka chanzo kimoja",
                "Record, edit, filter, and export every single-source transaction",
            ),
            p,
        );

        self.draw_hero_banner(
            ui,
            tr(lang, "SALIO LA LEDGER (CHANZO KIMOJA)", "LEDGER BALANCE (SINGLE SOURCE)"),
            snap.wallet_balance.cents() as i64,
            snap.all_cash_in.cents() as i64,
            snap.all_cash_out.cents() as i64,
            snap.depends_balance.cents() as i64,
            snap.total_cash_with_depends.cents() as i64,
            p,
        );

        ui.add_space(16.0);

        // Quick Add Entry Form
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                card_header(
                    ui,
                    tr(lang, "Rekodi Muamala Mpya", "New Ledger Entry"),
                    "",
                    p,
                );
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    if secondary_button(ui, tr(lang, "Hamisha CSV", "Export CSV"), p).clicked() {
                        let csv = VaultStorage::export_transactions_csv(&self.transactions, &currency);
                        if let Some(path) = rfd::FileDialog::new()
                            .set_file_name("vaultledger_ledger.csv")
                            .save_file()
                        {
                            match fs::write(&path, csv) {
                                Ok(_) => self.set_ok(format!("CSV: {}", path.display())),
                                Err(e) => self.set_err(e.to_string()),
                            }
                        }
                    }
                });
            });
            ui.add_space(10.0);
            seg_tray_frame(p).show(ui, |ui| {
                ui.horizontal(|ui| {
                    if seg_pill(ui, self.txn_is_income, tr(lang, "Mapato (+)", "Income (+)"), p).clicked() {
                        self.txn_is_income = true;
                    }
                    if seg_pill(ui, !self.txn_is_income, tr(lang, "Matumizi (-)", "Expense (-)"), p).clicked() {
                        self.txn_is_income = false;
                    }
                });
            });
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                labeled_input(ui, tr(lang, "Kiasi", "Amount"), &mut self.txn_amount, 130.0, "25000", p);
                labeled_input(ui, tr(lang, "Mteja / Mpokeaji", "Party"), &mut self.txn_party, 170.0, tr(lang, "Mf. Juma", "e.g. Acme"), p);
                labeled_input(ui, tr(lang, "Kategoria", "Category"), &mut self.txn_category, 150.0, tr(lang, "Mauzo", "Sales"), p);
                labeled_slot(ui, tr(lang, "Njia", "Channel"), p, |ui| {
                    channel_picker(ui, "t_chan", &mut self.txn_channel);
                });
                labeled_input(ui, tr(lang, "Tarehe", "Date"), &mut self.txn_date, 120.0, "YYYY-MM-DD", p);
                if !self.txn_is_income {
                    labeled_slot(ui, tr(lang, "Aina", "Scope"), p, |ui| {
                        ui.checkbox(&mut self.txn_is_household, tr(lang, "Matumizi ya Nyumbani", "Household"));
                    });
                }
            });
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                labeled_input(
                    ui,
                    tr(lang, "Maelezo", "Note"),
                    &mut self.txn_note,
                    360.0,
                    tr(lang, "Maelezo mafupi ya muamala...", "Optional note..."),
                    p,
                );
                ui.vertical(|ui| {
                    ui.add_space(18.0);
                    if primary_button(ui, tr(lang, "Hifadhi Kwenye Ledger", "Save Entry"), p).clicked() {
                        if let Some(amt) = parse_major_to_cents(&self.txn_amount) {
                            if amt > 0 {
                                let cat = if self.txn_is_household && !self.txn_is_income {
                                    "Bili ya Nyumbani".into()
                                } else if self.txn_category.trim().is_empty() {
                                    if self.txn_is_income { "Mapato mengine" } else { "Matumizi mengine" }.into()
                                } else {
                                    self.txn_category.trim().into()
                                };
                                let rec = TxnRecord {
                                    id: 0,
                                    is_income: self.txn_is_income,
                                    amount_cents: amt,
                                    category: cat,
                                    party: if self.txn_party.trim().is_empty() {
                                        self.txn_channel.clone()
                                    } else {
                                        self.txn_party.trim().into()
                                    },
                                    channel: self.txn_channel.clone(),
                                    note: self.txn_note.trim().into(),
                                    date_iso: if self.txn_date.trim().is_empty() {
                                        self.today_iso.clone()
                                    } else {
                                        self.txn_date.trim().into()
                                    },
                                    is_household: !self.txn_is_income && self.txn_is_household,
                                    flow_kind: "normal".into(),
                                    reference: String::new(),
                                    linked_id: None,
                                    source: "manual".into(),
                                };
                                match self.store.add_transaction(&rec) {
                                    Ok(_) => {
                                        self.txn_amount.clear();
                                        self.txn_party.clear();
                                        self.txn_note.clear();
                                        self.reload();
                                        self.set_ok(tr(lang, "Muamala umeongezwa.", "Entry saved."));
                                    }
                                    Err(e) => self.set_err(e.to_string()),
                                }
                            }
                        } else {
                            self.set_err(tr(lang, "Weka kiasi sahihi.", "Enter a valid amount."));
                        }
                    }
                });
            });
        });

        if let Some(editing_id) = self.txn_editing_id {
            ui.add_space(14.0);
            egui::Frame::none()
                .fill(p.card)
                .stroke(Stroke::new(1.5_f32, p.amber))
                .rounding(Rounding::same(18.0))
                .inner_margin(Margin::same(20.0))
                .show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.horizontal(|ui| {
                        ui.label(
                            egui::RichText::new(tr(lang, "Hariri Muamala", "Edit Ledger Entry"))
                                .size(15.5)
                                .strong()
                                .color(p.amber),
                        );
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            if secondary_button(ui, tr(lang, "Ghairi", "Cancel"), p).clicked() {
                                self.txn_editing_id = None;
                            }
                        });
                    });
                    ui.add_space(10.0);
                    seg_tray_frame(p).show(ui, |ui| {
                        ui.horizontal(|ui| {
                            if seg_pill(ui, self.edit_is_income, tr(lang, "Mapato", "Income"), p).clicked() {
                                self.edit_is_income = true;
                            }
                            if seg_pill(ui, !self.edit_is_income, tr(lang, "Matumizi", "Expense"), p).clicked() {
                                self.edit_is_income = false;
                            }
                        });
                    });
                    ui.add_space(10.0);
                    ui.horizontal_wrapped(|ui| {
                        labeled_input(ui, tr(lang, "Kiasi", "Amount"), &mut self.edit_amount, 130.0, "", p);
                        labeled_input(ui, tr(lang, "Mteja / Mpokeaji", "Party"), &mut self.edit_party, 170.0, "", p);
                        labeled_input(ui, tr(lang, "Kategoria", "Category"), &mut self.edit_category, 150.0, "", p);
                        labeled_slot(ui, tr(lang, "Njia", "Channel"), p, |ui| {
                            channel_picker(ui, "edit_chan", &mut self.edit_channel);
                        });
                        labeled_input(ui, tr(lang, "Tarehe", "Date"), &mut self.edit_date, 120.0, "YYYY-MM-DD", p);
                        if !self.edit_is_income {
                            labeled_slot(ui, tr(lang, "Aina", "Scope"), p, |ui| {
                                ui.checkbox(&mut self.edit_is_household, tr(lang, "Nyumbani", "Home"));
                            });
                        }
                    });
                    ui.add_space(10.0);
                    ui.horizontal_wrapped(|ui| {
                        labeled_input(ui, tr(lang, "Maelezo", "Note"), &mut self.edit_note, 360.0, "", p);
                        ui.vertical(|ui| {
                            ui.add_space(18.0);
                            if primary_button(ui, tr(lang, "Hifadhi Mabadiliko", "Save Changes"), p).clicked() {
                                if let Some(amt) = parse_major_to_cents(&self.edit_amount) {
                                    if amt > 0 {
                                        let updated = TxnRecord {
                                            id: editing_id,
                                            is_income: self.edit_is_income,
                                            amount_cents: amt,
                                            category: if self.edit_category.trim().is_empty() {
                                                if self.edit_is_income { "Mapato mengine" } else { "Matumizi mengine" }.into()
                                            } else {
                                                self.edit_category.trim().into()
                                            },
                                            party: if self.edit_party.trim().is_empty() {
                                                self.edit_channel.clone()
                                            } else {
                                                self.edit_party.trim().into()
                                            },
                                            channel: self.edit_channel.clone(),
                                            note: self.edit_note.trim().into(),
                                            date_iso: if self.edit_date.trim().is_empty() {
                                                self.today_iso.clone()
                                            } else {
                                                self.edit_date.trim().into()
                                            },
                                            is_household: !self.edit_is_income && self.edit_is_household,
                                            flow_kind: "normal".into(),
                                            reference: String::new(),
                                            linked_id: None,
                                            source: "manual".into(),
                                        };
                                        match self.store.update_transaction(&updated) {
                                            Ok(_) => {
                                                self.txn_editing_id = None;
                                                self.reload();
                                                self.set_ok(tr(lang, "Muamala umesasishwa.", "Entry updated."));
                                            }
                                            Err(e) => self.set_err(e.to_string()),
                                        }
                                    }
                                } else {
                                    self.set_err(tr(lang, "Weka kiasi sahihi.", "Enter a valid amount."));
                                }
                            }
                        });
                    });
                });
        }

        ui.add_space(16.0);

        // Filter & Day-Grouped Ledger List
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                ui.add(
                    egui::TextEdit::singleline(&mut self.txn_search)
                        .desired_width(240.0)
                        .margin(Margin::symmetric(12.0, 8.0))
                        .hint_text(tr(lang, "Tafuta jina, kategoria, note...", "Search party, category...")),
                );
                let filters = [
                    (TxnFilterMode::All, tr(lang, "Zote", "All")),
                    (TxnFilterMode::Income, tr(lang, "Mapato", "In")),
                    (TxnFilterMode::Expense, tr(lang, "Matumizi", "Out")),
                    (TxnFilterMode::Household, tr(lang, "Nyumbani", "Home")),
                    (TxnFilterMode::Transfer, tr(lang, "Transfer", "Transfer")),
                    (TxnFilterMode::BalanceSync, tr(lang, "Sync", "Sync")),
                    (TxnFilterMode::Savings, tr(lang, "Akiba", "Savings")),
                    (TxnFilterMode::Depends, tr(lang, "Depends", "Depends")),
                    (TxnFilterMode::NetworkFee, tr(lang, "Ada", "Fees")),
                ];
                for (m, lbl) in filters {
                    if filter_chip(ui, self.txn_filter_mode == m, lbl, p).clicked() {
                        self.txn_filter_mode = m;
                    }
                }
                if let Some(cat) = self.txn_category_filter.clone() {
                    if filter_chip(ui, true, &format!("✕ {cat}"), p).clicked() {
                        self.txn_category_filter = None;
                    }
                }
            });

            ui.add_space(12.0);

            let q = self.txn_search.trim().to_lowercase();
            let past_owned = self.selected_past_month.clone();
            let past_opt = Some(past_owned.as_str());
            let mut by_day: BTreeMap<String, Vec<TxnRecord>> = BTreeMap::new();
            for t in &self.transactions {
                if !is_date_in_period(&t.date_iso, self.period, past_opt, self.today) {
                    continue;
                }
                let fk = t.parsed_flow_kind();
                let ok_mode = match self.txn_filter_mode {
                    TxnFilterMode::All => true,
                    TxnFilterMode::Income => t.is_income && fk != FlowKind::Transfer,
                    TxnFilterMode::Expense => !t.is_income && fk != FlowKind::Transfer,
                    TxnFilterMode::Household => t.is_household,
                    TxnFilterMode::Transfer => fk == FlowKind::Transfer,
                    TxnFilterMode::BalanceSync => fk == FlowKind::BalanceSync,
                    TxnFilterMode::Savings => matches!(fk, FlowKind::SavingsDeposit | FlowKind::SavingsWithdraw),
                    TxnFilterMode::Depends => fk == FlowKind::DependsSpend || is_depends_channel(&t.channel),
                    TxnFilterMode::NetworkFee => fk == FlowKind::NetworkFee,
                };
                if !ok_mode {
                    continue;
                }
                if let Some(cf) = &self.txn_category_filter {
                    if !t.category.eq_ignore_ascii_case(cf) {
                        continue;
                    }
                }
                let ok_q = q.is_empty()
                    || t.party.to_lowercase().contains(&q)
                    || t.category.to_lowercase().contains(&q)
                    || t.channel.to_lowercase().contains(&q)
                    || t.note.to_lowercase().contains(&q)
                    || t.reference.to_lowercase().contains(&q);
                if !ok_q {
                    continue;
                }
                by_day.entry(t.date_iso.clone()).or_default().push(t.clone());
            }

            if by_day.is_empty() {
                recessed_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.label(
                        egui::RichText::new(tr(
                            lang,
                            "Hakuna miamala inayolingana.",
                            "No matching entries.",
                        ))
                        .color(p.ink_muted),
                    );
                });
            }

            let mut del_id: Option<i64> = None;
            let mut edit_target: Option<TxnRecord> = None;
            for (date, items) in by_day.into_iter().rev() {
                let day_net: i64 = items
                    .iter()
                    .filter(|t| t.parsed_flow_kind() != FlowKind::Transfer)
                    .map(|t| if t.is_income { t.amount_cents } else { -t.amount_cents })
                    .sum();

                ui.add_space(12.0);
                ui.horizontal(|ui| {
                    ui.label(egui::RichText::new(&date).size(13.0).strong().color(p.ink));
                    pill(ui, &format!("{}", items.len()), p.ink_muted, p.card_low, p.border_soft);
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        let (ink, bg, bd) = if day_net >= 0 {
                            (p.emerald, p.emerald_soft, p.emerald_border)
                        } else {
                            (p.crimson, p.crimson_soft, p.crimson_border)
                        };
                        let sign = if day_net >= 0 { "+" } else { "" };
                        pill(
                            ui,
                            &format!("{sign}{}", format_money_cents(day_net, &currency, masked)),
                            ink,
                            bg,
                            bd,
                        );
                    });
                });
                ui.add_space(4.0);
                for t in &items {
                    let (want_edit, want_del) = self.draw_ledger_row(ui, t, p, true);
                    if want_edit {
                        edit_target = Some(t.clone());
                    }
                    if want_del {
                        del_id = Some(t.id);
                    }
                }
            }

            if let Some(t) = edit_target {
                self.txn_editing_id = Some(t.id);
                self.edit_is_income = t.is_income;
                self.edit_amount = if t.amount_cents % 100 == 0 {
                    format!("{}", t.amount_cents / 100)
                } else {
                    format!("{:.2}", (t.amount_cents as f64) / 100.0)
                };
                self.edit_category = t.category;
                self.edit_party = t.party;
                self.edit_channel = t.channel;
                self.edit_note = t.note;
                self.edit_date = t.date_iso;
                self.edit_is_household = t.is_household;
            } else if let Some(id) = del_id {
                let _ = self.store.delete_transaction(id);
                self.reload();
                self.set_ok(tr(lang, "Imehamishiwa Kikapuni (Trash).", "Moved to Trash."));
            }
        });
    }

    pub(crate) fn draw_ledger_row(
        &self,
        ui: &mut egui::Ui,
        t: &TxnRecord,
        p: Palette,
        show_actions: bool,
    ) -> (bool, bool) {
        let mut edited = false;
        let mut deleted = false;
        let fk = t.parsed_flow_kind();
        let (accent, soft_bg, border_col, glyph, tag_text) = match fk {
            FlowKind::Transfer => (
                p.ink_muted,
                p.neutral_soft,
                p.neutral_border,
                "⇄",
                "Transfer",
            ),
            FlowKind::BalanceSync => (
                p.amber,
                p.amber_soft,
                p.amber_border,
                "≈",
                "Sync",
            ),
            FlowKind::SavingsDeposit | FlowKind::SavingsWithdraw => (
                p.neutral_active,
                p.neutral_soft,
                p.neutral_border,
                "★",
                tr(self.lang, "Akiba", "Savings"),
            ),
            FlowKind::DependsSpend => (
                p.amber,
                p.amber_soft,
                p.amber_border,
                "◆",
                DEPENDS_CHANNEL,
            ),
            FlowKind::NetworkFee => (
                p.crimson,
                p.crimson_soft,
                p.crimson_border,
                "%",
                tr(self.lang, "Ada", "Fee"),
            ),
            FlowKind::Normal if t.is_household => (
                p.amber,
                p.amber_soft,
                p.amber_border,
                "⌂",
                tr(self.lang, "Nyumbani", "Home"),
            ),
            FlowKind::Normal if t.is_income => (
                p.emerald,
                p.emerald_soft,
                p.emerald_border,
                "↓",
                t.channel.as_str(),
            ),
            FlowKind::Normal => (
                p.crimson,
                p.crimson_soft,
                p.crimson_border,
                "↑",
                t.channel.as_str(),
            ),
        };

        ui.separator();
        ui.add_space(2.0);
        ui.horizontal(|ui| {
            let (badge_rect, _) = ui.allocate_exact_size(Vec2::splat(38.0), Sense::hover());
            ui.painter().rect(
                badge_rect,
                Rounding::same(11.0),
                soft_bg,
                Stroke::new(1.0_f32, border_col),
            );
            ui.painter().text(
                badge_rect.center(),
                egui::Align2::CENTER_CENTER,
                glyph,
                egui::FontId::proportional(16.0),
                accent,
            );
            ui.add_space(6.0);

            ui.vertical(|ui| {
                let title = if !t.party.trim().is_empty() {
                    t.party.as_str()
                } else {
                    t.category.as_str()
                };
                ui.label(egui::RichText::new(title).size(14.5).strong().color(p.ink));
                let mut meta = format!("{} · {}", t.category, t.channel);
                if !t.note.trim().is_empty() {
                    meta.push_str(&format!(" · {}", t.note.trim()));
                }
                ui.label(egui::RichText::new(meta).size(12.0).color(p.ink_muted));
            });

            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                if show_actions {
                    if compact_action_btn(ui, "✕", p.crimson, p.crimson_soft, p.crimson_border).clicked() {
                        deleted = true;
                    }
                    if compact_action_btn(ui, "✎", p.ink_muted, p.card_low, p.border).clicked() {
                        edited = true;
                    }
                }
                let sign = if fk == FlowKind::Transfer {
                    ""
                } else if t.is_income {
                    "+"
                } else {
                    "-"
                };
                ui.vertical(|ui| {
                    ui.with_layout(egui::Layout::top_down(egui::Align::Max), |ui| {
                        ui.label(
                            egui::RichText::new(format!(
                                "{sign}{}",
                                format_money_cents(t.amount_cents, &self.currency, self.hide_amounts)
                            ))
                            .size(14.5)
                            .strong()
                            .color(accent),
                        );
                        pill(ui, tag_text, accent, soft_bg, border_col);
                    });
                });
            });
        });
        ui.add_space(2.0);

        (edited, deleted)
    }
}

fn build_past_months(today: SimpleDate, count: usize) -> Vec<String> {
    let mut y = today.year;
    let mut m = today.month;
    let mut out = Vec::with_capacity(count);
    for _ in 0..count {
        if m == 1 {
            y -= 1;
            m = 12;
        } else {
            m -= 1;
        }
        out.push(format!("{y:04}-{m:02}"));
    }
    out
}
