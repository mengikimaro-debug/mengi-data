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
    format_compact_cents, format_money_cents, parse_major_to_cents, tr, AccentTheme, AppLanguage,
    BillRecord, BusinessProfile, CategoryRecord, DeletedRecord, DesktopThemeMode,
    InvoiceFilterMode, InvoiceLineDraft, InvoiceRecord, NavTab, NetworkFeeRecord, PendingRecord,
    SavingsGoal, SavingsLogRecord, SettingsSection, TxnRecord, UiScaleMode, PAYMENT_CHANNELS,
};
use crate::motion::{
    animated_fraction, draw_animated_bar, draw_hero_backdrop, draw_pulse_dot, lerp_color,
    stagger_progress, MotionState,
};
use crate::pdf_statement::{build_financial_statement_pdf, build_invoice_pdf};
use crate::storage::VaultStorage;
use crate::theme::{card_frame, recessed_frame, Palette};
use crate::ui_health::draw_business_health_card;
use crate::ui_kit::{
    build_hero_gradient_shape, card_header, channel_accent, draw_cashflow_bar_chart,
    draw_dot_pill, draw_flow_icon, draw_payment_brand_badge, filter_chip, font_bold,
    font_mono_bold, font_semi, install_fonts, kpi_tile_animated, labeled_input, labeled_slot,
    page_header, primary_button, quick_action_tile, responsive_cols, responsive_grid,
    sanitize_filename_stem, secondary_button, seg_pill, seg_tray_frame, FlowIconKind,
};
use crate::updater::{open_path_or_url_natively, UpdaterState};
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

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub(crate) enum PopupModal {
    NewTxn,
    EditTxn,
    TxnFilters,
    WalletAction,
    SmsParser,
    NewPending,
    PendingFilters,
    NewBill,
    InvoiceBuilder,
    InvoiceDetail(i64),
    NewSavingsGoal,
    SavingsEntry,
    NewNetworkFee,
    NewCategory,
    SettingsSection(SettingsSection),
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
    pub(crate) sidebar_collapsed: bool,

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
    pub(crate) txn_is_income: bool,
    pub(crate) txn_amount: String,
    pub(crate) txn_category: String,
    pub(crate) txn_party: String,
    pub(crate) txn_channel: String,
    pub(crate) txn_note: String,
    pub(crate) txn_date: String,
    pub(crate) txn_is_household: bool,
    pub(crate) txn_editing_id: Option<i64>,
    pub(crate) edit_is_income: bool,
    pub(crate) edit_amount: String,
    pub(crate) edit_category: String,
    pub(crate) edit_party: String,
    pub(crate) edit_channel: String,
    pub(crate) edit_note: String,
    pub(crate) edit_date: String,
    pub(crate) edit_is_household: bool,

    // Wallet state
    pub(crate) wallet_selected_channel: Option<String>,
    pub(crate) wallet_action_mode: WalletActionMode,
    pub(crate) w_amount: String,
    pub(crate) w_fee: String,
    pub(crate) w_from_channel: String,
    pub(crate) w_to_channel: String,
    pub(crate) w_note: String,
    pub(crate) w_date: String,
    pub(crate) sms_raw: String,
    pub(crate) sms_preview: Option<(String, i64, String)>,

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
    pub(crate) i_search: String,
    pub(crate) i_filter: InvoiceFilterMode,
    pub(crate) i_editing_id: Option<i64>,
    pub(crate) i_detail_id: Option<i64>,
    pub(crate) i_items: Vec<InvoiceLineDraft>,
    pub(crate) i_item_desc: String,
    pub(crate) i_item_qty: String,
    pub(crate) i_item_price: String,
    pub(crate) i_item_is_labour: bool,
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

    // GitHub Releases Windows Auto-Updater & Preferences
    pub(crate) updater: UpdaterState,
    pub(crate) auto_update_check: bool,
    pub(crate) update_banner_dismissed: Option<String>,
    pub(crate) accent_theme: AccentTheme,
    pub(crate) compact_ui: bool,
    pub(crate) start_masked: bool,
    pub(crate) default_vat_pct: String,
    pub(crate) default_invoice_terms: String,
    pub(crate) settings_section: SettingsSection,
    pub(crate) motion: MotionState,

    // V45 Command Search, Notification Center, Popup Views & Kanban Pipeline state
    pub(crate) search_open: bool,
    pub(crate) search_query: String,
    pub(crate) notif_open: bool,
    pub(crate) pipeline_scope: u8,
    pub(crate) ui_scale_mode: UiScaleMode,
    pub(crate) open_popup: Option<PopupModal>,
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
        let auto_update_check = store
            .get_pref("auto_update_check")
            .map(|v| v != "0")
            .unwrap_or(true);
        let accent_theme = store
            .get_pref("accent_theme")
            .map(|v| AccentTheme::from_code(&v))
            .unwrap_or(AccentTheme::Cherry);
        let compact_ui = store
            .get_pref("compact_ui")
            .map(|v| v == "1")
            .unwrap_or(false);
        let start_masked = store
            .get_pref("start_masked")
            .map(|v| v == "1")
            .unwrap_or(false);
        let default_vat_pct = store
            .get_pref("default_vat_pct")
            .filter(|v| !v.trim().is_empty())
            .unwrap_or_else(|| "18".to_string());
        let default_invoice_terms = store
            .get_pref("default_invoice_terms")
            .unwrap_or_default();
        let ui_scale_mode = store
            .get_pref("ui_scale_mode")
            .map(|v| UiScaleMode::from_code(&v))
            .unwrap_or(UiScaleMode::Auto);

        let mut app = Self {
            store,
            lang,
            theme_mode,
            currency,
            profile,
            hide_amounts: start_masked,
            active_tab: NavTab::Dashboard,
            period: PeriodFilter::Month,
            past_months,
            selected_past_month,
            today,
            today_iso: today_iso.clone(),
            status_msg: None,
            insights_expanded: false,
            sidebar_collapsed: false,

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

            i_search: String::new(),
            i_filter: InvoiceFilterMode::All,
            i_editing_id: None,
            i_detail_id: None,
            i_items: Vec::new(),
            i_item_desc: String::new(),
            i_item_qty: "1".into(),
            i_item_price: String::new(),
            i_item_is_labour: false,
            i_number: String::new(),
            i_customer: String::new(),
            i_subtotal: String::new(),
            i_labour: String::new(),
            i_discount: String::new(),
            i_vat: default_vat_pct.clone(),
            i_paid: String::new(),
            i_channel: "Benki".into(),
            i_issue: today_iso.clone(),
            i_due: today_iso.clone(),
            i_notes: default_invoice_terms.clone(),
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
            auto_update_check,
            update_banner_dismissed: None,
            accent_theme,
            compact_ui,
            start_masked,
            default_vat_pct,
            default_invoice_terms,
            settings_section: SettingsSection::Business,
            motion: MotionState::new(NavTab::Dashboard, PeriodFilter::Month),

            search_open: false,
            search_query: String::new(),
            notif_open: false,
            pipeline_scope: 0,
            ui_scale_mode,
            open_popup: None,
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

        let subtle_border = Color32::from_rgba_unmultiplied(255, 255, 255, 36);
        let bg_shape_idx = ui.painter().add(egui::Shape::Noop);
        let frame_resp = egui::Frame::none()
            .fill(Color32::TRANSPARENT)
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
                            .font(font_semi(11.0))
                            .color(Color32::from_rgb(0xC6, 0xCF, 0xDF)),
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        pill(
                            ui,
                            self.period_label(),
                            Color32::WHITE,
                            Color32::from_rgba_unmultiplied(p.hero_end.r(), p.hero_end.g(), p.hero_end.b(), 155),
                            Color32::from_rgba_unmultiplied(255, 255, 255, 65),
                        );
                    });
                });

                ui.add_space(10.0);
                ui.add(
                    egui::Label::new(
                        egui::RichText::new(format_money_cents(shown_bal, currency, masked))
                            .font(font_mono_bold(32.5))
                            .color(Color32::WHITE),
                    )
                    .truncate(),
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
                    draw_dot_pill(
                        ui,
                        Color32::from_rgb(0x34, 0xD3, 0x99),
                        &format!(
                            "{}  {}",
                            tr(lang, "Kuingia", "In"),
                            format_money_cents(shown_in, currency, masked)
                        ),
                        Color32::from_rgb(0x6E, 0xE7, 0xB7),
                        Color32::from_rgba_unmultiplied(16, 42, 34, 215),
                        Color32::from_rgba_unmultiplied(52, 211, 153, 90),
                    );
                    draw_dot_pill(
                        ui,
                        Color32::from_rgb(0xFB, 0x71, 0x85),
                        &format!(
                            "{}  {}",
                            tr(lang, "Kutoka", "Out"),
                            format_money_cents(shown_out, currency, masked)
                        ),
                        Color32::from_rgb(0xFD, 0xA4, 0xAF),
                        Color32::from_rgba_unmultiplied(48, 20, 29, 215),
                        Color32::from_rgba_unmultiplied(251, 113, 133, 90),
                    );
                });
            });

        // Paint silky bilinear gradient behind frame text, plus subtle specular bloom
        let rect = frame_resp.response.rect;
        ui.painter().set(
            bg_shape_idx,
            build_hero_gradient_shape(rect, p.hero_start, p.hero_end, 20.0),
        );
        let bloom_r = (rect.height() * 0.44).min(80.0);
        let bloom_center = Pos2::new(rect.right() - bloom_r - 14.0, rect.center().y + 4.0);
        ui.painter().circle_filled(
            bloom_center,
            bloom_r,
            Color32::from_rgba_unmultiplied(p.hero_end.r(), p.hero_end.g(), p.hero_end.b(), 26),
        );
        draw_hero_backdrop(ui.painter(), rect, now_t, p.hero_end);
    }

    pub(crate) fn export_statement_pdf(&mut self, snap: &FullWalletSnapshot) {
        let lang = self.lang;
        let default_name = format!(
            "VaultLedger_Statement_{}.pdf",
            sanitize_filename_stem(&self.today_iso)
        );
        if let Some(mut path) = rfd::FileDialog::new()
            .add_filter("PDF Document", &["pdf"])
            .set_file_name(&default_name)
            .save_file()
        {
            if path.extension().and_then(|e| e.to_str()).map(|e| !e.eq_ignore_ascii_case("pdf")).unwrap_or(true) {
                path.set_extension("pdf");
            }
            if let Some(parent) = path.parent() {
                if !parent.as_os_str().is_empty() {
                    let _ = fs::create_dir_all(parent);
                }
            }
            let pdf_bytes = build_financial_statement_pdf(
                &self.profile,
                &self.currency,
                lang,
                self.period,
                self.period_label(),
                Some(self.selected_past_month.as_str()),
                self.today,
                snap,
                &self.transactions,
                &self.bills,
                &self.invoices,
                &self.pending,
                &self.savings_goals,
                &self.savings_logs,
            );
            match fs::write(&path, &pdf_bytes) {
                Ok(_) => {
                    let path_str = path.to_string_lossy().into_owned();
                    match open_path_or_url_natively(&path_str) {
                        Ok(()) => self.set_ok(format!(
                            "{}: {}",
                            tr(lang, "Taarifa ya PDF imehifadhiwa na kufunguliwa", "PDF Statement saved & opened"),
                            path.display()
                        )),
                        Err(open_err) => self.set_ok(format!(
                            "{}: {} ({})",
                            tr(lang, "Taarifa ya PDF imehifadhiwa", "PDF Statement saved"),
                            path.display(),
                            open_err
                        )),
                    }
                }
                Err(e) => self.set_err(format!(
                    "{}: {}",
                    tr(lang, "Imeshindwa kuhifadhi PDF", "Failed to save PDF"),
                    e
                )),
            }
        }
    }

    pub(crate) fn export_invoice_pdf(&mut self, inv: &InvoiceRecord) {
        let lang = self.lang;
        let safe_num = sanitize_filename_stem(&inv.number);
        let default_name = format!("Invoice_{safe_num}.pdf");
        if let Some(mut path) = rfd::FileDialog::new()
            .add_filter("PDF Document", &["pdf"])
            .set_file_name(&default_name)
            .save_file()
        {
            if path.extension().and_then(|e| e.to_str()).map(|e| !e.eq_ignore_ascii_case("pdf")).unwrap_or(true) {
                path.set_extension("pdf");
            }
            if let Some(parent) = path.parent() {
                if !parent.as_os_str().is_empty() {
                    let _ = fs::create_dir_all(parent);
                }
            }
            let pdf_bytes = build_invoice_pdf(inv, &self.profile, &self.currency, lang);
            if !pdf_bytes.starts_with(b"%PDF-") {
                self.set_err(tr(lang, "Hitilafu ya ndani kutengeneza PDF ya ankara.", "Internal error generating invoice PDF."));
                return;
            }
            match fs::write(&path, &pdf_bytes) {
                Ok(_) => {
                    let path_str = path.to_string_lossy().into_owned();
                    match open_path_or_url_natively(&path_str) {
                        Ok(()) => self.set_ok(format!(
                            "{}: {}",
                            tr(lang, "PDF ya Ankara imehifadhiwa na kufunguliwa", "Invoice PDF saved & opened"),
                            path.display()
                        )),
                        Err(open_err) => self.set_ok(format!(
                            "{}: {} ({})",
                            tr(lang, "PDF ya Ankara imehifadhiwa", "Invoice PDF saved"),
                            path.display(),
                            open_err
                        )),
                    }
                }
                Err(e) => self.set_err(format!(
                    "{}: {}",
                    tr(lang, "Imeshindwa kuhifadhi PDF ya ankara", "Failed to save invoice PDF"),
                    e
                )),
            }
        }
    }

    pub(crate) fn export_invoice_html(&mut self, inv: &InvoiceRecord) {
        let lang = self.lang;
        let safe_num = sanitize_filename_stem(&inv.number);
        let default_name = format!("Invoice_{safe_num}.html");
        if let Some(mut path) = rfd::FileDialog::new()
            .add_filter("HTML Document", &["html"])
            .set_file_name(&default_name)
            .save_file()
        {
            if path.extension().and_then(|e| e.to_str()).map(|e| !e.eq_ignore_ascii_case("html") && !e.eq_ignore_ascii_case("htm")).unwrap_or(true) {
                path.set_extension("html");
            }
            if let Some(parent) = path.parent() {
                if !parent.as_os_str().is_empty() {
                    let _ = fs::create_dir_all(parent);
                }
            }
            let html = VaultStorage::export_invoice_html(inv, &self.profile, &self.currency);
            match fs::write(&path, html) {
                Ok(_) => {
                    let path_str = path.to_string_lossy().into_owned();
                    let _ = open_path_or_url_natively(&path_str);
                    self.set_ok(format!(
                        "{}: {}",
                        tr(lang, "HTML ya Ankara imehifadhiwa", "Invoice HTML saved"),
                        path.display()
                    ));
                }
                Err(e) => self.set_err(e.to_string()),
            }
        }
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

    pub(crate) fn draw_dashboard(
        &mut self,
        ui: &mut egui::Ui,
        snap: &FullWalletSnapshot,
        enter_p: f32,
        p: Palette,
    ) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let ctx = ui.ctx().clone();
        let now_t = ctx.input(|i| i.time);
        let avail_w = ui.available_width();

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
        ui.horizontal_wrapped(|ui| {
            page_header(
                ui,
                tr(lang, "Muhtasari wa Biashara", "Executive Overview"),
                &biz_sub,
                p,
            );
            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                if primary_button(
                    ui,
                    tr(lang, "Taarifa ya Fedha (PDF)", "Statement PDF"),
                    p,
                )
                .clicked()
                {
                    self.export_statement_pdf(snap);
                }
                if secondary_button(
                    ui,
                    tr(lang, "Pipeline Board →", "Pipeline Board →"),
                    p,
                )
                .clicked()
                {
                    self.active_tab = NavTab::Pipeline;
                }
            });
        });

        let s0 = stagger_progress(enter_p, 0);
        if s0 < 0.99 {
            ui.add_space((1.0 - s0) * 6.0);
        }

        // Row 1: Bento Hero Banner (Left) + Quick Command Launchpad (Right)
        let draw_quick_launchpad = |ui: &mut egui::Ui, app: &mut VaultLedgerApp| {
            card_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    card_header(
                        ui,
                        tr(lang, "Vitendo vya Haraka", "Quick Workspace"),
                        tr(lang, "Rukia popote kwa kubofya mara moja", "One-click navigation"),
                        p,
                    );
                });
                ui.add_space(10.0);
                let q_cols = responsive_cols(ui, 155.0, 2);
                let pairs = [
                    (
                        "qa_txn",
                        "+",
                        tr(lang, "Muamala Mpya", "New Entry"),
                        tr(lang, "Fungua fomu (Popup)", "Quick popup entry"),
                        p.cherry,
                        PopupModal::NewTxn,
                    ),
                    (
                        "qa_wallet",
                        "⇄",
                        tr(lang, "Wallet & Transfer", "Wallet & Transfer"),
                        tr(lang, "Hamisha / Salio", "Transfer / Sync"),
                        p.emerald,
                        PopupModal::WalletAction,
                    ),
                    (
                        "qa_inv",
                        "▣",
                        tr(lang, "Ankara Mpya", "New Invoice"),
                        tr(lang, "VAT & Malipo", "Billing & VAT"),
                        Color32::from_rgb(0x38, 0xBD, 0xF8),
                        PopupModal::InvoiceBuilder,
                    ),
                    (
                        "qa_bills",
                        "★",
                        tr(lang, "Bili / Madai", "Bill / Pending"),
                        tr(lang, "Ongeza haraka", "Quick add popup"),
                        p.amber,
                        PopupModal::NewBill,
                    ),
                ];
                for (row_i, chunk) in pairs.chunks(q_cols).enumerate() {
                    if row_i > 0 {
                        ui.add_space(8.0);
                    }
                    ui.columns(q_cols, |cols| {
                        for (c_i, &(id_s, glyph, title, sub, acc, target)) in chunk.iter().enumerate() {
                            if quick_action_tile(&mut cols[c_i], id_s, glyph, title, sub, acc, p).clicked() {
                                app.open_popup = Some(target);
                            }
                        }
                    });
                }
            });
        };

        if avail_w >= 920.0 {
            let gap = ui.spacing().item_spacing.x;
            let left_w = ((avail_w - gap) * 0.61).max(360.0);
            let right_w = (avail_w - gap - left_w).max(260.0);
            ui.horizontal_top(|ui| {
                ui.vertical(|ui| {
                    ui.set_min_width(left_w);
                    ui.set_max_width(left_w);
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
                });
                ui.vertical(|ui| {
                    ui.set_min_width(right_w);
                    ui.set_max_width(right_w);
                    draw_quick_launchpad(ui, self);
                });
            });
        } else {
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
            draw_quick_launchpad(ui, self);
        }

        ui.add_space(16.0);

        // Row 2: Responsive 4-Card Animated Executive KPI Strip
        let net_flow = (snap.operating_income.cents() - snap.real_expense_out.cents()) as i64;
        let open_pending_in: i64 = self
            .pending
            .iter()
            .filter(|x| x.is_income && !x.is_fully_paid())
            .map(|x| x.remaining_cents())
            .sum();
        let pending_count = self
            .pending
            .iter()
            .filter(|x| x.is_income && !x.is_fully_paid())
            .count();
        let unpaid_bills: i64 = self
            .bills
            .iter()
            .filter(|b| !b.paid)
            .map(|b| b.amount_cents)
            .sum();
        let unpaid_bills_cnt = self.bills.iter().filter(|b| !b.paid).count();
        let savings_net = snap.savings_deposits_out.cents() as i64;
        let gross_vol = (snap.operating_income.cents() + snap.real_expense_out.cents()).max(1) as f32;
        let net_ratio = ((snap.operating_income.cents() as f32) / gross_vol).clamp(0.0, 1.0);
        let bills_ratio = ((unpaid_bills_cnt as f32) / (self.bills.len().max(1) as f32)).clamp(0.0, 1.0);
        let pending_ratio = ((pending_count as f32) / (self.pending.len().max(1) as f32)).clamp(0.0, 1.0);
        let sav_ratio = if snap.all_cash_in.cents() > 0 {
            ((savings_net as f32) / (snap.all_cash_in.cents() as f32) * 3.0).clamp(0.0, 1.0)
        } else {
            0.0
        };

        let kpi_items = [
            (
                "dash_net",
                tr(lang, "MTIRIRIKO HALISI", "NET FLOW"),
                format_money_cents(net_flow, &currency, masked),
                format!("{}: {}", tr(lang, "Kipindi", "Period"), self.period_label()),
                net_ratio,
                if net_flow >= 0 { p.emerald } else { p.crimson },
            ),
            (
                "dash_pend",
                tr(lang, "TUNADAI", "RECEIVABLES"),
                format_money_cents(open_pending_in, &currency, masked),
                format!("{} {}", pending_count, tr(lang, "zinazosubiri", "open items")),
                pending_ratio,
                p.amber,
            ),
            (
                "dash_bills",
                tr(lang, "BILI WAZI", "UNPAID BILLS"),
                format_money_cents(unpaid_bills, &currency, masked),
                format!("{} {}", unpaid_bills_cnt, tr(lang, "hazijalipwa", "due bills")),
                bills_ratio,
                if unpaid_bills > 0 { p.crimson } else { p.emerald },
            ),
            (
                "dash_sav",
                tr(lang, "AKIBA", "SAVINGS"),
                format_money_cents(savings_net, &currency, masked),
                format!(
                    "{} {}",
                    self.savings_goals.len(),
                    tr(lang, "malengo ya akiba", "savings goals")
                ),
                sav_ratio,
                Color32::from_rgb(0x38, 0xBD, 0xF8),
            ),
        ];

        responsive_grid(ui, &kpi_items, 210.0, 4, 12.0, |col, _idx, item| {
            kpi_tile_animated(
                col,
                item.0,
                item.1,
                &item.2,
                &item.3,
                item.4 * stagger_progress(enter_p, 1),
                true,
                item.5,
                p,
            );
        });

        ui.add_space(16.0);

        // Pending Incoming Alert Banner
        if open_pending_in > 0 {
            egui::Frame::none()
                .fill(p.amber_soft)
                .stroke(Stroke::new(1.0_f32, p.amber_border))
                .rounding(Rounding::same(14.0))
                .inner_margin(Margin::symmetric(18.0, 11.0))
                .show(ui, |ui| {
                    ui.horizontal(|ui| {
                        let (dot_r, _) = ui.allocate_exact_size(Vec2::splat(9.0), Sense::hover());
                        draw_pulse_dot(ui.painter(), dot_r.center(), 3.2, now_t, p.amber);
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

        // Row 3: Animated Cash Flow Allocation (Left) + Channel Liquidity Mix (Right)
        let inc = (snap.all_cash_in.cents().max(0)) as f32;
        let exp = (snap.real_expense_out.cents().saturating_sub(snap.household_out.cents()).max(0)) as f32;
        let home = (snap.household_out.cents().max(0)) as f32;
        let sav = (snap.savings_deposits_out.cents().max(0)) as f32;
        let sum = (inc + exp + home + sav).max(1.0);

        let draw_allocation_card = |ui: &mut egui::Ui| {
            card_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    card_header(
                        ui,
                        tr(lang, "Mgawanyo wa Fedha", "Cash Flow Allocation"),
                        tr(lang, "Mapato, Biashara, Nyumbani & Akiba", "Inflow, Business, Home & Savings"),
                        p,
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        pill(ui, self.period_label(), p.ink_muted, p.card_low, p.border_soft);
                    });
                });
                ui.add_space(12.0);
                let (rect, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 12.0), Sense::hover());
                ui.painter().rect_filled(rect, Rounding::same(6.0), p.card_low);
                let mut x = rect.left();
                for (seg_id, val, col) in [
                    ("cf_inc", inc, p.emerald),
                    ("cf_exp", exp, p.crimson),
                    ("cf_home", home, p.amber),
                    ("cf_sav", sav, Color32::from_rgb(0x38, 0xBD, 0xF8)),
                ] {
                    let target_frac = val / sum;
                    let anim_f = animated_fraction(&ctx, ui.id().with(seg_id), target_frac, enter_p);
                    let w = rect.width() * anim_f;
                    if w > 1.5 {
                        let seg = egui::Rect::from_min_size(Pos2::new(x, rect.top()), Vec2::new(w, rect.height()));
                        ui.painter().rect_filled(seg, Rounding::same(5.0), col);
                        x += w;
                    }
                }
                ui.add_space(12.0);
                ui.horizontal_wrapped(|ui| {
                    draw_dot_pill(
                        ui,
                        p.emerald,
                        &format!("{} {}", tr(lang, "Mapato", "In"), format_compact_cents(inc as i64, &currency)),
                        p.emerald,
                        p.emerald_soft,
                        p.emerald_border,
                    );
                    draw_dot_pill(
                        ui,
                        p.crimson,
                        &format!("{} {}", tr(lang, "Matumizi", "Out"), format_compact_cents(exp as i64, &currency)),
                        p.crimson,
                        p.crimson_soft,
                        p.crimson_border,
                    );
                    draw_dot_pill(
                        ui,
                        p.amber,
                        &format!("{} {}", tr(lang, "Nyumbani", "Home"), format_compact_cents(home as i64, &currency)),
                        p.amber,
                        p.amber_soft,
                        p.amber_border,
                    );
                    draw_dot_pill(
                        ui,
                        Color32::from_rgb(0x38, 0xBD, 0xF8),
                        &format!("{} {}", tr(lang, "Akiba", "Savings"), format_compact_cents(sav as i64, &currency)),
                        Color32::from_rgb(0x38, 0xBD, 0xF8),
                        p.neutral_soft,
                        p.neutral_border,
                    );
                });
            });
        };

        let mut ch_clicked: Option<String> = None;
        let mut draw_channel_mix_card = |ui: &mut egui::Ui| {
            card_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    card_header(
                        ui,
                        tr(lang, "Salio kwa Akaunti", "Channel Liquidity Mix"),
                        tr(lang, "Bofya akaunti kufungua Wallet", "Click channel to inspect Wallet"),
                        p,
                    );
                });
                ui.add_space(10.0);
                let mut rows: Vec<(&str, i64)> = PAYMENT_CHANNELS
                    .iter()
                    .map(|&ch| {
                        let bal = snap.channel_balances.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
                        (ch, bal)
                    })
                    .collect();
                rows.sort_by(|a, b| b.1.abs().cmp(&a.1.abs()));
                let max_abs = rows.iter().map(|r| r.1.abs()).max().unwrap_or(1).max(1) as f32;

                for &(ch, bal) in rows.iter().take(4) {
                    let accent = channel_accent(ch, p);
                    let frac = animated_fraction(
                        &ctx,
                        ui.id().with("ch_bar").with(ch),
                        (bal.max(0) as f32) / max_abs,
                        enter_p,
                    );
                    let row_resp = egui::Frame::none()
                        .fill(p.card_low)
                        .stroke(Stroke::new(0.8_f32, p.border_soft))
                        .rounding(Rounding::same(12.0))
                        .inner_margin(Margin::symmetric(11.0, 8.0))
                        .show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            ui.horizontal(|ui| {
                                let (badge_r, _) = ui.allocate_exact_size(Vec2::splat(26.0), Sense::hover());
                                draw_payment_brand_badge(ui.painter(), badge_r, ch, p.is_dark);
                                ui.add_space(4.0);
                                ui.add(
                                    egui::Label::new(
                                        egui::RichText::new(ch).font(font_semi(12.5)).color(p.ink),
                                    )
                                    .truncate(),
                                );
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    ui.label(
                                        egui::RichText::new(format_money_cents(bal, &currency, masked))
                                            .font(font_mono_bold(12.5))
                                            .color(if bal >= 0 { p.ink } else { p.crimson }),
                                    );
                                });
                            });
                            ui.add_space(5.0);
                            let (bar_r, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 5.0), Sense::hover());
                            draw_animated_bar(ui.painter(), bar_r, frac, p.card, accent, now_t, 3.0);
                        })
                        .response
                        .interact(Sense::click());
                    if row_resp.clicked() {
                        ch_clicked = Some(ch.to_string());
                    }
                    ui.add_space(5.0);
                }
            });
        };

        if avail_w >= 920.0 {
            ui.columns(2, |cols| {
                draw_allocation_card(&mut cols[0]);
                draw_channel_mix_card(&mut cols[1]);
            });
        } else {
            draw_allocation_card(ui);
            ui.add_space(12.0);
            draw_channel_mix_card(ui);
        }

        if let Some(ch) = ch_clicked {
            self.wallet_selected_channel = Some(ch);
            self.active_tab = NavTab::Wallet;
        }

        ui.add_space(16.0);

        // Cashflow Trend Chart (Income vs Expense across recent active dates in period)
        {
            let mut by_date: BTreeMap<String, (i64, i64)> = BTreeMap::new();
            for t in &self.transactions {
                if !is_date_in_period(
                    &t.date_iso,
                    self.period,
                    Some(self.selected_past_month.as_str()),
                    self.today,
                ) {
                    continue;
                }
                if t.parsed_flow_kind() == FlowKind::Transfer {
                    continue;
                }
                let entry = by_date.entry(t.date_iso.clone()).or_insert((0, 0));
                if t.is_income {
                    entry.0 += t.amount_cents;
                } else {
                    entry.1 += t.amount_cents;
                }
            }
            let total_dates = by_date.len();
            let skip_n = total_dates.saturating_sub(10);
            let buckets: Vec<(String, i64, i64)> = by_date
                .into_iter()
                .skip(skip_n)
                .map(|(iso, (inc, out))| {
                    let chars: Vec<char> = iso.chars().collect();
                    let short = if chars.len() >= 10 {
                        chars[5..10].iter().collect()
                    } else {
                        iso
                    };
                    (short, inc, out)
                })
                .collect();
            draw_cashflow_bar_chart(ui, &buckets, &currency, masked, lang, enter_p, p);
        }

        ui.add_space(16.0);

        // V45 Color-Coded Pipeline Stage Strip (clickable jump to full Kanban Pipeline Board)
        {
            let mut open_pending_cnt = 0usize;
            let mut open_pending_sum: i64 = 0;
            for x in &self.pending {
                if x.is_income && !x.is_fully_paid() {
                    open_pending_cnt += 1;
                    open_pending_sum += x.remaining_cents();
                }
            }
            let mut unpaid_bills_cnt = 0usize;
            let mut unpaid_bills_sum: i64 = 0;
            for b in &self.bills {
                if !b.paid {
                    unpaid_bills_cnt += 1;
                    unpaid_bills_sum += b.amount_cents;
                }
            }
            let mut open_inv_cnt = 0usize;
            let mut open_inv_sum: i64 = 0;
            let mut paid_inv_cnt = 0usize;
            let mut paid_inv_sum: i64 = 0;
            for inv in &self.invoices {
                if inv.is_paid() {
                    paid_inv_cnt += 1;
                    paid_inv_sum += inv.total_cents;
                } else {
                    open_inv_cnt += 1;
                    open_inv_sum += (inv.total_cents - inv.paid_cents).max(0);
                }
            }
            let stages = [
                (
                    tr(lang, "Madai Wazi", "Pending Claims"),
                    open_pending_cnt,
                    open_pending_sum,
                    Color32::from_rgb(0x3B, 0x82, 0xF6),
                    NavTab::Pipeline,
                ),
                (
                    tr(lang, "Bili Wazi", "Unpaid Bills"),
                    unpaid_bills_cnt,
                    unpaid_bills_sum,
                    Color32::from_rgb(0xF5, 0x9E, 0x0B),
                    NavTab::Bills,
                ),
                (
                    tr(lang, "Ankara Wazi", "Open Invoices"),
                    open_inv_cnt,
                    open_inv_sum,
                    Color32::from_rgb(0xA8, 0x55, 0xF7),
                    NavTab::Invoices,
                ),
                (
                    tr(lang, "Zilizolipwa", "Collected"),
                    paid_inv_cnt,
                    paid_inv_sum,
                    Color32::from_rgb(0x10, 0xB9, 0x81),
                    NavTab::Pipeline,
                ),
            ];
            let p_total = (open_pending_sum + unpaid_bills_sum + open_inv_sum + paid_inv_sum).max(1);
            let s_cols = responsive_cols(ui, 230.0, 4);
            card_frame(p).show(ui, |ui| {
                ui.set_width(ui.available_width());
                ui.horizontal(|ui| {
                    card_header(
                        ui,
                        tr(lang, "Mtiririko wa Biashara (Pipeline)", "Live Financial Pipeline"),
                        tr(lang, "Bofya hatua yoyote kuona kadi zote kwenye Kanban", "Click any stage to open the full Kanban board"),
                        p,
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if secondary_button(ui, tr(lang, "Fungua Kanban →", "Open Kanban →"), p).clicked() {
                            self.active_tab = NavTab::Pipeline;
                        }
                    });
                });
                ui.add_space(10.0);
                for (ri, chunk) in stages.chunks(s_cols).enumerate() {
                    if ri > 0 {
                        ui.add_space(8.0);
                    }
                    ui.columns(s_cols, |cols| {
                        for (ci, &(title, cnt, sum_c, accent, target)) in chunk.iter().enumerate() {
                            let ui_c = &mut cols[ci];
                            let w = ui_c.available_width();
                            let (rect, resp) = ui_c.allocate_exact_size(Vec2::new(w, 82.0), Sense::click());
                            let bg = if resp.hovered() { p.card_high } else { p.card_low };
                            let bd = if resp.hovered() {
                                accent
                            } else {
                                Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), 80)
                            };
                            ui_c.painter().rect(rect, Rounding::same(14.0), bg, Stroke::new(1.0_f32, bd));
                            // Top subtle stage color stripe
                            ui_c.painter().rect_filled(
                                egui::Rect::from_min_max(
                                    Pos2::new(rect.left() + 12.0, rect.top() + 10.0),
                                    Pos2::new(rect.left() + 19.0, rect.top() + 17.0),
                                ),
                                Rounding::same(3.5),
                                accent,
                            );
                            let title_clip = egui::Rect::from_min_max(
                                Pos2::new(rect.left() + 24.0, rect.top() + 2.0),
                                Pos2::new((rect.right() - 38.0).max(rect.left() + 40.0), rect.top() + 28.0),
                            );
                            ui_c.painter().with_clip_rect(title_clip).text(
                                Pos2::new(rect.left() + 25.0, rect.top() + 13.5),
                                egui::Align2::LEFT_CENTER,
                                title,
                                font_semi(11.5),
                                p.ink_muted,
                            );
                            ui_c.painter().text(
                                Pos2::new(rect.right() - 12.0, rect.top() + 13.5),
                                egui::Align2::RIGHT_CENTER,
                                format!("{cnt}"),
                                font_mono_bold(11.0),
                                accent,
                            );
                            let amt_clip = egui::Rect::from_min_max(
                                Pos2::new(rect.left() + 10.0, rect.top() + 26.0),
                                Pos2::new((rect.right() - 12.0).max(rect.left() + 40.0), rect.top() + 58.0),
                            );
                            ui_c.painter().with_clip_rect(amt_clip).text(
                                Pos2::new(rect.left() + 12.0, rect.top() + 42.0),
                                egui::Align2::LEFT_CENTER,
                                format_money_cents(sum_c, &currency, masked),
                                font_mono_bold(15.0),
                                p.ink,
                            );
                            let bar_r = egui::Rect::from_min_max(
                                Pos2::new(rect.left() + 12.0, rect.bottom() - 16.0),
                                Pos2::new(rect.right() - 12.0, rect.bottom() - 10.0),
                            );
                            let frac = ((sum_c as f32) / (p_total as f32)).clamp(0.0, 1.0);
                            ui_c.painter().rect_filled(bar_r, Rounding::same(3.0), p.card_high);
                            if frac > 0.01 {
                                let fill_r = egui::Rect::from_min_max(
                                    bar_r.min,
                                    Pos2::new(bar_r.left() + bar_r.width() * frac * enter_p.max(0.2), bar_r.bottom()),
                                );
                                ui_c.painter().rect_filled(fill_r, Rounding::same(3.0), accent);
                            }
                            if resp.clicked() {
                                self.active_tab = target;
                            }
                        }
                    });
                }
            });
        }

        ui.add_space(16.0);

        // Row 4: Business Health Radar Index (Left) + Recent Ledger Card (Right)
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

        let mut want_all_ledger = false;
        let recent_card = |ui: &mut egui::Ui, app: &VaultLedgerApp| -> bool {
            let mut jump = false;
            card_frame(p).show(ui, |ui| {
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
                            jump = true;
                        }
                    });
                });
                ui.add_space(10.0);
                // Crisp table-like header strip for visual alignment
                ui.horizontal(|ui| {
                    ui.add_space(4.0);
                    ui.label(
                        egui::RichText::new(tr(lang, "MUAMALA / TAARIFA", "ENTRY / DETAILS"))
                            .font(font_semi(10.0))
                            .color(p.ink_muted),
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        ui.add_space(4.0);
                        ui.label(
                            egui::RichText::new(tr(lang, "KIASI / HALI", "AMOUNT / TAG"))
                                .font(font_semi(10.0))
                                .color(p.ink_muted),
                        );
                    });
                });
                let (sep_r, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 1.0), Sense::hover());
                ui.painter().rect_filled(sep_r, Rounding::ZERO, p.border_soft);
                ui.add_space(5.0);

                let recent: Vec<&TxnRecord> = app
                    .transactions
                    .iter()
                    .filter(|t| {
                        is_date_in_period(
                            &t.date_iso,
                            app.period,
                            Some(app.selected_past_month.as_str()),
                            app.today,
                        )
                    })
                    .take(6)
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
                    let _ = app.draw_ledger_row(ui, t, p, false);
                }
            });
            jump
        };

        if avail_w >= 920.0 {
            ui.columns(2, |cols| {
                draw_business_health_card(
                    &mut cols[0],
                    &health,
                    lang,
                    p,
                    &mut self.insights_expanded,
                );
                want_all_ledger = recent_card(&mut cols[1], self);
            });
        } else {
            draw_business_health_card(ui, &health, lang, p, &mut self.insights_expanded);
            ui.add_space(14.0);
            want_all_ledger = recent_card(ui, self);
        }

        if want_all_ledger {
            self.active_tab = NavTab::Transactions;
        }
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

        // Responsive Interactive Account Cards (3 cols on wide, 2 on medium, 1 on narrow)
        let wallet_total_pos: f32 = PAYMENT_CHANNELS
            .iter()
            .map(|&ch| snap.channel_balances.get(ch).map(|m| m.cents().max(0)).unwrap_or(0))
            .sum::<i128>()
            .max(1) as f32;
        let ctx = ui.ctx().clone();
        let now_t = ctx.input(|i| i.time);
        let mut clicked_ch: Option<String> = None;

        responsive_grid(ui, PAYMENT_CHANNELS, 250.0, 3, 10.0, |col_ui, _idx, &ch| {
            let bal = snap.channel_balances.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
            let cin = snap.channel_in.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
            let cout = snap.channel_out.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
            let fee = snap.channel_fees.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
            let cnt = *snap.channel_counts.get(ch).unwrap_or(&0);
            let accent = channel_accent(ch, p);
            let selected = self.wallet_selected_channel.as_deref() == Some(ch);

            let card_id = col_ui.id().with("w_card").with(ch);
            let was_hv = ctx.data(|d| d.get_temp::<bool>(card_id)).unwrap_or(false);
            let hv_t = ctx.animate_bool_with_time(card_id.with("hv"), was_hv, 0.18);
            let share_t = ctx.animate_value_with_time(
                card_id.with("sh"),
                ((bal.max(0) as f32) / wallet_total_pos).clamp(0.0, 1.0),
                0.55,
            );

            let fill_col = if selected {
                p.card_high
            } else {
                lerp_color(p.card, p.card_high, hv_t * 0.55)
            };
            let stroke_col = if selected {
                accent
            } else {
                lerp_color(p.border, accent, hv_t * 0.50)
            };

            let card_resp = egui::Frame::none()
                .fill(fill_col)
                .stroke(Stroke::new(if selected { 1.6_f32 } else { 1.0_f32 }, stroke_col))
                .rounding(Rounding::same(16.0))
                .inner_margin(Margin::symmetric(16.0, 14.0))
                .show(col_ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.horizontal(|ui| {
                        let (badge_r, _) = ui.allocate_exact_size(Vec2::splat(30.0), Sense::hover());
                        draw_payment_brand_badge(ui.painter(), badge_r, ch, p.is_dark);
                        ui.add_space(4.0);
                        ui.label(egui::RichText::new(ch).size(14.5).strong().color(p.ink));
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            pill(ui, &format!("{cnt} tx"), p.ink_muted, p.card_low, p.border_soft);
                        });
                    });
                    ui.add_space(6.0);
                    ui.label(
                        egui::RichText::new(format_money_cents(bal, &currency, masked))
                            .size(19.5)
                            .strong()
                            .color(if bal >= 0 { p.ink } else { p.crimson }),
                    );
                    ui.add_space(6.0);
                    let (bar_r, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 4.5), Sense::hover());
                    draw_animated_bar(ui.painter(), bar_r, share_t, p.card_low, accent, now_t, 3.0);
                    ui.add_space(5.0);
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
                })
                .response
                .interact(Sense::click());
            ctx.data_mut(|d| d.insert_temp(card_id, card_resp.hovered()));
            if card_resp.clicked() {
                clicked_ch = Some(ch.to_string());
            }
        });
        if let Some(ch) = clicked_ch {
            let already = self.wallet_selected_channel.as_deref() == Some(ch.as_str());
            self.wallet_selected_channel = if already { None } else { Some(ch.clone()) };
            self.w_from_channel = ch;
        }

        ui.add_space(10.0);

        // Compact Popup Action Bar — keeps Wallet view uncluttered; each option opens in its own Popup View
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                if primary_button(ui, tr(lang, "+ Rekodi / Hamisha", "+ Wallet Action"), p).clicked() {
                    self.open_popup = Some(PopupModal::WalletAction);
                }
                if secondary_button(ui, tr(lang, "Soma SMS", "Parse SMS"), p).clicked() {
                    self.open_popup = Some(PopupModal::SmsParser);
                }
                if secondary_button(ui, tr(lang, "+ Ada ya Mtandao", "+ Network Fee"), p).clicked() {
                    self.open_popup = Some(PopupModal::NewNetworkFee);
                }
                if let Some(ch) = self.wallet_selected_channel.clone() {
                    ui.add_space(6.0);
                    pill(ui, &ch, p.cherry, p.cherry_soft, p.border_soft);
                    if secondary_button(ui, tr(lang, "Weka", "Deposit"), p).clicked() {
                        self.w_from_channel = ch.clone();
                        self.wallet_action_mode = WalletActionMode::Deposit;
                        self.open_popup = Some(PopupModal::WalletAction);
                    }
                    if secondary_button(ui, tr(lang, "Toa", "Withdraw"), p).clicked() {
                        self.w_from_channel = ch.clone();
                        self.wallet_action_mode = WalletActionMode::Withdraw;
                        self.open_popup = Some(PopupModal::WalletAction);
                    }
                    if secondary_button(ui, tr(lang, "Salio Halisi", "Sync"), p).clicked() {
                        self.w_from_channel = ch;
                        self.wallet_action_mode = WalletActionMode::BalanceSync;
                        self.open_popup = Some(PopupModal::WalletAction);
                    }
                }
            });
        });
    }

    pub(crate) fn draw_wallet_action_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        let mut done = false;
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
            labeled_input(ui, amt_label, &mut self.w_amount, 145.0, "50000", p);
            labeled_input(ui, tr(lang, "Tarehe", "Date"), &mut self.w_date, 125.0, "YYYY-MM-DD", p);
            labeled_input(
                ui,
                tr(lang, "Maelezo", "Note"),
                &mut self.w_note,
                260.0,
                tr(lang, "Sababu fupi...", "Short description..."),
                p,
            );
        });
        ui.add_space(12.0);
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
                        done = true;
                    }
                    Err(e) => self.set_err(e.to_string()),
                }
            } else {
                self.set_err(tr(lang, "Weka kiasi sahihi.", "Enter a valid amount."));
            }
        }
        done
    }

    pub(crate) fn draw_sms_parser_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let mut done = false;
        ui.add(
            egui::TextEdit::multiline(&mut self.sms_raw)
                .desired_rows(4)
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
                            done = true;
                        }
                        Err(e) => self.set_err(e.to_string()),
                    }
                }
            }
        });
        done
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

        // Compact Toolbar — all creation, editing & filter options open in focused Popup Views
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                if primary_button(ui, tr(lang, "+ Muamala Mpya", "+ New Entry"), p).clicked() {
                    self.open_popup = Some(PopupModal::NewTxn);
                }
                let filter_active = self.txn_filter_mode != TxnFilterMode::All
                    || !self.txn_search.trim().is_empty()
                    || self.txn_category_filter.is_some();
                let filter_lbl = if filter_active {
                    tr(lang, "Vichujio (Aktifu)", "Filters (Active)")
                } else {
                    tr(lang, "Vichujio & Tafuta", "Filters & Search")
                };
                if secondary_button(ui, filter_lbl, p).clicked() {
                    self.open_popup = Some(PopupModal::TxnFilters);
                }
                if filter_active && secondary_button(ui, tr(lang, "Futa Vichujio", "Reset"), p).clicked() {
                    self.txn_search.clear();
                    self.txn_filter_mode = TxnFilterMode::All;
                    self.txn_category_filter = None;
                }
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    if secondary_button(ui, tr(lang, "Taarifa PDF", "Statement PDF"), p).clicked() {
                        self.export_statement_pdf(snap);
                    }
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

            if let Some(cat) = self.txn_category_filter.clone() {
                ui.add_space(6.0);
                if filter_chip(ui, true, &format!("× {cat}"), p).clicked() {
                    self.txn_category_filter = None;
                }
            }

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
                    ui.label(egui::RichText::new(&date).font(font_bold(13.0)).color(p.ink));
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
                self.open_popup = Some(PopupModal::EditTxn);
            } else if let Some(id) = del_id {
                let _ = self.store.delete_transaction(id);
                self.reload();
                self.set_ok(tr(lang, "Imehamishiwa Kikapuni (Trash).", "Moved to Trash."));
            }
        });
    }

    pub(crate) fn draw_new_txn_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        let mut done = false;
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
        ui.add_space(12.0);
        ui.horizontal_wrapped(|ui| {
            labeled_input(ui, tr(lang, "Kiasi", "Amount"), &mut self.txn_amount, 145.0, "25000", p);
            labeled_input(ui, tr(lang, "Mteja / Mpokeaji", "Party"), &mut self.txn_party, 190.0, tr(lang, "Mf. Juma", "e.g. Acme"), p);
            labeled_input(ui, tr(lang, "Kategoria", "Category"), &mut self.txn_category, 165.0, tr(lang, "Mauzo", "Sales"), p);
            labeled_slot(ui, tr(lang, "Njia", "Channel"), p, |ui| {
                channel_picker(ui, "t_chan_pop", &mut self.txn_channel);
            });
            labeled_input(ui, tr(lang, "Tarehe", "Date"), &mut self.txn_date, 125.0, "YYYY-MM-DD", p);
            if !self.txn_is_income {
                labeled_slot(ui, tr(lang, "Aina", "Scope"), p, |ui| {
                    ui.checkbox(&mut self.txn_is_household, tr(lang, "Matumizi ya Nyumbani", "Household"));
                });
            }
        });
        ui.add_space(10.0);
        labeled_input(
            ui,
            tr(lang, "Maelezo", "Note"),
            &mut self.txn_note,
            ui.available_width(),
            tr(lang, "Maelezo mafupi ya muamala...", "Optional note..."),
            p,
        );
        ui.add_space(14.0);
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
                            done = true;
                        }
                        Err(e) => self.set_err(e.to_string()),
                    }
                }
            } else {
                self.set_err(tr(lang, "Weka kiasi sahihi.", "Enter a valid amount."));
            }
        }
        done
    }

    pub(crate) fn draw_edit_txn_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        let Some(editing_id) = self.txn_editing_id else {
            return true;
        };
        let mut done = false;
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
        ui.add_space(12.0);
        ui.horizontal_wrapped(|ui| {
            labeled_input(ui, tr(lang, "Kiasi", "Amount"), &mut self.edit_amount, 145.0, "", p);
            labeled_input(ui, tr(lang, "Mteja / Mpokeaji", "Party"), &mut self.edit_party, 190.0, "", p);
            labeled_input(ui, tr(lang, "Kategoria", "Category"), &mut self.edit_category, 165.0, "", p);
            labeled_slot(ui, tr(lang, "Njia", "Channel"), p, |ui| {
                channel_picker(ui, "edit_chan_pop", &mut self.edit_channel);
            });
            labeled_input(ui, tr(lang, "Tarehe", "Date"), &mut self.edit_date, 125.0, "YYYY-MM-DD", p);
            if !self.edit_is_income {
                labeled_slot(ui, tr(lang, "Aina", "Scope"), p, |ui| {
                    ui.checkbox(&mut self.edit_is_household, tr(lang, "Nyumbani", "Home"));
                });
            }
        });
        ui.add_space(10.0);
        labeled_input(ui, tr(lang, "Maelezo", "Note"), &mut self.edit_note, ui.available_width(), "", p);
        ui.add_space(14.0);
        ui.horizontal(|ui| {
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
                                done = true;
                            }
                            Err(e) => self.set_err(e.to_string()),
                        }
                    }
                } else {
                    self.set_err(tr(lang, "Weka kiasi sahihi.", "Enter a valid amount."));
                }
            }
            if secondary_button(ui, tr(lang, "Ghairi", "Cancel"), p).clicked() {
                self.txn_editing_id = None;
                done = true;
            }
        });
        done
    }

    pub(crate) fn draw_txn_filters_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        let mut done = false;
        labeled_input(
            ui,
            tr(lang, "Tafuta", "Search"),
            &mut self.txn_search,
            ui.available_width(),
            tr(lang, "Tafuta jina, kategoria, note...", "Search party, category..."),
            p,
        );
        ui.add_space(12.0);
        ui.label(
            egui::RichText::new(tr(lang, "AINA YA MUAMALA", "TRANSACTION TYPE"))
                .font(font_semi(10.5))
                .color(p.ink_muted),
        );
        ui.add_space(6.0);
        ui.horizontal_wrapped(|ui| {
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
        });
        ui.add_space(14.0);
        ui.horizontal(|ui| {
            if primary_button(ui, tr(lang, "Tumia Vichujio", "Apply Filters"), p).clicked() {
                done = true;
            }
            if secondary_button(ui, tr(lang, "Futa Yote", "Reset All"), p).clicked() {
                self.txn_search.clear();
                self.txn_filter_mode = TxnFilterMode::All;
                self.txn_category_filter = None;
            }
        });
        done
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
        let (accent, soft_bg, border_col, icon_kind, tag_text) = match fk {
            FlowKind::Transfer => (
                p.ink_muted,
                p.neutral_soft,
                p.neutral_border,
                FlowIconKind::Transfer,
                "Transfer",
            ),
            FlowKind::BalanceSync => (
                p.amber,
                p.amber_soft,
                p.amber_border,
                FlowIconKind::BalanceSync,
                "Sync",
            ),
            FlowKind::SavingsDeposit | FlowKind::SavingsWithdraw => (
                p.neutral_active,
                p.neutral_soft,
                p.neutral_border,
                FlowIconKind::Savings,
                tr(self.lang, "Akiba", "Savings"),
            ),
            FlowKind::DependsSpend => (
                p.amber,
                p.amber_soft,
                p.amber_border,
                FlowIconKind::Depends,
                DEPENDS_CHANNEL,
            ),
            FlowKind::NetworkFee => (
                p.crimson,
                p.crimson_soft,
                p.crimson_border,
                FlowIconKind::NetworkFee,
                tr(self.lang, "Ada", "Fee"),
            ),
            FlowKind::Normal if t.is_household => (
                p.amber,
                p.amber_soft,
                p.amber_border,
                FlowIconKind::Household,
                tr(self.lang, "Nyumbani", "Home"),
            ),
            FlowKind::Normal if t.is_income => (
                p.emerald,
                p.emerald_soft,
                p.emerald_border,
                FlowIconKind::Income,
                t.channel.as_str(),
            ),
            FlowKind::Normal => (
                p.crimson,
                p.crimson_soft,
                p.crimson_border,
                FlowIconKind::Expense,
                t.channel.as_str(),
            ),
        };

        let title = if !t.party.trim().is_empty() {
            t.party.trim()
        } else {
            t.category.trim()
        };
        let mut meta = if show_actions {
            format!("{} · {}", t.category.trim(), t.channel.trim())
        } else {
            format!(
                "{} · {} · {}",
                t.date_iso.trim(),
                t.category.trim(),
                t.channel.trim()
            )
        };
        if !t.note.trim().is_empty() {
            meta.push_str(&format!(" · {}", t.note.trim()));
        }

        let sign = if fk == FlowKind::Transfer {
            ""
        } else if t.is_income {
            "+"
        } else {
            "-"
        };
        let amt_str = format!(
            "{sign}{}",
            format_money_cents(t.amount_cents, &self.currency, self.hide_amounts)
        );

        let row_h = if show_actions { 58.0 } else { 54.0 };
        let row_w = ui.available_width().max(220.0);
        let (row_rect, row_resp) = ui.allocate_exact_size(Vec2::new(row_w, row_h), Sense::hover());

        let actions_w = if show_actions { 64.0 } else { 0.0 };
        let amt_col_w = ((amt_str.chars().count() as f32) * 7.8 + 14.0).clamp(84.0, (row_w * 0.42).max(118.0));
        let hover_bg = if row_resp.hovered() {
            p.card_high
        } else {
            p.card_low
        };
        let hover_bd = if row_resp.hovered() {
            p.border
        } else {
            p.border_soft
        };

        let painter = ui.painter();
        painter.rect(row_rect, Rounding::same(12.0), hover_bg, Stroke::new(0.8_f32, hover_bd));

        // Left subtle flow indicator rail
        painter.rect_filled(
            egui::Rect::from_min_max(
                Pos2::new(row_rect.left() + 1.0, row_rect.top() + 12.0),
                Pos2::new(row_rect.left() + 3.5, row_rect.bottom() - 12.0),
            ),
            Rounding::same(2.0),
            Color32::from_rgba_unmultiplied(accent.r(), accent.g(), accent.b(), if row_resp.hovered() { 235 } else { 150 }),
        );

        // Zone 1: Icon / Payment Brand Badge (fixed 34x34)
        let badge_rect = egui::Rect::from_center_size(
            Pos2::new(row_rect.left() + 29.0, row_rect.center().y),
            Vec2::splat(34.0),
        );
        match fk {
            FlowKind::Transfer
            | FlowKind::BalanceSync
            | FlowKind::SavingsDeposit
            | FlowKind::SavingsWithdraw => {
                painter.rect(
                    badge_rect,
                    Rounding::same(10.0),
                    soft_bg,
                    Stroke::new(1.0_f32, border_col),
                );
                draw_flow_icon(painter, badge_rect.center(), 14.5, icon_kind, accent);
            }
            _ => {
                draw_payment_brand_badge(painter, badge_rect, &t.channel, p.is_dark);
            }
        }

        // Zone 2: Middle title + metadata (strictly clipped so it NEVER crashes into amounts!)
        let text_left = badge_rect.right() + 11.0;
        let text_right = (row_rect.right() - actions_w - amt_col_w - 14.0).max(text_left + 40.0);
        let text_clip = egui::Rect::from_min_max(
            Pos2::new(text_left, row_rect.top() + 4.0),
            Pos2::new(text_right, row_rect.bottom() - 4.0),
        );
        let tp = painter.with_clip_rect(text_clip);
        tp.text(
            Pos2::new(text_left, row_rect.center().y - 8.5),
            egui::Align2::LEFT_CENTER,
            title,
            font_semi(13.0),
            p.ink,
        );
        tp.text(
            Pos2::new(text_left, row_rect.center().y + 9.5),
            egui::Align2::LEFT_CENTER,
            meta,
            egui::FontId::proportional(11.0),
            p.ink_muted,
        );

        // Zone 3: Right-aligned tabular amount + compact status pill
        let right_edge = row_rect.right() - actions_w - 12.0;
        let amt_clip = egui::Rect::from_min_max(
            Pos2::new(right_edge - amt_col_w, row_rect.top() + 4.0),
            Pos2::new(right_edge + 2.0, row_rect.bottom() - 4.0),
        );
        painter.with_clip_rect(amt_clip).text(
            Pos2::new(right_edge, row_rect.center().y - 8.5),
            egui::Align2::RIGHT_CENTER,
            &amt_str,
            font_mono_bold(13.0),
            accent,
        );

        let tag_label = if tag_text.chars().count() > 14 {
            let mut s: String = tag_text.chars().take(13).collect();
            s.push('…');
            s
        } else {
            tag_text.to_string()
        };
        let pill_w = ((tag_label.chars().count() as f32) * 5.9 + 14.0).clamp(40.0, amt_col_w.min(104.0));
        let pill_r = egui::Rect::from_min_max(
            Pos2::new(right_edge - pill_w, row_rect.center().y + 1.5),
            Pos2::new(right_edge, row_rect.center().y + 18.0),
        );
        painter.rect(pill_r, Rounding::same(8.5), soft_bg, Stroke::new(0.8_f32, border_col));
        painter.with_clip_rect(pill_r.shrink(3.0)).text(
            pill_r.center(),
            egui::Align2::CENTER_CENTER,
            tag_label,
            font_semi(9.6),
            accent,
        );

        // Optional painted Edit & Delete icon buttons (zero font/emoji dependency!)
        if show_actions {
            let edit_r = egui::Rect::from_center_size(
                Pos2::new(row_rect.right() - 48.0, row_rect.center().y),
                Vec2::splat(26.0),
            );
            let del_r = egui::Rect::from_center_size(
                Pos2::new(row_rect.right() - 19.0, row_rect.center().y),
                Vec2::splat(26.0),
            );
            let edit_resp = ui.interact(edit_r, ui.id().with("ldg_ed").with(t.id), Sense::click());
            let del_resp = ui.interact(del_r, ui.id().with("ldg_dl").with(t.id), Sense::click());

            painter.rect(
                edit_r,
                Rounding::same(8.0),
                if edit_resp.hovered() { p.card_high } else { p.card },
                Stroke::new(0.9_f32, if edit_resp.hovered() { p.ink_muted } else { p.border }),
            );
            // Vector pencil icon
            let ec = edit_r.center();
            let pst = Stroke::new(1.5_f32, if edit_resp.hovered() { p.ink } else { p.ink_muted });
            painter.line_segment([Pos2::new(ec.x - 4.2, ec.y + 4.2), Pos2::new(ec.x + 3.8, ec.y - 3.8)], pst);
            painter.line_segment([Pos2::new(ec.x - 4.8, ec.y + 4.8), Pos2::new(ec.x - 2.2, ec.y + 4.4)], pst);
            painter.line_segment([Pos2::new(ec.x + 2.2, ec.y - 4.8), Pos2::new(ec.x + 4.8, ec.y - 2.2)], pst);

            painter.rect(
                del_r,
                Rounding::same(8.0),
                if del_resp.hovered() { p.crimson_border } else { p.crimson_soft },
                Stroke::new(0.9_f32, p.crimson_border),
            );
            // Vector crisp X icon
            let dc = del_r.center();
            let xst = Stroke::new(1.6_f32, p.crimson);
            painter.line_segment([Pos2::new(dc.x - 3.8, dc.y - 3.8), Pos2::new(dc.x + 3.8, dc.y + 3.8)], xst);
            painter.line_segment([Pos2::new(dc.x + 3.8, dc.y - 3.8), Pos2::new(dc.x - 3.8, dc.y + 3.8)], xst);

            if edit_resp.on_hover_text(tr(self.lang, "Hariri", "Edit")).clicked() {
                edited = true;
            }
            if del_resp.on_hover_text(tr(self.lang, "Futa", "Delete")).clicked() {
                deleted = true;
            }
        }

        ui.add_space(5.0);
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
