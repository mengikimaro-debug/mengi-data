use std::collections::BTreeMap;
use std::fs;
use std::sync::mpsc;

use egui::{Color32, Margin, Rounding, Sense, Stroke, Vec2};
use vaultledger_core::{compute_invoice_breakdown, is_date_in_period, FlowKind, Money};

use crate::app::{PendingFilter, TxnFilterMode, VaultLedgerApp};
use crate::models::{
    format_compact_cents, format_money_cents, parse_major_to_cents, tr, AppLanguage, BillRecord,
    DesktopThemeMode, InvoiceRecord, NavTab, PendingRecord, SavingsLogRecord, CURRENCIES,
    PAYMENT_CHANNELS,
};
use crate::storage::VaultStorage;
use crate::theme::{card_frame, Palette};

pub(crate) const RELEASES_LATEST_URL: &str =
    "https://github.com/mengikimaro-debug/mengi-data/releases/latest";
const RELEASES_API_URL: &str =
    "https://api.github.com/repos/mengikimaro-debug/mengi-data/releases/latest";

pub(crate) fn pill(ui: &mut egui::Ui, text: &str, ink: Color32, bg: Color32, border: Color32) {
    egui::Frame::none()
        .fill(bg)
        .stroke(Stroke::new(1.0_f32, border))
        .rounding(Rounding::same(12.0))
        .inner_margin(Margin::symmetric(9.0, 3.0))
        .show(ui, |ui| {
            ui.label(egui::RichText::new(text).size(11.0).strong().color(ink));
        });
}

pub(crate) fn channel_picker(ui: &mut egui::Ui, id: &str, selected: &mut String) {
    let current = selected.clone();
    egui::ComboBox::from_id_salt(id)
        .selected_text(current)
        .width(120.0)
        .show_ui(ui, |ui| {
            for &ch in PAYMENT_CHANNELS {
                ui.selectable_value(selected, ch.to_string(), ch);
            }
        });
}

pub(crate) fn open_url_in_browser(ctx: &egui::Context, url: &str) {
    #[cfg(target_os = "windows")]
    {
        let _ = std::process::Command::new("cmd")
            .args(["/C", "start", "", url])
            .spawn();
    }
    #[cfg(not(target_os = "windows"))]
    {
        ctx.open_url(egui::OpenUrl::new_tab(url));
    }
    let _ = ctx;
}

impl VaultLedgerApp {
    pub(crate) fn draw_pending(&mut self, ui: &mut egui::Ui, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let today_iso = self.today_iso.clone();

        // Totals strip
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

        ui.columns(3, |cols| {
            card_frame(p).show(&mut cols[0], |ui| {
                ui.label(
                    egui::RichText::new(tr(lang, "Pesa Zinazosubiriwa (Kuingia)", "Pending Incoming"))
                        .size(11.5)
                        .color(p.ink_muted),
                );
                ui.label(
                    egui::RichText::new(format_money_cents(inc_open, &currency, masked))
                        .size(20.0)
                        .strong()
                        .color(p.emerald),
                );
            });
            card_frame(p).show(&mut cols[1], |ui| {
                ui.label(
                    egui::RichText::new(tr(lang, "Madeni / Kulipa (Kutoka)", "Pending Outgoing"))
                        .size(11.5)
                        .color(p.ink_muted),
                );
                ui.label(
                    egui::RichText::new(format_money_cents(out_open, &currency, masked))
                        .size(20.0)
                        .strong()
                        .color(p.crimson),
                );
            });
            card_frame(p).show(&mut cols[2], |ui| {
                ui.label(
                    egui::RichText::new(tr(lang, "Zimechelewa", "Overdue"))
                        .size(11.5)
                        .color(p.ink_muted),
                );
                ui.label(
                    egui::RichText::new(format!("{overdue_cnt}"))
                        .size(20.0)
                        .strong()
                        .color(if overdue_cnt > 0 { p.amber } else { p.ink }),
                );
            });
        });

        ui.add_space(12.0);

        // Add Pending Entry Form
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(
                egui::RichText::new(tr(lang, "Ongeza Muamala Unaongojea", "Add Pending Entry"))
                    .size(15.0)
                    .strong(),
            );
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                ui.selectable_value(&mut self.p_is_income, true, tr(lang, "Kuingia", "Incoming"));
                ui.selectable_value(&mut self.p_is_income, false, tr(lang, "Kutoka", "Outgoing"));
                ui.add(
                    egui::TextEdit::singleline(&mut self.p_party)
                        .desired_width(150.0)
                        .hint_text(tr(lang, "Jina / Mteja", "Party / Customer")),
                );
                ui.add(
                    egui::TextEdit::singleline(&mut self.p_phone)
                        .desired_width(115.0)
                        .hint_text(tr(lang, "Simu", "Phone")),
                );
                ui.add(
                    egui::TextEdit::singleline(&mut self.p_amount)
                        .desired_width(110.0)
                        .hint_text(tr(lang, "Kiasi", "Amount")),
                );
                ui.add(
                    egui::TextEdit::singleline(&mut self.p_paid)
                        .desired_width(95.0)
                        .hint_text(tr(lang, "Limelipwa", "Paid")),
                );
                channel_picker(ui, "p_chan", &mut self.p_channel);
            });
            ui.add_space(6.0);
            ui.horizontal_wrapped(|ui| {
                ui.add(
                    egui::TextEdit::singleline(&mut self.p_category)
                        .desired_width(130.0)
                        .hint_text(tr(lang, "Kategoria", "Category")),
                );
                ui.add(
                    egui::TextEdit::singleline(&mut self.p_location)
                        .desired_width(120.0)
                        .hint_text(tr(lang, "Mahali", "Location")),
                );
                ui.add(
                    egui::TextEdit::singleline(&mut self.p_expected_date)
                        .desired_width(105.0)
                        .hint_text("YYYY-MM-DD"),
                );
                ui.add(
                    egui::TextEdit::singleline(&mut self.p_note)
                        .desired_width(165.0)
                        .hint_text(tr(lang, "Maelezo", "Note")),
                );
                if ui.button(tr(lang, "Hifadhi", "Save")).clicked() {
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

        ui.add_space(12.0);

        // Filter & Search bar
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                ui.add(
                    egui::TextEdit::singleline(&mut self.p_search)
                        .desired_width(200.0)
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
                    ui.selectable_value(&mut self.p_filter, mode, label);
                }
            });

            ui.add_space(10.0);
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
                ui.label(
                    egui::RichText::new(tr(lang, "Hakuna rekodi.", "No pending items."))
                        .color(p.ink_muted),
                );
            }

            let mut delete_id: Option<i64> = None;
            let mut full_pay_id: Option<(i64, i64)> = None;
            let mut partial_pay_req: Option<(i64, i64)> = None;

            for item in &filtered {
                let rem = item.remaining_cents();
                let overdue = item.is_overdue(&today_iso);
                let accent = if item.is_income { p.emerald } else { p.crimson };

                ui.separator();
                ui.horizontal(|ui| {
                    let (bar, _) = ui.allocate_exact_size(Vec2::new(3.0, 44.0), Sense::hover());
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
                            pill(ui, &item.channel, p.ink_muted, p.card_low, p.border);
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
                    });

                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.small_button("🗑").clicked() {
                            delete_id = Some(item.id);
                        }
                        if !item.is_fully_paid() {
                            if ui.small_button(tr(lang, "Lipa yote", "Mark paid")).clicked() {
                                full_pay_id = Some((item.id, rem));
                            }
                            if ui.small_button(tr(lang, "Sehemu", "Partial")).clicked() {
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
                                    .size(11.0)
                                    .color(p.amber),
                                );
                            }
                        });
                    });
                });

                if self.p_pay_target_id == Some(item.id) && !item.is_fully_paid() {
                    ui.horizontal(|ui| {
                        ui.add_space(16.0);
                        ui.add(
                            egui::TextEdit::singleline(&mut self.p_pay_amount)
                                .desired_width(120.0)
                                .hint_text(tr(lang, "Kiasi kilicholipwa", "Payment amount")),
                        );
                        if ui.small_button(tr(lang, "Thibitisha", "Apply")).clicked() {
                            if let Some(add) = parse_major_to_cents(&self.p_pay_amount) {
                                if add > 0 {
                                    partial_pay_req = Some((item.id, add));
                                }
                            }
                        }
                        if ui.small_button(tr(lang, "Ghairi", "Cancel")).clicked() {
                            self.p_pay_target_id = None;
                        }
                    });
                }
            }

            if let Some(id) = delete_id {
                let _ = self.store.delete_pending(id);
                self.reload();
                self.set_ok(tr(lang, "Imefutwa.", "Deleted."));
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
            ui.horizontal(|ui| {
                ui.label(
                    egui::RichText::new(tr(lang, "Takwimu za Kategoria", "Category Analytics"))
                        .size(16.0)
                        .strong(),
                );
                ui.add_space(12.0);
                ui.selectable_value(&mut self.analytics_income, false, tr(lang, "Matumizi", "Expenses"));
                ui.selectable_value(&mut self.analytics_income, true, tr(lang, "Mapato", "Income"));
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    if ui.button(tr(lang, "Hamisha CSV", "Export CSV")).clicked() {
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
                            .size(15.0)
                            .strong()
                            .color(if self.analytics_income { p.emerald } else { p.crimson }),
                    );
                });
            });

            ui.add_space(12.0);
            if ranked.is_empty() {
                ui.label(
                    egui::RichText::new(tr(lang, "Hakuna data kwa kipindi hiki.", "No data for this period."))
                        .color(p.ink_muted),
                );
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
                    if ui.link(cat).clicked() {
                        jump_cat = Some(cat.clone());
                    }
                    ui.label(egui::RichText::new(format!("({count})")).size(11.5).color(p.ink_muted));
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        ui.label(
                            egui::RichText::new(format!(
                                "{}  ·  {:.1}%",
                                format_money_cents(*amt, &currency, masked),
                                pct * 100.0
                            ))
                            .size(13.0)
                            .strong(),
                        );
                    });
                });
                let (rect, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 9.0), Sense::hover());
                ui.painter().rect_filled(rect, Rounding::same(5.0), p.card_low);
                let mut fill = rect;
                fill.set_width((rect.width() * pct).max(if *amt > 0 { 6.0 } else { 0.0 }));
                ui.painter().rect_filled(fill, Rounding::same(5.0), bar_col);
                ui.add_space(10.0);
            }
            if let Some(cat) = jump_cat {
                self.txn_category_filter = Some(cat);
                self.txn_filter_mode = TxnFilterMode::All;
                self.active_tab = NavTab::Transactions;
            }
        });

        ui.add_space(12.0);

        // Category Manager
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(
                egui::RichText::new(tr(lang, "Dhibiti Kategoria", "Manage Categories"))
                    .size(15.0)
                    .strong(),
            );
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                ui.add(
                    egui::TextEdit::singleline(&mut self.cat_name)
                        .desired_width(180.0)
                        .hint_text(tr(lang, "Jina la kategoria", "Category name")),
                );
                ui.selectable_value(&mut self.cat_is_income, true, tr(lang, "Mapato", "Income"));
                ui.selectable_value(&mut self.cat_is_income, false, tr(lang, "Matumizi", "Expense"));
                if ui.button(tr(lang, "Ongeza", "Add")).clicked() && !self.cat_name.trim().is_empty() {
                    let hex = if self.cat_color.trim().is_empty() {
                        if self.cat_is_income { "#3FB984" } else { "#EF5370" }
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
            ui.add_space(10.0);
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
                        .inner_margin(Margin::symmetric(8.0, 4.0))
                        .show(ui, |ui| {
                            ui.horizontal(|ui| {
                                ui.label(egui::RichText::new(&c.name).size(12.0).color(ink));
                                if ui.small_button("×").clicked() {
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
                ui.label(
                    egui::RichText::new(tr(lang, "Wateja & Wadai", "Parties Directory"))
                        .size(16.0)
                        .strong(),
                );
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    ui.add(
                        egui::TextEdit::singleline(&mut self.party_search)
                            .desired_width(220.0)
                            .hint_text(tr(lang, "Tafuta mteja/mdai...", "Search party...")),
                    );
                });
            });
            ui.add_space(10.0);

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
                ui.label(
                    egui::RichText::new(tr(lang, "Hakuna wahusika bado.", "No parties yet."))
                        .color(p.ink_muted),
                );
            }

            let mut filter_party: Option<String> = None;
            for (name, st) in rows {
                ui.separator();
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
                        ui.label(egui::RichText::new(meta).size(11.5).color(p.ink_muted));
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
                                    .size(12.5)
                                    .color(p.crimson),
                            );
                        }
                        if st.received > 0 {
                            ui.label(
                                egui::RichText::new(format!("+{}", format_money_cents(st.received, &currency, masked)))
                                    .size(12.5)
                                    .color(p.emerald),
                            );
                        }
                    });
                });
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

        ui.columns(3, |cols| {
            card_frame(p).show(&mut cols[0], |ui| {
                ui.label(egui::RichText::new(tr(lang, "Bili Ambazo Hazijalipwa", "Unpaid Bills")).size(11.5).color(p.ink_muted));
                ui.label(egui::RichText::new(format_money_cents(unpaid_sum, &currency, masked)).size(20.0).strong().color(p.amber));
            });
            card_frame(p).show(&mut cols[1], |ui| {
                ui.label(egui::RichText::new(tr(lang, "Bili za Nyumbani", "Household Bills")).size(11.5).color(p.ink_muted));
                ui.label(egui::RichText::new(format_money_cents(home_sum, &currency, masked)).size(20.0).strong().color(p.ink));
            });
            card_frame(p).show(&mut cols[2], |ui| {
                ui.label(egui::RichText::new(tr(lang, "Bili za Biashara", "Business Bills")).size(11.5).color(p.ink_muted));
                ui.label(egui::RichText::new(format_money_cents(biz_sum, &currency, masked)).size(20.0).strong().color(p.ink));
            });
        });

        ui.add_space(12.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(egui::RichText::new(tr(lang, "Ongeza Bili", "Add Bill")).size(15.0).strong());
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                ui.add(egui::TextEdit::singleline(&mut self.b_payee).desired_width(170.0).hint_text(tr(lang, "Mlipwaji (mf. LUKU)", "Payee")));
                ui.add(egui::TextEdit::singleline(&mut self.b_category).desired_width(130.0).hint_text(tr(lang, "Kategoria", "Category")));
                ui.add(egui::TextEdit::singleline(&mut self.b_amount).desired_width(110.0).hint_text(tr(lang, "Kiasi", "Amount")));
                ui.add(egui::TextEdit::singleline(&mut self.b_due).desired_width(105.0).hint_text("YYYY-MM-DD"));
                channel_picker(ui, "b_chan", &mut self.b_channel);
                ui.checkbox(&mut self.b_is_household, tr(lang, "Nyumbani", "Household"));
                if ui.button(tr(lang, "Hifadhi", "Save")).clicked() {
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
                    }
                }
            });
        });

        ui.add_space(12.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(egui::RichText::new(tr(lang, "Orodha ya Bili", "Bills List")).size(15.0).strong());
            ui.add_space(8.0);
            if scoped.is_empty() {
                ui.label(egui::RichText::new(tr(lang, "Hakuna bili.", "No bills in this period.")).color(p.ink_muted));
            }
            let mut toggle: Option<(i64, bool)> = None;
            let mut del_id: Option<i64> = None;
            for b in &scoped {
                let overdue = b.is_overdue(&today_iso);
                ui.separator();
                ui.horizontal(|ui| {
                    let accent = if b.paid { p.emerald } else if overdue { p.crimson } else { p.amber };
                    let (bar, _) = ui.allocate_exact_size(Vec2::new(3.0, 36.0), Sense::hover());
                    ui.painter().rect_filled(bar, Rounding::same(2.0), accent);
                    ui.add_space(6.0);
                    ui.vertical(|ui| {
                        ui.horizontal(|ui| {
                            ui.label(egui::RichText::new(&b.payee).size(14.0).strong());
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
                                .size(11.5)
                                .color(p.ink_muted),
                        );
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.small_button("🗑").clicked() {
                            del_id = Some(b.id);
                        }
                        let btn_lbl = if b.paid {
                            tr(lang, "Tengua", "Unpay")
                        } else {
                            tr(lang, "Lipa & Ledger", "Pay & Sync")
                        };
                        if ui.small_button(btn_lbl).clicked() {
                            toggle = Some((b.id, !b.paid));
                        }
                        ui.label(
                            egui::RichText::new(format_money_cents(b.amount_cents, &currency, masked))
                                .size(14.0)
                                .strong(),
                        );
                    });
                });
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

        let scoped: Vec<InvoiceRecord> = self
            .invoices
            .iter()
            .filter(|i| is_date_in_period(&i.issue_date, self.period, past_opt, self.today))
            .cloned()
            .collect();

        let billed: i64 = scoped.iter().map(|i| i.total_cents).sum();
        let collected: i64 = scoped.iter().map(|i| i.paid_cents).sum();
        let open_due: i64 = scoped.iter().map(|i| i.balance_cents()).sum();

        ui.columns(3, |cols| {
            card_frame(p).show(&mut cols[0], |ui| {
                ui.label(egui::RichText::new(tr(lang, "Jumla ya Ankara", "Total Billed")).size(11.5).color(p.ink_muted));
                ui.label(egui::RichText::new(format_money_cents(billed, &currency, masked)).size(20.0).strong());
            });
            card_frame(p).show(&mut cols[1], |ui| {
                ui.label(egui::RichText::new(tr(lang, "Zilizolipwa", "Collected")).size(11.5).color(p.ink_muted));
                ui.label(egui::RichText::new(format_money_cents(collected, &currency, masked)).size(20.0).strong().color(p.emerald));
            });
            card_frame(p).show(&mut cols[2], |ui| {
                ui.label(egui::RichText::new(tr(lang, "Baki la Kudai", "Balance Due")).size(11.5).color(p.ink_muted));
                ui.label(egui::RichText::new(format_money_cents(open_due, &currency, masked)).size(20.0).strong().color(p.amber));
            });
        });

        ui.add_space(12.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(egui::RichText::new(tr(lang, "Tengeneza Ankara Mpya", "Create Invoice")).size(15.0).strong());
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                ui.add(egui::TextEdit::singleline(&mut self.i_number).desired_width(110.0).hint_text("INV-001"));
                ui.add(egui::TextEdit::singleline(&mut self.i_customer).desired_width(160.0).hint_text(tr(lang, "Mteja", "Customer")));
                ui.add(egui::TextEdit::singleline(&mut self.i_subtotal).desired_width(105.0).hint_text(tr(lang, "Jumla ndogo", "Subtotal")));
                ui.add(egui::TextEdit::singleline(&mut self.i_labour).desired_width(95.0).hint_text(tr(lang, "Ufundi", "Labour")));
                ui.add(egui::TextEdit::singleline(&mut self.i_discount).desired_width(90.0).hint_text(tr(lang, "Punguzo", "Discount")));
                ui.add(egui::TextEdit::singleline(&mut self.i_vat).desired_width(70.0).hint_text("VAT %"));
            });
            ui.add_space(6.0);
            ui.horizontal_wrapped(|ui| {
                ui.add(egui::TextEdit::singleline(&mut self.i_paid).desired_width(100.0).hint_text(tr(lang, "Amelipa", "Paid now")));
                channel_picker(ui, "i_chan", &mut self.i_channel);
                ui.add(egui::TextEdit::singleline(&mut self.i_issue).desired_width(100.0).hint_text("Issue"));
                ui.add(egui::TextEdit::singleline(&mut self.i_due).desired_width(100.0).hint_text("Due"));
                ui.add(egui::TextEdit::singleline(&mut self.i_notes).desired_width(180.0).hint_text(tr(lang, "Maelezo", "Notes")));
                if ui.button(tr(lang, "Hifadhi Ankara", "Save Invoice")).clicked() {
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
                    }
                }
            });
        });

        ui.add_space(12.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(egui::RichText::new(tr(lang, "Orodha ya Ankara", "Invoices")).size(15.0).strong());
            ui.add_space(8.0);
            if scoped.is_empty() {
                ui.label(egui::RichText::new(tr(lang, "Hakuna ankara.", "No invoices in this period.")).color(p.ink_muted));
            }
            let mut del_id: Option<i64> = None;
            let mut pay_req: Option<(i64, i64, String)> = None;
            let mut export_inv: Option<InvoiceRecord> = None;

            for inv in &scoped {
                let overdue = inv.is_overdue(&today_iso);
                let bal = inv.balance_cents();
                ui.separator();
                ui.horizontal(|ui| {
                    ui.vertical(|ui| {
                        ui.horizontal(|ui| {
                            ui.label(egui::RichText::new(format!("{} · {}", inv.number, inv.customer)).size(14.0).strong());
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
                            .size(11.5)
                            .color(p.ink_muted),
                        );
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.small_button("🗑").clicked() {
                            del_id = Some(inv.id);
                        }
                        if ui.small_button(tr(lang, "Chapisha HTML", "Export HTML")).clicked() {
                            export_inv = Some(inv.clone());
                        }
                        if !inv.is_paid() && ui.small_button(tr(lang, "Pokea malipo", "Pay")).clicked() {
                            if self.i_pay_target_id == Some(inv.id) {
                                self.i_pay_target_id = None;
                            } else {
                                self.i_pay_target_id = Some(inv.id);
                                self.i_pay_amount = format!("{:.0}", (bal as f64) / 100.0);
                                self.i_pay_channel = self.i_channel.clone();
                            }
                        }
                        ui.vertical(|ui| {
                            ui.label(egui::RichText::new(format_money_cents(inv.total_cents, &currency, masked)).size(14.0).strong());
                            if bal > 0 {
                                ui.label(
                                    egui::RichText::new(format!("{} {}", tr(lang, "Baki", "Due"), format_compact_cents(bal, &currency)))
                                        .size(11.0)
                                        .color(p.amber),
                                );
                            }
                        });
                    });
                });

                if self.i_pay_target_id == Some(inv.id) && !inv.is_paid() {
                    ui.horizontal(|ui| {
                        ui.add_space(16.0);
                        ui.add(egui::TextEdit::singleline(&mut self.i_pay_amount).desired_width(110.0));
                        channel_picker(ui, "i_pay_chan", &mut self.i_pay_channel);
                        if ui.small_button(tr(lang, "Thibitisha & Ledger", "Apply & Sync")).clicked() {
                            if let Some(add) = parse_major_to_cents(&self.i_pay_amount) {
                                if add > 0 {
                                    pay_req = Some((inv.id, add, self.i_pay_channel.clone()));
                                }
                            }
                        }
                    });
                }
            }

            if let Some(id) = del_id {
                let _ = self.store.delete_invoice(id);
                self.reload();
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
                ui.label(egui::RichText::new(tr(lang, "Malengo ya Akiba", "Savings Goals")).size(16.0).strong());
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    ui.label(
                        egui::RichText::new(format!(
                            "{}: {}",
                            tr(lang, "Akiba ya Mwezi", "Month Net"),
                            format_money_cents(total_month_net, &currency, masked)
                        ))
                        .size(14.0)
                        .strong()
                        .color(p.emerald),
                    );
                });
            });
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                ui.add(egui::TextEdit::singleline(&mut self.sg_title).desired_width(180.0).hint_text(tr(lang, "Jina la lengo", "Goal title")));
                ui.add(egui::TextEdit::singleline(&mut self.sg_target).desired_width(120.0).hint_text(tr(lang, "Lengo (kiasi)", "Target")));
                if ui.button(tr(lang, "Ongeza Lengo", "Add Goal")).clicked() && !self.sg_title.trim().is_empty() {
                    let tgt = parse_major_to_cents(&self.sg_target).unwrap_or(0);
                    if let Ok(id) = self.store.add_savings_goal(self.sg_title.trim(), tgt, &self.today_iso) {
                        self.sl_goal_id = id;
                        self.sg_title.clear();
                        self.sg_target.clear();
                        self.reload();
                    }
                }
            });

            if !self.savings_goals.is_empty() {
                ui.add_space(10.0);
                let mut del_goal: Option<i64> = None;
                for g in &self.savings_goals {
                    let saved = *month_saved.get(&g.id).unwrap_or(&0);
                    let pct = if g.target_cents > 0 {
                        (saved.max(0) as f32 / g.target_cents as f32).clamp(0.0, 1.0)
                    } else {
                        0.0
                    };
                    ui.horizontal(|ui| {
                        ui.label(egui::RichText::new(&g.title).size(14.0).strong());
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            if ui.small_button("🗑").clicked() {
                                del_goal = Some(g.id);
                            }
                            ui.label(
                                egui::RichText::new(format!(
                                    "{} / {}",
                                    format_compact_cents(saved, &currency),
                                    format_compact_cents(g.target_cents, &currency)
                                ))
                                .size(12.5)
                                .color(p.ink_muted),
                            );
                        });
                    });
                    let (rect, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 8.0), Sense::hover());
                    ui.painter().rect_filled(rect, Rounding::same(4.0), p.card_low);
                    let mut fill = rect;
                    fill.set_width(rect.width() * pct);
                    ui.painter().rect_filled(fill, Rounding::same(4.0), p.emerald);
                    ui.add_space(8.0);
                }
                if let Some(id) = del_goal {
                    let _ = self.store.delete_savings_goal(id);
                    self.reload();
                }
            }
        });

        ui.add_space(12.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(egui::RichText::new(tr(lang, "Weka / Toa Akiba", "Deposit / Withdraw Savings")).size(15.0).strong());
            ui.add_space(8.0);
            if self.savings_goals.is_empty() {
                ui.label(egui::RichText::new(tr(lang, "Tengeneza lengo kwanza.", "Create a goal first.")).color(p.ink_muted));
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
                ui.horizontal_wrapped(|ui| {
                    egui::ComboBox::from_id_salt("sg_sel")
                        .selected_text(&sel_title)
                        .show_ui(ui, |ui| {
                            for g in &self.savings_goals {
                                ui.selectable_value(&mut self.sl_goal_id, g.id, &g.title);
                            }
                        });
                    ui.selectable_value(&mut self.sl_is_deposit, true, tr(lang, "Weka", "Deposit"));
                    ui.selectable_value(&mut self.sl_is_deposit, false, tr(lang, "Toa", "Withdraw"));
                    ui.add(egui::TextEdit::singleline(&mut self.sl_amount).desired_width(105.0).hint_text(tr(lang, "Kiasi", "Amount")));
                    channel_picker(ui, "sl_chan", &mut self.sl_channel);
                    ui.add(egui::TextEdit::singleline(&mut self.sl_date).desired_width(100.0));
                    ui.checkbox(&mut self.sl_is_external, tr(lang, "Nje ya Ledger", "External (skip Ledger)"));
                });
                ui.add_space(6.0);
                ui.horizontal(|ui| {
                    ui.add(egui::TextEdit::singleline(&mut self.sl_note).desired_width(240.0).hint_text(tr(lang, "Maelezo", "Note")));
                    if ui.button(tr(lang, "Hifadhi", "Record")).clicked() {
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
            }

            ui.add_space(12.0);
            ui.label(egui::RichText::new(tr(lang, "Historia ya Akiba", "Savings History")).size(14.0).strong());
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
                            ui.label(egui::RichText::new(gname).size(13.5).strong());
                            if l.is_external {
                                pill(ui, tr(lang, "Nje", "External"), p.amber, p.amber_soft, p.amber_border);
                            } else {
                                pill(ui, &l.channel, p.ink_muted, p.card_low, p.border);
                            }
                        });
                        ui.label(
                            egui::RichText::new(format!("{} · {}", l.date_iso, l.note))
                                .size(11.5)
                                .color(p.ink_muted),
                        );
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.small_button("🗑").clicked() {
                            del_log = Some(l.id);
                        }
                        let sign = if l.is_deposit { "+" } else { "-" };
                        let col = if l.is_deposit { p.emerald } else { p.amber };
                        ui.label(
                            egui::RichText::new(format!("{sign}{}", format_money_cents(l.amount_cents, &currency, masked)))
                                .size(13.5)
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
                ui.label(egui::RichText::new(tr(lang, "Makato ya Mitandao", "Network Fees")).size(16.0).strong());
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    ui.label(
                        egui::RichText::new(format_money_cents(total, &currency, masked))
                            .size(18.0)
                            .strong()
                            .color(p.crimson),
                    );
                });
            });
            ui.add_space(8.0);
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
            ui.add_space(10.0);
            ui.horizontal_wrapped(|ui| {
                channel_picker(ui, "nf_chan", &mut self.nf_channel);
                ui.add(egui::TextEdit::singleline(&mut self.nf_amount).desired_width(110.0).hint_text(tr(lang, "Ada", "Fee")));
                ui.add(egui::TextEdit::singleline(&mut self.nf_date).desired_width(105.0));
                ui.add(egui::TextEdit::singleline(&mut self.nf_note).desired_width(200.0).hint_text(tr(lang, "Maelezo", "Note")));
                if ui.button(tr(lang, "Hifadhi & Ledger", "Add & Sync")).clicked() {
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

            ui.add_space(10.0);
            let mut del_id: Option<i64> = None;
            for f in &scoped {
                ui.separator();
                ui.horizontal(|ui| {
                    ui.vertical(|ui| {
                        ui.label(egui::RichText::new(&f.channel).size(14.0).strong());
                        ui.label(egui::RichText::new(format!("{} · {}", f.date_iso, f.note)).size(11.5).color(p.ink_muted));
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.small_button("🗑").clicked() {
                            del_id = Some(f.id);
                        }
                        ui.label(
                            egui::RichText::new(format!("-{}", format_money_cents(f.fee_cents, &currency, masked)))
                                .size(13.5)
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

        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                ui.label(
                    egui::RichText::new(tr(
                        lang,
                        "Kikapu cha Rekodi Zilizofutwa (Trash)",
                        "Recycle Bin / Trash",
                    ))
                    .size(16.0)
                    .strong(),
                );
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    if !self.deleted_records.is_empty()
                        && ui
                            .button(tr(lang, "Safisha Kikapu Chote", "Empty Trash"))
                            .clicked()
                    {
                        let _ = self.store.empty_trash();
                        self.reload();
                        self.set_ok(tr(lang, "Kikapu kimesafishwa.", "Trash emptied."));
                    }
                });
            });
            ui.add_space(4.0);
            ui.label(
                egui::RichText::new(tr(
                    lang,
                    "Rekodi zinazofutwa huhifadhiwa hapa ili uweze kuzirejesha au kuzifuta kabisa.",
                    "Deleted items stay here so you can restore them or delete them permanently.",
                ))
                .size(12.0)
                .color(p.ink_muted),
            );
            ui.add_space(10.0);

            if self.deleted_records.is_empty() {
                ui.label(
                    egui::RichText::new(tr(lang, "Kikapu ni tupu.", "Trash is empty."))
                        .color(p.ink_muted),
                );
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
                                    .size(14.0)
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
                            .size(11.5)
                            .color(p.ink_muted),
                        );
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui
                            .small_button(tr(lang, "Futa Kabisa", "Delete Forever"))
                            .clicked()
                        {
                            purge_id = Some(item.id);
                        }
                        if ui
                            .small_button(tr(lang, "Rejesha", "Restore"))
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
                            .size(13.5)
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

    pub(crate) fn draw_settings(&mut self, ui: &mut egui::Ui, ctx: &egui::Context, p: Palette) {
        let lang = self.lang;

        // Poll background update check if active
        let mut finished_update: Option<Result<(String, String), String>> = None;
        if let Some(rx) = &self.update_rx {
            if let Ok(res) = rx.try_recv() {
                finished_update = Some(res);
            }
        }
        if let Some(res) = finished_update {
            self.update_rx = None;
            match res {
                Ok((tag, url)) => {
                    self.update_latest_tag = Some(tag.clone());
                    self.update_latest_url = url;
                    let cur = format!("v{}", env!("CARGO_PKG_VERSION"));
                    if tag == cur {
                        self.update_status = tr(lang, "Una toleo jipya zaidi.", "You are up to date.").to_string();
                    } else {
                        self.update_status = format!("{}: {tag}", tr(lang, "Toleo jipya lipo", "New version available"));
                    }
                }
                Err(e) => {
                    self.update_status = format!("{}: {e}", tr(lang, "Imeshindwa kuangalia", "Check failed"));
                }
            }
        }

        // Business Profile
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(egui::RichText::new(tr(lang, "Wasifu wa Biashara", "Business Profile")).size(16.0).strong());
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                ui.add(egui::TextEdit::singleline(&mut self.profile.business_name).desired_width(200.0).hint_text(tr(lang, "Jina la Biashara", "Business Name")));
                ui.add(egui::TextEdit::singleline(&mut self.profile.owner_name).desired_width(180.0).hint_text(tr(lang, "Mmiliki", "Owner Name")));
                ui.add(egui::TextEdit::singleline(&mut self.profile.phone).desired_width(150.0).hint_text(tr(lang, "Simu", "Phone")));
                ui.add(egui::TextEdit::singleline(&mut self.profile.email).desired_width(190.0).hint_text("Email"));
            });
            ui.add_space(6.0);
            ui.horizontal_wrapped(|ui| {
                ui.add(egui::TextEdit::singleline(&mut self.profile.tagline).desired_width(220.0).hint_text(tr(lang, "Kauli mbiu", "Tagline")));
                ui.add(egui::TextEdit::singleline(&mut self.profile.address).desired_width(220.0).hint_text(tr(lang, "Anwani", "Address")));
                ui.add(egui::TextEdit::singleline(&mut self.profile.invoice_prefix).desired_width(90.0).hint_text("INV"));
                if ui.button(tr(lang, "Hifadhi Wasifu", "Save Profile")).clicked() {
                    match self.store.save_profile(&self.profile) {
                        Ok(_) => self.set_ok(tr(lang, "Wasifu umehifadhiwa.", "Profile saved.")),
                        Err(e) => self.set_err(e.to_string()),
                    }
                }
            });
        });

        ui.add_space(12.0);

        // Appearance, Language & Currency
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(egui::RichText::new(tr(lang, "Muonekano & Lugha", "Appearance & Language")).size(16.0).strong());
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                ui.label(tr(lang, "Lugha:", "Language:"));
                if ui.selectable_label(self.lang == AppLanguage::Sw, "Kiswahili").clicked() {
                    self.lang = AppLanguage::Sw;
                    let _ = self.store.set_pref("language", self.lang.code());
                }
                if ui.selectable_label(self.lang == AppLanguage::En, "English").clicked() {
                    self.lang = AppLanguage::En;
                    let _ = self.store.set_pref("language", self.lang.code());
                }
                ui.add_space(16.0);
                ui.label(tr(lang, "Mandhari:", "Theme:"));
                if ui.selectable_label(self.theme_mode == DesktopThemeMode::Dark, tr(lang, "Giza (60/30/10)", "Dark (60/30/10)")).clicked() {
                    self.theme_mode = DesktopThemeMode::Dark;
                    let _ = self.store.set_pref("theme_mode", self.theme_mode.code());
                }
                if ui.selectable_label(self.theme_mode == DesktopThemeMode::Light, tr(lang, "Mwanga", "Light")).clicked() {
                    self.theme_mode = DesktopThemeMode::Light;
                    let _ = self.store.set_pref("theme_mode", self.theme_mode.code());
                }
                ui.add_space(16.0);
                ui.label(tr(lang, "Sarafu:", "Currency:"));
                let prev = self.currency.clone();
                egui::ComboBox::from_id_salt("set_curr")
                    .selected_text(prev.clone())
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

        ui.add_space(12.0);

        // Security / PIN Lock
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                ui.label(egui::RichText::new(tr(lang, "Usalama wa PIN", "PIN Lock Security")).size(16.0).strong());
                if self.pin_enabled {
                    pill(ui, tr(lang, "Imewashwa", "Enabled"), p.emerald, p.emerald_soft, p.emerald_border);
                } else {
                    pill(ui, tr(lang, "Imezimwa", "Off"), p.ink_muted, p.neutral_soft, p.neutral_border);
                }
            });
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                if self.pin_enabled {
                    ui.add(
                        egui::TextEdit::singleline(&mut self.pin_current_input)
                            .password(true)
                            .desired_width(120.0)
                            .hint_text(tr(lang, "PIN ya sasa", "Current PIN")),
                    );
                }
                ui.add(
                    egui::TextEdit::singleline(&mut self.pin_new_input)
                        .password(true)
                        .desired_width(130.0)
                        .hint_text(tr(lang, "PIN mpya (4-8)", "New PIN (4-8)")),
                );
                ui.add(
                    egui::TextEdit::singleline(&mut self.pin_confirm_input)
                        .password(true)
                        .desired_width(130.0)
                        .hint_text(tr(lang, "Thibitisha PIN", "Confirm PIN")),
                );
                if ui.button(tr(lang, "Weka / Badili PIN", "Save PIN")).clicked() {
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
                if self.pin_enabled && ui.button(tr(lang, "Ondoa PIN", "Remove PIN")).clicked() {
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

        ui.add_space(12.0);

        // Data & Cross-Platform Backup
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(egui::RichText::new(tr(lang, "Hifadhi & Ripoti (Simu / PC)", "Backup & Data (Android / PC)")).size(16.0).strong());
            ui.add_space(4.0);
            ui.label(
                egui::RichText::new(format!("SQLite: {}", self.store.db_path().display()))
                    .size(11.5)
                    .color(p.ink_muted),
            );
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                if ui.button(tr(lang, "Backup ya PC (JSON)", "Export PC JSON")).clicked() {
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
                if ui.button(tr(lang, "Backup ya Simu (Android JSON)", "Export Android JSON")).clicked() {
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
                if ui.button(tr(lang, "Rejesha Backup (Simu/PC)", "Restore JSON (Android/PC)")).clicked() {
                    if let Some(path) = rfd::FileDialog::new().add_filter("JSON", &["json"]).pick_file() {
                        match fs::read_to_string(&path) {
                            Ok(json) => match self.store.import_backup_json(&json) {
                                Ok(_) => {
                                    self.reload();
                                    self.set_ok(tr(lang, "Backup imerejeshwa kikamilifu.", "Backup restored."));
                                }
                                Err(e) => self.set_err(e),
                            },
                            Err(e) => self.set_err(e.to_string()),
                        }
                    }
                }
                if ui.button(tr(lang, "Hamisha Ledger CSV", "Export Ledger CSV")).clicked() {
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
                if ui.button(tr(lang, "Boresha DB (WAL)", "Compact DB (WAL)")).clicked() {
                    match self.store.checkpoint_wal() {
                        Ok(_) => self.set_ok(tr(lang, "Database imeboreshwa.", "Database optimized.")),
                        Err(e) => self.set_err(e.to_string()),
                    }
                }
            });
        });

        ui.add_space(12.0);

        // About & GitHub Releases Update Checker
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(egui::RichText::new(tr(lang, "Kuhusu & Masasisho", "About & Updates")).size(16.0).strong());
            ui.add_space(4.0);
            ui.label(
                egui::RichText::new(format!("VaultLedger Windows x64 · v{}", env!("CARGO_PKG_VERSION")))
                    .size(13.0)
                    .color(p.ink_muted),
            );
            ui.label(
                egui::RichText::new(tr(
                    lang,
                    "Toleo jipya: Backup ya Simu↔PC (Android JSON), Kikapu (Trash), PIN Lock, Hariri Muamala & Vichujio vya Miezi 6/Mwaka/Zote.",
                    "Latest upgrade: Android↔Windows JSON backup compatibility, Recycle Bin, PIN Lock, Ledger editing & 6M/Year/All filters.",
                ))
                .size(12.0)
                .color(p.ink_muted),
            );
            ui.add_space(8.0);
            ui.horizontal_wrapped(|ui| {
                let checking = self.update_rx.is_some();
                if ui
                    .add_enabled(!checking, egui::Button::new(tr(lang, "Angalia Update (GitHub)", "Check Updates")))
                    .clicked()
                {
                    let (tx, rx) = mpsc::channel();
                    self.update_rx = Some(rx);
                    self.update_status = tr(lang, "Inaangalia...", "Checking...").to_string();
                    let ctx_clone = ctx.clone();
                    std::thread::spawn(move || {
                        let res = fetch_latest_release();
                        let _ = tx.send(res);
                        ctx_clone.request_repaint();
                    });
                }
                let url = if self.update_latest_url.is_empty() {
                    RELEASES_LATEST_URL.to_string()
                } else {
                    self.update_latest_url.clone()
                };
                if ui.button(tr(lang, "Fungua Releases", "Open Releases")).clicked() {
                    open_url_in_browser(ctx, &url);
                }
                if !self.update_status.is_empty() {
                    ui.label(egui::RichText::new(&self.update_status).size(12.5).color(p.amber));
                }
            });
        });
    }
}

fn fetch_latest_release() -> Result<(String, String), String> {
    #[cfg(target_os = "windows")]
    {
        let script = format!(
            "$r = Invoke-RestMethod -Uri '{}' -Headers @{{'User-Agent'='VaultLedger-Windows'}} -TimeoutSec 10; \
             Write-Output \"$($r.tag_name)|$($r.html_url)\"",
            RELEASES_API_URL
        );
        let output = std::process::Command::new("powershell")
            .args(["-NoProfile", "-WindowStyle", "Hidden", "-Command", &script])
            .output()
            .map_err(|e| e.to_string())?;
        if !output.status.success() {
            return Err(String::from_utf8_lossy(&output.stderr).trim().to_string());
        }
        let line = String::from_utf8_lossy(&output.stdout).trim().to_string();
        let mut parts = line.splitn(2, '|');
        let tag = parts.next().unwrap_or("").trim().to_string();
        let url = parts
            .next()
            .unwrap_or(RELEASES_LATEST_URL)
            .trim()
            .to_string();
        if tag.is_empty() {
            return Err("Empty response".into());
        }
        Ok((tag, url))
    }
    #[cfg(not(target_os = "windows"))]
    {
        let _ = RELEASES_API_URL;
        Err("Open GitHub Releases to check updates.".into())
    }
}
