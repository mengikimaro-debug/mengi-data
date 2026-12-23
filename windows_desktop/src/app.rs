use std::collections::BTreeMap;
use std::fs;
use std::sync::mpsc::Receiver;

use chrono::{Datelike, Local};
use egui::{Color32, Margin, Rounding, Sense, Stroke, Vec2};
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
use crate::motion::{draw_active_nav_bar, draw_hero_backdrop, draw_pulse_dot, MotionState};
use crate::storage::VaultStorage;
use crate::theme::{apply_theme, card_frame, Palette};
use crate::ui_health::draw_business_health_card;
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
enum WalletActionMode {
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
    sms_preview: Option<(String, i64, String)>, // (channel, cents, reference)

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

    // GitHub Releases Update Checker
    pub(crate) update_status: String,
    pub(crate) update_latest_tag: Option<String>,
    pub(crate) update_latest_url: String,
    pub(crate) update_rx: Option<Receiver<Result<(String, String), String>>>,
    motion: MotionState,
}

impl VaultLedgerApp {
    pub fn new(_cc: &eframe::CreationContext<'_>) -> Self {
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

            update_status: String::new(),
            update_latest_tag: None,
            update_latest_url: String::new(),
            update_rx: None,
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

    fn wallet_snapshot(&self) -> FullWalletSnapshot {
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

    fn draw_hero_banner(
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

        let frame_resp = egui::Frame::none()
            .fill(p.hero_start)
            .stroke(Stroke::new(1.0_f32, p.cherry))
            .rounding(Rounding::same(22.0))
            .inner_margin(Margin::same(22.0))
            .show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    let (dot_rect, _) = ui.allocate_exact_size(Vec2::splat(10.0), Sense::hover());
                    draw_pulse_dot(ui.painter(), dot_rect.center(), 3.6, now_t, p.cherry);
                    ui.label(
                        egui::RichText::new(eyebrow)
                            .size(11.5)
                            .strong()
                            .color(Color32::from_rgb(0xD8, 0xD8, 0xE0)),
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        pill(
                            ui,
                            self.period_label(),
                            Color32::WHITE,
                            Color32::from_rgb(0x3A, 0x1A, 0x26),
                            p.cherry,
                        );
                    });
                });
                ui.add_space(6.0);
                ui.label(
                    egui::RichText::new(format_money_cents(shown_bal, currency, masked))
                        .size(34.0)
                        .strong()
                        .color(Color32::WHITE),
                );
                if depends_cents.abs() > 0 {
                    ui.add_space(2.0);
                    ui.label(
                        egui::RichText::new(format!(
                            "Ledger: {}  ·  Depends: {}",
                            format_money_cents(ledger_total_cents, currency, masked),
                            format_money_cents(depends_cents, currency, masked)
                        ))
                        .size(12.0)
                        .color(Color32::from_rgb(0xE8, 0xB9, 0x68)),
                    );
                }
                ui.add_space(12.0);
                ui.horizontal_wrapped(|ui| {
                    pill(
                        ui,
                        &format!(
                            "↑ {}  {}",
                            tr(lang, "Kuingia", "In"),
                            format_money_cents(shown_in, currency, masked)
                        ),
                        Color32::from_rgb(0x7F, 0xF0, 0xBC),
                        Color32::from_rgb(0x16, 0x2F, 0x24),
                        Color32::from_rgb(0x2F, 0x66, 0x4E),
                    );
                    pill(
                        ui,
                        &format!(
                            "↓ {}  {}",
                            tr(lang, "Kutoka", "Out"),
                            format_money_cents(shown_out, currency, masked)
                        ),
                        Color32::from_rgb(0xFF, 0x9C, 0xAE),
                        Color32::from_rgb(0x38, 0x18, 0x20),
                        Color32::from_rgb(0x6D, 0x2D, 0x3D),
                    );
                });
            });
        draw_hero_backdrop(ui.painter(), frame_resp.response.rect, now_t, p.cherry);
    }

    fn period_label(&self) -> &'static str {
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

    fn draw_dashboard(&mut self, ui: &mut egui::Ui, snap: &FullWalletSnapshot, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;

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

        ui.add_space(12.0);

        // 4-Segment Proportion Bar
        let inc = (snap.all_cash_in.cents().max(0)) as f32;
        let exp = (snap.real_expense_out.cents().saturating_sub(snap.household_out.cents()).max(0)) as f32;
        let home = (snap.household_out.cents().max(0)) as f32;
        let sav = (snap.savings_deposits_out.cents().max(0)) as f32;
        let sum = (inc + exp + home + sav).max(1.0);
        if inc + exp + home + sav > 0.0 {
            card_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                let (rect, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 10.0), Sense::hover());
                let mut x = rect.left();
                for (val, col) in [
                    (inc, p.emerald),
                    (exp, p.crimson),
                    (home, p.amber),
                    (sav, p.neutral_active),
                ] {
                    let w = rect.width() * (val / sum);
                    if w > 0.5 {
                        let seg = egui::Rect::from_min_size(egui::Pos2::new(x, rect.top()), Vec2::new(w, rect.height()));
                        ui.painter().rect_filled(seg, Rounding::same(4.0), col);
                        x += w;
                    }
                }
                ui.add_space(8.0);
                ui.horizontal_wrapped(|ui| {
                    ui.label(egui::RichText::new(format!("● {} {}", tr(lang, "Mapato", "In"), format_compact_cents(inc as i64, &currency))).size(12.0).color(p.emerald));
                    ui.label(egui::RichText::new(format!("● {} {}", tr(lang, "Matumizi", "Out"), format_compact_cents(exp as i64, &currency))).size(12.0).color(p.crimson));
                    ui.label(egui::RichText::new(format!("● {} {}", tr(lang, "Nyumbani", "Home"), format_compact_cents(home as i64, &currency))).size(12.0).color(p.amber));
                    ui.label(egui::RichText::new(format!("● {} {}", tr(lang, "Akiba", "Savings"), format_compact_cents(sav as i64, &currency))).size(12.0).color(p.neutral_active));
                });
            });
            ui.add_space(12.0);
        }

        // Pending Incoming Alert Banner
        let open_pending_in: i64 = self
            .pending
            .iter()
            .filter(|x| x.is_income && !x.is_fully_paid())
            .map(|x| x.remaining_cents())
            .sum();
        if open_pending_in > 0 {
            egui::Frame::none()
                .fill(p.amber_soft)
                .stroke(Stroke::new(1.0_f32, p.amber_border))
                .rounding(Rounding::same(16.0))
                .inner_margin(Margin::symmetric(16.0, 12.0))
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
                            if ui.small_button(tr(lang, "Fungua →", "Open →")).clicked() {
                                self.active_tab = NavTab::Pending;
                            }
                        });
                    });
                });
            ui.add_space(12.0);
        }

        // Quick Actions Strip
        ui.horizontal_wrapped(|ui| {
            if ui.button(tr(lang, "+ Ongeza Muamala", "+ Add Entry")).clicked() {
                self.active_tab = NavTab::Transactions;
            }
            if ui.button(tr(lang, "Wallet & Transfer", "Wallet & Transfer")).clicked() {
                self.active_tab = NavTab::Wallet;
            }
            if ui.button(tr(lang, "Ankara Mpya", "New Invoice")).clicked() {
                self.active_tab = NavTab::Invoices;
            }
            if ui.button(tr(lang, "Bili", "Bills")).clicked() {
                self.active_tab = NavTab::Bills;
            }
            if ui.button(tr(lang, "Akiba", "Savings")).clicked() {
                self.active_tab = NavTab::Savings;
            }
            if ui.button(tr(lang, "Takwimu", "Analytics")).clicked() {
                self.active_tab = NavTab::Analytics;
            }
        });

        ui.add_space(12.0);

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
                    ui.label(
                        egui::RichText::new(tr(lang, "Miamala ya Hivi Karibuni", "Recent Ledger"))
                            .size(16.0)
                            .strong(),
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.small_button(tr(lang, "Yote →", "View all →")).clicked() {
                            self.active_tab = NavTab::Transactions;
                        }
                    });
                });
                ui.add_space(8.0);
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
                    ui.label(
                        egui::RichText::new(tr(lang, "Hakuna miamala katika kipindi hiki.", "No entries in this period."))
                            .color(p.ink_muted),
                    );
                }
                for t in recent {
                    let _ = self.draw_ledger_row(ui, t, p, false);
                }
            });
        });
    }

    fn draw_wallet(&mut self, ui: &mut egui::Ui, snap: &FullWalletSnapshot, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;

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

        ui.add_space(12.0);

        // Channel filter strip + cards
        ui.horizontal_wrapped(|ui| {
            if ui
                .selectable_label(
                    self.wallet_selected_channel.is_none(),
                    tr(lang, "Akaunti Zote", "All Accounts"),
                )
                .clicked()
            {
                self.wallet_selected_channel = None;
            }
            for &ch in PAYMENT_CHANNELS {
                let active = self.wallet_selected_channel.as_deref() == Some(ch);
                if ui.selectable_label(active, ch).clicked() {
                    self.wallet_selected_channel = Some(ch.to_string());
                }
            }
        });

        ui.add_space(8.0);
        ui.columns(3, |cols| {
            for (idx, &ch) in PAYMENT_CHANNELS.iter().enumerate() {
                let bal = snap.channel_balances.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
                let cin = snap.channel_in.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
                let cout = snap.channel_out.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
                let fee = snap.channel_fees.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
                let cnt = *snap.channel_counts.get(ch).unwrap_or(&0);
                let col_ui = &mut cols[idx % 3];
                card_frame(p).show(col_ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.horizontal(|ui| {
                        ui.label(egui::RichText::new(ch).size(14.0).strong());
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            ui.label(egui::RichText::new(format!("{cnt} tx")).size(11.0).color(p.ink_muted));
                        });
                    });
                    ui.label(
                        egui::RichText::new(format_money_cents(bal, &currency, masked))
                            .size(19.0)
                            .strong()
                            .color(if bal >= 0 { p.ink } else { p.crimson }),
                    );
                    ui.label(
                        egui::RichText::new(format!(
                            "↑ {}  ↓ {}{}",
                            format_compact_cents(cin, &currency),
                            format_compact_cents(cout, &currency),
                            if fee > 0 {
                                format!("  ·  Ada {}", format_compact_cents(fee, &currency))
                            } else {
                                String::new()
                            }
                        ))
                        .size(11.0)
                        .color(p.ink_muted),
                    );
                });
                col_ui.add_space(8.0);
            }
        });

        ui.add_space(8.0);

        // Wallet Actions Card (all actions write directly to Ledger!)
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(
                egui::RichText::new(tr(lang, "Vitendo vya Wallet (vinaingia Ledger)", "Wallet Actions (writes to Ledger)"))
                    .size(15.5)
                    .strong(),
            );
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                let modes = [
                    (WalletActionMode::Deposit, tr(lang, "Weka", "Deposit")),
                    (WalletActionMode::Withdraw, tr(lang, "Toa", "Withdraw")),
                    (WalletActionMode::Household, tr(lang, "Nyumbani", "Household")),
                    (WalletActionMode::Transfer, tr(lang, "Hamisha", "Transfer")),
                    (WalletActionMode::ToDepends, tr(lang, "→ Depends", "→ Depends")),
                    (WalletActionMode::FromDepends, tr(lang, "Depends →", "Depends →")),
                    (WalletActionMode::SpendDepends, tr(lang, "Tumia Depends", "Spend Depends")),
                    (WalletActionMode::BalanceSync, tr(lang, "Weka Salio Halisi", "Sync Real Balance")),
                ];
                for (m, lbl) in modes {
                    ui.selectable_value(&mut self.wallet_action_mode, m, lbl);
                }
            });
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                match self.wallet_action_mode {
                    WalletActionMode::Transfer => {
                        ui.label(tr(lang, "Kutoka:", "From:"));
                        channel_picker(ui, "wf_ch", &mut self.w_from_channel);
                        ui.label(tr(lang, "Kwenda:", "To:"));
                        channel_picker(ui, "wt_ch", &mut self.w_to_channel);
                        ui.add(egui::TextEdit::singleline(&mut self.w_fee).desired_width(85.0).hint_text(tr(lang, "Ada", "Fee")));
                    }
                    WalletActionMode::ToDepends | WalletActionMode::FromDepends => {
                        ui.label(tr(lang, "Akaunti:", "Account:"));
                        channel_picker(ui, "wd_ch", &mut self.w_from_channel);
                    }
                    WalletActionMode::SpendDepends => {
                        pill(ui, DEPENDS_CHANNEL, p.amber, p.amber_soft, p.amber_border);
                    }
                    _ => {
                        channel_picker(ui, "w_ch", &mut self.w_from_channel);
                    }
                }
                ui.add(
                    egui::TextEdit::singleline(&mut self.w_amount)
                        .desired_width(120.0)
                        .hint_text(if self.wallet_action_mode == WalletActionMode::BalanceSync {
                            tr(lang, "Salio halisi", "Real balance")
                        } else {
                            tr(lang, "Kiasi", "Amount")
                        }),
                );
                ui.add(egui::TextEdit::singleline(&mut self.w_date).desired_width(105.0));
                ui.add(egui::TextEdit::singleline(&mut self.w_note).desired_width(190.0).hint_text(tr(lang, "Maelezo", "Note")));

                if ui.button(tr(lang, "Tekeleza", "Apply")).clicked() {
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
        });

        ui.add_space(12.0);

        // SMS Paste Parser (replaces Android background NotificationListenerService cleanly on Windows)
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(
                egui::RichText::new(tr(lang, "Soma Ujumbe wa SMS (M-Pesa / Mixx / Airtel / Benki)", "Parse SMS Balance Alert"))
                    .size(15.0)
                    .strong(),
            );
            ui.add_space(6.0);
            ui.add(
                egui::TextEdit::multiline(&mut self.sms_raw)
                    .desired_rows(2)
                    .desired_width(ui.available_width())
                    .hint_text(tr(
                        lang,
                        "Bandika SMS ya M-Pesa, Mixx by Yas, Airtel Money, HaloPesa, CRDB au NMB hapa...",
                        "Paste M-Pesa, Mixx, Airtel Money, HaloPesa, CRDB or NMB balance alert here...",
                    )),
            );
            ui.add_space(6.0);
            ui.horizontal(|ui| {
                if ui.button(tr(lang, "Chambua SMS", "Parse Alert")).clicked() {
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
                        self.set_err(tr(lang, "Hakuna salio lililotambuliwa (OTP hupuuza).", "No balance detected (OTP ignored)."));
                    }
                }
                if let Some((ch, cents, ref_code)) = self.sms_preview.clone() {
                    ui.label(
                        egui::RichText::new(format!(
                            "{ch}: {} {}",
                            format_money_cents(cents, &currency, masked),
                            if ref_code.is_empty() { String::new() } else { format!("({ref_code})") }
                        ))
                        .size(13.0)
                        .strong()
                        .color(p.emerald),
                    );
                    if ui.button(tr(lang, "Sawazisha Salio", "Sync Balance")).clicked() {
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
                                self.set_ok(tr(lang, "Salio limesawazishwa kwenye Ledger.", "Balance synced to Ledger."));
                            }
                            Err(e) => self.set_err(e.to_string()),
                        }
                    }
                }
            });
        });
    }

    fn draw_transactions(&mut self, ui: &mut egui::Ui, snap: &FullWalletSnapshot, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;

        // Exact 1:1 Ledger Hero matching Wallet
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

        ui.add_space(12.0);

        // Quick Add Entry Form
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                ui.label(egui::RichText::new(tr(lang, "Rekodi Muamala Mpya", "New Ledger Entry")).size(15.0).strong());
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    if ui.button(tr(lang, "Hamisha CSV", "Export CSV")).clicked() {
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
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                ui.selectable_value(&mut self.txn_is_income, true, tr(lang, "Mapato", "Income"));
                ui.selectable_value(&mut self.txn_is_income, false, tr(lang, "Matumizi", "Expense"));
                ui.add(egui::TextEdit::singleline(&mut self.txn_amount).desired_width(115.0).hint_text(tr(lang, "Kiasi", "Amount")));
                ui.add(egui::TextEdit::singleline(&mut self.txn_party).desired_width(150.0).hint_text(tr(lang, "Mteja / Mpokeaji", "Party")));
                ui.add(egui::TextEdit::singleline(&mut self.txn_category).desired_width(135.0).hint_text(tr(lang, "Kategoria", "Category")));
                channel_picker(ui, "t_chan", &mut self.txn_channel);
                ui.add(egui::TextEdit::singleline(&mut self.txn_date).desired_width(105.0));
                if !self.txn_is_income {
                    ui.checkbox(&mut self.txn_is_household, tr(lang, "Nyumbani", "Home"));
                }
            });
            ui.add_space(6.0);
            ui.horizontal(|ui| {
                ui.add(
                    egui::TextEdit::singleline(&mut self.txn_note)
                        .desired_width(340.0)
                        .hint_text(tr(lang, "Maelezo ya muamala...", "Note...")),
                );
                if ui.button(tr(lang, "Hifadhi Kwenye Ledger", "Save Entry")).clicked() {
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

        if let Some(editing_id) = self.txn_editing_id {
            ui.add_space(12.0);
            card_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    ui.label(
                        egui::RichText::new(tr(lang, "Hariri Muamala", "Edit Ledger Entry"))
                            .size(15.0)
                            .strong()
                            .color(p.amber),
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.button(tr(lang, "Ghairi", "Cancel")).clicked() {
                            self.txn_editing_id = None;
                        }
                    });
                });
                ui.add_space(8.0);
                ui.horizontal_wrapped(|ui| {
                    ui.selectable_value(&mut self.edit_is_income, true, tr(lang, "Mapato", "Income"));
                    ui.selectable_value(&mut self.edit_is_income, false, tr(lang, "Matumizi", "Expense"));
                    ui.add(egui::TextEdit::singleline(&mut self.edit_amount).desired_width(115.0).hint_text(tr(lang, "Kiasi", "Amount")));
                    ui.add(egui::TextEdit::singleline(&mut self.edit_party).desired_width(150.0).hint_text(tr(lang, "Mteja / Mpokeaji", "Party")));
                    ui.add(egui::TextEdit::singleline(&mut self.edit_category).desired_width(135.0).hint_text(tr(lang, "Kategoria", "Category")));
                    channel_picker(ui, "edit_chan", &mut self.edit_channel);
                    ui.add(egui::TextEdit::singleline(&mut self.edit_date).desired_width(105.0));
                    if !self.edit_is_income {
                        ui.checkbox(&mut self.edit_is_household, tr(lang, "Nyumbani", "Home"));
                    }
                });
                ui.add_space(6.0);
                ui.horizontal(|ui| {
                    ui.add(
                        egui::TextEdit::singleline(&mut self.edit_note)
                            .desired_width(340.0)
                            .hint_text(tr(lang, "Maelezo...", "Note...")),
                    );
                    if ui.button(tr(lang, "Hifadhi Mabadiliko", "Save Changes")).clicked() {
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
        }

        ui.add_space(12.0);

        // Filter & Day-Grouped Ledger List
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                ui.add(
                    egui::TextEdit::singleline(&mut self.txn_search)
                        .desired_width(210.0)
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
                    ui.selectable_value(&mut self.txn_filter_mode, m, lbl);
                }
                if let Some(cat) = self.txn_category_filter.clone() {
                    if ui.button(format!("✕ {cat}")).clicked() {
                        self.txn_category_filter = None;
                    }
                }
            });

            ui.add_space(10.0);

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
                ui.label(
                    egui::RichText::new(tr(lang, "Hakuna miamala inayolingana.", "No matching entries."))
                        .color(p.ink_muted),
                );
            }

            let mut del_id: Option<i64> = None;
            let mut edit_target: Option<TxnRecord> = None;
            for (date, items) in by_day.into_iter().rev() {
                let day_net: i64 = items
                    .iter()
                    .filter(|t| t.parsed_flow_kind() != FlowKind::Transfer)
                    .map(|t| if t.is_income { t.amount_cents } else { -t.amount_cents })
                    .sum();

                ui.add_space(10.0);
                ui.horizontal(|ui| {
                    ui.label(
                        egui::RichText::new(&date)
                            .size(12.5)
                            .strong()
                            .color(p.ink),
                    );
                    pill(ui, &format!("{}", items.len()), p.ink_muted, p.card_low, p.border);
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

    /// Upgraded modern Ledger row matching the Android app's crisp new typography and visual hierarchy.
    /// Returns `(edit_clicked, delete_clicked)`.
    fn draw_ledger_row(&self, ui: &mut egui::Ui, t: &TxnRecord, p: Palette, show_actions: bool) -> (bool, bool) {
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
        ui.horizontal(|ui| {
            let (bar, _) = ui.allocate_exact_size(Vec2::new(3.5, 44.0), Sense::hover());
            ui.painter().rect_filled(bar, Rounding::same(2.0), accent);
            ui.add_space(6.0);

            let (badge_rect, _) = ui.allocate_exact_size(Vec2::splat(38.0), Sense::hover());
            ui.painter().rect(
                badge_rect,
                Rounding::same(12.0),
                soft_bg,
                Stroke::new(1.0_f32, border_col),
            );
            ui.painter().text(
                badge_rect.center(),
                egui::Align2::CENTER_CENTER,
                glyph,
                egui::FontId::proportional(17.0),
                accent,
            );
            ui.add_space(6.0);

            ui.vertical(|ui| {
                let title = if !t.party.trim().is_empty() {
                    t.party.as_str()
                } else {
                    t.category.as_str()
                };
                ui.label(egui::RichText::new(title).size(15.0).strong().color(p.ink));
                let mut meta = format!("{} · {}", t.category, t.channel);
                if !t.note.trim().is_empty() {
                    meta.push_str(&format!(" · {}", t.note.trim()));
                }
                ui.label(egui::RichText::new(meta).size(12.5).color(p.ink_muted));
            });

            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                if show_actions && ui.small_button("🗑").clicked() {
                    deleted = true;
                }
                if show_actions && ui.small_button("✏").clicked() {
                    edited = true;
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
                            .size(15.0)
                            .strong()
                            .color(accent),
                        );
                        pill(ui, tag_text, accent, soft_bg, border_col);
                    });
                });
            });
        });

        (edited, deleted)
    }
}

impl eframe::App for VaultLedgerApp {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        let snap = self.wallet_snapshot();
        let spending_alert = crate::theme::evaluate_spending_alert(
            snap.real_expense_out.cents() as i64,
            snap.operating_income.cents() as i64,
            snap.wallet_balance.cents() as i64,
            self.period == PeriodFilter::LastMonth,
            self.lang,
        );
        let p = Palette::for_mode_and_alert(self.theme_mode, spending_alert.severity);
        apply_theme(ctx, p);
        let (now_t, enter_p) = self.motion.tick(
            ctx,
            self.active_tab,
            self.period,
            snap.wallet_balance.cents() as i64,
            snap.all_cash_in.cents() as i64,
            snap.all_cash_out.cents() as i64,
        );
        let lang = self.lang;

        if self.app_locked {
            egui::CentralPanel::default()
                .frame(egui::Frame::none().fill(p.canvas).inner_margin(Margin::same(24.0)))
                .show(ctx, |ui| {
                    ui.vertical_centered(|ui| {
                        ui.add_space(ui.available_height() * 0.22);
                        card_frame(p).show(ui, |ui| {
                            ui.set_max_width(360.0);
                            ui.label(
                                egui::RichText::new("VaultLedger · PIN")
                                    .size(20.0)
                                    .strong()
                                    .color(p.ink),
                            );
                            ui.add_space(6.0);
                            ui.label(
                                egui::RichText::new(tr(
                                    lang,
                                    "Weka PIN yako kufungua daftari la fedha.",
                                    "Enter your PIN to unlock your ledger.",
                                ))
                                .size(12.5)
                                .color(p.ink_muted),
                            );
                            ui.add_space(12.0);
                            let resp = ui.add(
                                egui::TextEdit::singleline(&mut self.pin_unlock_input)
                                    .password(true)
                                    .desired_width(220.0)
                                    .hint_text("••••"),
                            );
                            let enter_hit = resp.lost_focus()
                                && ctx.input(|i| i.key_pressed(egui::Key::Enter));
                            ui.add_space(10.0);
                            if ui.button(tr(lang, "Fungua", "Unlock")).clicked() || enter_hit {
                                if self.store.verify_pin(&self.pin_unlock_input) {
                                    self.app_locked = false;
                                    self.pin_unlock_input.clear();
                                    self.pin_unlock_err.clear();
                                } else {
                                    self.pin_unlock_err = tr(
                                        lang,
                                        "PIN si sahihi. Jaribu tena.",
                                        "Incorrect PIN. Try again.",
                                    )
                                    .to_string();
                                }
                            }
                            if !self.pin_unlock_err.is_empty() {
                                ui.add_space(8.0);
                                ui.label(
                                    egui::RichText::new(&self.pin_unlock_err)
                                        .size(12.0)
                                        .color(p.crimson),
                                );
                            }
                        });
                    });
                });
            return;
        }

        // Left Navigation Sidebar
        egui::SidePanel::left("nav_sidebar")
            .resizable(false)
            .default_width(226.0)
            .frame(
                egui::Frame::none()
                    .fill(p.card_low)
                    .stroke(Stroke::new(1.0_f32, p.border))
                    .inner_margin(Margin::same(14.0)),
            )
            .show(ctx, |ui| {
                ui.label(egui::RichText::new("VaultLedger").size(21.0).strong().color(p.ink));
                let subtitle = if !self.profile.business_name.trim().is_empty() {
                    self.profile.business_name.clone()
                } else {
                    format!("Windows x64 · v{}", env!("CARGO_PKG_VERSION"))
                };
                ui.label(egui::RichText::new(subtitle).size(11.5).color(p.ink_muted));
                ui.add_space(12.0);

                // Live Wallet Truth Card inside Sidebar with breathing status pulse
                egui::Frame::none()
                    .fill(p.card)
                    .stroke(Stroke::new(1.0_f32, p.border))
                    .rounding(Rounding::same(14.0))
                    .inner_margin(Margin::same(12.0))
                    .show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal(|ui| {
                            let (dot_rect, _) = ui.allocate_exact_size(Vec2::splat(9.0), Sense::hover());
                            draw_pulse_dot(
                                ui.painter(),
                                dot_rect.center(),
                                3.2,
                                now_t,
                                if snap.wallet_balance.cents() >= 0 { p.emerald } else { p.crimson },
                            );
                            ui.label(
                                egui::RichText::new(tr(lang, "Salio la Wallet", "Wallet Balance"))
                                    .size(11.0)
                                    .color(p.ink_muted),
                            );
                        });
                        ui.label(
                            egui::RichText::new(format_money_cents(
                                self.motion.animated_balance_cents(),
                                &self.currency,
                                self.hide_amounts,
                            ))
                            .size(16.5)
                            .strong()
                            .color(if snap.wallet_balance.cents() >= 0 { p.emerald } else { p.crimson }),
                        );
                    });
                ui.add_space(12.0);

                let trash_label = if self.deleted_records.is_empty() {
                    tr(lang, "Kikapu (Trash)", "Trash").to_string()
                } else {
                    format!(
                        "{} ({})",
                        tr(lang, "Kikapu", "Trash"),
                        self.deleted_records.len()
                    )
                };
                let nav_items: Vec<(NavTab, String)> = vec![
                    (NavTab::Dashboard, tr(lang, "Mwanzo", "Dashboard").to_string()),
                    (NavTab::Wallet, tr(lang, "Wallet & Transfer", "Wallet & Transfer").to_string()),
                    (NavTab::Transactions, tr(lang, "Ledger (Miamala)", "Ledger").to_string()),
                    (NavTab::Pending, tr(lang, "Zinazosubiri", "Pending").to_string()),
                    (NavTab::Analytics, tr(lang, "Takwimu & Kategoria", "Analytics").to_string()),
                    (NavTab::Parties, tr(lang, "Wateja & Wadai", "Parties").to_string()),
                    (NavTab::Bills, tr(lang, "Bili", "Bills").to_string()),
                    (NavTab::Invoices, tr(lang, "Ankara", "Invoices").to_string()),
                    (NavTab::Savings, tr(lang, "Akiba", "Savings").to_string()),
                    (NavTab::NetworkFees, tr(lang, "Makato ya Mtandao", "Network Fees").to_string()),
                    (NavTab::Trash, trash_label),
                    (NavTab::Settings, tr(lang, "Mipangilio", "Settings").to_string()),
                ];

                egui::ScrollArea::vertical().show(ui, |ui| {
                    for (tab, label) in nav_items {
                        let active = self.active_tab == tab;
                        let resp = ui.add_sized(
                            [ui.available_width(), 34.0],
                            egui::SelectableLabel::new(
                                active,
                                egui::RichText::new(label).size(13.5).strong(),
                            ),
                        );
                        if active {
                            draw_active_nav_bar(ui.painter(), resp.rect, now_t, p.cherry);
                        }
                        if resp.clicked() {
                            self.active_tab = tab;
                        }
                        ui.add_space(2.0);
                    }
                });
            });

        // Top Header Bar
        egui::TopBottomPanel::top("top_bar")
            .frame(
                egui::Frame::none()
                    .fill(p.canvas)
                    .stroke(Stroke::new(1.0_f32, p.border))
                    .inner_margin(Margin::symmetric(20.0, 10.0)),
            )
            .show(ctx, |ui| {
                ui.horizontal_wrapped(|ui| {
                    let periods = [
                        (PeriodFilter::Day, tr(lang, "Leo", "Today")),
                        (PeriodFilter::Week, tr(lang, "Wiki", "Week")),
                        (PeriodFilter::Month, tr(lang, "Mwezi", "Month")),
                        (PeriodFilter::LastMonth, tr(lang, "Uliopita", "Past")),
                        (PeriodFilter::Months6, tr(lang, "Miezi 6", "6M")),
                        (PeriodFilter::Year, tr(lang, "Mwaka", "Year")),
                        (PeriodFilter::All, tr(lang, "Zote", "All")),
                    ];
                    for (pf, lbl) in periods {
                        ui.selectable_value(&mut self.period, pf, lbl);
                    }
                    if self.period == PeriodFilter::LastMonth {
                        let cur_month = self.selected_past_month.clone();
                        egui::ComboBox::from_id_salt("past_month_sel")
                            .selected_text(cur_month)
                            .show_ui(ui, |ui| {
                                for m in &self.past_months {
                                    ui.selectable_value(&mut self.selected_past_month, m.clone(), m);
                                }
                            });
                    }

                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        let theme_lbl = if self.theme_mode == DesktopThemeMode::Dark {
                            "☀"
                        } else {
                            "☾"
                        };
                        if ui.button(theme_lbl).clicked() {
                            self.theme_mode = match self.theme_mode {
                                DesktopThemeMode::Dark => DesktopThemeMode::Light,
                                DesktopThemeMode::Light => DesktopThemeMode::Dark,
                            };
                            let _ = self.store.set_pref("theme_mode", self.theme_mode.code());
                        }
                        if ui
                            .button(if self.lang == AppLanguage::Sw { "SW" } else { "EN" })
                            .clicked()
                        {
                            self.lang = match self.lang {
                                AppLanguage::Sw => AppLanguage::En,
                                AppLanguage::En => AppLanguage::Sw,
                            };
                            let _ = self.store.set_pref("language", self.lang.code());
                        }
                        if ui
                            .button(if self.hide_amounts {
                                tr(lang, "Onyesha", "Show")
                            } else {
                                tr(lang, "Ficha", "Hide")
                            })
                            .clicked()
                        {
                            self.hide_amounts = !self.hide_amounts;
                        }
                        if self.pin_enabled && ui.button(tr(lang, "Funga 🔒", "Lock 🔒")).clicked() {
                            self.app_locked = true;
                            self.pin_unlock_input.clear();
                            self.pin_unlock_err.clear();
                        }
                    });
                });
            });

        // Main Workspace
        egui::CentralPanel::default()
            .frame(egui::Frame::none().fill(p.canvas).inner_margin(Margin::same(20.0)))
            .show(ctx, |ui| {
                if spending_alert.severity != crate::theme::SpendingAlertSeverity::Normal {
                    let is_crit = spending_alert.severity == crate::theme::SpendingAlertSeverity::Critical;
                    let (ink, bg, bd) = if is_crit {
                        (p.crimson, p.crimson_soft, p.crimson_border)
                    } else {
                        (p.amber, p.amber_soft, p.amber_border)
                    };
                    egui::Frame::none()
                        .fill(bg)
                        .stroke(Stroke::new(1.0_f32, bd))
                        .rounding(Rounding::same(12.0))
                        .inner_margin(Margin::symmetric(14.0, 9.0))
                        .show(ui, |ui| {
                            ui.horizontal(|ui| {
                                let (dot_r, _) = ui.allocate_exact_size(Vec2::splat(9.0), Sense::hover());
                                draw_pulse_dot(ui.painter(), dot_r.center(), 3.2, now_t, ink);
                                ui.label(egui::RichText::new(&spending_alert.headline).size(13.0).strong().color(ink));
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    if ui.small_button(tr(lang, "Kagua Ledger →", "Review Ledger →")).clicked() {
                                        self.active_tab = NavTab::Transactions;
                                    }
                                });
                            });
                        });
                    ui.add_space(10.0);
                }

                if let Some((msg, is_err)) = self.status_msg.clone() {
                    let (ink, bg, bd) = if is_err {
                        (p.crimson, p.crimson_soft, p.crimson_border)
                    } else {
                        (p.emerald, p.emerald_soft, p.emerald_border)
                    };
                    egui::Frame::none()
                        .fill(bg)
                        .stroke(Stroke::new(1.0_f32, bd))
                        .rounding(Rounding::same(12.0))
                        .inner_margin(Margin::symmetric(12.0, 8.0))
                        .show(ui, |ui| {
                            ui.horizontal(|ui| {
                                ui.label(egui::RichText::new(&msg).size(12.5).strong().color(ink));
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    if ui.small_button("×").clicked() {
                                        self.status_msg = None;
                                    }
                                });
                            });
                        });
                    ui.add_space(10.0);
                }

                egui::ScrollArea::vertical().show(ui, |ui| {
                    // Subtle vertical settle glide on every tab & period switch
                    if enter_p < 0.999 {
                        ui.add_space((1.0 - enter_p) * 14.0);
                    }
                    match self.active_tab {
                        NavTab::Dashboard => self.draw_dashboard(ui, &snap, p),
                        NavTab::Wallet => self.draw_wallet(ui, &snap, p),
                        NavTab::Transactions => self.draw_transactions(ui, &snap, p),
                        NavTab::Pending => self.draw_pending(ui, p),
                        NavTab::Analytics => self.draw_analytics(ui, p),
                        NavTab::Parties => self.draw_parties(ui, p),
                        NavTab::Bills => self.draw_bills(ui, p),
                        NavTab::Invoices => self.draw_invoices(ui, p),
                        NavTab::Savings => self.draw_savings(ui, p),
                        NavTab::NetworkFees => self.draw_network_fees(ui, p),
                        NavTab::Trash => self.draw_trash(ui, p),
                        NavTab::Settings => self.draw_settings(ui, ctx, p),
                    }
                    ui.add_space(24.0);
                });
            });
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
