use std::collections::BTreeMap;
use std::fs;

use egui::{Color32, Margin, Pos2, Rounding, Sense, Stroke, Vec2};
use vaultledger_core::{
    compute_invoice_breakdown, is_date_in_period, FlowKind, FullWalletSnapshot, Money, PeriodFilter,
};

use crate::app::{PendingFilter, TxnFilterMode, VaultLedgerApp};
use crate::models::{
    format_compact_cents, format_money_cents, parse_major_to_cents, tr, AppLanguage, BillRecord,
    DesktopThemeMode, InvoiceRecord, NavTab, PendingRecord, SavingsLogRecord, CURRENCIES,
    PAYMENT_CHANNELS,
};
use crate::motion::{animated_fraction, draw_active_nav_bar, draw_animated_bar, draw_pulse_dot};
use crate::storage::VaultStorage;
use crate::theme::{apply_theme, card_frame, recessed_frame, Palette};
use crate::ui_kit::{
    card_header, compact_action_btn, danger_button, dock_tab_circle, draw_app_brand_icon,
    draw_nav_icon, filter_chip, icon_circle_btn, kpi_tile_animated, labeled_input,
    labeled_password, labeled_slot, page_header, primary_button, responsive_grid,
    secondary_button, seg_pill, seg_tray_frame,
};
use crate::updater::{
    create_windows_shortcuts_native, format_bytes_mb, install_downloaded_update,
    open_path_or_url_natively, open_updates_folder, UpdateStage, RELEASES_LATEST_URL,
};

pub(crate) fn pill(ui: &mut egui::Ui, text: &str, ink: Color32, bg: Color32, border: Color32) {
    egui::Frame::none()
        .fill(bg)
        .stroke(Stroke::new(1.0_f32, border))
        .rounding(Rounding::same(12.0))
        .inner_margin(Margin::symmetric(10.0, 3.5))
        .show(ui, |ui| {
            ui.label(egui::RichText::new(text).size(11.5).strong().color(ink));
        });
}

pub(crate) fn channel_picker(ui: &mut egui::Ui, id: &str, selected: &mut String) {
    let current = selected.clone();
    egui::ComboBox::from_id_salt(id)
        .selected_text(current)
        .width(128.0)
        .show_ui(ui, |ui| {
            for &ch in PAYMENT_CHANNELS {
                ui.selectable_value(selected, ch.to_string(), ch);
            }
        });
}

pub(crate) fn open_url_in_browser(ctx: &egui::Context, url: &str) {
    #[cfg(target_os = "windows")]
    {
        let _ = open_path_or_url_natively(url);
        let _ = ctx;
    }
    #[cfg(not(target_os = "windows"))]
    {
        ctx.open_url(egui::OpenUrl::new_tab(url));
    }
}

impl VaultLedgerApp {
    pub(crate) fn draw_pending(&mut self, ui: &mut egui::Ui, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let today_iso = self.today_iso.clone();

        page_header(
            ui,
            tr(lang, "Miamala Inayosubiri", "Pending Receivables & Payables"),
            tr(
                lang,
                "Fuatilia ahadi za malipo, madeni ya wateja na malipo ya sehemu",
                "Track expected customer collections, supplier payables, and partial payments",
            ),
            p,
        );

        let mut inc_open = 0i64;
        let mut out_open = 0i64;
        let mut overdue_cnt = 0usize;
        for item in &self.pending {
            let rem = item.remaining_cents();
            if rem > 0 {
                if item.is_income {
                    inc_open += rem;
                } else {
                    out_open += rem;
                }
            }
            if item.is_overdue(&today_iso) {
                overdue_cnt += 1;
            }
        }

        let total_cnt = self.pending.len().max(1) as f32;
        let open_in_cnt = self.pending.iter().filter(|x| x.is_income && x.remaining_cents() > 0).count();
        let open_out_cnt = self.pending.iter().filter(|x| !x.is_income && x.remaining_cents() > 0).count();
        let p_kpis = [
            (
                "pk_in",
                tr(lang, "PESA ZINAZOSUBIRIWA (KUINGIA)", "PENDING INCOMING"),
                format_money_cents(inc_open, &currency, masked),
                format!("{} {}", open_in_cnt, tr(lang, "wateja", "open")),
                (open_in_cnt as f32 / total_cnt).clamp(0.0, 1.0),
                p.emerald,
            ),
            (
                "pk_out",
                tr(lang, "MADENI / KULIPA (KUTOKA)", "PENDING OUTGOING"),
                format_money_cents(out_open, &currency, masked),
                format!("{} {}", open_out_cnt, tr(lang, "madeni", "open")),
                (open_out_cnt as f32 / total_cnt).clamp(0.0, 1.0),
                p.crimson,
            ),
            (
                "pk_over",
                tr(lang, "ZIMECHELEWA", "OVERDUE ITEMS"),
                format!("{overdue_cnt}"),
                tr(lang, "Zilizopita tarehe", "Past due date").to_string(),
                (overdue_cnt as f32 / total_cnt).clamp(0.0, 1.0),
                if overdue_cnt > 0 { p.amber } else { p.ink_muted },
            ),
        ];
        responsive_grid(ui, &p_kpis, 220.0, 3, 12.0, |col, _, k| {
            kpi_tile_animated(col, k.0, k.1, &k.2, &k.3, k.4, true, k.5, p);
        });

        ui.add_space(16.0);

        // Add Pending Entry Form
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(
                ui,
                tr(lang, "Ongeza Muamala Unaongojea", "Add Pending Entry"),
                "",
                p,
            );
            ui.add_space(10.0);
            seg_tray_frame(p).show(ui, |ui| {
                ui.horizontal(|ui| {
                    if seg_pill(ui, self.p_is_income, tr(lang, "Kuingia (Tunadai)", "Incoming (Receivable)"), p).clicked() {
                        self.p_is_income = true;
                    }
                    if seg_pill(ui, !self.p_is_income, tr(lang, "Kutoka (Tunadaiwa)", "Outgoing (Payable)"), p).clicked() {
                        self.p_is_income = false;
                    }
                });
            });
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                labeled_input(ui, tr(lang, "Jina / Mteja", "Party / Customer"), &mut self.p_party, 175.0, tr(lang, "Jina kamili", "Full name"), p);
                labeled_input(ui, tr(lang, "Simu", "Phone"), &mut self.p_phone, 125.0, "07xx...", p);
                labeled_input(ui, tr(lang, "Kiasi", "Amount"), &mut self.p_amount, 120.0, "50000", p);
                labeled_input(ui, tr(lang, "Kilicholipwa", "Paid"), &mut self.p_paid, 110.0, "0", p);
                labeled_slot(ui, tr(lang, "Njia", "Channel"), p, |ui| {
                    channel_picker(ui, "p_chan", &mut self.p_channel);
                });
            });
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                labeled_input(ui, tr(lang, "Kategoria", "Category"), &mut self.p_category, 145.0, tr(lang, "Mauzo", "Sales"), p);
                labeled_input(ui, tr(lang, "Mahali", "Location"), &mut self.p_location, 135.0, tr(lang, "Mtaa/Soko", "Area"), p);
                labeled_input(ui, tr(lang, "Tarehe ya Ahadi", "Expected Date"), &mut self.p_expected_date, 120.0, "YYYY-MM-DD", p);
                labeled_input(ui, tr(lang, "Maelezo", "Note"), &mut self.p_note, 210.0, tr(lang, "Maelezo...", "Note..."), p);
                ui.vertical(|ui| {
                    ui.add_space(18.0);
                    if primary_button(ui, tr(lang, "Hifadhi", "Save Entry"), p).clicked() {
                        if let Some(amt) = parse_major_to_cents(&self.p_amount) {
                            if amt > 0 {
                                let paid = parse_major_to_cents(&self.p_paid).unwrap_or(0);
                                let rec = PendingRecord {
                                    id: 0,
                                    is_income: self.p_is_income,
                                    amount_cents: amt,
                                    paid_cents: paid.min(amt),
                                    category: if self.p_category.trim().is_empty() {
                                        tr(lang, "Nyingine", "Other").to_string()
                                    } else {
                                        self.p_category.trim().to_string()
                                    },
                                    party: if self.p_party.trim().is_empty() {
                                        tr(lang, "Mteja", "Party").to_string()
                                    } else {
                                        self.p_party.trim().to_string()
                                    },
                                    phone: self.p_phone.trim().to_string(),
                                    location: self.p_location.trim().to_string(),
                                    expected_date: if self.p_expected_date.trim().is_empty() {
                                        self.today_iso.clone()
                                    } else {
                                        self.p_expected_date.trim().to_string()
                                    },
                                    note: self.p_note.trim().to_string(),
                                    channel: self.p_channel.clone(),
                                    linked_txn_id: None,
                                };
                                match self.store.add_pending(&rec) {
                                    Ok(_) => {
                                        self.p_amount.clear();
                                        self.p_paid.clear();
                                        self.p_party.clear();
                                        self.p_phone.clear();
                                        self.p_location.clear();
                                        self.p_note.clear();
                                        self.reload();
                                        self.set_ok(tr(lang, "Imehifadhiwa.", "Saved."));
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

        ui.add_space(16.0);

        // Filter & Search bar + List
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                ui.add(
                    egui::TextEdit::singleline(&mut self.p_search)
                        .desired_width(220.0)
                        .margin(Margin::symmetric(12.0, 8.0))
                        .hint_text(tr(lang, "Tafuta jina, simu, mahali...", "Search party, phone...")),
                );
                let filters = [
                    (PendingFilter::All, tr(lang, "Zote", "All")),
                    (PendingFilter::Incoming, tr(lang, "Kuingia", "Incoming")),
                    (PendingFilter::Outgoing, tr(lang, "Kutoka", "Outgoing")),
                    (PendingFilter::Unpaid, tr(lang, "Haijalipwa", "Unpaid")),
                    (PendingFilter::Partial, tr(lang, "Sehemu", "Partial")),
                    (PendingFilter::Paid, tr(lang, "Imelipwa", "Paid")),
                    (PendingFilter::Overdue, tr(lang, "Zimechelewa", "Overdue")),
                ];
                for (mode, label) in filters {
                    if filter_chip(ui, self.p_filter == mode, label, p).clicked() {
                        self.p_filter = mode;
                    }
                }
            });

            ui.add_space(12.0);
            let q = self.p_search.trim().to_lowercase();
            let filtered: Vec<PendingRecord> = self
                .pending
                .iter()
                .filter(|item| {
                    let match_mode = match self.p_filter {
                        PendingFilter::All => true,
                        PendingFilter::Incoming => item.is_income,
                        PendingFilter::Outgoing => !item.is_income,
                        PendingFilter::Unpaid => item.paid_cents == 0,
                        PendingFilter::Partial => item.is_partially_paid(),
                        PendingFilter::Paid => item.is_fully_paid(),
                        PendingFilter::Overdue => item.is_overdue(&today_iso),
                    };
                    let match_q = q.is_empty()
                        || item.party.to_lowercase().contains(&q)
                        || item.phone.to_lowercase().contains(&q)
                        || item.location.to_lowercase().contains(&q)
                        || item.category.to_lowercase().contains(&q)
                        || item.note.to_lowercase().contains(&q);
                    match_mode && match_q
                })
                .cloned()
                .collect();

            if filtered.is_empty() {
                recessed_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.label(
                        egui::RichText::new(tr(lang, "Hakuna rekodi.", "No pending items."))
                            .color(p.ink_muted),
                    );
                });
            }

            let mut delete_id: Option<i64> = None;
            let mut full_pay_id: Option<(i64, i64)> = None;
            let mut partial_pay_req: Option<(i64, i64)> = None;

            for item in &filtered {
                let rem = item.remaining_cents();
                let overdue = item.is_overdue(&today_iso);
                let accent = if item.is_income { p.emerald } else { p.crimson };

                ui.separator();
                ui.add_space(2.0);
                ui.horizontal(|ui| {
                    let (bar, _) = ui.allocate_exact_size(Vec2::new(3.5, 42.0), Sense::hover());
                    ui.painter().rect_filled(bar, Rounding::same(2.0), accent);
                    ui.add_space(6.0);
                    ui.vertical(|ui| {
                        ui.horizontal(|ui| {
                            ui.label(egui::RichText::new(&item.party).size(14.5).strong().color(p.ink));
                            if item.is_fully_paid() {
                                pill(ui, tr(lang, "Imelipwa", "Paid"), p.emerald, p.emerald_soft, p.emerald_border);
                            } else if overdue {
                                pill(ui, tr(lang, "Imechelewa", "Overdue"), p.crimson, p.crimson_soft, p.crimson_border);
                            } else if item.is_partially_paid() {
                                pill(ui, tr(lang, "Sehemu", "Partial"), p.amber, p.amber_soft, p.amber_border);
                            } else {
                                pill(ui, tr(lang, "Inasubiri", "Unpaid"), p.ink_muted, p.neutral_soft, p.neutral_border);
                            }
                            pill(ui, &item.channel, p.ink_muted, p.card_low, p.border_soft);
                        });
                        let mut meta = format!("{} · {}", item.expected_date, item.category);
                        if !item.phone.is_empty() {
                            meta.push_str(&format!(" · {}", item.phone));
                        }
                        if !item.location.is_empty() {
                            meta.push_str(&format!(" · {}", item.location));
                        }
                        if !item.note.is_empty() {
                            meta.push_str(&format!(" · {}", item.note));
                        }
                        ui.label(egui::RichText::new(meta).size(12.0).color(p.ink_muted));
                        if item.amount_cents > 0 && item.paid_cents > 0 && !item.is_fully_paid() {
                            let pct = (item.paid_cents as f32 / item.amount_cents as f32).clamp(0.0, 1.0);
                            let anim_p = animated_fraction(ui.ctx(), ui.id().with("pend_bar").with(item.id), pct, 1.0);
                            let now_t = ui.ctx().input(|i| i.time);
                            let bar_w = ui.available_width().min(240.0).max(90.0);
                            let (br, _) = ui.allocate_exact_size(Vec2::new(bar_w, 5.0), Sense::hover());
                            draw_animated_bar(ui.painter(), br, anim_p, p.card_low, accent, now_t, 3.0);
                        }
                    });

                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if compact_action_btn(ui, "✕", p.crimson, p.crimson_soft, p.crimson_border).clicked() {
                            delete_id = Some(item.id);
                        }
                        if !item.is_fully_paid() {
                            if compact_action_btn(
                                ui,
                                tr(lang, "Lipa yote", "Mark paid"),
                                p.emerald,
                                p.emerald_soft,
                                p.emerald_border,
                            )
                            .clicked()
                            {
                                full_pay_id = Some((item.id, rem));
                            }
                            if compact_action_btn(
                                ui,
                                tr(lang, "Sehemu", "Partial"),
                                p.ink,
                                p.card_low,
                                p.border,
                            )
                            .clicked()
                            {
                                if self.p_pay_target_id == Some(item.id) {
                                    self.p_pay_target_id = None;
                                } else {
                                    self.p_pay_target_id = Some(item.id);
                                    self.p_pay_amount.clear();
                                }
                            }
                        }
                        ui.vertical(|ui| {
                            ui.label(
                                egui::RichText::new(format_money_cents(item.amount_cents, &currency, masked))
                                    .size(14.5)
                                    .strong()
                                    .color(accent),
                            );
                            if item.paid_cents > 0 && !item.is_fully_paid() {
                                ui.label(
                                    egui::RichText::new(format!(
                                        "{} {}",
                                        tr(lang, "Baki", "Due"),
                                        format_compact_cents(rem, &currency)
                                    ))
                                    .size(11.5)
                                    .color(p.amber),
                                );
                            }
                        });
                    });
                });

                if self.p_pay_target_id == Some(item.id) && !item.is_fully_paid() {
                    ui.add_space(4.0);
                    recessed_frame(p).show(ui, |ui| {
                        ui.horizontal(|ui| {
                            ui.add(
                                egui::TextEdit::singleline(&mut self.p_pay_amount)
                                    .desired_width(140.0)
                                    .margin(Margin::symmetric(10.0, 6.0))
                                    .hint_text(tr(lang, "Kiasi kilicholipwa", "Payment amount")),
                            );
                            if primary_button(ui, tr(lang, "Thibitisha", "Apply"), p).clicked() {
                                if let Some(add) = parse_major_to_cents(&self.p_pay_amount) {
                                    if add > 0 {
                                        partial_pay_req = Some((item.id, add));
                                    }
                                }
                            }
                            if secondary_button(ui, tr(lang, "Ghairi", "Cancel"), p).clicked() {
                                self.p_pay_target_id = None;
                            }
                        });
                    });
                }
            }

            if let Some(id) = delete_id {
                let _ = self.store.delete_pending(id);
                self.reload();
                self.set_ok(tr(lang, "Imehamishiwa Kikapuni.", "Moved to Trash."));
            } else if let Some((id, rem)) = full_pay_id {
                let _ = self.store.record_pending_payment(id, rem, &today_iso);
                self.reload();
                self.set_ok(tr(lang, "Imelipwa & imeingia Ledger.", "Paid & synced to Ledger."));
            } else if let Some((id, add)) = partial_pay_req {
                let _ = self.store.record_pending_payment(id, add, &today_iso);
                self.p_pay_target_id = None;
                self.p_pay_amount.clear();
                self.reload();
                self.set_ok(tr(lang, "Malipo yameingia Ledger.", "Payment synced to Ledger."));
            }
        });
    }

    pub(crate) fn draw_analytics(&mut self, ui: &mut egui::Ui, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let past_owned = self.selected_past_month.clone();
        let past_opt = Some(past_owned.as_str());

        page_header(
            ui,
            tr(lang, "Takwimu & Kategoria", "Analytics & Categories"),
            tr(
                lang,
                "Chambua mapato au matumizi kwa kategoria na dhibiti lebo zako",
                "Inspect spending and income distribution by category and manage labels",
            ),
            p,
        );

        let mut totals: BTreeMap<String, (i64, usize)> = BTreeMap::new();
        let mut grand_total = 0i64;
        for t in &self.transactions {
            if !is_date_in_period(&t.date_iso, self.period, past_opt, self.today) {
                continue;
            }
            let fk = t.parsed_flow_kind();
            if fk == FlowKind::Transfer || fk == FlowKind::BalanceSync {
                continue;
            }
            if t.is_income != self.analytics_income {
                continue;
            }
            let cat = if t.category.trim().is_empty() {
                tr(lang, "Nyingine", "Other").to_string()
            } else {
                t.category.trim().to_string()
            };
            let entry = totals.entry(cat).or_insert((0, 0));
            entry.0 += t.amount_cents.max(0);
            entry.1 += 1;
            grand_total += t.amount_cents.max(0);
        }

        let mut ranked: Vec<(String, i64, usize)> = totals
            .into_iter()
            .map(|(k, (v, c))| (k, v, c))
            .collect();
        ranked.sort_by(|a, b| b.1.cmp(&a.1));

        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                card_header(
                    ui,
                    tr(lang, "Takwimu za Kategoria", "Category Breakdown"),
                    "",
                    p,
                );
                ui.add_space(12.0);
                seg_tray_frame(p).show(ui, |ui| {
                    ui.horizontal(|ui| {
                        if seg_pill(ui, !self.analytics_income, tr(lang, "Matumizi", "Expenses"), p).clicked() {
                            self.analytics_income = false;
                        }
                        if seg_pill(ui, self.analytics_income, tr(lang, "Mapato", "Income"), p).clicked() {
                            self.analytics_income = true;
                        }
                    });
                });
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    if secondary_button(ui, tr(lang, "Hamisha CSV", "Export CSV"), p).clicked() {
                        let rows: Vec<(String, bool, i64, usize)> = ranked
                            .iter()
                            .map(|(k, v, c)| (k.clone(), self.analytics_income, *v, *c))
                            .collect();
                        let csv = VaultStorage::export_category_analytics_csv(&rows, &currency);
                        if let Some(path) = rfd::FileDialog::new()
                            .set_file_name("vaultledger_categories.csv")
                            .save_file()
                        {
                            match fs::write(&path, csv) {
                                Ok(_) => self.set_ok(format!("CSV: {}", path.display())),
                                Err(e) => self.set_err(e.to_string()),
                            }
                        }
                    }
                    ui.label(
                        egui::RichText::new(format_money_cents(grand_total, &currency, masked))
                            .size(16.0)
                            .strong()
                            .color(if self.analytics_income { p.emerald } else { p.crimson }),
                    );
                });
            });

            ui.add_space(14.0);
            if ranked.is_empty() {
                recessed_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.label(
                        egui::RichText::new(tr(
                            lang,
                            "Hakuna data kwa kipindi hiki.",
                            "No data for this period.",
                        ))
                        .color(p.ink_muted),
                    );
                });
            }
            let mut jump_cat: Option<String> = None;
            let bar_col = if self.analytics_income { p.emerald } else { p.cherry };
            for (cat, amt, count) in &ranked {
                let pct = if grand_total > 0 {
                    (*amt as f32 / grand_total as f32).clamp(0.0, 1.0)
                } else {
                    0.0
                };
                ui.horizontal(|ui| {
                    if ui.link(egui::RichText::new(cat).size(14.0).strong()).clicked() {
                        jump_cat = Some(cat.clone());
                    }
                    ui.label(
                        egui::RichText::new(format!("({count})"))
                            .size(12.0)
                            .color(p.ink_muted),
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        ui.label(
                            egui::RichText::new(format!(
                                "{}  ·  {:.1}%",
                                format_money_cents(*amt, &currency, masked),
                                pct * 100.0
                            ))
                            .size(13.5)
                            .strong()
                            .color(p.ink),
                        );
                    });
                });
                ui.add_space(4.0);
                let anim_pct = animated_fraction(ui.ctx(), ui.id().with("an_bar").with(cat), pct, 1.0);
                let now_t = ui.ctx().input(|i| i.time);
                let (rect, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 9.0), Sense::hover());
                draw_animated_bar(ui.painter(), rect, anim_pct, p.card_low, bar_col, now_t, 5.0);
                ui.add_space(12.0);
            }
            if let Some(cat) = jump_cat {
                self.txn_category_filter = Some(cat);
                self.txn_filter_mode = TxnFilterMode::All;
                self.active_tab = NavTab::Transactions;
            }
        });

        ui.add_space(16.0);

        // Category Manager
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(
                ui,
                tr(lang, "Dhibiti Kategoria", "Manage Categories"),
                tr(lang, "Unda kategoria za mapato na matumizi", "Create custom income and expense categories"),
                p,
            );
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                labeled_input(
                    ui,
                    tr(lang, "Jina la Kategoria", "Category Name"),
                    &mut self.cat_name,
                    220.0,
                    tr(lang, "Mf. Kodi ya Duka", "e.g. Shop Rent"),
                    p,
                );
                labeled_slot(ui, tr(lang, "Aina", "Type"), p, |ui| {
                    seg_tray_frame(p).show(ui, |ui| {
                        ui.horizontal(|ui| {
                            if seg_pill(ui, self.cat_is_income, tr(lang, "Mapato", "Income"), p).clicked() {
                                self.cat_is_income = true;
                            }
                            if seg_pill(ui, !self.cat_is_income, tr(lang, "Matumizi", "Expense"), p).clicked() {
                                self.cat_is_income = false;
                            }
                        });
                    });
                });
                ui.vertical(|ui| {
                    ui.add_space(18.0);
                    if primary_button(ui, tr(lang, "Ongeza", "Add Category"), p).clicked()
                        && !self.cat_name.trim().is_empty()
                    {
                        let hex = if self.cat_color.trim().is_empty() {
                            if self.cat_is_income { "#34D399" } else { "#FB7185" }
                        } else {
                            self.cat_color.trim()
                        };
                        match self.store.add_category(&self.cat_name, self.cat_is_income, hex) {
                            Ok(_) => {
                                self.cat_name.clear();
                                self.reload();
                                self.set_ok(tr(lang, "Kategoria imeongezwa.", "Category added."));
                            }
                            Err(e) => self.set_err(e.to_string()),
                        }
                    }
                });
            });
            ui.add_space(12.0);
            let mut del_cat: Option<i64> = None;
            ui.horizontal_wrapped(|ui| {
                for c in &self.categories {
                    let (ink, bg, bd) = if c.is_income {
                        (p.emerald, p.emerald_soft, p.emerald_border)
                    } else {
                        (p.ink, p.neutral_soft, p.neutral_border)
                    };
                    egui::Frame::none()
                        .fill(bg)
                        .stroke(Stroke::new(1.0_f32, bd))
                        .rounding(Rounding::same(12.0))
                        .inner_margin(Margin::symmetric(10.0, 5.0))
                        .show(ui, |ui| {
                            ui.horizontal(|ui| {
                                ui.label(egui::RichText::new(&c.name).size(12.5).strong().color(ink));
                                if compact_action_btn(ui, "×", ink, Color32::TRANSPARENT, Color32::TRANSPARENT).clicked() {
                                    del_cat = Some(c.id);
                                }
                            });
                        });
                }
            });
            if let Some(id) = del_cat {
                let _ = self.store.delete_category(id);
                self.reload();
            }
        });
    }

    pub(crate) fn draw_parties(&mut self, ui: &mut egui::Ui, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;

        page_header(
            ui,
            tr(lang, "Wateja & Wadai", "Parties Directory"),
            tr(
                lang,
                "Muhtasari wa kila mteja au msambazaji kutoka Ledger, Ankara na Bili",
                "Unified counterparty balances aggregated from Ledger, Invoices, Bills, and Pending",
            ),
            p,
        );

        #[derive(Default)]
        struct PartyStats {
            received: i64,
            paid: i64,
            open_in: i64,
            open_out: i64,
            count: usize,
            phone: String,
        }

        let mut map: BTreeMap<String, PartyStats> = BTreeMap::new();
        for t in &self.transactions {
            let name = t.party.trim();
            if name.is_empty() || t.parsed_flow_kind() == FlowKind::Transfer {
                continue;
            }
            let st = map.entry(name.to_string()).or_default();
            if t.is_income {
                st.received += t.amount_cents;
            } else {
                st.paid += t.amount_cents;
            }
            st.count += 1;
        }
        for inv in &self.invoices {
            let name = inv.customer.trim();
            if name.is_empty() {
                continue;
            }
            let st = map.entry(name.to_string()).or_default();
            st.open_in += inv.balance_cents();
            st.count += 1;
        }
        for b in &self.bills {
            let name = b.payee.trim();
            if name.is_empty() {
                continue;
            }
            let st = map.entry(name.to_string()).or_default();
            if !b.paid {
                st.open_out += b.amount_cents;
            }
            st.count += 1;
        }
        for pe in &self.pending {
            let name = pe.party.trim();
            if name.is_empty() {
                continue;
            }
            let st = map.entry(name.to_string()).or_default();
            if pe.is_income {
                st.open_in += pe.remaining_cents();
            } else {
                st.open_out += pe.remaining_cents();
            }
            if st.phone.is_empty() && !pe.phone.is_empty() {
                st.phone = pe.phone.clone();
            }
            st.count += 1;
        }

        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                card_header(
                    ui,
                    tr(lang, "Orodha ya Wahusika", "Counterparty Directory"),
                    tr(lang, "Bonyeza jina kuchuja miamala yao kwenye Ledger", "Click a party name to open their Ledger history"),
                    p,
                );
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    ui.add(
                        egui::TextEdit::singleline(&mut self.party_search)
                            .desired_width(240.0)
                            .margin(Margin::symmetric(12.0, 8.0))
                            .hint_text(tr(lang, "Tafuta mteja/mdai...", "Search party...")),
                    );
                });
            });
            ui.add_space(12.0);

            let q = self.party_search.trim().to_lowercase();
            let mut rows: Vec<(String, PartyStats)> = map
                .into_iter()
                .filter(|(name, st)| {
                    q.is_empty()
                        || name.to_lowercase().contains(&q)
                        || st.phone.to_lowercase().contains(&q)
                })
                .collect();
            rows.sort_by(|a, b| {
                (b.1.received + b.1.paid + b.1.open_in + b.1.open_out)
                    .cmp(&(a.1.received + a.1.paid + a.1.open_in + a.1.open_out))
            });

            if rows.is_empty() {
                recessed_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.label(
                        egui::RichText::new(tr(lang, "Hakuna wahusika bado.", "No parties yet."))
                            .color(p.ink_muted),
                    );
                });
            }

            let mut filter_party: Option<String> = None;
            for (name, st) in rows {
                ui.separator();
                ui.add_space(2.0);
                ui.horizontal(|ui| {
                    ui.vertical(|ui| {
                        if ui.link(egui::RichText::new(&name).size(14.5).strong()).clicked() {
                            filter_party = Some(name.clone());
                        }
                        let meta = if st.phone.is_empty() {
                            format!("{} {}", st.count, tr(lang, "rekodi", "entries"))
                        } else {
                            format!("{} · {} {}", st.phone, st.count, tr(lang, "rekodi", "entries"))
                        };
                        ui.label(egui::RichText::new(meta).size(12.0).color(p.ink_muted));
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if st.open_out > 0 {
                            pill(
                                ui,
                                &format!("{} {}", tr(lang, "Deni", "Owe"), format_compact_cents(st.open_out, &currency)),
                                p.crimson,
                                p.crimson_soft,
                                p.crimson_border,
                            );
                        }
                        if st.open_in > 0 {
                            pill(
                                ui,
                                &format!("{} {}", tr(lang, "Tunadai", "Due"), format_compact_cents(st.open_in, &currency)),
                                p.amber,
                                p.amber_soft,
                                p.amber_border,
                            );
                        }
                        if st.paid > 0 {
                            ui.label(
                                egui::RichText::new(format!("-{}", format_money_cents(st.paid, &currency, masked)))
                                    .size(13.0)
                                    .strong()
                                    .color(p.crimson),
                            );
                        }
                        if st.received > 0 {
                            ui.label(
                                egui::RichText::new(format!("+{}", format_money_cents(st.received, &currency, masked)))
                                    .size(13.0)
                                    .strong()
                                    .color(p.emerald),
                            );
                        }
                    });
                });
                ui.add_space(2.0);
            }
            if let Some(name) = filter_party {
                self.txn_search = name;
                self.txn_category_filter = None;
                self.txn_filter_mode = TxnFilterMode::All;
                self.active_tab = NavTab::Transactions;
            }
        });
    }

    pub(crate) fn draw_bills(&mut self, ui: &mut egui::Ui, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let today_iso = self.today_iso.clone();
        let past_owned = self.selected_past_month.clone();
        let past_opt = Some(past_owned.as_str());

        page_header(
            ui,
            tr(lang, "Bili za Biashara & Nyumbani", "Bills & Utilities"),
            tr(
                lang,
                "Panga bili zinazodaiwa na lipa moja kwa moja kwenda Ledger",
                "Organize upcoming bills and sync payments directly to Ledger",
            ),
            p,
        );

        let scoped: Vec<BillRecord> = self
            .bills
            .iter()
            .filter(|b| {
                let d = if b.paid && !b.paid_date.is_empty() {
                    b.paid_date.as_str()
                } else {
                    b.due_date.as_str()
                };
                is_date_in_period(d, self.period, past_opt, self.today)
            })
            .cloned()
            .collect();

        let unpaid_sum: i64 = scoped.iter().filter(|b| !b.paid).map(|b| b.amount_cents).sum();
        let home_sum: i64 = scoped.iter().filter(|b| b.is_household).map(|b| b.amount_cents).sum();
        let biz_sum: i64 = scoped.iter().filter(|b| !b.is_household).map(|b| b.amount_cents).sum();

        let total_b = (unpaid_sum.max(0) + home_sum.max(0) + biz_sum.max(0)).max(1) as f32;
        let b_kpis = [
            (
                "bk_unpaid",
                tr(lang, "BILI AMBAZO HAZIJALIPWA", "UNPAID BILLS"),
                format_money_cents(unpaid_sum, &currency, masked),
                format!("{} {}", scoped.iter().filter(|b| !b.paid).count(), tr(lang, "hazijalipwa", "due")),
                (unpaid_sum.max(0) as f32 / total_b).clamp(0.0, 1.0),
                p.amber,
            ),
            (
                "bk_home",
                tr(lang, "BILI ZA NYUMBANI", "HOUSEHOLD BILLS"),
                format_money_cents(home_sum, &currency, masked),
                tr(lang, "Nyumbani", "Household").to_string(),
                (home_sum.max(0) as f32 / total_b).clamp(0.0, 1.0),
                p.neutral_active,
            ),
            (
                "bk_biz",
                tr(lang, "BILI ZA BIASHARA", "BUSINESS BILLS"),
                format_money_cents(biz_sum, &currency, masked),
                tr(lang, "Biashara", "Business").to_string(),
                (biz_sum.max(0) as f32 / total_b).clamp(0.0, 1.0),
                p.emerald,
            ),
        ];
        responsive_grid(ui, &b_kpis, 220.0, 3, 12.0, |col, _, k| {
            kpi_tile_animated(col, k.0, k.1, &k.2, &k.3, k.4, true, k.5, p);
        });

        ui.add_space(16.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(ui, tr(lang, "Ongeza Bili Mpya", "Add New Bill"), "", p);
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                labeled_input(ui, tr(lang, "Mlipwaji", "Payee"), &mut self.b_payee, 175.0, tr(lang, "Mf. LUKU / Maji", "e.g. Power Co"), p);
                labeled_input(ui, tr(lang, "Kategoria", "Category"), &mut self.b_category, 140.0, tr(lang, "Umeme", "Utilities"), p);
                labeled_input(ui, tr(lang, "Kiasi", "Amount"), &mut self.b_amount, 120.0, "30000", p);
                labeled_input(ui, tr(lang, "Tarehe ya Mwisho", "Due Date"), &mut self.b_due, 120.0, "YYYY-MM-DD", p);
                labeled_slot(ui, tr(lang, "Njia", "Channel"), p, |ui| {
                    channel_picker(ui, "b_chan", &mut self.b_channel);
                });
                labeled_slot(ui, tr(lang, "Aina", "Scope"), p, |ui| {
                    ui.checkbox(&mut self.b_is_household, tr(lang, "Nyumbani", "Household"));
                });
                ui.vertical(|ui| {
                    ui.add_space(18.0);
                    if primary_button(ui, tr(lang, "Hifadhi Bili", "Save Bill"), p).clicked() {
                        if let Some(amt) = parse_major_to_cents(&self.b_amount) {
                            if amt > 0 {
                                let rec = BillRecord {
                                    id: 0,
                                    payee: if self.b_payee.trim().is_empty() { "Bill".into() } else { self.b_payee.trim().into() },
                                    category: if self.b_is_household {
                                        "Bili ya Nyumbani".into()
                                    } else if self.b_category.trim().is_empty() {
                                        "Bili".into()
                                    } else {
                                        self.b_category.trim().into()
                                    },
                                    amount_cents: amt,
                                    due_date: if self.b_due.trim().is_empty() { self.today_iso.clone() } else { self.b_due.trim().into() },
                                    paid: false,
                                    paid_date: String::new(),
                                    is_household: self.b_is_household,
                                    channel: self.b_channel.clone(),
                                    linked_txn_id: None,
                                };
                                match self.store.add_bill(&rec) {
                                    Ok(_) => {
                                        self.b_payee.clear();
                                        self.b_amount.clear();
                                        self.reload();
                                        self.set_ok(tr(lang, "Bili imehifadhiwa.", "Bill saved."));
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

        ui.add_space(16.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(ui, tr(lang, "Orodha ya Bili", "Bills List"), "", p);
            ui.add_space(10.0);
            if scoped.is_empty() {
                recessed_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.label(
                        egui::RichText::new(tr(lang, "Hakuna bili.", "No bills in this period."))
                            .color(p.ink_muted),
                    );
                });
            }
            let mut toggle: Option<(i64, bool)> = None;
            let mut del_id: Option<i64> = None;
            for b in &scoped {
                let overdue = b.is_overdue(&today_iso);
                ui.separator();
                ui.add_space(2.0);
                ui.horizontal(|ui| {
                    let accent = if b.paid { p.emerald } else if overdue { p.crimson } else { p.amber };
                    let (bar, _) = ui.allocate_exact_size(Vec2::new(3.5, 38.0), Sense::hover());
                    ui.painter().rect_filled(bar, Rounding::same(2.0), accent);
                    ui.add_space(6.0);
                    ui.vertical(|ui| {
                        ui.horizontal(|ui| {
                            ui.label(egui::RichText::new(&b.payee).size(14.5).strong().color(p.ink));
                            if b.is_household {
                                pill(ui, tr(lang, "Nyumbani", "Home"), p.amber, p.amber_soft, p.amber_border);
                            }
                            if b.paid {
                                pill(ui, tr(lang, "Imelipwa", "Paid"), p.emerald, p.emerald_soft, p.emerald_border);
                            } else if overdue {
                                pill(ui, tr(lang, "Imechelewa", "Overdue"), p.crimson, p.crimson_soft, p.crimson_border);
                            }
                        });
                        ui.label(
                            egui::RichText::new(format!("{} · {} · {}", b.due_date, b.category, b.channel))
                                .size(12.0)
                                .color(p.ink_muted),
                        );
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if compact_action_btn(ui, "✕", p.crimson, p.crimson_soft, p.crimson_border).clicked() {
                            del_id = Some(b.id);
                        }
                        let (lbl, fg, bg, bd) = if b.paid {
                            (tr(lang, "Tengua", "Unpay"), p.ink_muted, p.card_low, p.border)
                        } else {
                            (tr(lang, "Lipa & Ledger", "Pay & Sync"), p.emerald, p.emerald_soft, p.emerald_border)
                        };
                        if compact_action_btn(ui, lbl, fg, bg, bd).clicked() {
                            toggle = Some((b.id, !b.paid));
                        }
                        ui.label(
                            egui::RichText::new(format_money_cents(b.amount_cents, &currency, masked))
                                .size(14.5)
                                .strong()
                                .color(p.ink),
                        );
                    });
                });
                ui.add_space(2.0);
            }
            if let Some((id, paid)) = toggle {
                let d = if paid { today_iso.as_str() } else { "" };
                let _ = self.store.toggle_bill_paid(id, paid, d);
                self.reload();
                self.set_ok(if paid {
                    tr(lang, "Bili imelipwa & imeingia Ledger.", "Bill paid & synced to Ledger.")
                } else {
                    tr(lang, "Imetenguliwa.", "Reverted.")
                });
            } else if let Some(id) = del_id {
                let _ = self.store.delete_bill(id);
                self.reload();
                self.set_ok(tr(lang, "Bili imehamishiwa Kikapuni.", "Bill moved to Trash."));
            }
        });
    }

    pub(crate) fn draw_invoices(&mut self, ui: &mut egui::Ui, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let today_iso = self.today_iso.clone();
        let past_owned = self.selected_past_month.clone();
        let past_opt = Some(past_owned.as_str());

        page_header(
            ui,
            tr(lang, "Ankara za Wateja (Invoices)", "Customer Invoices"),
            tr(
                lang,
                "Tengeneza ankara zenye VAT & Ufundi, pokea malipo na chapisha HTML",
                "Issue invoices with Labour & VAT, record customer payments, and export printable HTML",
            ),
            p,
        );

        let scoped: Vec<InvoiceRecord> = self
            .invoices
            .iter()
            .filter(|i| is_date_in_period(&i.issue_date, self.period, past_opt, self.today))
            .cloned()
            .collect();

        let billed: i64 = scoped.iter().map(|i| i.total_cents).sum();
        let collected: i64 = scoped.iter().map(|i| i.paid_cents).sum();
        let open_due: i64 = scoped.iter().map(|i| i.balance_cents()).sum();

        let billed_pos = billed.max(1) as f32;
        let i_kpis = [
            (
                "ik_billed",
                tr(lang, "JUMLA YA ANKARA", "TOTAL BILLED"),
                format_money_cents(billed, &currency, masked),
                format!("{} {}", scoped.len(), tr(lang, "ankara", "invoices")),
                if billed > 0 { 1.0 } else { 0.0 },
                p.neutral_active,
            ),
            (
                "ik_col",
                tr(lang, "ZILIZOLIPWA", "COLLECTED"),
                format_money_cents(collected, &currency, masked),
                format!("{:.0}%", (collected.max(0) as f32 / billed_pos) * 100.0),
                (collected.max(0) as f32 / billed_pos).clamp(0.0, 1.0),
                p.emerald,
            ),
            (
                "ik_due",
                tr(lang, "BAKI LA KUDAI", "BALANCE DUE"),
                format_money_cents(open_due, &currency, masked),
                format!("{:.0}%", (open_due.max(0) as f32 / billed_pos) * 100.0),
                (open_due.max(0) as f32 / billed_pos).clamp(0.0, 1.0),
                p.amber,
            ),
        ];
        responsive_grid(ui, &i_kpis, 220.0, 3, 12.0, |col, _, k| {
            kpi_tile_animated(col, k.0, k.1, &k.2, &k.3, k.4, true, k.5, p);
        });

        ui.add_space(16.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(ui, tr(lang, "Tengeneza Ankara Mpya", "Create Invoice"), "", p);
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                labeled_input(ui, tr(lang, "Namba", "Number"), &mut self.i_number, 115.0, "INV-001", p);
                labeled_input(ui, tr(lang, "Mteja", "Customer"), &mut self.i_customer, 180.0, tr(lang, "Jina la Mteja", "Client name"), p);
                labeled_input(ui, tr(lang, "Jumla Ndogo", "Subtotal"), &mut self.i_subtotal, 115.0, "100000", p);
                labeled_input(ui, tr(lang, "Ufundi", "Labour"), &mut self.i_labour, 105.0, "0", p);
                labeled_input(ui, tr(lang, "Punguzo", "Discount"), &mut self.i_discount, 100.0, "0", p);
                labeled_input(ui, "VAT %", &mut self.i_vat, 75.0, "18", p);
            });
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                labeled_input(ui, tr(lang, "Amelipa Sasa", "Paid Now"), &mut self.i_paid, 115.0, "0", p);
                labeled_slot(ui, tr(lang, "Njia", "Channel"), p, |ui| {
                    channel_picker(ui, "i_chan", &mut self.i_channel);
                });
                labeled_input(ui, tr(lang, "Imetolewa", "Issue Date"), &mut self.i_issue, 115.0, "YYYY-MM-DD", p);
                labeled_input(ui, tr(lang, "Mwisho", "Due Date"), &mut self.i_due, 115.0, "YYYY-MM-DD", p);
                labeled_input(ui, tr(lang, "Maelezo", "Notes"), &mut self.i_notes, 200.0, tr(lang, "Maelezo...", "Notes..."), p);
                ui.vertical(|ui| {
                    ui.add_space(18.0);
                    if primary_button(ui, tr(lang, "Hifadhi Ankara", "Save Invoice"), p).clicked() {
                        let sub = parse_major_to_cents(&self.i_subtotal).unwrap_or(0);
                        let lab = parse_major_to_cents(&self.i_labour).unwrap_or(0);
                        let disc = parse_major_to_cents(&self.i_discount).unwrap_or(0);
                        let vat: f64 = self.i_vat.trim().parse().unwrap_or(0.0);
                        let paid = parse_major_to_cents(&self.i_paid).unwrap_or(0);
                        let breakdown = compute_invoice_breakdown(
                            &[(1.0, Money::from_cents((sub + lab) as i128))],
                            Money::from_cents(disc as i128),
                            vat,
                            Money::from_cents(paid as i128),
                        );
                        if breakdown.total.cents() > 0 {
                            let num = if self.i_number.trim().is_empty() {
                                let prefix = if self.profile.invoice_prefix.trim().is_empty() {
                                    "MD"
                                } else {
                                    self.profile.invoice_prefix.trim()
                                };
                                format!("{prefix}-{:03}", self.invoices.len() + 1)
                            } else {
                                self.i_number.trim().to_string()
                            };
                            let inv = InvoiceRecord {
                                id: 0,
                                number: num,
                                customer: if self.i_customer.trim().is_empty() { "Customer".into() } else { self.i_customer.trim().into() },
                                subtotal_cents: sub,
                                labour_cents: lab,
                                discount_cents: breakdown.effective_discount.cents() as i64,
                                vat_rate_pct: vat,
                                total_cents: breakdown.total.cents() as i64,
                                paid_cents: breakdown.effective_paid.cents() as i64,
                                issue_date: if self.i_issue.trim().is_empty() { self.today_iso.clone() } else { self.i_issue.trim().into() },
                                due_date: self.i_due.trim().to_string(),
                                notes: self.i_notes.trim().to_string(),
                            };
                            match self.store.add_invoice(&inv, &self.i_channel) {
                                Ok(_) => {
                                    self.i_number.clear();
                                    self.i_customer.clear();
                                    self.i_subtotal.clear();
                                    self.i_labour.clear();
                                    self.i_discount.clear();
                                    self.i_paid.clear();
                                    self.i_notes.clear();
                                    self.reload();
                                    self.set_ok(tr(lang, "Ankara imehifadhiwa.", "Invoice saved."));
                                }
                                Err(e) => self.set_err(e.to_string()),
                            }
                        } else {
                            self.set_err(tr(lang, "Weka kiasi sahihi cha ankara.", "Enter valid invoice amounts."));
                        }
                    }
                });
            });
        });

        ui.add_space(16.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(ui, tr(lang, "Orodha ya Ankara", "Invoices List"), "", p);
            ui.add_space(10.0);
            if scoped.is_empty() {
                recessed_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.label(
                        egui::RichText::new(tr(lang, "Hakuna ankara.", "No invoices in this period."))
                            .color(p.ink_muted),
                    );
                });
            }
            let mut del_id: Option<i64> = None;
            let mut pay_req: Option<(i64, i64, String)> = None;
            let mut export_inv: Option<InvoiceRecord> = None;

            for inv in &scoped {
                let overdue = inv.is_overdue(&today_iso);
                let bal = inv.balance_cents();
                ui.separator();
                ui.add_space(2.0);
                ui.horizontal(|ui| {
                    ui.vertical(|ui| {
                        ui.horizontal(|ui| {
                            ui.label(egui::RichText::new(format!("{} · {}", inv.number, inv.customer)).size(14.5).strong().color(p.ink));
                            if inv.is_paid() {
                                pill(ui, tr(lang, "Imelipwa", "Paid"), p.emerald, p.emerald_soft, p.emerald_border);
                            } else if overdue {
                                pill(ui, tr(lang, "Imechelewa", "Overdue"), p.crimson, p.crimson_soft, p.crimson_border);
                            } else if inv.is_partial() {
                                pill(ui, tr(lang, "Sehemu", "Partial"), p.amber, p.amber_soft, p.amber_border);
                            }
                        });
                        ui.label(
                            egui::RichText::new(format!(
                                "{} -> {} · VAT {:.1}%{}",
                                inv.issue_date,
                                inv.due_date,
                                inv.vat_rate_pct,
                                if inv.labour_cents > 0 {
                                    format!(" · Labour {}", format_compact_cents(inv.labour_cents, &currency))
                                } else {
                                    String::new()
                                }
                            ))
                            .size(12.0)
                            .color(p.ink_muted),
                        );
                        if inv.total_cents > 0 && inv.paid_cents > 0 && !inv.is_paid() {
                            let pct = (inv.paid_cents as f32 / inv.total_cents as f32).clamp(0.0, 1.0);
                            let anim_p = animated_fraction(ui.ctx(), ui.id().with("inv_bar").with(inv.id), pct, 1.0);
                            let now_t = ui.ctx().input(|i| i.time);
                            let bar_w = ui.available_width().min(240.0).max(90.0);
                            let (br, _) = ui.allocate_exact_size(Vec2::new(bar_w, 5.0), Sense::hover());
                            draw_animated_bar(ui.painter(), br, anim_p, p.card_low, p.emerald, now_t, 3.0);
                        }
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if compact_action_btn(ui, "✕", p.crimson, p.crimson_soft, p.crimson_border).clicked() {
                            del_id = Some(inv.id);
                        }
                        if compact_action_btn(
                            ui,
                            tr(lang, "HTML", "HTML"),
                            p.ink,
                            p.card_low,
                            p.border,
                        )
                        .clicked()
                        {
                            export_inv = Some(inv.clone());
                        }
                        if !inv.is_paid()
                            && compact_action_btn(
                                ui,
                                tr(lang, "Pokea malipo", "Pay"),
                                p.emerald,
                                p.emerald_soft,
                                p.emerald_border,
                            )
                            .clicked()
                        {
                            if self.i_pay_target_id == Some(inv.id) {
                                self.i_pay_target_id = None;
                            } else {
                                self.i_pay_target_id = Some(inv.id);
                                self.i_pay_amount = format!("{:.0}", (bal as f64) / 100.0);
                                self.i_pay_channel = self.i_channel.clone();
                            }
                        }
                        ui.vertical(|ui| {
                            ui.label(egui::RichText::new(format_money_cents(inv.total_cents, &currency, masked)).size(14.5).strong().color(p.ink));
                            if bal > 0 {
                                ui.label(
                                    egui::RichText::new(format!("{} {}", tr(lang, "Baki", "Due"), format_compact_cents(bal, &currency)))
                                        .size(11.5)
                                        .color(p.amber),
                                );
                            }
                        });
                    });
                });

                if self.i_pay_target_id == Some(inv.id) && !inv.is_paid() {
                    ui.add_space(4.0);
                    recessed_frame(p).show(ui, |ui| {
                        ui.horizontal(|ui| {
                            ui.add(
                                egui::TextEdit::singleline(&mut self.i_pay_amount)
                                    .desired_width(120.0)
                                    .margin(Margin::symmetric(10.0, 6.0)),
                            );
                            channel_picker(ui, "i_pay_chan", &mut self.i_pay_channel);
                            if primary_button(ui, tr(lang, "Thibitisha & Ledger", "Apply & Sync"), p).clicked() {
                                if let Some(add) = parse_major_to_cents(&self.i_pay_amount) {
                                    if add > 0 {
                                        pay_req = Some((inv.id, add, self.i_pay_channel.clone()));
                                    }
                                }
                            }
                        });
                    });
                }
            }

            if let Some(id) = del_id {
                let _ = self.store.delete_invoice(id);
                self.reload();
                self.set_ok(tr(lang, "Ankara imehamishiwa Kikapuni.", "Invoice moved to Trash."));
            } else if let Some((id, add, ch)) = pay_req {
                let _ = self.store.record_invoice_payment(id, add, &ch, &today_iso);
                self.i_pay_target_id = None;
                self.reload();
                self.set_ok(tr(lang, "Malipo yameingia Ledger.", "Invoice payment synced to Ledger."));
            } else if let Some(inv) = export_inv {
                let html = VaultStorage::export_invoice_html(&inv, &self.profile, &currency);
                if let Some(path) = rfd::FileDialog::new()
                    .set_file_name(format!("{}.html", inv.number))
                    .save_file()
                {
                    match fs::write(&path, html) {
                        Ok(_) => self.set_ok(format!("HTML: {}", path.display())),
                        Err(e) => self.set_err(e.to_string()),
                    }
                }
            }
        });
    }

    pub(crate) fn draw_savings(&mut self, ui: &mut egui::Ui, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let past_owned = self.selected_past_month.clone();
        let past_opt = Some(past_owned.as_str());

        page_header(
            ui,
            tr(lang, "Malengo ya Akiba (Savings)", "Savings Goals & Vault"),
            tr(
                lang,
                "Weka malengo ya kifedha na fuatilia kuweka au kutoa akiba",
                "Build financial targets and log internal or external savings deposits",
            ),
            p,
        );

        let mut month_saved: BTreeMap<i64, i64> = BTreeMap::new();
        for l in &self.savings_logs {
            if !is_date_in_period(&l.date_iso, self.period, past_opt, self.today) {
                continue;
            }
            let e = month_saved.entry(l.goal_id).or_insert(0);
            *e += if l.is_deposit { l.amount_cents } else { -l.amount_cents };
        }
        let total_month_net: i64 = month_saved.values().sum();

        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                card_header(ui, tr(lang, "Malengo ya Akiba", "Savings Goals"), "", p);
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    pill(
                        ui,
                        &format!(
                            "{}: {}",
                            tr(lang, "Akiba ya Kipindi", "Period Net"),
                            format_money_cents(total_month_net, &currency, masked)
                        ),
                        p.emerald,
                        p.emerald_soft,
                        p.emerald_border,
                    );
                });
            });
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                labeled_input(ui, tr(lang, "Jina la Lengo", "Goal Title"), &mut self.sg_title, 220.0, tr(lang, "Mf. Akiba ya Dharura", "e.g. Emergency Fund"), p);
                labeled_input(ui, tr(lang, "Lengo (Kiasi)", "Target Amount"), &mut self.sg_target, 145.0, "1000000", p);
                ui.vertical(|ui| {
                    ui.add_space(18.0);
                    if primary_button(ui, tr(lang, "Ongeza Lengo", "Add Goal"), p).clicked()
                        && !self.sg_title.trim().is_empty()
                    {
                        let tgt = parse_major_to_cents(&self.sg_target).unwrap_or(0);
                        if let Ok(id) = self.store.add_savings_goal(self.sg_title.trim(), tgt, &self.today_iso) {
                            self.sl_goal_id = id;
                            self.sg_title.clear();
                            self.sg_target.clear();
                            self.reload();
                            self.set_ok(tr(lang, "Lengo limeongezwa.", "Goal created."));
                        }
                    }
                });
            });

            if !self.savings_goals.is_empty() {
                ui.add_space(14.0);
                let mut del_goal: Option<i64> = None;
                for g in &self.savings_goals {
                    let saved = *month_saved.get(&g.id).unwrap_or(&0);
                    let pct = if g.target_cents > 0 {
                        (saved.max(0) as f32 / g.target_cents as f32).clamp(0.0, 1.0)
                    } else {
                        0.0
                    };
                    ui.horizontal(|ui| {
                        ui.label(egui::RichText::new(&g.title).size(14.5).strong().color(p.ink));
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            if compact_action_btn(ui, "✕", p.crimson, p.crimson_soft, p.crimson_border).clicked() {
                                del_goal = Some(g.id);
                            }
                            ui.label(
                                egui::RichText::new(format!(
                                    "{} / {}",
                                    format_compact_cents(saved, &currency),
                                    format_compact_cents(g.target_cents, &currency)
                                ))
                                .size(13.0)
                                .strong()
                                .color(p.ink_muted),
                            );
                        });
                    });
                    ui.add_space(4.0);
                    let anim_pct = animated_fraction(ui.ctx(), ui.id().with("sav_bar").with(g.id), pct, 1.0);
                    let now_t = ui.ctx().input(|i| i.time);
                    let (rect, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 9.0), Sense::hover());
                    draw_animated_bar(ui.painter(), rect, anim_pct, p.card_low, p.emerald, now_t, 5.0);
                    ui.add_space(10.0);
                }
                if let Some(id) = del_goal {
                    let _ = self.store.delete_savings_goal(id);
                    self.reload();
                }
            }
        });

        ui.add_space(16.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(ui, tr(lang, "Weka / Toa Akiba", "Deposit / Withdraw Savings"), "", p);
            ui.add_space(10.0);
            if self.savings_goals.is_empty() {
                recessed_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.label(
                        egui::RichText::new(tr(lang, "Tengeneza lengo kwanza.", "Create a goal first."))
                            .color(p.ink_muted),
                    );
                });
            } else {
                if !self.savings_goals.iter().any(|g| g.id == self.sl_goal_id) {
                    self.sl_goal_id = self.savings_goals[0].id;
                }
                let sel_title = self
                    .savings_goals
                    .iter()
                    .find(|g| g.id == self.sl_goal_id)
                    .map(|g| g.title.clone())
                    .unwrap_or_default();

                seg_tray_frame(p).show(ui, |ui| {
                    ui.horizontal(|ui| {
                        if seg_pill(ui, self.sl_is_deposit, tr(lang, "Weka Akiba", "Deposit"), p).clicked() {
                            self.sl_is_deposit = true;
                        }
                        if seg_pill(ui, !self.sl_is_deposit, tr(lang, "Toa Akiba", "Withdraw"), p).clicked() {
                            self.sl_is_deposit = false;
                        }
                    });
                });
                ui.add_space(10.0);
                ui.horizontal_wrapped(|ui| {
                    labeled_slot(ui, tr(lang, "Lengo", "Goal"), p, |ui| {
                        egui::ComboBox::from_id_salt("sg_sel")
                            .selected_text(&sel_title)
                            .width(165.0)
                            .show_ui(ui, |ui| {
                                for g in &self.savings_goals {
                                    ui.selectable_value(&mut self.sl_goal_id, g.id, &g.title);
                                }
                            });
                    });
                    labeled_input(ui, tr(lang, "Kiasi", "Amount"), &mut self.sl_amount, 125.0, "20000", p);
                    labeled_slot(ui, tr(lang, "Njia", "Channel"), p, |ui| {
                        channel_picker(ui, "sl_chan", &mut self.sl_channel);
                    });
                    labeled_input(ui, tr(lang, "Tarehe", "Date"), &mut self.sl_date, 115.0, "YYYY-MM-DD", p);
                    labeled_slot(ui, tr(lang, "Chanzo", "Ledger Sync"), p, |ui| {
                        ui.checkbox(&mut self.sl_is_external, tr(lang, "Nje ya Ledger", "External (skip Ledger)"));
                    });
                });
                ui.add_space(10.0);
                ui.horizontal_wrapped(|ui| {
                    labeled_input(ui, tr(lang, "Maelezo", "Note"), &mut self.sl_note, 280.0, tr(lang, "Maelezo...", "Note..."), p);
                    ui.vertical(|ui| {
                        ui.add_space(18.0);
                        if primary_button(ui, tr(lang, "Hifadhi Akiba", "Record Savings"), p).clicked() {
                            if let Some(amt) = parse_major_to_cents(&self.sl_amount) {
                                if amt > 0 {
                                    let log = SavingsLogRecord {
                                        id: 0,
                                        goal_id: self.sl_goal_id,
                                        is_deposit: self.sl_is_deposit,
                                        amount_cents: amt,
                                        note: self.sl_note.trim().to_string(),
                                        date_iso: if self.sl_date.trim().is_empty() { self.today_iso.clone() } else { self.sl_date.trim().to_string() },
                                        channel: self.sl_channel.clone(),
                                        is_external: self.sl_is_external,
                                        linked_txn_id: None,
                                    };
                                    match self.store.add_savings_log(&log, &sel_title) {
                                        Ok(_) => {
                                            self.sl_amount.clear();
                                            self.sl_note.clear();
                                            self.reload();
                                            self.set_ok(tr(lang, "Akiba imehifadhiwa.", "Savings recorded."));
                                        }
                                        Err(e) => self.set_err(e.to_string()),
                                    }
                                }
                            }
                        }
                    });
                });
            }

            ui.add_space(14.0);
            card_header(ui, tr(lang, "Historia ya Akiba", "Savings History"), "", p);
            ui.add_space(6.0);
            let mut del_log: Option<i64> = None;
            let scoped_logs: Vec<SavingsLogRecord> = self
                .savings_logs
                .iter()
                .filter(|l| is_date_in_period(&l.date_iso, self.period, past_opt, self.today))
                .cloned()
                .collect();
            for l in &scoped_logs {
                let gname = self
                    .savings_goals
                    .iter()
                    .find(|g| g.id == l.goal_id)
                    .map(|g| g.title.as_str())
                    .unwrap_or("Goal");
                ui.separator();
                ui.horizontal(|ui| {
                    ui.vertical(|ui| {
                        ui.horizontal(|ui| {
                            ui.label(egui::RichText::new(gname).size(14.0).strong().color(p.ink));
                            if l.is_external {
                                pill(ui, tr(lang, "Nje", "External"), p.amber, p.amber_soft, p.amber_border);
                            } else {
                                pill(ui, &l.channel, p.ink_muted, p.card_low, p.border_soft);
                            }
                        });
                        ui.label(
                            egui::RichText::new(format!("{} · {}", l.date_iso, l.note))
                                .size(12.0)
                                .color(p.ink_muted),
                        );
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if compact_action_btn(ui, "✕", p.crimson, p.crimson_soft, p.crimson_border).clicked() {
                            del_log = Some(l.id);
                        }
                        let sign = if l.is_deposit { "+" } else { "-" };
                        let col = if l.is_deposit { p.emerald } else { p.amber };
                        ui.label(
                            egui::RichText::new(format!("{sign}{}", format_money_cents(l.amount_cents, &currency, masked)))
                                .size(14.0)
                                .strong()
                                .color(col),
                        );
                    });
                });
            }
            if let Some(id) = del_log {
                let _ = self.store.delete_savings_log(id);
                self.reload();
            }
        });
    }

    pub(crate) fn draw_network_fees(&mut self, ui: &mut egui::Ui, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let past_owned = self.selected_past_month.clone();
        let past_opt = Some(past_owned.as_str());

        page_header(
            ui,
            tr(lang, "Makato ya Mtandao", "Network & Bank Fees"),
            tr(
                lang,
                "Rekodi makato ya M-Pesa, Mixx, Airtel au Benki na yaingie Ledger",
                "Track mobile money and bank transaction charges synced to Ledger",
            ),
            p,
        );

        let scoped: Vec<_> = self
            .network_fees
            .iter()
            .filter(|f| is_date_in_period(&f.date_iso, self.period, past_opt, self.today))
            .cloned()
            .collect();
        let total: i64 = scoped.iter().map(|f| f.fee_cents).sum();
        let mut by_ch: BTreeMap<String, i64> = BTreeMap::new();
        for f in &scoped {
            *by_ch.entry(f.channel.clone()).or_insert(0) += f.fee_cents;
        }

        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                card_header(ui, tr(lang, "Muhtasari wa Makato", "Fees Summary"), "", p);
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    ui.label(
                        egui::RichText::new(format_money_cents(total, &currency, masked))
                            .size(19.0)
                            .strong()
                            .color(p.crimson),
                    );
                });
            });
            if !by_ch.is_empty() {
                ui.add_space(10.0);
                ui.horizontal_wrapped(|ui| {
                    for (ch, sum) in &by_ch {
                        pill(
                            ui,
                            &format!("{ch}: {}", format_compact_cents(*sum, &currency)),
                            p.crimson,
                            p.crimson_soft,
                            p.crimson_border,
                        );
                    }
                });
            }
            ui.add_space(12.0);
            ui.horizontal_wrapped(|ui| {
                labeled_slot(ui, tr(lang, "Mtandao", "Channel"), p, |ui| {
                    channel_picker(ui, "nf_chan", &mut self.nf_channel);
                });
                labeled_input(ui, tr(lang, "Kiasi cha Ada", "Fee Amount"), &mut self.nf_amount, 125.0, "1500", p);
                labeled_input(ui, tr(lang, "Tarehe", "Date"), &mut self.nf_date, 120.0, "YYYY-MM-DD", p);
                labeled_input(ui, tr(lang, "Maelezo", "Note"), &mut self.nf_note, 220.0, tr(lang, "Mf. Ada ya kutoa", "e.g. Cashout fee"), p);
                ui.vertical(|ui| {
                    ui.add_space(18.0);
                    if primary_button(ui, tr(lang, "Hifadhi & Ledger", "Add & Sync"), p).clicked() {
                        if let Some(amt) = parse_major_to_cents(&self.nf_amount) {
                            if amt > 0 {
                                let d = if self.nf_date.trim().is_empty() { self.today_iso.as_str() } else { self.nf_date.trim() };
                                match self.store.add_network_fee_with_ledger(&self.nf_channel, amt, &self.nf_note, d) {
                                    Ok(_) => {
                                        self.nf_amount.clear();
                                        self.nf_note.clear();
                                        self.reload();
                                        self.set_ok(tr(lang, "Ada imeingia Ledger.", "Fee synced to Ledger."));
                                    }
                                    Err(e) => self.set_err(e.to_string()),
                                }
                            }
                        }
                    }
                });
            });

            ui.add_space(14.0);
            if scoped.is_empty() {
                recessed_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.label(
                        egui::RichText::new(tr(lang, "Hakuna makato yaliyorekodiwa.", "No fees in this period."))
                            .color(p.ink_muted),
                    );
                });
            }
            let mut del_id: Option<i64> = None;
            for f in &scoped {
                ui.separator();
                ui.horizontal(|ui| {
                    ui.vertical(|ui| {
                        ui.label(egui::RichText::new(&f.channel).size(14.0).strong().color(p.ink));
                        ui.label(egui::RichText::new(format!("{} · {}", f.date_iso, f.note)).size(12.0).color(p.ink_muted));
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if compact_action_btn(ui, "✕", p.crimson, p.crimson_soft, p.crimson_border).clicked() {
                            del_id = Some(f.id);
                        }
                        ui.label(
                            egui::RichText::new(format!("-{}", format_money_cents(f.fee_cents, &currency, masked)))
                                .size(14.0)
                                .strong()
                                .color(p.crimson),
                        );
                    });
                });
            }
            if let Some(id) = del_id {
                let _ = self.store.delete_network_fee(id);
                self.reload();
            }
        });
    }

    pub(crate) fn draw_trash(&mut self, ui: &mut egui::Ui, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;

        page_header(
            ui,
            tr(lang, "Kikapu (Trash)", "Recycle Bin / Trash"),
            tr(
                lang,
                "Rekodi zilizofutwa huhifadhiwa hapa ili uweze kuzirejesha au kuzifuta kabisa",
                "Deleted records stay safely archived here so you can restore or purge them",
            ),
            p,
        );

        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                card_header(
                    ui,
                    tr(lang, "Rekodi Zilizohifadhiwa Kikapuni", "Archived Deletions"),
                    "",
                    p,
                );
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    if !self.deleted_records.is_empty()
                        && danger_button(ui, tr(lang, "Safisha Kikapu Chote", "Empty Trash"), p).clicked()
                    {
                        let _ = self.store.empty_trash();
                        self.reload();
                        self.set_ok(tr(lang, "Kikapu kimesafishwa.", "Trash emptied."));
                    }
                });
            });
            ui.add_space(12.0);

            if self.deleted_records.is_empty() {
                recessed_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.label(
                        egui::RichText::new(tr(lang, "Kikapu ni tupu.", "Trash is empty."))
                            .color(p.ink_muted),
                    );
                });
                return;
            }

            let items = self.deleted_records.clone();
            let mut restore_id: Option<i64> = None;
            let mut purge_id: Option<i64> = None;
            for item in &items {
                ui.separator();
                ui.horizontal(|ui| {
                    ui.vertical(|ui| {
                        ui.horizontal(|ui| {
                            ui.label(
                                egui::RichText::new(&item.title)
                                    .size(14.5)
                                    .strong()
                                    .color(p.ink),
                            );
                            pill(
                                ui,
                                &item.entity_type,
                                p.amber,
                                p.amber_soft,
                                p.amber_border,
                            );
                        });
                        ui.label(
                            egui::RichText::new(format!(
                                "{} · {}: {}",
                                item.subtitle,
                                tr(lang, "Ilifutwa", "Deleted"),
                                item.deleted_at
                            ))
                            .size(12.0)
                            .color(p.ink_muted),
                        );
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if compact_action_btn(
                            ui,
                            tr(lang, "Futa Kabisa", "Purge"),
                            p.crimson,
                            p.crimson_soft,
                            p.crimson_border,
                        )
                        .clicked()
                        {
                            purge_id = Some(item.id);
                        }
                        if compact_action_btn(
                            ui,
                            tr(lang, "Rejesha", "Restore"),
                            p.emerald,
                            p.emerald_soft,
                            p.emerald_border,
                        )
                        .clicked()
                        {
                            restore_id = Some(item.id);
                        }
                        ui.label(
                            egui::RichText::new(format_money_cents(
                                item.amount_cents,
                                &currency,
                                masked,
                            ))
                            .size(14.0)
                            .strong()
                            .color(p.ink),
                        );
                    });
                });
            }

            if let Some(id) = restore_id {
                match self.store.restore_deleted_record(id) {
                    Ok(_) => {
                        self.reload();
                        self.set_ok(tr(lang, "Rekodi imerejeshwa kikamilifu.", "Record restored."));
                    }
                    Err(e) => self.set_err(e),
                }
            } else if let Some(id) = purge_id {
                let _ = self.store.purge_deleted_record(id);
                self.reload();
                self.set_ok(tr(lang, "Imefutwa kabisa.", "Permanently deleted."));
            }
        });
    }

    pub(crate) fn draw_settings(
        &mut self,
        ui: &mut egui::Ui,
        ctx: &egui::Context,
        snap: &FullWalletSnapshot,
        p: Palette,
    ) {
        let lang = self.lang;

        page_header(
            ui,
            tr(lang, "Mipangilio ya Programu", "Workspace Settings"),
            tr(
                lang,
                "Wasifu wa biashara, mandhari, usalama wa PIN, masasisho ya Windows na hifadhi ya Simu↔PC",
                "Configure business identity, appearance, PIN lock, Windows updates, and Android↔Windows backups",
            ),
            p,
        );

        // Business Profile
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(ui, tr(lang, "Wasifu wa Biashara", "Business Profile"), "", p);
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                labeled_input(ui, tr(lang, "Jina la Biashara", "Business Name"), &mut self.profile.business_name, 210.0, "Mengi Data Ltd", p);
                labeled_input(ui, tr(lang, "Mmiliki", "Owner Name"), &mut self.profile.owner_name, 180.0, "", p);
                labeled_input(ui, tr(lang, "Simu", "Phone"), &mut self.profile.phone, 150.0, "+255...", p);
                labeled_input(ui, "Email", &mut self.profile.email, 210.0, "info@company.co.tz", p);
            });
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                labeled_input(ui, tr(lang, "Kauli Mbiu", "Tagline"), &mut self.profile.tagline, 230.0, "", p);
                labeled_input(ui, tr(lang, "Anwani", "Address"), &mut self.profile.address, 230.0, "Dar es Salaam", p);
                labeled_input(ui, tr(lang, "Kiambishi Ankara", "Invoice Prefix"), &mut self.profile.invoice_prefix, 115.0, "MD", p);
                ui.vertical(|ui| {
                    ui.add_space(18.0);
                    if primary_button(ui, tr(lang, "Hifadhi Wasifu", "Save Profile"), p).clicked() {
                        match self.store.save_profile(&self.profile) {
                            Ok(_) => self.set_ok(tr(lang, "Wasifu umehifadhiwa.", "Profile saved.")),
                            Err(e) => self.set_err(e.to_string()),
                        }
                    }
                });
            });
        });

        ui.add_space(16.0);

        // Appearance, Language & Currency
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(ui, tr(lang, "Muonekano, Lugha & Sarafu", "Appearance, Language & Currency"), "", p);
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                labeled_slot(ui, tr(lang, "Lugha", "Language"), p, |ui| {
                    seg_tray_frame(p).show(ui, |ui| {
                        ui.horizontal(|ui| {
                            if seg_pill(ui, self.lang == AppLanguage::Sw, "Kiswahili", p).clicked() {
                                self.lang = AppLanguage::Sw;
                                let _ = self.store.set_pref("language", self.lang.code());
                            }
                            if seg_pill(ui, self.lang == AppLanguage::En, "English", p).clicked() {
                                self.lang = AppLanguage::En;
                                let _ = self.store.set_pref("language", self.lang.code());
                            }
                        });
                    });
                });
                labeled_slot(ui, tr(lang, "Mandhari", "Theme"), p, |ui| {
                    seg_tray_frame(p).show(ui, |ui| {
                        ui.horizontal(|ui| {
                            if seg_pill(ui, self.theme_mode == DesktopThemeMode::Dark, tr(lang, "Giza (Slate)", "Dark (Slate)"), p).clicked() {
                                self.theme_mode = DesktopThemeMode::Dark;
                                let _ = self.store.set_pref("theme_mode", self.theme_mode.code());
                            }
                            if seg_pill(ui, self.theme_mode == DesktopThemeMode::Light, tr(lang, "Mwanga (Light)", "Light"), p).clicked() {
                                self.theme_mode = DesktopThemeMode::Light;
                                let _ = self.store.set_pref("theme_mode", self.theme_mode.code());
                            }
                        });
                    });
                });
                labeled_slot(ui, tr(lang, "Sarafu", "Currency"), p, |ui| {
                    let prev = self.currency.clone();
                    egui::ComboBox::from_id_salt("set_curr")
                        .selected_text(prev.clone())
                        .width(120.0)
                        .show_ui(ui, |ui| {
                            for &c in CURRENCIES {
                                ui.selectable_value(&mut self.currency, c.to_string(), c);
                            }
                        });
                    if self.currency != prev {
                        let _ = self.store.set_pref("currency", &self.currency);
                    }
                });
            });
        });

        ui.add_space(16.0);

        // Security / PIN Lock
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                card_header(ui, tr(lang, "Usalama wa PIN", "PIN Lock Security"), "", p);
                if self.pin_enabled {
                    pill(ui, tr(lang, "Imewashwa", "Enabled"), p.emerald, p.emerald_soft, p.emerald_border);
                } else {
                    pill(ui, tr(lang, "Imezimwa", "Off"), p.ink_muted, p.neutral_soft, p.neutral_border);
                }
            });
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                if self.pin_enabled {
                    labeled_password(ui, tr(lang, "PIN ya Sasa", "Current PIN"), &mut self.pin_current_input, 130.0, "••••", p);
                }
                labeled_password(ui, tr(lang, "PIN Mpya (4-8)", "New PIN (4-8)"), &mut self.pin_new_input, 145.0, "••••", p);
                labeled_password(ui, tr(lang, "Thibitisha PIN", "Confirm PIN"), &mut self.pin_confirm_input, 145.0, "••••", p);
                ui.vertical(|ui| {
                    ui.add_space(18.0);
                    ui.horizontal(|ui| {
                        if primary_button(ui, tr(lang, "Hifadhi PIN", "Save PIN"), p).clicked() {
                            if self.pin_enabled && !self.store.verify_pin(&self.pin_current_input) {
                                self.set_err(tr(lang, "PIN ya sasa si sahihi.", "Current PIN is incorrect."));
                            } else if self.pin_new_input != self.pin_confirm_input {
                                self.set_err(tr(lang, "PIN hazifanani.", "PINs do not match."));
                            } else {
                                match self.store.set_pin(&self.pin_new_input) {
                                    Ok(_) => {
                                        self.pin_current_input.clear();
                                        self.pin_new_input.clear();
                                        self.pin_confirm_input.clear();
                                        self.reload();
                                        self.set_ok(tr(lang, "PIN imehifadhiwa.", "PIN saved."));
                                    }
                                    Err(e) => self.set_err(e),
                                }
                            }
                        }
                        if self.pin_enabled && danger_button(ui, tr(lang, "Ondoa PIN", "Remove PIN"), p).clicked() {
                            if !self.store.verify_pin(&self.pin_current_input) {
                                self.set_err(tr(lang, "Weka PIN ya sasa kwanza.", "Enter current PIN first."));
                            } else {
                                let _ = self.store.clear_pin();
                                self.pin_current_input.clear();
                                self.pin_new_input.clear();
                                self.pin_confirm_input.clear();
                                self.app_locked = false;
                                self.reload();
                                self.set_ok(tr(lang, "PIN imeondolewa.", "PIN removed."));
                            }
                        }
                    });
                });
            });
        });

        ui.add_space(16.0);

        // Data & Cross-Platform Backup
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(
                ui,
                tr(lang, "Hifadhi & Ripoti (Simu ↔ PC)", "Backup & Data Sync (Android ↔ PC)"),
                &format!("SQLite: {}", self.store.db_path().display()),
                p,
            );
            ui.add_space(12.0);
            ui.horizontal_wrapped(|ui| {
                if primary_button(ui, tr(lang, "Taarifa ya Fedha (PDF)", "Export Statement (PDF)"), p).clicked() {
                    self.export_statement_pdf(snap);
                }
                if secondary_button(ui, tr(lang, "Backup ya Simu (Android JSON)", "Export Android JSON"), p).clicked() {
                    match self.store.export_android_compat_json(&self.currency) {
                        Ok(json) => {
                            if let Some(path) = rfd::FileDialog::new()
                                .set_file_name("mengidata_android_backup.json")
                                .save_file()
                            {
                                match fs::write(&path, json) {
                                    Ok(_) => self.set_ok(format!("Android JSON: {}", path.display())),
                                    Err(e) => self.set_err(e.to_string()),
                                }
                            }
                        }
                        Err(e) => self.set_err(e),
                    }
                }
                if secondary_button(ui, tr(lang, "Backup ya PC (JSON)", "Export PC JSON"), p).clicked() {
                    match self.store.export_backup_json(&self.currency) {
                        Ok(json) => {
                            if let Some(path) = rfd::FileDialog::new()
                                .set_file_name("vaultledger_pc_backup.json")
                                .save_file()
                            {
                                match fs::write(&path, json) {
                                    Ok(_) => self.set_ok(format!("Backup: {}", path.display())),
                                    Err(e) => self.set_err(e.to_string()),
                                }
                            }
                        }
                        Err(e) => self.set_err(e),
                    }
                }
                if secondary_button(ui, tr(lang, "Rejesha Backup (Simu/PC)", "Restore JSON (Android/PC)"), p).clicked() {
                    if let Some(path) = rfd::FileDialog::new()
                        .add_filter("VaultLedger Backup (JSON)", &["json", "JSON", "txt"])
                        .pick_file()
                    {
                        match fs::read(&path) {
                            Ok(bytes) => {
                                let json = String::from_utf8_lossy(&bytes).into_owned();
                                match self.store.import_backup_json(&json) {
                                    Ok(sum) => {
                                        self.reload();
                                        self.set_ok(format!(
                                            "{}: {} ({}: {}, {}: {}, {}: {}, {}: {}, {}: {})",
                                            tr(lang, "Backup imerejeshwa kikamilifu", "Backup restored"),
                                            path.file_name().and_then(|n| n.to_str()).unwrap_or("JSON"),
                                            tr(lang, "Miamala", "Txns"),
                                            sum.transactions,
                                            tr(lang, "Ankara", "Invoices"),
                                            sum.invoices,
                                            tr(lang, "Bili", "Bills"),
                                            sum.bills,
                                            tr(lang, "Zinazosubiri", "Pending"),
                                            sum.pending,
                                            tr(lang, "Akiba", "Savings"),
                                            sum.savings_goals,
                                        ));
                                    }
                                    Err(e) => self.set_err(e),
                                }
                            }
                            Err(e) => self.set_err(format!("{}: {}", tr(lang, "Imeshindwa kusoma faili", "Failed to read file"), e)),
                        }
                    }
                }
                if secondary_button(ui, tr(lang, "Hamisha Ledger CSV", "Export Ledger CSV"), p).clicked() {
                    let csv = VaultStorage::export_transactions_csv(&self.transactions, &self.currency);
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
                if secondary_button(ui, tr(lang, "Boresha DB (WAL)", "Compact DB"), p).clicked() {
                    match self.store.checkpoint_wal() {
                        Ok(_) => self.set_ok(tr(lang, "Database imeboreshwa.", "Database optimized.")),
                        Err(e) => self.set_err(e.to_string()),
                    }
                }
            });
        });

        ui.add_space(16.0);

        // Windows Taskbar Pinning & Shortcuts
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(
                ui,
                tr(lang, "Ikoni ya Windows & Taskbar", "Windows Icon & Taskbar Pinning"),
                tr(
                    lang,
                    "Weka shortcut ya Desktop/Start Menu au pini programu chini kwenye Taskbar",
                    "Create Desktop/Start Menu shortcuts or pin VaultLedger to the Windows Taskbar",
                ),
                p,
            );
            ui.add_space(8.0);
            ui.horizontal(|ui| {
                draw_app_brand_icon(ui, 36.0, p.cherry);
                ui.add_space(6.0);
                ui.vertical(|ui| {
                    ui.label(
                        egui::RichText::new(tr(
                            lang,
                            "Jinsi ya kuweka Pin kwenye Taskbar: Bofya kulia ikoni ya VaultLedger chini kwenye Taskbar -> chagua 'Pin to taskbar'.",
                            "How to Pin to Taskbar: Right-click the VaultLedger icon on your bottom Windows Taskbar -> select 'Pin to taskbar'.",
                        ))
                        .size(12.5)
                        .color(p.ink),
                    );
                    ui.label(
                        egui::RichText::new(tr(
                            lang,
                            "Pia unaweza kutengeneza shortcut za Desktop & Start Menu zenye ikoni kamili hapa chini.",
                            "You can also create Desktop & Start Menu shortcuts with the full app icon below.",
                        ))
                        .size(12.0)
                        .color(p.ink_muted),
                    );
                });
            });
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                if primary_button(
                    ui,
                    tr(lang, "Unda Shortcut (Desktop & Start Menu)", "Create Desktop & Start Menu Shortcuts"),
                    p,
                )
                .clicked()
                {
                    match create_windows_shortcuts_native(lang) {
                        Ok(msg) => self.set_ok(msg),
                        Err(e) => self.set_err(e),
                    }
                }
                if secondary_button(
                    ui,
                    tr(lang, "Onyesha Faili la Programu (Explorer)", "Show App in Explorer"),
                    p,
                )
                .clicked()
                {
                    if let Err(e) = reveal_exe_in_explorer() {
                        self.set_err(e);
                    }
                }
            });
        });

        ui.add_space(16.0);

        // Windows Auto-Updater & About
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                card_header(
                    ui,
                    tr(lang, "Mfumo wa Update (Windows Auto-Update)", "Windows Auto-Update & About"),
                    &format!("VaultLedger Windows x64 · v{}", env!("CARGO_PKG_VERSION")),
                    p,
                );
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    let (st_ink, st_bg, st_bd) = match self.updater.stage {
                        UpdateStage::UpToDate => (p.emerald, p.emerald_soft, p.emerald_border),
                        UpdateStage::Available | UpdateStage::ReadyToInstall => {
                            (p.amber, p.amber_soft, p.amber_border)
                        }
                        UpdateStage::Failed => (p.crimson, p.crimson_soft, p.crimson_border),
                        UpdateStage::Checking | UpdateStage::Downloading => {
                            (p.ink, p.card_high, p.border)
                        }
                        UpdateStage::Idle => (p.ink_muted, p.neutral_soft, p.neutral_border),
                    };
                    let badge_txt = if !self.updater.status_text.is_empty() {
                        self.updater.status_text.clone()
                    } else {
                        format!("v{}", env!("CARGO_PKG_VERSION"))
                    };
                    pill(ui, &badge_txt, st_ink, st_bg, st_bd);
                });
            });
            ui.add_space(6.0);
            ui.label(
                egui::RichText::new(tr(
                    lang,
                    "Inakagua GitHub Releases moja kwa moja, inapakua Setup/EXE mpya ya Windows na kusakinisha kwa kubofya mara moja.",
                    "Checks GitHub Releases automatically, downloads the latest Windows Setup/EXE, and installs with one click.",
                ))
                .size(12.5)
                .color(p.ink_muted),
            );

            if let Some(rel) = self.updater.release.clone() {
                ui.add_space(8.0);
                recessed_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    let asset_info = match (&rel.asset_name, rel.asset_size_bytes) {
                        (Some(name), sz) if sz > 0 => format!(" · {} ({})", name, format_bytes_mb(sz)),
                        (Some(name), _) => format!(" · {}", name),
                        _ => String::new(),
                    };
                    ui.label(
                        egui::RichText::new(format!("GitHub Release: {}{}", rel.tag, asset_info))
                            .size(12.5)
                            .strong()
                            .color(p.ink),
                    );
                    if !rel.notes.trim().is_empty() {
                        ui.add_space(4.0);
                        ui.label(
                            egui::RichText::new(rel.notes.trim())
                                .size(12.0)
                                .color(p.ink_muted),
                        );
                    }
                });
            }

            if self.updater.stage == UpdateStage::Downloading {
                ui.add_space(10.0);
                let frac = self.updater.download_fraction();
                let pct = (frac * 100.0).round() as u32;
                let now_t = ctx.input(|i| i.time);
                let progress_lbl = if self.updater.dl_total_bytes > 0 {
                    format!(
                        "{} / {} ({}%)",
                        format_bytes_mb(self.updater.dl_bytes),
                        format_bytes_mb(self.updater.dl_total_bytes),
                        pct
                    )
                } else {
                    format_bytes_mb(self.updater.dl_bytes)
                };
                ui.horizontal(|ui| {
                    ui.label(egui::RichText::new(tr(lang, "Inapakua update:", "Downloading update:")).size(12.5).strong().color(p.ink));
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        ui.label(egui::RichText::new(progress_lbl).size(12.5).strong().color(p.emerald));
                    });
                });
                ui.add_space(4.0);
                let (bar_r, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 8.0), Sense::hover());
                draw_animated_bar(ui.painter(), bar_r, frac, p.card_low, p.emerald, now_t, 4.0);
            }

            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                if let Some(asset) = self.updater.downloaded.clone() {
                    if self.updater.stage == UpdateStage::ReadyToInstall
                        && primary_button(
                            ui,
                            tr(lang, "Sakinisha & Anzisha Upya", "Install & Restart Now"),
                            p,
                        )
                        .clicked()
                    {
                        if let Err(e) = install_downloaded_update(&asset, ctx) {
                            self.set_err(e);
                        }
                    }
                } else if self.updater.stage == UpdateStage::Available
                    && self
                        .updater
                        .release
                        .as_ref()
                        .and_then(|r| r.download_url.as_ref())
                        .is_some()
                {
                    if primary_button(
                        ui,
                        tr(lang, "Pakua & Sasisha Sasa", "Download & Install Update"),
                        p,
                    )
                    .clicked()
                    {
                        self.updater.start_download(ctx, lang);
                    }
                }

                let busy = self.updater.is_busy();
                if ui
                    .add_enabled(
                        !busy,
                        egui::Button::new(
                            egui::RichText::new(tr(lang, "Angalia Update Sasa", "Check for Updates"))
                                .size(13.0)
                                .strong()
                                .color(p.ink),
                        )
                        .fill(p.card_high)
                        .stroke(Stroke::new(1.0_f32, p.border))
                        .rounding(Rounding::same(10.0))
                        .min_size(Vec2::new(0.0, 34.0)),
                    )
                    .clicked()
                {
                    self.updater.start_check(ctx, lang, false);
                }

                let url = self
                    .updater
                    .release
                    .as_ref()
                    .map(|r| r.html_url.clone())
                    .filter(|u| !u.is_empty())
                    .unwrap_or_else(|| RELEASES_LATEST_URL.to_string());
                if secondary_button(ui, tr(lang, "Fungua GitHub Releases", "Open Releases"), p)
                    .clicked()
                {
                    open_url_in_browser(ctx, &url);
                }
                if secondary_button(ui, tr(lang, "Fungua Folda ya Update", "Open Updates Folder"), p)
                    .clicked()
                {
                    if let Err(e) = open_updates_folder() {
                        self.set_err(e);
                    }
                }
            });

            ui.add_space(10.0);
            ui.label(
                egui::RichText::new(tr(
                    lang,
                    "Mikato ya Kibodi (Shortcuts): Ctrl+1..9 kurasa · Ctrl+D Mandhari · Ctrl+H Ficha Kiasi · Ctrl+L Funga PIN · F5 Onyesha Upya",
                    "Keyboard Shortcuts: Ctrl+1..9 Tabs · Ctrl+D Dark/Light · Ctrl+H Hide Amounts · Ctrl+L Lock PIN · F5 Refresh",
                ))
                .size(11.5)
                .color(p.ink_muted),
            );
        });
    }
}

fn draw_nav_section_label(ui: &mut egui::Ui, label: &str, p: Palette) {
    ui.add_space(8.0);
    ui.label(
        egui::RichText::new(label)
            .size(10.5)
            .strong()
            .color(Color32::from_rgba_unmultiplied(
                p.ink_muted.r(),
                p.ink_muted.g(),
                p.ink_muted.b(),
                175,
            )),
    );
    ui.add_space(4.0);
}

fn draw_sidebar_item(
    ui: &mut egui::Ui,
    active: bool,
    collapsed: bool,
    tab: NavTab,
    label: &str,
    badge: Option<usize>,
    now_t: f64,
    p: Palette,
) -> egui::Response {
    let desired = Vec2::new(ui.available_width(), 36.0);
    let (rect, resp) = ui.allocate_exact_size(desired, Sense::click());
    let hovered = resp.hovered();

    let bg = if active {
        p.card_high
    } else if hovered {
        Color32::from_rgba_unmultiplied(p.card_high.r(), p.card_high.g(), p.card_high.b(), 145)
    } else {
        Color32::TRANSPARENT
    };
    let bd = if active {
        Stroke::new(1.0_f32, p.border)
    } else {
        Stroke::NONE
    };
    let fg = if active || hovered { p.ink } else { p.ink_muted };
    let icon_col = if active {
        p.ink
    } else if hovered {
        p.ink
    } else {
        p.ink_muted
    };

    ui.painter().rect(rect, Rounding::same(10.0), bg, bd);
    if active {
        draw_active_nav_bar(ui.painter(), rect, now_t, p.cherry);
    }

    if collapsed {
        draw_nav_icon(ui.painter(), rect.center(), 14.5, tab, icon_col);
        if let Some(count) = badge {
            if count > 0 {
                ui.painter().circle_filled(
                    Pos2::new(rect.right() - 8.0, rect.top() + 8.0),
                    4.0,
                    p.cherry,
                );
            }
        }
        return resp.on_hover_text(label);
    }

    draw_nav_icon(
        ui.painter(),
        Pos2::new(rect.left() + 18.0, rect.center().y),
        13.5,
        tab,
        icon_col,
    );
    ui.painter().text(
        Pos2::new(rect.left() + 36.0, rect.center().y),
        egui::Align2::LEFT_CENTER,
        label,
        egui::FontId::proportional(13.0),
        fg,
    );

    if let Some(count) = badge {
        if count > 0 {
            let b_center = Pos2::new(rect.right() - 16.0, rect.center().y);
            let b_bg = if active { p.cherry_soft } else { p.card };
            let b_fg = if active { p.cherry } else { p.ink_muted };
            let b_w = if count >= 10 { 24.0 } else { 20.0 };
            let badge_rect = egui::Rect::from_center_size(b_center, Vec2::new(b_w, 19.0));
            ui.painter().rect(
                badge_rect,
                Rounding::same(9.5),
                b_bg,
                Stroke::new(0.8_f32, p.border),
            );
            ui.painter().text(
                badge_rect.center(),
                egui::Align2::CENTER_CENTER,
                format!("{count}"),
                egui::FontId::proportional(10.5),
                b_fg,
            );
        }
    }

    resp
}

impl eframe::App for VaultLedgerApp {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        let lang = self.lang;
        if !self.updater.startup_checked {
            self.updater.startup_checked = true;
            self.updater.start_check(ctx, lang, true);
        }
        self.updater.poll(lang);

        let snap = self.wallet_snapshot();
        let spending_alert = crate::theme::evaluate_spending_alert(
            snap.real_expense_out.cents() as i64,
            snap.operating_income.cents() as i64,
            snap.wallet_balance.cents() as i64,
            self.period == PeriodFilter::LastMonth,
            lang,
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

        // Windows Desktop Keyboard Shortcuts (only when not locked & not typing inside an input)
        if !self.app_locked && !ctx.wants_keyboard_input() {
            let (f5, ctrl_d, ctrl_h, ctrl_l, tab_num) = ctx.input(|i| {
                let ctrl = i.modifiers.ctrl || i.modifiers.command;
                let tab = if ctrl && i.key_pressed(egui::Key::Num1) {
                    Some(NavTab::Dashboard)
                } else if ctrl && i.key_pressed(egui::Key::Num2) {
                    Some(NavTab::Wallet)
                } else if ctrl && i.key_pressed(egui::Key::Num3) {
                    Some(NavTab::Transactions)
                } else if ctrl && i.key_pressed(egui::Key::Num4) {
                    Some(NavTab::Pending)
                } else if ctrl && i.key_pressed(egui::Key::Num5) {
                    Some(NavTab::Bills)
                } else if ctrl && i.key_pressed(egui::Key::Num6) {
                    Some(NavTab::Invoices)
                } else if ctrl && i.key_pressed(egui::Key::Num7) {
                    Some(NavTab::Parties)
                } else if ctrl && i.key_pressed(egui::Key::Num8) {
                    Some(NavTab::Analytics)
                } else if ctrl && i.key_pressed(egui::Key::Num9) {
                    Some(NavTab::Savings)
                } else {
                    None
                };
                (
                    i.key_pressed(egui::Key::F5),
                    ctrl && i.key_pressed(egui::Key::D),
                    ctrl && i.key_pressed(egui::Key::H),
                    ctrl && i.key_pressed(egui::Key::L),
                    tab,
                )
            });
            if f5 {
                self.reload();
                self.set_ok(tr(lang, "Data imeonyeshwa upya.", "Workspace refreshed."));
            }
            if ctrl_d {
                self.theme_mode = match self.theme_mode {
                    DesktopThemeMode::Dark => DesktopThemeMode::Light,
                    DesktopThemeMode::Light => DesktopThemeMode::Dark,
                };
                let _ = self.store.set_pref("theme_mode", self.theme_mode.code());
            }
            if ctrl_h {
                self.hide_amounts = !self.hide_amounts;
            }
            if ctrl_l && self.pin_enabled {
                self.app_locked = true;
                self.pin_unlock_input.clear();
                self.pin_unlock_err.clear();
            }
            if let Some(t) = tab_num {
                self.active_tab = t;
            }
        }

        if self.app_locked {
            egui::CentralPanel::default()
                .frame(egui::Frame::none().fill(p.canvas).inner_margin(Margin::same(24.0)))
                .show(ctx, |ui| {
                    ui.vertical_centered(|ui| {
                        ui.add_space((ui.available_height() * 0.22).max(40.0));
                        card_frame(p).show(ui, |ui| {
                            ui.set_max_width(370.0);
                            ui.horizontal(|ui| {
                                draw_app_brand_icon(ui, 38.0, p.cherry);
                                ui.add_space(4.0);
                                ui.vertical(|ui| {
                                    ui.label(egui::RichText::new("VaultLedger").size(19.0).strong().color(p.ink));
                                    ui.label(
                                        egui::RichText::new(tr(
                                            lang,
                                            "Weka PIN kufungua daftari lako",
                                            "Enter your PIN to unlock workspace",
                                        ))
                                        .size(12.0)
                                        .color(p.ink_muted),
                                    );
                                });
                            });
                            ui.add_space(16.0);
                            let resp = labeled_password(
                                ui,
                                "PIN",
                                &mut self.pin_unlock_input,
                                320.0,
                                "••••",
                                p,
                            );
                            let enter_hit = resp.lost_focus()
                                && ctx.input(|i| i.key_pressed(egui::Key::Enter));
                            ui.add_space(14.0);
                            if primary_button(ui, tr(lang, "Fungua Workspace", "Unlock Workspace"), p).clicked()
                                || enter_hit
                            {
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
                                ui.add_space(10.0);
                                ui.label(
                                    egui::RichText::new(&self.pin_unlock_err)
                                        .size(12.5)
                                        .color(p.crimson),
                                );
                            }
                        });
                    });
                });
            return;
        }

        let screen_w = ctx.screen_rect().width();
        let auto_compact = screen_w < 1040.0;
        let is_compact = self.sidebar_collapsed || auto_compact;
        let sidebar_w = if is_compact { 78.0 } else { 246.0 };

        let pending_badge = {
            let c = self.pending.iter().filter(|x| !x.is_fully_paid()).count();
            (c > 0).then_some(c)
        };
        let bills_badge = {
            let c = self.bills.iter().filter(|b| !b.paid).count();
            (c > 0).then_some(c)
        };
        let invoices_badge = {
            let c = self.invoices.iter().filter(|inv| !inv.is_paid()).count();
            (c > 0).then_some(c)
        };
        let trash_count = (!self.deleted_records.is_empty()).then_some(self.deleted_records.len());

        // Left Floating Rounded Sidebar Card (matching modern Obsidian desktop shell)
        egui::SidePanel::left("nav_sidebar")
            .resizable(false)
            .exact_width(sidebar_w)
            .frame(
                egui::Frame::none()
                    .fill(p.canvas)
                    .inner_margin(Margin::symmetric(8.0, 10.0)),
            )
            .show(ctx, |ui| {
                egui::Frame::none()
                    .fill(p.card_low)
                    .stroke(Stroke::new(1.0_f32, p.border))
                    .rounding(Rounding::same(18.0))
                    .inner_margin(Margin::symmetric(if is_compact { 6.0 } else { 12.0 }, 14.0))
                    .show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.set_min_height(ui.available_height());
                        if is_compact {
                            ui.vertical_centered(|ui| {
                                draw_app_brand_icon(ui, 32.0, p.cherry);
                                ui.add_space(6.0);
                                if !auto_compact
                                    && compact_action_btn(ui, "»", p.ink_muted, p.card, p.border_soft)
                                        .on_hover_text(tr(lang, "Panua Menyu", "Expand Sidebar"))
                                        .clicked()
                                {
                                    self.sidebar_collapsed = false;
                                }
                            });
                            ui.add_space(8.0);
                            egui::Frame::none()
                                .fill(p.card)
                                .stroke(Stroke::new(1.0_f32, p.border_soft))
                                .rounding(Rounding::same(10.0))
                                .inner_margin(Margin::symmetric(4.0, 8.0))
                                .show(ui, |ui| {
                                    ui.vertical_centered(|ui| {
                                        let (dot_rect, r) = ui.allocate_exact_size(Vec2::splat(10.0), Sense::hover());
                                        draw_pulse_dot(
                                            ui.painter(),
                                            dot_rect.center(),
                                            3.6,
                                            now_t,
                                            if snap.wallet_balance.cents() >= 0 { p.emerald } else { p.crimson },
                                        );
                                        r.on_hover_text(format!(
                                            "{}: {}",
                                            tr(lang, "Salio la Wallet", "Wallet Balance"),
                                            format_money_cents(
                                                self.motion.animated_balance_cents(),
                                                &self.currency,
                                                self.hide_amounts
                                            )
                                        ));
                                    });
                                });
                            ui.add_space(10.0);
                        } else {
                            // Brand Lockup
                            ui.horizontal(|ui| {
                                draw_app_brand_icon(ui, 32.0, p.cherry);
                                ui.add_space(3.0);
                                ui.vertical(|ui| {
                                    ui.label(egui::RichText::new("VaultLedger").size(16.5).strong().color(p.ink));
                                    let subtitle = if !self.profile.business_name.trim().is_empty() {
                                        self.profile.business_name.clone()
                                    } else {
                                        format!("Windows x64 · v{}", env!("CARGO_PKG_VERSION"))
                                    };
                                    ui.add(
                                        egui::Label::new(
                                            egui::RichText::new(subtitle).size(10.8).color(p.ink_muted),
                                        )
                                        .truncate(),
                                    );
                                });
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    if compact_action_btn(ui, "«", p.ink_muted, p.card, p.border_soft)
                                        .on_hover_text(tr(lang, "Kunja Menyu", "Collapse Sidebar"))
                                        .clicked()
                                    {
                                        self.sidebar_collapsed = true;
                                    }
                                });
                            });
                            ui.add_space(12.0);

                            // Live Wallet Truth Card inside Sidebar
                            egui::Frame::none()
                                .fill(p.card)
                                .stroke(Stroke::new(1.0_f32, p.border_soft))
                                .rounding(Rounding::same(13.0))
                                .inner_margin(Margin::symmetric(12.0, 10.0))
                                .show(ui, |ui| {
                                    ui.set_width(ui.available_width());
                                    ui.horizontal(|ui| {
                                        let (dot_rect, _) = ui.allocate_exact_size(Vec2::splat(9.0), Sense::hover());
                                        draw_pulse_dot(
                                            ui.painter(),
                                            dot_rect.center(),
                                            3.1,
                                            now_t,
                                            if snap.wallet_balance.cents() >= 0 { p.emerald } else { p.crimson },
                                        );
                                        ui.label(
                                            egui::RichText::new(tr(lang, "SALIO LA WALLET", "WALLET BALANCE"))
                                                .size(10.0)
                                                .strong()
                                                .color(p.ink_muted),
                                        );
                                    });
                                    ui.add_space(3.0);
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
                            ui.add_space(8.0);
                        }

                        egui::ScrollArea::vertical().show(ui, |ui| {
                            if !is_compact {
                                draw_nav_section_label(ui, tr(lang, "MUHTASARI", "OVERVIEW"), p);
                            }
                            for (tab, label) in [
                                (NavTab::Dashboard, tr(lang, "Mwanzo", "Dashboard")),
                                (NavTab::Wallet, tr(lang, "Wallet & Transfer", "Wallet & Transfer")),
                                (NavTab::Transactions, tr(lang, "Ledger (Miamala)", "Ledger")),
                            ] {
                                if draw_sidebar_item(ui, self.active_tab == tab, is_compact, tab, label, None, now_t, p).clicked() {
                                    self.active_tab = tab;
                                }
                                ui.add_space(2.0);
                            }

                            if !is_compact {
                                draw_nav_section_label(ui, tr(lang, "BIASHARA", "OPERATIONS"), p);
                            } else {
                                ui.add_space(6.0);
                            }
                            for (tab, label, badge) in [
                                (NavTab::Pending, tr(lang, "Zinazosubiri", "Pending"), pending_badge),
                                (NavTab::Bills, tr(lang, "Bili", "Bills"), bills_badge),
                                (NavTab::Invoices, tr(lang, "Ankara", "Invoices"), invoices_badge),
                                (NavTab::Parties, tr(lang, "Wateja & Wadai", "Parties"), None),
                            ] {
                                if draw_sidebar_item(ui, self.active_tab == tab, is_compact, tab, label, badge, now_t, p).clicked() {
                                    self.active_tab = tab;
                                }
                                ui.add_space(2.0);
                            }

                            if !is_compact {
                                draw_nav_section_label(ui, tr(lang, "AKIBA & TAKWIMU", "VAULT & INSIGHTS"), p);
                            } else {
                                ui.add_space(6.0);
                            }
                            for (tab, label) in [
                                (NavTab::Analytics, tr(lang, "Takwimu & Kategoria", "Analytics")),
                                (NavTab::Savings, tr(lang, "Akiba", "Savings")),
                                (NavTab::NetworkFees, tr(lang, "Makato ya Mtandao", "Network Fees")),
                            ] {
                                if draw_sidebar_item(ui, self.active_tab == tab, is_compact, tab, label, None, now_t, p).clicked() {
                                    self.active_tab = tab;
                                }
                                ui.add_space(2.0);
                            }

                            if !is_compact {
                                draw_nav_section_label(ui, tr(lang, "MFUMO", "SYSTEM"), p);
                            } else {
                                ui.add_space(6.0);
                            }
                            if draw_sidebar_item(
                                ui,
                                self.active_tab == NavTab::Trash,
                                is_compact,
                                NavTab::Trash,
                                tr(lang, "Kikapu (Trash)", "Trash"),
                                trash_count,
                                now_t,
                                p,
                            )
                            .clicked()
                            {
                                self.active_tab = NavTab::Trash;
                            }
                            ui.add_space(2.0);
                            if draw_sidebar_item(
                                ui,
                                self.active_tab == NavTab::Settings,
                                is_compact,
                                NavTab::Settings,
                                tr(lang, "Mipangilio", "Settings"),
                                if self.updater.has_newer_update() {
                                    Some(1)
                                } else {
                                    None
                                },
                                now_t,
                                p,
                            )
                            .clicked()
                            {
                                self.active_tab = NavTab::Settings;
                            }
                        });
                    });
            });

        // Clean Floating Top Action Header Bar (Period filter tray + Right pill & circle utilities)
        let bar_pad_x = if screen_w < 720.0 { 10.0 } else { 18.0 };
        egui::TopBottomPanel::top("top_bar")
            .frame(
                egui::Frame::none()
                    .fill(p.canvas)
                    .inner_margin(Margin::symmetric(bar_pad_x, 10.0)),
            )
            .show(ctx, |ui| {
                ui.horizontal_wrapped(|ui| {
                    seg_tray_frame(p).show(ui, |ui| {
                        ui.horizontal(|ui| {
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
                                if seg_pill(ui, self.period == pf, lbl, p).clicked() {
                                    self.period = pf;
                                }
                            }
                        });
                    });

                    if self.period == PeriodFilter::LastMonth {
                        let cur_month = self.selected_past_month.clone();
                        egui::ComboBox::from_id_salt("past_month_sel")
                            .selected_text(cur_month)
                            .width(105.0)
                            .show_ui(ui, |ui| {
                                for m in &self.past_months {
                                    ui.selectable_value(&mut self.selected_past_month, m.clone(), m);
                                }
                            });
                    }

                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        // Business Avatar Initials Circle
                        let biz_init: String = {
                            let raw = self.profile.business_name.trim();
                            let ch: String = raw
                                .chars()
                                .filter(|c| c.is_alphanumeric())
                                .take(2)
                                .collect();
                            if ch.is_empty() {
                                "VL".to_string()
                            } else {
                                ch.to_uppercase()
                            }
                        };
                        let biz_tip = if self.profile.business_name.trim().is_empty() {
                            tr(lang, "Wasifu wa Biashara & Mipangilio", "Business Profile & Settings")
                        } else {
                            self.profile.business_name.trim()
                        };
                        if icon_circle_btn(
                            ui,
                            "top_avatar",
                            32.0,
                            Color32::from_rgb(0xF5, 0x9E, 0x0B),
                            Color32::from_rgb(0xFB, 0xBF, 0x24),
                            biz_tip,
                            |painter, center| {
                                painter.text(
                                    center,
                                    egui::Align2::CENTER_CENTER,
                                    &biz_init,
                                    egui::FontId::proportional(11.5),
                                    Color32::from_rgb(0x14, 0x16, 0x1D),
                                );
                            },
                        )
                        .clicked()
                        {
                            self.active_tab = NavTab::Settings;
                        }

                        // Lock PIN circular control
                        if self.pin_enabled
                            && icon_circle_btn(
                                ui,
                                "top_lock",
                                32.0,
                                p.card_high,
                                p.border,
                                tr(lang, "Funga PIN (Ctrl+L)", "Lock Workspace (Ctrl+L)"),
                                |painter, center| {
                                    let st = Stroke::new(1.5_f32, p.ink);
                                    let body = egui::Rect::from_center_size(
                                        Pos2::new(center.x, center.y + 2.5),
                                        Vec2::new(11.0, 8.5),
                                    );
                                    painter.rect_stroke(body, Rounding::same(2.0), st);
                                    painter.circle_stroke(Pos2::new(center.x, center.y - 3.0), 3.3, st);
                                },
                            )
                            .clicked()
                        {
                            self.app_locked = true;
                            self.pin_unlock_input.clear();
                            self.pin_unlock_err.clear();
                        }

                        // Language circle button (SW / EN)
                        let lang_code = if self.lang == AppLanguage::Sw { "SW" } else { "EN" };
                        if icon_circle_btn(
                            ui,
                            "top_lang",
                            32.0,
                            p.card_high,
                            p.border,
                            tr(lang, "Badili Lugha (SW / EN)", "Switch Language (SW / EN)"),
                            |painter, center| {
                                painter.text(
                                    center,
                                    egui::Align2::CENTER_CENTER,
                                    lang_code,
                                    egui::FontId::proportional(10.5),
                                    p.ink,
                                );
                            },
                        )
                        .clicked()
                        {
                            self.lang = match self.lang {
                                AppLanguage::Sw => AppLanguage::En,
                                AppLanguage::En => AppLanguage::Sw,
                            };
                            let _ = self.store.set_pref("language", self.lang.code());
                        }

                        // Dark / Light circular theme toggle
                        let theme_tip = if self.theme_mode == DesktopThemeMode::Dark {
                            tr(lang, "Mandhari ya Mwanga (Ctrl+D)", "Light Theme (Ctrl+D)")
                        } else {
                            tr(lang, "Mandhari ya Giza (Ctrl+D)", "Dark Theme (Ctrl+D)")
                        };
                        let is_dark = self.theme_mode == DesktopThemeMode::Dark;
                        if icon_circle_btn(
                            ui,
                            "top_theme",
                            32.0,
                            p.card_high,
                            p.border,
                            theme_tip,
                            |painter, center| {
                                if is_dark {
                                    // Crisp crescent / sun ring
                                    painter.circle_stroke(center, 5.2, Stroke::new(1.5_f32, p.amber));
                                    painter.circle_filled(center, 2.2, p.amber);
                                } else {
                                    painter.circle_filled(center, 5.0, p.ink);
                                    painter.circle_filled(Pos2::new(center.x + 2.5, center.y - 2.0), 3.6, p.card_high);
                                }
                            },
                        )
                        .clicked()
                        {
                            self.theme_mode = match self.theme_mode {
                                DesktopThemeMode::Dark => DesktopThemeMode::Light,
                                DesktopThemeMode::Light => DesktopThemeMode::Dark,
                            };
                            let _ = self.store.set_pref("theme_mode", self.theme_mode.code());
                        }

                        // Privacy Mask Hide/Show circular button
                        let is_masked = self.hide_amounts;
                        if icon_circle_btn(
                            ui,
                            "top_mask",
                            32.0,
                            p.card_high,
                            p.border,
                            if is_masked {
                                tr(lang, "Onyesha Kiasi (Ctrl+H)", "Show Amounts (Ctrl+H)")
                            } else {
                                tr(lang, "Ficha Kiasi (Ctrl+H)", "Hide Amounts (Ctrl+H)")
                            },
                            |painter, center| {
                                let st = Stroke::new(1.5_f32, if is_masked { p.amber } else { p.ink });
                                painter.circle_stroke(center, 5.2, st);
                                painter.circle_filled(center, 2.0, if is_masked { p.amber } else { p.ink });
                                if is_masked {
                                    painter.line_segment(
                                        [Pos2::new(center.x - 6.0, center.y + 6.0), Pos2::new(center.x + 6.0, center.y - 6.0)],
                                        st,
                                    );
                                }
                            },
                        )
                        .clicked()
                        {
                            self.hide_amounts = !self.hide_amounts;
                        }

                        // PDF Statement pill button
                        if ui
                            .add(
                                egui::Button::new(egui::RichText::new("PDF").size(12.0).strong().color(p.ink))
                                    .fill(p.card_high)
                                    .stroke(Stroke::new(1.0_f32, p.border))
                                    .rounding(Rounding::same(16.0))
                                    .min_size(Vec2::new(0.0, 32.0)),
                            )
                            .on_hover_text(tr(lang, "Hamisha Taarifa ya Fedha (PDF)", "Export Financial Statement (PDF)"))
                            .clicked()
                        {
                            self.export_statement_pdf(&snap);
                        }

                        // High-Contrast Pill Primary CTA (+ New Entry)
                        let (cta_bg, cta_fg) = if p.is_dark {
                            (Color32::from_rgb(0xF4, 0xF5, 0xF7), Color32::from_rgb(0x10, 0x11, 0x15))
                        } else {
                            (Color32::from_rgb(0x11, 0x14, 0x1D), Color32::WHITE)
                        };
                        if ui
                            .add(
                                egui::Button::new(
                                    egui::RichText::new(tr(lang, "+ Muamala", "+ New Entry"))
                                        .size(12.5)
                                        .strong()
                                        .color(cta_fg),
                                )
                                .fill(cta_bg)
                                .stroke(Stroke::NONE)
                                .rounding(Rounding::same(16.0))
                                .min_size(Vec2::new(0.0, 32.0)),
                            )
                            .on_hover_text(tr(lang, "Sajili Muamala Mpya", "Record New Ledger Entry"))
                            .clicked()
                        {
                            self.active_tab = NavTab::Transactions;
                        }
                    });
                });
            });

        // Floating Centered Bottom Launcher Dock Capsule (must come before CentralPanel)
        egui::TopBottomPanel::bottom("bottom_dock")
            .frame(
                egui::Frame::none()
                    .fill(p.canvas)
                    .inner_margin(Margin::symmetric(12.0, 8.0)),
            )
            .show(ctx, |ui| {
                let avail_w = ui.available_width();
                let show_live_pill = avail_w >= 620.0;
                let dock_w_id = ui.id().with("bottom_dock_capsule_w").with(show_live_pill);
                let fallback_w = if show_live_pill { 560.0 } else { 400.0 };
                let last_w = ctx.data(|d| d.get_temp::<f32>(dock_w_id)).unwrap_or(fallback_w);
                let left_pad = ((avail_w - last_w) * 0.5).max(0.0);

                ui.horizontal(|ui| {
                    ui.add_space(left_pad);
                    let cap_resp = egui::Frame::none()
                        .fill(if p.is_dark {
                            Color32::from_rgb(0x1B, 0x1D, 0x25)
                        } else {
                            p.card
                        })
                        .stroke(Stroke::new(1.0_f32, p.border))
                        .rounding(Rounding::same(26.0))
                        .inner_margin(Margin::symmetric(12.0, 5.0))
                        .show(ui, |ui| {
                            ui.horizontal(|ui| {
                                ui.spacing_mut().item_spacing.x = 6.0;
                                let dock_items = [
                                    (NavTab::Dashboard, Color32::from_rgb(0x3B, 0x82, 0xF6), tr(lang, "Mwanzo", "Dashboard")),
                                    (NavTab::Wallet, Color32::from_rgb(0x10, 0xB9, 0x81), tr(lang, "Wallet & Transfer", "Wallet & Transfer")),
                                    (NavTab::Transactions, Color32::from_rgb(0x63, 0x66, 0xF1), tr(lang, "Ledger (Miamala)", "Ledger")),
                                    (NavTab::Pending, Color32::from_rgb(0xF5, 0x9E, 0x0B), tr(lang, "Zinazosubiri", "Pending")),
                                    (NavTab::Bills, Color32::from_rgb(0xF4, 0x3F, 0x5E), tr(lang, "Bili", "Bills")),
                                    (NavTab::Invoices, Color32::from_rgb(0x8B, 0x5C, 0xF6), tr(lang, "Ankara", "Invoices")),
                                    (NavTab::Analytics, Color32::from_rgb(0x14, 0xB8, 0xA6), tr(lang, "Takwimu", "Analytics")),
                                    (NavTab::Savings, Color32::from_rgb(0x06, 0xB6, 0xD4), tr(lang, "Akiba", "Savings")),
                                ];
                                for (tab, bg_col, tip) in dock_items {
                                    if dock_tab_circle(ui, self.active_tab == tab, tab, bg_col, tip, p).clicked() {
                                        self.active_tab = tab;
                                    }
                                }

                                if show_live_pill {
                                    let (div_r, _) = ui.allocate_exact_size(Vec2::new(6.0, 22.0), Sense::hover());
                                    ui.painter().line_segment(
                                        [
                                            Pos2::new(div_r.center().x, div_r.top() + 2.0),
                                            Pos2::new(div_r.center().x, div_r.bottom() - 2.0),
                                        ],
                                        Stroke::new(1.0_f32, p.border),
                                    );
                                    let live_resp = egui::Frame::none()
                                        .fill(p.card_low)
                                        .stroke(Stroke::new(1.0_f32, p.border_soft))
                                        .rounding(Rounding::same(16.0))
                                        .inner_margin(Margin::symmetric(12.0, 5.0))
                                        .show(ui, |ui| {
                                            ui.horizontal(|ui| {
                                                let (dot_r, _) = ui.allocate_exact_size(Vec2::splat(9.0), Sense::hover());
                                                let bal_ok = snap.wallet_balance.cents() >= 0;
                                                draw_pulse_dot(
                                                    ui.painter(),
                                                    dot_r.center(),
                                                    3.1,
                                                    now_t,
                                                    if bal_ok { p.emerald } else { p.crimson },
                                                );
                                                ui.vertical(|ui| {
                                                    ui.set_max_width(126.0);
                                                    ui.spacing_mut().item_spacing.y = 0.0;
                                                    ui.label(
                                                        egui::RichText::new(format_money_cents(
                                                            self.motion.animated_balance_cents(),
                                                            &self.currency,
                                                            self.hide_amounts,
                                                        ))
                                                        .size(11.5)
                                                        .strong()
                                                        .color(p.ink),
                                                    );
                                                    let sub = if !self.profile.business_name.trim().is_empty() {
                                                        self.profile.business_name.trim()
                                                    } else {
                                                        "VaultLedger Live"
                                                    };
                                                    ui.add(
                                                        egui::Label::new(
                                                            egui::RichText::new(sub)
                                                                .size(9.5)
                                                                .color(p.ink_muted),
                                                        )
                                                        .truncate(),
                                                    );
                                                });
                                            });
                                        })
                                        .response
                                        .interact(Sense::click())
                                        .on_hover_text(tr(lang, "Fungua Wallet", "Open Wallet"));
                                    if live_resp.clicked() {
                                        self.active_tab = NavTab::Wallet;
                                    }
                                }

                                let (div2_r, _) = ui.allocate_exact_size(Vec2::new(6.0, 22.0), Sense::hover());
                                ui.painter().line_segment(
                                    [
                                        Pos2::new(div2_r.center().x, div2_r.top() + 2.0),
                                        Pos2::new(div2_r.center().x, div2_r.bottom() - 2.0),
                                    ],
                                    Stroke::new(1.0_f32, p.border),
                                );

                                if dock_tab_circle(
                                    ui,
                                    self.active_tab == NavTab::Settings,
                                    NavTab::Settings,
                                    Color32::from_rgb(0x47, 0x55, 0x69),
                                    tr(lang, "Mipangilio", "Settings"),
                                    p,
                                )
                                .clicked()
                                {
                                    self.active_tab = NavTab::Settings;
                                }
                            });
                        });
                    ctx.data_mut(|d| d.insert_temp(dock_w_id, cap_resp.response.rect.width()));
                });
            });

        // Main Workspace (fluid responsive max-width up to 1360px for widescreen dashboards)
        let central_pad = if screen_w < 720.0 { 12.0 } else { 22.0 };
        egui::CentralPanel::default()
            .frame(egui::Frame::none().fill(p.canvas).inner_margin(Margin::symmetric(central_pad, 18.0)))
            .show(ctx, |ui| {
                let avail = ui.available_width();
                let max_w = 1360.0_f32.min(avail);
                let side_pad = ((avail - max_w) * 0.5).max(0.0);

                egui::Frame::none()
                    .inner_margin(Margin::symmetric(side_pad, 0.0))
                    .show(ui, |ui| {
                        ui.set_width(max_w);

                        if self.updater.has_newer_update() {
                            egui::Frame::none()
                                .fill(p.emerald_soft)
                                .stroke(Stroke::new(1.0_f32, p.emerald_border))
                                .rounding(Rounding::same(12.0))
                                .inner_margin(Margin::symmetric(16.0, 10.0))
                                .show(ui, |ui| {
                                    ui.horizontal(|ui| {
                                        let (dot_r, _) = ui.allocate_exact_size(Vec2::splat(9.0), Sense::hover());
                                        draw_pulse_dot(ui.painter(), dot_r.center(), 3.2, now_t, p.emerald);
                                        let tag_lbl = self
                                            .updater
                                            .release
                                            .as_ref()
                                            .map(|r| r.tag.as_str())
                                            .unwrap_or("New");
                                        let banner_txt = match self.updater.stage {
                                            UpdateStage::Downloading => format!(
                                                "{} ({})",
                                                tr(lang, "Inapakua update ya Windows", "Downloading Windows update"),
                                                tag_lbl
                                            ),
                                            UpdateStage::ReadyToInstall => format!(
                                                "{} ({})",
                                                tr(lang, "Update mpya iko tayari kusakinishwa", "New update ready to install"),
                                                tag_lbl
                                            ),
                                            _ => format!(
                                                "{}: {} (v{} → {})",
                                                tr(lang, "Toleo jipya la VaultLedger lipo", "New VaultLedger update available"),
                                                tag_lbl,
                                                env!("CARGO_PKG_VERSION"),
                                                tag_lbl
                                            ),
                                        };
                                        ui.label(egui::RichText::new(banner_txt).size(13.0).strong().color(p.emerald));
                                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                            if let Some(asset) = self.updater.downloaded.clone() {
                                                if self.updater.stage == UpdateStage::ReadyToInstall
                                                    && compact_action_btn(
                                                        ui,
                                                        tr(lang, "Sakinisha Sasa →", "Install & Restart →"),
                                                        Color32::WHITE,
                                                        p.emerald,
                                                        p.emerald,
                                                    )
                                                    .clicked()
                                                {
                                                    if let Err(e) = install_downloaded_update(&asset, ctx) {
                                                        self.set_err(e);
                                                    }
                                                }
                                            } else if self.updater.stage == UpdateStage::Available {
                                                let has_dl = self
                                                    .updater
                                                    .release
                                                    .as_ref()
                                                    .and_then(|r| r.download_url.as_ref())
                                                    .is_some();
                                                if has_dl {
                                                    if compact_action_btn(
                                                        ui,
                                                        tr(lang, "Pakua & Sasisha", "Download & Install"),
                                                        Color32::WHITE,
                                                        p.emerald,
                                                        p.emerald,
                                                    )
                                                    .clicked()
                                                    {
                                                        self.updater.start_download(ctx, lang);
                                                    }
                                                } else if compact_action_btn(
                                                    ui,
                                                    tr(lang, "Angalia Release →", "View Release →"),
                                                    p.emerald,
                                                    p.card,
                                                    p.emerald_border,
                                                )
                                                .clicked()
                                                {
                                                    let url = self
                                                        .updater
                                                        .release
                                                        .as_ref()
                                                        .map(|r| r.html_url.as_str())
                                                        .unwrap_or(RELEASES_LATEST_URL);
                                                    open_url_in_browser(ctx, url);
                                                }
                                            }
                                            if compact_action_btn(
                                                ui,
                                                tr(lang, "Maelezo", "Details"),
                                                p.emerald,
                                                p.card,
                                                p.emerald_border,
                                            )
                                            .clicked()
                                            {
                                                self.active_tab = NavTab::Settings;
                                            }
                                        });
                                    });
                                    if self.updater.stage == UpdateStage::Downloading {
                                        let frac = self.updater.download_fraction();
                                        let pct = (frac * 100.0).round() as u32;
                                        ui.add_space(6.0);
                                        ui.horizontal(|ui| {
                                            ui.label(
                                                egui::RichText::new(format!(
                                                    "{} / {} ({}%)",
                                                    format_bytes_mb(self.updater.dl_bytes),
                                                    format_bytes_mb(self.updater.dl_total_bytes),
                                                    pct
                                                ))
                                                .size(11.5)
                                                .strong()
                                                .color(p.emerald),
                                            );
                                        });
                                        ui.add_space(3.0);
                                        let (bar_r, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 6.0), Sense::hover());
                                        draw_animated_bar(ui.painter(), bar_r, frac, p.card, p.emerald, now_t, 3.0);
                                    }
                                });
                            ui.add_space(10.0);
                        }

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
                                .inner_margin(Margin::symmetric(16.0, 10.0))
                                .show(ui, |ui| {
                                    ui.horizontal(|ui| {
                                        let (dot_r, _) = ui.allocate_exact_size(Vec2::splat(9.0), Sense::hover());
                                        draw_pulse_dot(ui.painter(), dot_r.center(), 3.2, now_t, ink);
                                        ui.label(egui::RichText::new(&spending_alert.headline).size(13.0).strong().color(ink));
                                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                            if compact_action_btn(
                                                ui,
                                                tr(lang, "Kagua Ledger →", "Review Ledger →"),
                                                ink,
                                                p.card,
                                                bd,
                                            )
                                            .clicked()
                                            {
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
                                .inner_margin(Margin::symmetric(14.0, 9.0))
                                .show(ui, |ui| {
                                    ui.horizontal(|ui| {
                                        ui.label(egui::RichText::new(&msg).size(13.0).strong().color(ink));
                                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                            if compact_action_btn(ui, "×", ink, Color32::TRANSPARENT, Color32::TRANSPARENT).clicked() {
                                                self.status_msg = None;
                                            }
                                        });
                                    });
                                });
                            ui.add_space(10.0);
                        }

                        egui::ScrollArea::vertical().show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            if enter_p < 0.999 {
                                ui.add_space((1.0 - enter_p) * 10.0);
                            }
                            match self.active_tab {
                                NavTab::Dashboard => self.draw_dashboard(ui, &snap, enter_p, p),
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
                                NavTab::Settings => self.draw_settings(ui, ctx, &snap, p),
                            }
                            ui.add_space(28.0);
                        });
                    });
            });
    }
}

fn reveal_exe_in_explorer() -> Result<(), String> {
    #[cfg(target_os = "windows")]
    {
        let exe = std::env::current_exe().map_err(|e| e.to_string())?;
        std::process::Command::new("explorer.exe")
            .arg(format!("/select,{}", exe.display()))
            .spawn()
            .map_err(|e| e.to_string())?;
        Ok(())
    }
    #[cfg(not(target_os = "windows"))]
    {
        Err("Available on Windows only.".into())
    }
}
