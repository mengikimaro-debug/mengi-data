use std::collections::BTreeSet;
use std::fs;

use chrono::{Datelike, Local};
use egui::{Color32, Margin, RichText, Rounding, ScrollArea, Stroke, Vec2};
use vaultledger_core::{
    compute_invoice_breakdown, compute_month_wallet_snapshot, is_date_in_period, parse_alert,
    resolve_past_month_key, LedgerTxn, Money, PeriodFilter, SavingsEntry, SimpleDate,
};

use crate::health::evaluate_business_health;
use crate::models::{
    format_money_cents, parse_major_to_cents, tr, AppLanguage, BillRecord, DesktopThemeMode,
    InvoiceRecord, NavTab, NetworkFeeRecord, SavingsGoal, SavingsLogRecord, TxnRecord,
    PAYMENT_CHANNELS,
};
use crate::storage::VaultStorage;
use crate::theme::{apply_theme, card_frame, Palette};
use crate::ui_health::draw_business_health_card;

pub struct VaultLedgerApp {
    store: Option<VaultStorage>,
    db_error: Option<String>,
    language: AppLanguage,
    theme_mode: DesktopThemeMode,
    currency: String,
    privacy_mask: bool,
    active_tab: NavTab,
    period: PeriodFilter,
    selected_past_month: String,
    insights_expanded: bool,
    status_banner: Option<(String, bool)>,

    // Live SQLite-backed datasets
    transactions: Vec<TxnRecord>,
    bills: Vec<BillRecord>,
    invoices: Vec<InvoiceRecord>,
    savings_goals: Vec<SavingsGoal>,
    savings_logs: Vec<SavingsLogRecord>,
    network_fees: Vec<NetworkFeeRecord>,

    // Form states
    txn_is_income: bool,
    txn_amount: String,
    txn_channel_idx: usize,
    txn_category: String,
    txn_party: String,
    txn_note: String,
    txn_household: bool,
    txn_date: String,

    bill_payee: String,
    bill_category: String,
    bill_amount: String,
    bill_due_date: String,
    bill_household: bool,
    bill_channel_idx: usize,

    inv_number: String,
    inv_customer: String,
    inv_subtotal: String,
    inv_discount: String,
    inv_vat: String,
    inv_paid: String,
    inv_due_date: String,

    goal_title: String,
    goal_target: String,
    log_goal_idx: usize,
    log_is_deposit: bool,
    log_amount: String,
    log_note: String,

    fee_channel_idx: usize,
    fee_amount: String,
    fee_note: String,

    // Desktop SMS/Notification Paste Parser (uses vaultledger_core::parse_alert)
    sms_sender: String,
    sms_body: String,
    parsed_sms_preview: Option<String>,
}

impl VaultLedgerApp {
    pub fn new(cc: &eframe::CreationContext<'_>) -> Self {
        let today = today_iso();
        let (store, db_error, language, theme_mode, currency) = match VaultStorage::open_default() {
            Ok(s) => {
                let lang = s.load_language();
                let mode = s.load_theme_mode();
                let curr = s.load_currency();
                (Some(s), None, lang, mode, curr)
            }
            Err(e) => (
                None,
                Some(e.to_string()),
                AppLanguage::Sw,
                DesktopThemeMode::Dark,
                "TZS".to_string(),
            ),
        };

        let palette = Palette::for_mode(theme_mode);
        apply_theme(&cc.egui_ctx, palette);

        let mut app = Self {
            store,
            db_error,
            language,
            theme_mode,
            currency,
            privacy_mask: false,
            active_tab: NavTab::Dashboard,
            period: PeriodFilter::Month,
            selected_past_month: String::new(),
            insights_expanded: false,
            status_banner: None,

            transactions: Vec::new(),
            bills: Vec::new(),
            invoices: Vec::new(),
            savings_goals: Vec::new(),
            savings_logs: Vec::new(),
            network_fees: Vec::new(),

            txn_is_income: true,
            txn_amount: String::new(),
            txn_channel_idx: 0,
            txn_category: "Mauzo".into(),
            txn_party: String::new(),
            txn_note: String::new(),
            txn_household: false,
            txn_date: today.clone(),

            bill_payee: String::new(),
            bill_category: "Umeme".into(),
            bill_amount: String::new(),
            bill_due_date: today.clone(),
            bill_household: false,
            bill_channel_idx: 0,

            inv_number: "INV-001".into(),
            inv_customer: String::new(),
            inv_subtotal: String::new(),
            inv_discount: "0".into(),
            inv_vat: "0".into(),
            inv_paid: "0".into(),
            inv_due_date: today,

            goal_title: String::new(),
            goal_target: String::new(),
            log_goal_idx: 0,
            log_is_deposit: true,
            log_amount: String::new(),
            log_note: String::new(),

            fee_channel_idx: 0,
            fee_amount: String::new(),
            fee_note: String::new(),

            sms_sender: "M-PESA".into(),
            sms_body: String::new(),
            parsed_sms_preview: None,
        };
        app.reload_all();
        app
    }

    fn reload_all(&mut self) {
        if let Some(store) = &self.store {
            if let Ok(v) = store.list_transactions() {
                self.transactions = v;
            }
            if let Ok(v) = store.list_bills() {
                self.bills = v;
            }
            if let Ok(v) = store.list_invoices() {
                self.invoices = v;
            }
            if let Ok(v) = store.list_savings_goals() {
                self.savings_goals = v;
            }
            if let Ok(v) = store.list_savings_logs() {
                self.savings_logs = v;
            }
            if let Ok(v) = store.list_network_fees() {
                self.network_fees = v;
            }
        }
        let today = current_simple_date();
        let (y, m) = resolve_past_month_key(
            if self.selected_past_month.is_empty() {
                None
            } else {
                Some(&self.selected_past_month)
            },
            today,
        );
        self.selected_past_month = format!("{y:04}-{m:02}");
    }

    fn notify(&mut self, msg: String, is_err: bool) {
        self.status_banner = Some((msg, is_err));
    }

    fn past_months(&self, today: SimpleDate) -> Vec<String> {
        let cur = today.month_key();
        let mut set: BTreeSet<String> = BTreeSet::new();
        for t in &self.transactions {
            if let Some(d) = SimpleDate::parse_iso(&t.date_iso) {
                if d.month_key() < cur {
                    set.insert(format!("{:04}-{:02}", d.year, d.month));
                }
            }
        }
        let (py, pm) = today.previous_month_key();
        set.insert(format!("{py:04}-{pm:02}"));
        set.into_iter().rev().collect()
    }

    fn compute_wallet_snapshot(&self, today: SimpleDate) -> vaultledger_core::WalletMonthSnapshot {
        let core_txns: Vec<LedgerTxn> = self
            .transactions
            .iter()
            .map(|t| LedgerTxn {
                is_income: t.is_income,
                amount: t.money(),
                channel: t.channel.clone(),
                date_iso: t.date_iso.clone(),
            })
            .collect();
        let core_logs: Vec<SavingsEntry> = self
            .savings_logs
            .iter()
            .map(|s| SavingsEntry {
                is_deposit: s.is_deposit,
                amount: Money::from_cents(s.amount_cents as i128).non_negative(),
                date_iso: s.date_iso.clone(),
            })
            .collect();
        let past_opt = if self.selected_past_month.is_empty() {
            None
        } else {
            Some(self.selected_past_month.as_str())
        };
        compute_month_wallet_snapshot(&core_txns, &core_logs, self.period, past_opt, today)
    }

    fn draw_sidebar(&mut self, ctx: &egui::Context, p: Palette) {
        let lang = self.language;
        egui::SidePanel::left("sidebar")
            .resizable(false)
            .exact_width(220.0)
            .frame(
                egui::Frame::none()
                    .fill(p.card_low)
                    .stroke(Stroke::new(1.0, p.border))
                    .inner_margin(Margin::symmetric(14.0, 18.0)),
            )
            .show(ctx, |ui| {
                ui.label(
                    RichText::new("VaultLedger")
                        .size(20.0)
                        .strong()
                        .color(p.ink),
                );
                ui.label(
                    RichText::new(format!("Windows x64 · v{}", env!("CARGO_PKG_VERSION")))
                        .size(11.0)
                        .color(p.ink_muted),
                );
                ui.add_space(16.0);

                let items = [
                    (NavTab::Dashboard, tr(lang, "Dashibodi", "Dashboard")),
                    (NavTab::Wallet, "Wallet"),
                    (NavTab::Transactions, tr(lang, "Miamala", "Transactions")),
                    (NavTab::Bills, tr(lang, "Bili", "Bills")),
                    (NavTab::Invoices, tr(lang, "Ankara", "Invoices")),
                    (NavTab::Savings, tr(lang, "Akiba", "Savings")),
                    (NavTab::NetworkFees, tr(lang, "Ada", "Fees")),
                    (NavTab::Settings, tr(lang, "Mipangilio", "Settings")),
                ];

                for (tab, label) in items {
                    let selected = self.active_tab == tab;
                    let fill = if selected { p.card_high } else { Color32::TRANSPARENT };
                    let text_col = if selected { p.ink } else { p.ink_muted };
                    let border = if selected {
                        Stroke::new(1.0, p.border)
                    } else {
                        Stroke::NONE
                    };
                    let btn = egui::Button::new(RichText::new(label).size(14.0).strong().color(text_col))
                        .fill(fill)
                        .stroke(border)
                        .rounding(Rounding::same(12.0))
                        .min_size(Vec2::new(ui.available_width(), 38.0));
                    if ui.add(btn).clicked() {
                        self.active_tab = tab;
                    }
                    ui.add_space(4.0);
                }

                ui.with_layout(egui::Layout::bottom_up(egui::Align::LEFT), |ui| {
                    ui.horizontal(|ui| {
                        let mask_label = if self.privacy_mask {
                            tr(lang, "Onyesha", "Show")
                        } else {
                            tr(lang, "Ficha", "Mask")
                        };
                        if ui.button(mask_label).clicked() {
                            self.privacy_mask = !self.privacy_mask;
                        }
                        let theme_label = if self.theme_mode == DesktopThemeMode::Dark {
                            "Light"
                        } else {
                            "Dark"
                        };
                        if ui.button(theme_label).clicked() {
                            self.theme_mode = if self.theme_mode == DesktopThemeMode::Dark {
                                DesktopThemeMode::Light
                            } else {
                                DesktopThemeMode::Dark
                            };
                            if let Some(store) = &self.store {
                                let _ = store.set_pref("theme_mode", self.theme_mode.code());
                            }
                            apply_theme(ctx, Palette::for_mode(self.theme_mode));
                        }
                    });
                });
            });
    }

    fn draw_period_bar(&mut self, ui: &mut egui::Ui, today: SimpleDate, p: Palette) {
        let lang = self.language;
        let pills = [
            (PeriodFilter::Day, tr(lang, "Siku", "Day")),
            (PeriodFilter::Week, tr(lang, "Wiki", "Week")),
            (PeriodFilter::Month, tr(lang, "Mwezi", "Month")),
            (PeriodFilter::LastMonth, tr(lang, "Miezi Iliyopita", "Past Months")),
        ];
        ui.horizontal_wrapped(|ui| {
            for (pf, label) in pills {
                let active = self.period == pf;
                let fill = if active { p.neutral_active } else { p.card };
                let ink = if active {
                    if p.is_dark {
                        Color32::from_rgb(0x0A, 0x0A, 0x0B)
                    } else {
                        Color32::WHITE
                    }
                } else {
                    p.ink
                };
                let btn = egui::Button::new(RichText::new(label).size(12.5).strong().color(ink))
                    .fill(fill)
                    .stroke(Stroke::new(1.0, p.border))
                    .rounding(Rounding::same(16.0));
                if ui.add(btn).clicked() {
                    self.period = pf;
                }
            }
        });

        if self.period == PeriodFilter::LastMonth {
            let months = self.past_months(today);
            ui.add_space(6.0);
            ui.horizontal_wrapped(|ui| {
                for m in months {
                    let active = self.selected_past_month == m;
                    let fill = if active { p.cherry } else { p.card };
                    let ink = if active { Color32::WHITE } else { p.ink };
                    let btn = egui::Button::new(RichText::new(&m).size(12.0).strong().color(ink))
                        .fill(fill)
                        .stroke(Stroke::new(1.0, p.border))
                        .rounding(Rounding::same(14.0));
                    if ui.add(btn).clicked() {
                        self.selected_past_month = m;
                    }
                }
            });
        }
    }

    fn draw_dashboard(&mut self, ui: &mut egui::Ui, today: SimpleDate, today_str: &str, p: Palette) {
        let lang = self.language;
        let snap = self.compute_wallet_snapshot(today);
        let past_opt = if self.selected_past_month.is_empty() {
            None
        } else {
            Some(self.selected_past_month.as_str())
        };
        let health = evaluate_business_health(
            &self.transactions,
            &self.bills,
            &self.invoices,
            &self.savings_logs,
            self.period,
            past_opt,
            today,
            today_str,
            &self.currency,
        );

        ui.heading(RichText::new(tr(lang, "Dashibodi", "Dashboard")).size(24.0).strong());
        ui.add_space(6.0);
        self.draw_period_bar(ui, today, p);
        ui.add_space(12.0);

        // Hero Card (70% Smoke Grey + 30% Cherry Red Accent)
        egui::Frame::none()
            .fill(p.hero_start)
            .stroke(Stroke::new(1.0, p.hero_end))
            .rounding(Rounding::same(22.0))
            .inner_margin(Margin::same(22.0))
            .show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    ui.label(
                        RichText::new("WALLET")
                            .size(12.0)
                            .strong()
                            .color(Color32::from_rgb(0xE8, 0xE8, 0xEC)),
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        let period_tag = match self.period {
                            PeriodFilter::Day => tr(lang, "Leo", "Today").to_string(),
                            PeriodFilter::Week => tr(lang, "Wiki Hii", "This Week").to_string(),
                            PeriodFilter::Month => format!("{:04}-{:02}", today.year, today.month),
                            PeriodFilter::LastMonth => self.selected_past_month.clone(),
                        };
                        ui.label(RichText::new(period_tag).size(12.0).strong().color(p.cherry));
                    });
                });
                ui.add_space(6.0);
                let net_cents = snap.net_balance.cents() as i64;
                ui.label(
                    RichText::new(format_money_cents(net_cents, &self.currency, self.privacy_mask))
                        .size(36.0)
                        .strong()
                        .color(Color32::WHITE),
                );
                ui.add_space(12.0);
                ui.columns(2, |cols| {
                    cols[0].label(
                        RichText::new(tr(lang, "Kuingia", "Money In"))
                            .size(12.0)
                            .color(Color32::from_rgb(0xB8, 0xB8, 0xBE)),
                    );
                    cols[0].label(
                        RichText::new(format_money_cents(
                            snap.total_in.cents() as i64,
                            &self.currency,
                            self.privacy_mask,
                        ))
                        .size(20.0)
                        .strong()
                        .color(Color32::from_rgb(0x6A, 0xD8, 0xA7)),
                    );
                    cols[1].label(
                        RichText::new(tr(lang, "Kutoka", "Money Out"))
                            .size(12.0)
                            .color(Color32::from_rgb(0xB8, 0xB8, 0xBE)),
                    );
                    cols[1].label(
                        RichText::new(format_money_cents(
                            snap.total_out.cents() as i64,
                            &self.currency,
                            self.privacy_mask,
                        ))
                        .size(20.0)
                        .strong()
                        .color(Color32::from_rgb(0xF2, 0x8C, 0x98)),
                    );
                });
            });

        ui.add_space(14.0);
        draw_business_health_card(ui, &health, lang, p, &mut self.insights_expanded);
    }

    fn draw_wallet(&mut self, ui: &mut egui::Ui, today: SimpleDate, p: Palette) {
        let lang = self.language;
        let snap = self.compute_wallet_snapshot(today);
        ui.heading(RichText::new("Wallet").size(24.0).strong());
        ui.add_space(6.0);
        self.draw_period_bar(ui, today, p);
        ui.add_space(12.0);

        ui.columns(3, |cols| {
            for (idx, ch) in PAYMENT_CHANNELS.iter().enumerate() {
                let col = &mut cols[idx % 3];
                let bal = snap
                    .channel_balances
                    .get(*ch)
                    .copied()
                    .unwrap_or(Money::ZERO)
                    .cents() as i64;
                card_frame(p).show(col, |ui| {
                    ui.set_width(ui.available_width());
                    ui.label(RichText::new(*ch).size(13.0).strong().color(p.ink_muted));
                    ui.add_space(4.0);
                    ui.label(
                        RichText::new(format_money_cents(bal, &self.currency, self.privacy_mask))
                            .size(19.0)
                            .strong()
                            .color(if bal < 0 { p.crimson } else { p.ink }),
                    );
                });
                col.add_space(10.0);
            }
        });

        ui.add_space(10.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(
                RichText::new(tr(lang, "Tambua SMS (Rust Engine)", "Parse Alert SMS (Rust Core)"))
                    .size(15.0)
                    .strong(),
            );
            ui.add_space(6.0);
            ui.horizontal(|ui| {
                ui.label(tr(lang, "Mtumaji:", "Sender:"));
                ui.text_edit_singleline(&mut self.sms_sender);
            });
            ui.add_space(4.0);
            ui.add(
                egui::TextEdit::multiline(&mut self.sms_body)
                    .desired_rows(3)
                    .desired_width(f32::INFINITY)
                    .hint_text("BL94K82Q1X Imethibitishwa... Salio lako jipya ni Tsh 450,200.00"),
            );
            ui.add_space(6.0);
            if ui.button(tr(lang, "Chambua SMS", "Parse SMS")).clicked() {
                let now_ms = Local::now().timestamp_millis().max(0) as u64;
                self.parsed_sms_preview = parse_alert(&self.sms_sender, &self.sms_body, now_ms).map(|a| {
                    format!(
                        "{} · {} · Ref: {}",
                        a.display_name,
                        format_money_cents(a.balance.cents() as i64, &self.currency, false),
                        if a.reference.is_empty() { "—" } else { &a.reference }
                    )
                });
                if self.parsed_sms_preview.is_none() {
                    self.notify(tr(lang, "Haijatambuliwa au ni OTP.", "Not recognized or OTP.").into(), true);
                }
            }
            if let Some(preview) = &self.parsed_sms_preview {
                ui.add_space(4.0);
                ui.label(RichText::new(preview).strong().color(p.emerald));
            }
        });
    }

    fn draw_transactions(&mut self, ui: &mut egui::Ui, today: SimpleDate, p: Palette) {
        let lang = self.language;
        ui.heading(RichText::new(tr(lang, "Miamala", "Transactions")).size(24.0).strong());
        ui.add_space(6.0);
        self.draw_period_bar(ui, today, p);
        ui.add_space(10.0);

        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                ui.selectable_value(&mut self.txn_is_income, true, tr(lang, "Kuingia", "Income"));
                ui.selectable_value(&mut self.txn_is_income, false, tr(lang, "Kutoka", "Expense"));
                ui.checkbox(&mut self.txn_household, tr(lang, "Nyumbani", "Household"));
            });
            ui.add_space(6.0);
            ui.horizontal_wrapped(|ui| {
                ui.label(tr(lang, "Kiasi:", "Amount:"));
                ui.add(egui::TextEdit::singleline(&mut self.txn_amount).desired_width(130.0));
                egui::ComboBox::from_id_salt("txn_channel")
                    .selected_text(PAYMENT_CHANNELS[self.txn_channel_idx])
                    .show_ui(ui, |ui| {
                        for (i, ch) in PAYMENT_CHANNELS.iter().enumerate() {
                            ui.selectable_value(&mut self.txn_channel_idx, i, *ch);
                        }
                    });
                ui.label(tr(lang, "Tarehe:", "Date:"));
                ui.add(egui::TextEdit::singleline(&mut self.txn_date).desired_width(105.0));
            });
            ui.add_space(6.0);
            ui.horizontal_wrapped(|ui| {
                ui.label(tr(lang, "Kundi:", "Category:"));
                ui.add(egui::TextEdit::singleline(&mut self.txn_category).desired_width(140.0));
                ui.label(tr(lang, "Jina:", "Party:"));
                ui.add(egui::TextEdit::singleline(&mut self.txn_party).desired_width(160.0));
                ui.label(tr(lang, "Maelezo:", "Note:"));
                ui.add(egui::TextEdit::singleline(&mut self.txn_note).desired_width(180.0));
            });
            ui.add_space(8.0);
            if ui.button(tr(lang, "Hifadhi Muamala", "Save Entry")).clicked() {
                if let Some(cents) = parse_major_to_cents(&self.txn_amount) {
                    if cents > 0 {
                        let rec = TxnRecord {
                            id: 0,
                            is_income: self.txn_is_income,
                            amount_cents: cents,
                            category: self.txn_category.trim().to_string(),
                            party: self.txn_party.trim().to_string(),
                            channel: PAYMENT_CHANNELS[self.txn_channel_idx].to_string(),
                            note: self.txn_note.trim().to_string(),
                            date_iso: self.txn_date.trim().to_string(),
                            is_household: self.txn_household,
                        };
                        if let Some(res) = self.store.as_ref().map(|s| s.add_transaction(&rec)) {
                            match res {
                                Ok(_) => {
                                    self.txn_amount.clear();
                                    self.txn_party.clear();
                                    self.txn_note.clear();
                                    self.reload_all();
                                    self.notify(tr(lang, "Imehifadhiwa.", "Saved.").into(), false);
                                }
                                Err(e) => self.notify(e.to_string(), true),
                            }
                        }
                    }
                } else {
                    self.notify(tr(lang, "Weka kiasi sahihi.", "Enter valid amount.").into(), true);
                }
            }
        });

        ui.add_space(10.0);
        let past_opt = if self.selected_past_month.is_empty() {
            None
        } else {
            Some(self.selected_past_month.as_str())
        };
        let mut to_delete = None;
        let filtered: Vec<TxnRecord> = self
            .transactions
            .iter()
            .filter(|t| is_date_in_period(&t.date_iso, self.period, past_opt, today))
            .cloned()
            .collect();

        if filtered.is_empty() {
            ui.label(RichText::new(tr(lang, "Hakuna miamala.", "No transactions.")).color(p.ink_muted));
        } else {
            for t in filtered {
                card_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.horizontal(|ui| {
                        let col = if t.is_income { p.emerald } else { p.crimson };
                        let sign = if t.is_income { "+" } else { "-" };
                        ui.vertical(|ui| {
                            ui.label(
                                RichText::new(if t.party.is_empty() {
                                    &t.category
                                } else {
                                    &t.party
                                })
                                .strong(),
                            );
                            ui.label(
                                RichText::new(format!("{} · {} · {}", t.date_iso, t.channel, t.category))
                                    .size(11.5)
                                    .color(p.ink_muted),
                            );
                        });
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            if ui.button(tr(lang, "Futa", "Delete")).clicked() {
                                to_delete = Some(t.id);
                            }
                            ui.label(
                                RichText::new(format!(
                                    "{sign}{}",
                                    format_money_cents(t.amount_cents, &self.currency, self.privacy_mask)
                                ))
                                .strong()
                                .color(col),
                            );
                        });
                    });
                });
                ui.add_space(6.0);
            }
        }
        if let Some(id) = to_delete {
            if let Some(store) = &self.store {
                let _ = store.delete_transaction(id);
            }
            self.reload_all();
        }
    }

    fn draw_bills(&mut self, ui: &mut egui::Ui, today_str: &str, p: Palette) {
        let lang = self.language;
        ui.heading(RichText::new(tr(lang, "Bili", "Bills")).size(24.0).strong());
        ui.add_space(8.0);

        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                ui.label(tr(lang, "Mpokeaji:", "Payee:"));
                ui.add(egui::TextEdit::singleline(&mut self.bill_payee).desired_width(150.0));
                ui.label(tr(lang, "Kiasi:", "Amount:"));
                ui.add(egui::TextEdit::singleline(&mut self.bill_amount).desired_width(120.0));
                ui.label(tr(lang, "Mwisho:", "Due:"));
                ui.add(egui::TextEdit::singleline(&mut self.bill_due_date).desired_width(105.0));
                ui.checkbox(&mut self.bill_household, tr(lang, "Nyumbani", "Household"));
            });
            ui.add_space(6.0);
            if ui.button(tr(lang, "Ongeza Bili", "Add Bill")).clicked() {
                if let Some(cents) = parse_major_to_cents(&self.bill_amount) {
                    let b = BillRecord {
                        id: 0,
                        payee: self.bill_payee.trim().to_string(),
                        category: self.bill_category.trim().to_string(),
                        amount_cents: cents,
                        due_date: self.bill_due_date.trim().to_string(),
                        paid: false,
                        paid_date: String::new(),
                        is_household: self.bill_household,
                        channel: PAYMENT_CHANNELS[self.bill_channel_idx].to_string(),
                    };
                    if let Some(store) = &self.store {
                        let _ = store.add_bill(&b);
                    }
                    self.bill_payee.clear();
                    self.bill_amount.clear();
                    self.reload_all();
                }
            }
        });

        ui.add_space(10.0);
        let mut toggle = None;
        let mut del = None;
        for b in &self.bills {
            card_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    ui.vertical(|ui| {
                        ui.label(RichText::new(&b.payee).strong());
                        ui.label(
                            RichText::new(format!("{} · {}", b.due_date, if b.is_household { tr(lang, "Nyumbani", "Household") } else { tr(lang, "Binafsi", "Personal") }))
                                .size(11.5)
                                .color(p.ink_muted),
                        );
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.button(tr(lang, "Futa", "Delete")).clicked() {
                            del = Some(b.id);
                        }
                        if ui.button(if b.paid { tr(lang, "Imelipwa", "Paid") } else { tr(lang, "Lipa", "Mark Paid") }).clicked() {
                            toggle = Some((b.id, !b.paid));
                        }
                        ui.label(
                            RichText::new(format_money_cents(b.amount_cents, &self.currency, self.privacy_mask))
                                .strong()
                                .color(if b.paid { p.emerald } else { p.amber }),
                        );
                    });
                });
            });
            ui.add_space(6.0);
        }
        if let Some((id, paid)) = toggle {
            if let Some(store) = &self.store {
                let _ = store.toggle_bill_paid(id, paid, if paid { today_str } else { "" });
            }
            self.reload_all();
        }
        if let Some(id) = del {
            if let Some(store) = &self.store {
                let _ = store.delete_bill(id);
            }
            self.reload_all();
        }
    }

    fn draw_invoices(&mut self, ui: &mut egui::Ui, today_str: &str, p: Palette) {
        let lang = self.language;
        ui.heading(RichText::new(tr(lang, "Ankara", "Invoices")).size(24.0).strong());
        ui.add_space(8.0);

        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                ui.label("No:");
                ui.add(egui::TextEdit::singleline(&mut self.inv_number).desired_width(90.0));
                ui.label(tr(lang, "Mteja:", "Customer:"));
                ui.add(egui::TextEdit::singleline(&mut self.inv_customer).desired_width(140.0));
                ui.label(tr(lang, "Jumla Ndogo:", "Subtotal:"));
                ui.add(egui::TextEdit::singleline(&mut self.inv_subtotal).desired_width(110.0));
                ui.label("VAT %:");
                ui.add(egui::TextEdit::singleline(&mut self.inv_vat).desired_width(50.0));
                ui.label(tr(lang, "Punguzo:", "Discount:"));
                ui.add(egui::TextEdit::singleline(&mut self.inv_discount).desired_width(90.0));
            });
            ui.add_space(6.0);
            if ui.button(tr(lang, "Unda Ankara", "Create Invoice")).clicked() {
                if let Some(sub_cents) = parse_major_to_cents(&self.inv_subtotal) {
                    let disc_cents = parse_major_to_cents(&self.inv_discount).unwrap_or(0);
                    let vat = self.inv_vat.trim().parse::<f64>().unwrap_or(0.0);
                    let paid_cents = parse_major_to_cents(&self.inv_paid).unwrap_or(0);
                    let bd = compute_invoice_breakdown(
                        &[(1.0, Money::from_cents(sub_cents as i128))],
                        Money::from_cents(disc_cents as i128),
                        vat,
                        Money::from_cents(paid_cents as i128),
                    );
                    let inv = InvoiceRecord {
                        id: 0,
                        number: self.inv_number.trim().to_string(),
                        customer: self.inv_customer.trim().to_string(),
                        subtotal_cents: bd.subtotal.cents() as i64,
                        discount_cents: bd.effective_discount.cents() as i64,
                        vat_rate_pct: vat,
                        total_cents: bd.total.cents() as i64,
                        paid_cents: bd.effective_paid.cents() as i64,
                        issue_date: today_str.to_string(),
                        due_date: self.inv_due_date.trim().to_string(),
                    };
                    if let Some(store) = &self.store {
                        let _ = store.add_invoice(&inv);
                    }
                    self.inv_customer.clear();
                    self.inv_subtotal.clear();
                    self.reload_all();
                }
            }
        });

        ui.add_space(10.0);
        let mut mark_paid = None;
        let mut del = None;
        for inv in &self.invoices {
            card_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    ui.vertical(|ui| {
                        ui.label(RichText::new(format!("{} · {}", inv.number, inv.customer)).strong());
                        ui.label(
                            RichText::new(format!(
                                "{} · {}: {}",
                                inv.issue_date,
                                tr(lang, "Baki", "Due"),
                                format_money_cents(inv.balance_cents(), &self.currency, self.privacy_mask)
                            ))
                            .size(11.5)
                            .color(p.ink_muted),
                        );
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.button(tr(lang, "Futa", "Delete")).clicked() {
                            del = Some(inv.id);
                        }
                        if !inv.is_paid() && ui.button(tr(lang, "Lipa Yote", "Mark Paid")).clicked() {
                            mark_paid = Some((inv.id, inv.total_cents));
                        }
                        ui.label(
                            RichText::new(format_money_cents(inv.total_cents, &self.currency, self.privacy_mask))
                                .strong()
                                .color(if inv.is_paid() { p.emerald } else { p.ink }),
                        );
                    });
                });
            });
            ui.add_space(6.0);
        }
        if let Some((id, total)) = mark_paid {
            if let Some(store) = &self.store {
                let _ = store.mark_invoice_paid(id, total);
            }
            self.reload_all();
        }
        if let Some(id) = del {
            if let Some(store) = &self.store {
                let _ = store.delete_invoice(id);
            }
            self.reload_all();
        }
    }

    fn draw_savings(&mut self, ui: &mut egui::Ui, today_str: &str, p: Palette) {
        let lang = self.language;
        ui.heading(RichText::new(tr(lang, "Akiba", "Savings")).size(24.0).strong());
        ui.add_space(8.0);

        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                ui.label(tr(lang, "Lengo:", "Goal:"));
                ui.add(egui::TextEdit::singleline(&mut self.goal_title).desired_width(160.0));
                ui.label(tr(lang, "Kiasi:", "Target:"));
                ui.add(egui::TextEdit::singleline(&mut self.goal_target).desired_width(120.0));
                if ui.button(tr(lang, "Ongeza Lengo", "Add Goal")).clicked() {
                    if let Some(target_cents) = parse_major_to_cents(&self.goal_target) {
                        if let Some(store) = &self.store {
                            let _ = store.add_savings_goal(self.goal_title.trim(), target_cents, today_str);
                        }
                        self.goal_title.clear();
                        self.goal_target.clear();
                        self.reload_all();
                    }
                }
            });
        });

        if !self.savings_goals.is_empty() {
            ui.add_space(8.0);
            card_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal_wrapped(|ui| {
                    let safe_idx = self.log_goal_idx.min(self.savings_goals.len() - 1);
                    self.log_goal_idx = safe_idx;
                    egui::ComboBox::from_id_salt("savings_goal_sel")
                        .selected_text(&self.savings_goals[safe_idx].title)
                        .show_ui(ui, |ui| {
                            for (i, g) in self.savings_goals.iter().enumerate() {
                                ui.selectable_value(&mut self.log_goal_idx, i, &g.title);
                            }
                        });
                    ui.selectable_value(&mut self.log_is_deposit, true, tr(lang, "Weka", "Deposit"));
                    ui.selectable_value(&mut self.log_is_deposit, false, tr(lang, "Toa", "Withdraw"));
                    ui.add(egui::TextEdit::singleline(&mut self.log_amount).desired_width(110.0));
                    ui.add(egui::TextEdit::singleline(&mut self.log_note).desired_width(140.0));
                    if ui.button(tr(lang, "Rekodi", "Record")).clicked() {
                        if let Some(amt) = parse_major_to_cents(&self.log_amount) {
                            let entry = SavingsLogRecord {
                                id: 0,
                                goal_id: self.savings_goals[safe_idx].id,
                                is_deposit: self.log_is_deposit,
                                amount_cents: amt,
                                note: self.log_note.trim().to_string(),
                                date_iso: today_str.to_string(),
                            };
                            if let Some(store) = &self.store {
                                let _ = store.add_savings_log(&entry);
                            }
                            self.log_amount.clear();
                            self.log_note.clear();
                            self.reload_all();
                        }
                    }
                });
            });
        }

        ui.add_space(10.0);
        let mut del_goal = None;
        for g in &self.savings_goals {
            let saved: i64 = self
                .savings_logs
                .iter()
                .filter(|l| l.goal_id == g.id)
                .map(|l| if l.is_deposit { l.amount_cents } else { -l.amount_cents })
                .sum::<i64>()
                .max(0);
            let frac = if g.target_cents > 0 {
                (saved as f32 / g.target_cents as f32).clamp(0.0, 1.0)
            } else {
                0.0
            };
            card_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    ui.label(RichText::new(&g.title).strong());
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.button(tr(lang, "Futa", "Delete")).clicked() {
                            del_goal = Some(g.id);
                        }
                        ui.label(
                            RichText::new(format!(
                                "{} / {}",
                                format_money_cents(saved, &self.currency, self.privacy_mask),
                                format_money_cents(g.target_cents, &self.currency, self.privacy_mask)
                            ))
                            .strong()
                            .color(p.emerald),
                        );
                    });
                });
                ui.add_space(4.0);
                ui.add(egui::ProgressBar::new(frac).show_percentage());
            });
            ui.add_space(6.0);
        }
        if let Some(id) = del_goal {
            if let Some(store) = &self.store {
                let _ = store.delete_savings_goal(id);
            }
            self.reload_all();
        }
    }

    fn draw_fees(&mut self, ui: &mut egui::Ui, today_str: &str, p: Palette) {
        let lang = self.language;
        ui.heading(RichText::new(tr(lang, "Ada za Mitandao", "Network Fees")).size(24.0).strong());
        ui.add_space(8.0);

        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                egui::ComboBox::from_id_salt("fee_channel")
                    .selected_text(PAYMENT_CHANNELS[self.fee_channel_idx])
                    .show_ui(ui, |ui| {
                        for (i, ch) in PAYMENT_CHANNELS.iter().enumerate() {
                            ui.selectable_value(&mut self.fee_channel_idx, i, *ch);
                        }
                    });
                ui.label(tr(lang, "Ada:", "Fee:"));
                ui.add(egui::TextEdit::singleline(&mut self.fee_amount).desired_width(110.0));
                ui.label(tr(lang, "Maelezo:", "Note:"));
                ui.add(egui::TextEdit::singleline(&mut self.fee_note).desired_width(160.0));
                if ui.button(tr(lang, "Rekodi", "Record")).clicked() {
                    if let Some(cents) = parse_major_to_cents(&self.fee_amount) {
                        let f = NetworkFeeRecord {
                            id: 0,
                            channel: PAYMENT_CHANNELS[self.fee_channel_idx].to_string(),
                            fee_cents: cents,
                            note: self.fee_note.trim().to_string(),
                            date_iso: today_str.to_string(),
                        };
                        if let Some(store) = &self.store {
                            let _ = store.add_network_fee(&f);
                        }
                        self.fee_amount.clear();
                        self.fee_note.clear();
                        self.reload_all();
                    }
                }
            });
        });

        ui.add_space(10.0);
        let mut del = None;
        for f in &self.network_fees {
            card_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    ui.label(RichText::new(format!("{} · {}", f.channel, f.date_iso)).strong());
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.button(tr(lang, "Futa", "Delete")).clicked() {
                            del = Some(f.id);
                        }
                        ui.label(
                            RichText::new(format_money_cents(f.fee_cents, &self.currency, self.privacy_mask))
                                .strong()
                                .color(p.amber),
                        );
                    });
                });
            });
            ui.add_space(6.0);
        }
        if let Some(id) = del {
            if let Some(store) = &self.store {
                let _ = store.delete_network_fee(id);
            }
            self.reload_all();
        }
    }

    fn draw_settings(&mut self, ctx: &egui::Context, ui: &mut egui::Ui, p: Palette) {
        let lang = self.language;
        ui.heading(RichText::new(tr(lang, "Mipangilio", "Settings")).size(24.0).strong());
        ui.add_space(8.0);

        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                ui.label(tr(lang, "Lugha:", "Language:"));
                if ui.selectable_label(self.language == AppLanguage::Sw, "Kiswahili").clicked() {
                    self.language = AppLanguage::Sw;
                    if let Some(store) = &self.store {
                        let _ = store.set_pref("language", "sw");
                    }
                }
                if ui.selectable_label(self.language == AppLanguage::En, "English").clicked() {
                    self.language = AppLanguage::En;
                    if let Some(store) = &self.store {
                        let _ = store.set_pref("language", "en");
                    }
                }
            });
            ui.add_space(6.0);
            ui.horizontal(|ui| {
                ui.label(tr(lang, "Mwonekano:", "Theme:"));
                if ui.selectable_label(self.theme_mode == DesktopThemeMode::Dark, "Dark (60/30/10)").clicked() {
                    self.theme_mode = DesktopThemeMode::Dark;
                    if let Some(store) = &self.store {
                        let _ = store.set_pref("theme_mode", "dark");
                    }
                    apply_theme(ctx, Palette::for_mode(self.theme_mode));
                }
                if ui.selectable_label(self.theme_mode == DesktopThemeMode::Light, "Light").clicked() {
                    self.theme_mode = DesktopThemeMode::Light;
                    if let Some(store) = &self.store {
                        let _ = store.set_pref("theme_mode", "light");
                    }
                    apply_theme(ctx, Palette::for_mode(self.theme_mode));
                }
            });
            ui.add_space(6.0);
            ui.horizontal(|ui| {
                ui.label(tr(lang, "Sarafu:", "Currency:"));
                if ui.add(egui::TextEdit::singleline(&mut self.currency).desired_width(80.0)).changed() {
                    if let Some(store) = &self.store {
                        let _ = store.set_pref("currency", self.currency.trim());
                    }
                }
            });
        });

        ui.add_space(10.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(RichText::new(tr(lang, "Backup & Ripoti", "Backup & Export")).size(15.0).strong());
            if let Some(store) = &self.store {
                ui.label(
                    RichText::new(format!("DB: {}", store.db_path().display()))
                        .size(11.0)
                        .color(p.ink_muted),
                );
            }
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                if ui.button(tr(lang, "Hamisha CSV", "Export CSV")).clicked() {
                    let csv = VaultStorage::export_transactions_csv(&self.transactions, &self.currency);
                    if let Some(path) = rfd::FileDialog::new()
                        .set_file_name("vaultledger_transactions.csv")
                        .save_file()
                    {
                        match fs::write(path, csv) {
                            Ok(_) => self.notify(tr(lang, "CSV imehifadhiwa.", "CSV saved.").into(), false),
                            Err(e) => self.notify(e.to_string(), true),
                        }
                    }
                }
                if ui.button(tr(lang, "Hifadhi Backup (JSON)", "Save Backup (JSON)")).clicked() {
                    if let Some(res) = self.store.as_ref().map(|s| s.export_backup_json(&self.currency)) {
                        match res {
                            Ok(json) => {
                                if let Some(path) = rfd::FileDialog::new()
                                    .set_file_name("vaultledger_backup.json")
                                    .save_file()
                                {
                                    match fs::write(path, json) {
                                        Ok(_) => self.notify(tr(lang, "Backup imehifadhiwa.", "Backup saved.").into(), false),
                                        Err(e) => self.notify(e.to_string(), true),
                                    }
                                }
                            }
                            Err(e) => self.notify(e, true),
                        }
                    }
                }
                if ui.button(tr(lang, "Rejesha Backup", "Restore Backup")).clicked() {
                    if let Some(path) = rfd::FileDialog::new().add_filter("JSON", &["json"]).pick_file() {
                        match fs::read_to_string(path) {
                            Ok(json) => {
                                let res = self.store.as_mut().map(|s| {
                                    s.import_backup_json(&json).map(|_| s.load_currency())
                                });
                                if let Some(outcome) = res {
                                    match outcome {
                                        Ok(loaded_curr) => {
                                            self.currency = loaded_curr;
                                            self.reload_all();
                                            self.notify(tr(lang, "Backup imerejeshwa.", "Backup restored.").into(), false);
                                        }
                                        Err(e) => self.notify(e, true),
                                    }
                                }
                            }
                            Err(e) => self.notify(e.to_string(), true),
                        }
                    }
                }
                if ui.button("SQLite WAL Checkpoint").clicked() {
                    if let Some(res) = self.store.as_ref().map(|s| s.checkpoint_wal()) {
                        match res {
                            Ok(_) => self.notify(tr(lang, "SQLite imeboreshwa.", "SQLite optimized.").into(), false),
                            Err(e) => self.notify(e.to_string(), true),
                        }
                    }
                }
            });
        });
    }
}

impl eframe::App for VaultLedgerApp {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        let p = Palette::for_mode(self.theme_mode);
        let today = current_simple_date();
        let today_str = format!("{:04}-{:02}-{:02}", today.year, today.month, today.day);

        self.draw_sidebar(ctx, p);

        egui::CentralPanel::default()
            .frame(
                egui::Frame::none()
                    .fill(p.canvas)
                    .inner_margin(Margin::symmetric(24.0, 20.0)),
            )
            .show(ctx, |ui| {
                if let Some(err) = &self.db_error {
                    ui.label(RichText::new(format!("DB error: {err}")).color(p.crimson).strong());
                    ui.add_space(6.0);
                }
                if let Some((msg, is_err)) = &self.status_banner {
                    ui.label(
                        RichText::new(msg)
                            .strong()
                            .color(if *is_err { p.crimson } else { p.emerald }),
                    );
                    ui.add_space(6.0);
                }

                ScrollArea::vertical().show(ui, |ui| {
                    match self.active_tab {
                        NavTab::Dashboard => self.draw_dashboard(ui, today, &today_str, p),
                        NavTab::Wallet => self.draw_wallet(ui, today, p),
                        NavTab::Transactions => self.draw_transactions(ui, today, p),
                        NavTab::Bills => self.draw_bills(ui, &today_str, p),
                        NavTab::Invoices => self.draw_invoices(ui, &today_str, p),
                        NavTab::Savings => self.draw_savings(ui, &today_str, p),
                        NavTab::NetworkFees => self.draw_fees(ui, &today_str, p),
                        NavTab::Settings => self.draw_settings(ctx, ui, p),
                    }
                    ui.add_space(24.0);
                });
            });
    }
}

fn current_simple_date() -> SimpleDate {
    let now = Local::now();
    SimpleDate {
        year: now.year(),
        month: now.month(),
        day: now.day(),
    }
}

fn today_iso() -> String {
    let d = current_simple_date();
    format!("{:04}-{:02}-{:02}", d.year, d.month, d.day)
}
