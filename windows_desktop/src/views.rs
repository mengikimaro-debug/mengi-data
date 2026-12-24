use std::collections::BTreeMap;
use std::fs;

use egui::{Color32, Margin, Pos2, Rounding, Sense, Stroke, Vec2};
use vaultledger_core::{
    compute_invoice_breakdown, is_date_in_period, FlowKind, FullWalletSnapshot, Money, PeriodFilter,
};

use crate::app::{PendingFilter, PopupModal, TxnFilterMode, VaultLedgerApp};
use crate::models::{
    format_compact_cents, format_money_cents, parse_major_to_cents, tr, AccentTheme, AppLanguage,
    BillRecord, DesktopThemeMode, InvoiceFilterMode, InvoiceItemRecord, InvoiceLineDraft,
    InvoiceRecord, NavTab, PendingRecord, SavingsLogRecord, SettingsSection, UiScaleMode,
    CURRENCIES, PAYMENT_CHANNELS,
};
use crate::motion::{animated_fraction, draw_active_nav_bar, draw_animated_bar, draw_pulse_dot};
use crate::storage::VaultStorage;
use crate::theme::{apply_theme_with_density, apply_window_scale, card_frame, recessed_frame, Palette};
use crate::ui_kit::{
    accent_swatch_color, build_hero_gradient_shape, card_header, compact_action_btn,
    danger_button, dock_tab_circle, draw_ambient_glass_backdrop, draw_app_brand_icon,
    draw_app_brand_icon_in_rect, draw_nav_icon, draw_payment_brand_badge, draw_settings_icon,
    draw_sub_hero_card, filter_chip, font_bold, font_mono_bold, font_semi, icon_circle_btn,
    labeled_input, labeled_password, labeled_slot, page_header, primary_button, secondary_button,
    seg_pill, seg_tray_frame, show_popup_modal, toggle_switch,
};
use crate::updater::{
    create_windows_shortcuts_native, format_bytes_mb, format_eta, format_speed,
    install_downloaded_update, open_path_or_url_natively, open_updates_folder, UpdateStage,
    RELEASES_LATEST_URL,
};

pub(crate) fn pill(ui: &mut egui::Ui, text: &str, ink: Color32, bg: Color32, border: Color32) {
    egui::Frame::none()
        .fill(bg)
        .stroke(Stroke::new(1.0_f32, border))
        .rounding(Rounding::same(12.0))
        .inner_margin(Margin::symmetric(10.0, 3.5))
        .show(ui, |ui| {
            ui.label(egui::RichText::new(text).font(font_semi(11.0)).color(ink));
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
        let mut open_in_cnt = 0usize;
        let mut open_out_cnt = 0usize;
        let mut overdue_cnt = 0usize;
        for item in &self.pending {
            let rem = item.remaining_cents();
            if rem > 0 {
                if item.is_income {
                    inc_open += rem;
                    open_in_cnt += 1;
                } else {
                    out_open += rem;
                    open_out_cnt += 1;
                }
            }
            if item.is_overdue(&today_iso) {
                overdue_cnt += 1;
            }
        }

        let net_pend = inc_open - out_open;
        let pend_chips = [
            (
                tr(lang, "TUNADAI", "RECEIVABLE"),
                format_money_cents(inc_open, &currency, masked),
                Color32::from_rgb(0x6A, 0xD8, 0xA7),
            ),
            (
                tr(lang, "TUNADAIWA", "PAYABLE"),
                format_money_cents(out_open, &currency, masked),
                Color32::from_rgb(0xFB, 0x71, 0x85),
            ),
            (
                tr(lang, "ZIMECHELEWA", "OVERDUE"),
                format!("{overdue_cnt}"),
                if overdue_cnt > 0 { Color32::from_rgb(0xFA, 0xCC, 0x15) } else { Color32::WHITE },
            ),
        ];
        draw_sub_hero_card(
            ui,
            tr(lang, "SALIO LA MIAMALA INAYOSUBIRI", "NET PENDING POSITION"),
            &format_money_cents(net_pend, &currency, masked),
            &format!(
                "{} {} · {} {}",
                open_in_cnt,
                tr(lang, "zinazoingia", "incoming"),
                open_out_cnt,
                tr(lang, "zinazotoka", "outgoing"),
            ),
            None,
            &pend_chips,
            p,
        );

        ui.add_space(16.0);

        // Compact Toolbar — Add Entry & Filters open in focused Popup Views
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                if primary_button(ui, tr(lang, "+ Ongeza Madai / Ahadi", "+ Add Pending"), p).clicked() {
                    self.open_popup = Some(PopupModal::NewPending);
                }
                let p_filter_active = self.p_filter != PendingFilter::All || !self.p_search.trim().is_empty();
                let flbl = if p_filter_active {
                    tr(lang, "Vichujio (Aktifu)", "Filters (Active)")
                } else {
                    tr(lang, "Vichujio & Tafuta", "Filters & Search")
                };
                if secondary_button(ui, flbl, p).clicked() {
                    self.open_popup = Some(PopupModal::PendingFilters);
                }
                if p_filter_active && secondary_button(ui, tr(lang, "Futa Vichujio", "Reset"), p).clicked() {
                    self.p_filter = PendingFilter::All;
                    self.p_search.clear();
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

                ui.add_space(4.0);
                egui::Frame::none()
                    .fill(p.card_low)
                    .stroke(Stroke::new(0.9_f32, if overdue { p.crimson_border } else { p.border_soft }))
                    .rounding(Rounding::same(14.0))
                    .inner_margin(Margin::symmetric(12.0, 10.0))
                    .show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal(|ui| {
                            let (badge_r, _) = ui.allocate_exact_size(Vec2::splat(34.0), Sense::hover());
                            draw_payment_brand_badge(ui.painter(), badge_r, &item.channel, p.is_dark);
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
                                    pill(ui, &item.channel, p.ink_muted, p.card, p.border_soft);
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
                                    draw_animated_bar(ui.painter(), br, anim_p, p.card, accent, now_t, 3.0);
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

        // Category Manager — creation opens inside a Popup View
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                card_header(
                    ui,
                    tr(lang, "Dhibiti Kategoria", "Manage Categories"),
                    tr(lang, "Unda kategoria za mapato na matumizi", "Create custom income and expense categories"),
                    p,
                );
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    if primary_button(ui, tr(lang, "+ Ongeza Kategoria", "+ Add Category"), p).clicked() {
                        self.open_popup = Some(PopupModal::NewCategory);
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
                let mono: String = name
                    .split_whitespace()
                    .filter_map(|w| w.chars().next())
                    .take(2)
                    .collect::<String>()
                    .to_uppercase();
                let net_party = st.received - st.paid;
                let avatar_col = if st.open_in > 0 {
                    p.emerald
                } else if st.open_out > 0 {
                    p.crimson
                } else {
                    p.cherry
                };
                ui.add_space(4.0);
                egui::Frame::none()
                    .fill(p.card_low)
                    .stroke(Stroke::new(0.8_f32, p.border_soft))
                    .rounding(Rounding::same(14.0))
                    .inner_margin(Margin::symmetric(12.0, 9.0))
                    .show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal(|ui| {
                            let (sq, _) = ui.allocate_exact_size(Vec2::splat(34.0), Sense::hover());
                            ui.painter().rect(
                                sq,
                                Rounding::same(10.0),
                                Color32::from_rgba_unmultiplied(avatar_col.r(), avatar_col.g(), avatar_col.b(), if p.is_dark { 42 } else { 28 }),
                                Stroke::new(1.0_f32, Color32::from_rgba_unmultiplied(avatar_col.r(), avatar_col.g(), avatar_col.b(), 110)),
                            );
                            ui.painter().text(
                                sq.center(),
                                egui::Align2::CENTER_CENTER,
                                if mono.is_empty() { "?" } else { &mono },
                                egui::FontId::proportional(12.5),
                                avatar_col,
                            );
                            ui.add_space(6.0);
                            ui.vertical(|ui| {
                                if ui.link(egui::RichText::new(&name).size(14.5).strong().color(p.ink)).clicked() {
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
                                if st.received == 0 && st.paid == 0 && net_party == 0 {
                                    ui.label(egui::RichText::new("0").size(12.5).color(p.ink_muted));
                                }
                            });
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

        let paid_b_cnt = scoped.iter().filter(|b| b.paid).count();
        let total_b_cnt = scoped.len().max(1);
        let b_frac = (paid_b_cnt as f32 / total_b_cnt as f32).clamp(0.0, 1.0);
        let bill_chips = [
            (
                tr(lang, "BIASHARA", "BUSINESS"),
                format_money_cents(biz_sum, &currency, masked),
                Color32::from_rgb(0x6A, 0xD8, 0xA7),
            ),
            (
                tr(lang, "NYUMBANI", "HOUSEHOLD"),
                format_money_cents(home_sum, &currency, masked),
                Color32::from_rgb(0xFA, 0xCC, 0x15),
            ),
        ];
        draw_sub_hero_card(
            ui,
            tr(lang, "BILI AMBAZO HAZIJALIPWA", "UNPAID BILLS TOTAL"),
            &format_money_cents(unpaid_sum, &currency, masked),
            &format!(
                "{} {} · {} {}",
                scoped.iter().filter(|b| !b.paid).count(),
                tr(lang, "hazijalipwa", "due"),
                paid_b_cnt,
                tr(lang, "zimelipwa", "paid"),
            ),
            Some(b_frac),
            &bill_chips,
            p,
        );

        ui.add_space(16.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                card_header(ui, tr(lang, "Orodha ya Bili", "Bills List"), "", p);
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    if primary_button(ui, tr(lang, "+ Ongeza Bili", "+ Add Bill"), p).clicked() {
                        self.open_popup = Some(PopupModal::NewBill);
                    }
                });
            });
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
                ui.add_space(4.0);
                egui::Frame::none()
                    .fill(p.card_low)
                    .stroke(Stroke::new(0.9_f32, if overdue { p.crimson_border } else { p.border_soft }))
                    .rounding(Rounding::same(14.0))
                    .inner_margin(Margin::symmetric(12.0, 10.0))
                    .show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal(|ui| {
                            let (badge_r, _) = ui.allocate_exact_size(Vec2::splat(34.0), Sense::hover());
                            draw_payment_brand_badge(ui.painter(), badge_r, &b.channel, p.is_dark);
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
                                    (tr(lang, "Tengua", "Unpay"), p.ink_muted, p.card, p.border)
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
                "Tengeneza ankara zenye bidhaa & ufundi, VAT, pokea malipo, na chapisha PDF au HTML",
                "Build itemized invoices with Labour & VAT, record payments synced to Ledger, and export A4 PDF",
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
        let overdue_cnt = scoped.iter().filter(|i| i.is_overdue(&today_iso)).count();
        let collect_frac = if billed > 0 {
            (collected.max(0) as f32 / billed as f32).clamp(0.0, 1.0)
        } else {
            0.0
        };

        draw_sub_hero_card(
            ui,
            tr(lang, "MUHTASARI WA ANKARA (INVOICES)", "INVOICES BILLING OVERVIEW"),
            &format_money_cents(billed, &currency, masked),
            &format!(
                "{} {} · {:.0}% {}",
                scoped.len(),
                tr(lang, "ankara katika kipindi", "invoices in period"),
                collect_frac * 100.0,
                tr(lang, "zimekusanywa", "collected"),
            ),
            Some(collect_frac),
            &[
                (tr(lang, "ZILIZOLIPWA", "COLLECTED"), format_money_cents(collected, &currency, masked), Color32::from_rgb(0x6A, 0xD8, 0xA7)),
                (tr(lang, "BAKI INADAIWA", "BALANCE DUE"), format_money_cents(open_due, &currency, masked), Color32::from_rgb(0xEC, 0xC3, 0x74)),
                (tr(lang, "ZIMECHELEWA", "OVERDUE"), format!("{overdue_cnt}"), if overdue_cnt > 0 { Color32::from_rgb(0xF2, 0x8C, 0x98) } else { Color32::WHITE }),
            ],
            p,
        );

        ui.add_space(16.0);

        // Compact Popup Action Bar — Invoice Builder opens inside a focused Popup View
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                if primary_button(
                    ui,
                    if self.i_editing_id.is_some() {
                        tr(lang, "Endelea Kuhariri Ankara", "Resume Editing Invoice")
                    } else {
                        tr(lang, "+ Tengeneza Ankara Mpya", "+ Create New Invoice")
                    },
                    p,
                )
                .clicked()
                {
                    self.open_popup = Some(PopupModal::InvoiceBuilder);
                }
                ui.add(
                    egui::TextEdit::singleline(&mut self.i_search)
                        .desired_width(200.0)
                        .margin(Margin::symmetric(12.0, 8.0))
                        .hint_text(tr(lang, "Tafuta namba au mteja...", "Search invoice # or client...")),
                );
                for (mode, lbl) in [
                    (InvoiceFilterMode::All, tr(lang, "Zote", "All")),
                    (InvoiceFilterMode::Due, tr(lang, "Zinadaiwa", "Due")),
                    (InvoiceFilterMode::Overdue, tr(lang, "Zimechelewa", "Overdue")),
                    (InvoiceFilterMode::Paid, tr(lang, "Zimelipwa", "Paid")),
                ] {
                    if filter_chip(ui, self.i_filter == mode, lbl, p).clicked() {
                        self.i_filter = mode;
                    }
                }
            });
        });

        ui.add_space(16.0);
        card_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            card_header(
                ui,
                tr(lang, "Orodha ya Ankara", "Invoices Registry"),
                tr(
                    lang,
                    "Bofya 'Maelezo' kutazama bidhaa na kuchapisha PDF, au 'Hariri' kurekebisha",
                    "Click 'View' for itemized detail & PDF export, or 'Edit' to modify",
                ),
                p,
            );
            ui.add_space(10.0);

            let q = self.i_search.trim().to_ascii_lowercase();
            let filtered: Vec<InvoiceRecord> = scoped
                .iter()
                .filter(|inv| {
                    let match_mode = match self.i_filter {
                        InvoiceFilterMode::All => true,
                        InvoiceFilterMode::Due => !inv.is_paid(),
                        InvoiceFilterMode::Overdue => inv.is_overdue(&today_iso),
                        InvoiceFilterMode::Paid => inv.is_paid(),
                    };
                    let match_q = q.is_empty()
                        || inv.number.to_ascii_lowercase().contains(&q)
                        || inv.customer.to_ascii_lowercase().contains(&q)
                        || inv.notes.to_ascii_lowercase().contains(&q);
                    match_mode && match_q
                })
                .cloned()
                .collect();

            if filtered.is_empty() {
                recessed_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.label(
                        egui::RichText::new(tr(lang, "Hakuna ankara katika kichujio hiki.", "No matching invoices."))
                            .color(p.ink_muted),
                    );
                });
            }

            let mut del_id: Option<i64> = None;
            let mut pay_req: Option<(i64, i64, String)> = None;
            let mut unpay_id: Option<i64> = None;
            let mut dup_id: Option<i64> = None;
            let mut edit_inv: Option<InvoiceRecord> = None;
            let mut export_html_inv: Option<InvoiceRecord> = None;
            let mut export_pdf_inv: Option<InvoiceRecord> = None;

            for inv in &filtered {
                let overdue = inv.is_overdue(&today_iso);
                let bal = inv.balance_cents();
                let selected_detail = self.i_detail_id == Some(inv.id);
                let status_col = if inv.is_paid() {
                    p.emerald
                } else if overdue {
                    p.crimson
                } else {
                    p.amber
                };

                ui.add_space(4.0);
                egui::Frame::none()
                    .fill(if selected_detail { p.card_high } else { p.card_low })
                    .stroke(Stroke::new(
                        if selected_detail { 1.4_f32 } else { 0.9_f32 },
                        if selected_detail {
                            p.cherry
                        } else if overdue {
                            p.crimson_border
                        } else {
                            p.border_soft
                        },
                    ))
                    .rounding(Rounding::same(14.0))
                    .inner_margin(Margin::symmetric(13.0, 10.0))
                    .show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal_wrapped(|ui| {
                            // Document monogram square
                            let (sq, _) = ui.allocate_exact_size(Vec2::splat(36.0), Sense::hover());
                            ui.painter().rect(
                                sq,
                                Rounding::same(10.0),
                                Color32::from_rgba_unmultiplied(status_col.r(), status_col.g(), status_col.b(), if p.is_dark { 40 } else { 26 }),
                                Stroke::new(1.0_f32, Color32::from_rgba_unmultiplied(status_col.r(), status_col.g(), status_col.b(), 100)),
                            );
                            draw_nav_icon(ui.painter(), sq.center(), 15.0, NavTab::Invoices, status_col);
                            ui.add_space(6.0);

                            ui.vertical(|ui| {
                                ui.horizontal_wrapped(|ui| {
                                    ui.label(
                                        egui::RichText::new(format!("{} · {}", inv.number, inv.customer))
                                            .size(14.5)
                                            .strong()
                                            .color(p.ink),
                                    );
                                    if inv.is_paid() {
                                        pill(ui, tr(lang, "Imelipwa", "Paid"), p.emerald, p.emerald_soft, p.emerald_border);
                                    } else if overdue {
                                        pill(ui, tr(lang, "Imechelewa", "Overdue"), p.crimson, p.crimson_soft, p.crimson_border);
                                    } else if inv.is_partial() {
                                        pill(ui, tr(lang, "Sehemu", "Partial"), p.amber, p.amber_soft, p.amber_border);
                                    } else {
                                        pill(ui, tr(lang, "Inadaiwa", "Due"), p.ink_muted, p.card, p.border_soft);
                                    }
                                    if !inv.items.is_empty() {
                                        pill(
                                            ui,
                                            &format!("{} {}", inv.items.len(), tr(lang, "bidhaa", "items")),
                                            p.ink_muted,
                                            p.card,
                                            p.border_soft,
                                        );
                                    }
                                });
                                ui.label(
                                    egui::RichText::new(format!(
                                        "{} -> {} · VAT {:.1}%{}",
                                        inv.issue_date,
                                        if inv.due_date.trim().is_empty() { "-" } else { inv.due_date.as_str() },
                                        inv.vat_rate_pct,
                                        if inv.labour_cents > 0 {
                                            format!(" · Ufundi {}", format_compact_cents(inv.labour_cents, &currency))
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
                                    let bar_w = ui.available_width().min(250.0).max(90.0);
                                    let (br, _) = ui.allocate_exact_size(Vec2::new(bar_w, 5.0), Sense::hover());
                                    draw_animated_bar(ui.painter(), br, anim_p, p.card, p.emerald, now_t, 3.0);
                                }
                            });

                            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                if compact_action_btn(ui, "×", p.crimson, p.crimson_soft, p.crimson_border)
                                    .on_hover_text(tr(lang, "Futa Ankara", "Delete Invoice"))
                                    .clicked()
                                {
                                    del_id = Some(inv.id);
                                }
                                if compact_action_btn(ui, tr(lang, "Nakili", "Copy"), p.ink_muted, p.card, p.border_soft)
                                    .on_hover_text(tr(lang, "Nakili Ankara", "Duplicate Invoice"))
                                    .clicked()
                                {
                                    dup_id = Some(inv.id);
                                }
                                if compact_action_btn(ui, tr(lang, "Hariri", "Edit"), p.ink_muted, p.card, p.border_soft)
                                    .on_hover_text(tr(lang, "Hariri Ankara", "Edit Invoice"))
                                    .clicked()
                                {
                                    edit_inv = Some(inv.clone());
                                }
                                if compact_action_btn(ui, "HTML", p.ink, p.card, p.border).clicked() {
                                    export_html_inv = Some(inv.clone());
                                }
                                if compact_action_btn(ui, "PDF", Color32::WHITE, p.cherry, p.cherry).clicked() {
                                    export_pdf_inv = Some(inv.clone());
                                }
                                if compact_action_btn(
                                    ui,
                                    tr(lang, "Maelezo", "View"),
                                    p.ink,
                                    p.card,
                                    p.border,
                                )
                                .clicked()
                                {
                                    self.i_detail_id = Some(inv.id);
                                    self.open_popup = Some(PopupModal::InvoiceDetail(inv.id));
                                }
                                if inv.paid_cents > 0 {
                                    if compact_action_btn(ui, tr(lang, "Tengua", "Unpay"), p.ink_muted, p.card, p.border_soft).clicked() {
                                        unpay_id = Some(inv.id);
                                    }
                                }
                                if !inv.is_paid() {
                                    if compact_action_btn(
                                        ui,
                                        tr(lang, "Lipa Yote", "Mark Paid"),
                                        p.emerald,
                                        p.emerald_soft,
                                        p.emerald_border,
                                    )
                                    .clicked()
                                    {
                                        pay_req = Some((inv.id, bal, self.i_channel.clone()));
                                    }
                                    if compact_action_btn(
                                        ui,
                                        tr(lang, "Pokea", "Pay"),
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
                                }
                                ui.vertical(|ui| {
                                    ui.label(
                                        egui::RichText::new(format_money_cents(inv.total_cents, &currency, masked))
                                            .size(14.5)
                                            .strong()
                                            .color(p.ink),
                                    );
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
                            ui.add_space(6.0);
                            recessed_frame(p).show(ui, |ui| {
                                ui.horizontal_wrapped(|ui| {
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
                                    if secondary_button(ui, tr(lang, "Ghairi", "Cancel"), p).clicked() {
                                        self.i_pay_target_id = None;
                                    }
                                });
                            });
                        }
                    });
            }

            if let Some(id) = del_id {
                let _ = self.store.delete_invoice(id);
                if self.i_detail_id == Some(id) {
                    self.i_detail_id = None;
                }
                if self.i_editing_id == Some(id) {
                    self.i_editing_id = None;
                }
                self.reload();
                self.set_ok(tr(lang, "Ankara imehamishiwa Kikapuni.", "Invoice moved to Trash."));
            } else if let Some((id, add, ch)) = pay_req {
                let _ = self.store.record_invoice_payment(id, add, &ch, &today_iso);
                self.i_pay_target_id = None;
                self.reload();
                self.set_ok(tr(lang, "Malipo yameingia Ledger.", "Invoice payment synced to Ledger."));
            } else if let Some(id) = unpay_id {
                let _ = self.store.mark_invoice_unpaid(id);
                self.reload();
                self.set_ok(tr(lang, "Malipo ya ankara yametenguliwa.", "Invoice marked unpaid."));
            } else if let Some(id) = dup_id {
                let prefix = if self.profile.invoice_prefix.trim().is_empty() {
                    "MD"
                } else {
                    self.profile.invoice_prefix.trim()
                };
                let new_num = format!("{prefix}-{:03}", self.invoices.len() + 1);
                if self.store.duplicate_invoice(id, &new_num, &today_iso).is_ok() {
                    self.reload();
                    self.set_ok(tr(lang, "Nakala ya ankara imeundwa.", "Invoice duplicated."));
                }
            } else if let Some(inv) = edit_inv {
                let fmt_num = |c: i64| -> String {
                    if c <= 0 {
                        String::new()
                    } else if c % 100 == 0 {
                        format!("{}", c / 100)
                    } else {
                        format!("{:.2}", (c as f64) / 100.0)
                    }
                };
                self.i_editing_id = Some(inv.id);
                self.i_number = inv.number.clone();
                self.i_customer = inv.customer.clone();
                self.i_items = inv
                    .items
                    .iter()
                    .map(|it| InvoiceLineDraft {
                        description: it.description.clone(),
                        quantity: format!("{:.2}", it.quantity).trim_end_matches('0').trim_end_matches('.').to_string(),
                        unit_price: fmt_num(it.unit_price_cents),
                        is_labour: it.is_labour,
                    })
                    .collect();
                self.i_subtotal = fmt_num(inv.subtotal_cents);
                self.i_labour = fmt_num(inv.labour_cents);
                self.i_discount = fmt_num(inv.discount_cents);
                self.i_vat = format!("{:.0}", inv.vat_rate_pct);
                self.i_paid = fmt_num(inv.paid_cents);
                self.i_issue = inv.issue_date.clone();
                self.i_due = inv.due_date.clone();
                self.i_notes = inv.notes.clone();
                self.open_popup = Some(PopupModal::InvoiceBuilder);
            } else if let Some(inv) = export_pdf_inv {
                self.export_invoice_pdf(&inv);
            } else if let Some(inv) = export_html_inv {
                self.export_invoice_html(&inv);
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
        let total_target: i64 = self.savings_goals.iter().map(|g| g.target_cents.max(0)).sum();
        let sav_frac = if total_target > 0 {
            (total_month_net.max(0) as f32 / total_target as f32).clamp(0.0, 1.0)
        } else {
            0.0
        };

        draw_sub_hero_card(
            ui,
            tr(lang, "AKIBA YA KIPINDI & MALENGO", "SAVINGS VAULT & TARGETS"),
            &format_money_cents(total_month_net, &currency, masked),
            &format!("{} {}", self.savings_goals.len(), tr(lang, "malengo ya akiba yamewekwa", "active savings goals")),
            Some(sav_frac),
            &[(tr(lang, "LENGO KUU", "TOTAL TARGET"), format_money_cents(total_target, &currency, masked), Color32::from_rgb(0x6A, 0xD8, 0xA7))],
            p,
        );
        ui.add_space(14.0);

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
                if primary_button(ui, tr(lang, "+ Lengo Jipya", "+ New Goal"), p).clicked() {
                    self.open_popup = Some(PopupModal::NewSavingsGoal);
                }
                if !self.savings_goals.is_empty()
                    && secondary_button(ui, tr(lang, "Weka / Toa Akiba", "Deposit / Withdraw"), p).clicked()
                {
                    if !self.savings_goals.iter().any(|g| g.id == self.sl_goal_id) {
                        self.sl_goal_id = self.savings_goals[0].id;
                    }
                    self.open_popup = Some(PopupModal::SavingsEntry);
                }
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
                    egui::Frame::none()
                        .fill(p.card_low)
                        .stroke(Stroke::new(0.8_f32, p.border_soft))
                        .rounding(Rounding::same(13.0))
                        .inner_margin(Margin::symmetric(12.0, 10.0))
                        .show(ui, |ui| {
                            ui.set_width(ui.available_width());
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
                            ui.add_space(5.0);
                            let anim_pct = animated_fraction(ui.ctx(), ui.id().with("sav_bar").with(g.id), pct, 1.0);
                            let now_t = ui.ctx().input(|i| i.time);
                            let (rect, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 8.0), Sense::hover());
                            draw_animated_bar(ui.painter(), rect, anim_pct, p.card, p.emerald, now_t, 4.0);
                        });
                    ui.add_space(6.0);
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
            ui.horizontal(|ui| {
                card_header(ui, tr(lang, "Historia ya Akiba", "Savings History"), "", p);
                if !self.savings_goals.is_empty() {
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if secondary_button(ui, tr(lang, "+ Weka / Toa", "+ Log Entry"), p).clicked() {
                            if !self.savings_goals.iter().any(|g| g.id == self.sl_goal_id) {
                                self.sl_goal_id = self.savings_goals[0].id;
                            }
                            self.open_popup = Some(PopupModal::SavingsEntry);
                        }
                    });
                }
            });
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
                ui.add_space(4.0);
                egui::Frame::none()
                    .fill(p.card_low)
                    .stroke(Stroke::new(0.8_f32, p.border_soft))
                    .rounding(Rounding::same(13.0))
                    .inner_margin(Margin::symmetric(12.0, 9.0))
                    .show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal(|ui| {
                            let (badge_r, _) = ui.allocate_exact_size(Vec2::splat(32.0), Sense::hover());
                            draw_payment_brand_badge(ui.painter(), badge_r, &l.channel, p.is_dark);
                            ui.add_space(6.0);
                            ui.vertical(|ui| {
                                ui.horizontal(|ui| {
                                    ui.label(egui::RichText::new(gname).size(14.0).strong().color(p.ink));
                                    if l.is_external {
                                        pill(ui, tr(lang, "Nje", "External"), p.amber, p.amber_soft, p.amber_border);
                                    } else {
                                        pill(ui, &l.channel, p.ink_muted, p.card, p.border_soft);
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

        draw_sub_hero_card(
            ui,
            tr(lang, "MUHTASARI WA MAKATO YA MITANDAO", "NETWORK & BANK CHARGES"),
            &format_money_cents(total, &currency, masked),
            &format!("{} {}", scoped.len(), tr(lang, "makato katika kipindi", "fee entries in period")),
            None,
            &[],
            p,
        );
        ui.add_space(14.0);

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
                if primary_button(ui, tr(lang, "+ Rekodi Ada", "+ Record Fee"), p).clicked() {
                    self.open_popup = Some(PopupModal::NewNetworkFee);
                }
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
                ui.add_space(4.0);
                egui::Frame::none()
                    .fill(p.card_low)
                    .stroke(Stroke::new(0.8_f32, p.border_soft))
                    .rounding(Rounding::same(13.0))
                    .inner_margin(Margin::symmetric(12.0, 9.0))
                    .show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal(|ui| {
                            let (badge_r, _) = ui.allocate_exact_size(Vec2::splat(32.0), Sense::hover());
                            draw_payment_brand_badge(ui.painter(), badge_r, &f.channel, p.is_dark);
                            ui.add_space(6.0);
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
                ui.add_space(4.0);
                egui::Frame::none()
                    .fill(p.card_low)
                    .stroke(Stroke::new(0.8_f32, p.border_soft))
                    .rounding(Rounding::same(14.0))
                    .inner_margin(Margin::symmetric(12.0, 9.0))
                    .show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal(|ui| {
                            let (sq, _) = ui.allocate_exact_size(Vec2::splat(32.0), Sense::hover());
                            ui.painter().rect(
                                sq,
                                Rounding::same(9.0),
                                Color32::from_rgba_unmultiplied(p.amber.r(), p.amber.g(), p.amber.b(), if p.is_dark { 36 } else { 22 }),
                                Stroke::new(1.0_f32, p.amber_border),
                            );
                            draw_nav_icon(ui.painter(), sq.center(), 14.0, NavTab::Trash, p.amber);
                            ui.add_space(6.0);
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
        let now_t = ctx.input(|i| i.time);
        let biz_title = if self.profile.business_name.trim().is_empty() {
            "VaultLedger Workspace".to_string()
        } else {
            self.profile.business_name.trim().to_string()
        };
        let biz_sub = if self.profile.tagline.trim().is_empty() {
            tr(
                lang,
                "Kituo cha mipangilio ya biashara, mwonekano, usalama na mfumo",
                "Business identity, visual themes, security & Windows system center",
            )
            .to_string()
        } else {
            self.profile.tagline.trim().to_string()
        };
        let initials = business_initials(&biz_title);

        page_header(
            ui,
            tr(lang, "Mipangilio", "Settings Hub"),
            tr(
                lang,
                "Panga biashara yako, badilisha mandhari na rangi, dhibiti PIN na hifadhi ya Simu ↔ PC",
                "Personalize your brand, theme accents, PIN security, backups and Windows integration",
            ),
            p,
        );

        // Hero Identity Banner
        {
            let bg_idx = ui.painter().add(egui::Shape::Noop);
            let subtle_border = Color32::from_rgba_unmultiplied(255, 255, 255, 42);
            let resp = egui::Frame::none()
                .fill(Color32::TRANSPARENT)
                .stroke(Stroke::new(1.0_f32, subtle_border))
                .rounding(Rounding::same(22.0))
                .inner_margin(Margin::symmetric(24.0, 20.0))
                .show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.horizontal_wrapped(|ui| {
                        // Circular monogram avatar
                        let (av_rect, _) = ui.allocate_exact_size(Vec2::splat(58.0), Sense::hover());
                        ui.painter().circle_filled(
                            av_rect.center(),
                            29.0,
                            Color32::from_rgba_unmultiplied(255, 255, 255, 34),
                        );
                        ui.painter().circle_stroke(
                            av_rect.center(),
                            29.0,
                            Stroke::new(1.4_f32, Color32::from_rgba_unmultiplied(255, 255, 255, 86)),
                        );
                        ui.painter().text(
                            av_rect.center(),
                            egui::Align2::CENTER_CENTER,
                            &initials,
                            font_bold(19.0),
                            Color32::WHITE,
                        );
                        ui.add_space(12.0);
                        ui.vertical(|ui| {
                            ui.label(
                                egui::RichText::new(&biz_title)
                                    .font(font_bold(20.5))
                                    .color(Color32::WHITE),
                            );
                            ui.label(
                                egui::RichText::new(&biz_sub)
                                    .size(12.5)
                                    .color(Color32::from_rgba_unmultiplied(255, 255, 255, 205)),
                            );
                            ui.add_space(6.0);
                            ui.horizontal_wrapped(|ui| {
                                egui::Frame::none()
                                    .fill(Color32::from_rgba_unmultiplied(16, 185, 129, 44))
                                    .stroke(Stroke::new(
                                        1.0_f32,
                                        Color32::from_rgba_unmultiplied(110, 231, 183, 95),
                                    ))
                                    .rounding(Rounding::same(12.0))
                                    .inner_margin(Margin::symmetric(9.0, 3.0))
                                    .show(ui, |ui| {
                                        ui.horizontal(|ui| {
                                            let (dot_r, _) =
                                                ui.allocate_exact_size(Vec2::splat(8.0), Sense::hover());
                                            draw_pulse_dot(
                                                ui.painter(),
                                                dot_r.center(),
                                                3.0,
                                                now_t,
                                                Color32::from_rgb(0x6E, 0xE7, 0xB7),
                                            );
                                            ui.label(
                                                egui::RichText::new(tr(
                                                    lang,
                                                    "SQLite Iko Tayari",
                                                    "SQLite Active",
                                                ))
                                                .size(11.0)
                                                .strong()
                                                .color(Color32::from_rgb(0xEC, 0xFD, 0xF5)),
                                            );
                                        });
                                    });
                                pill(
                                    ui,
                                    &format!("v{}", env!("CARGO_PKG_VERSION")),
                                    Color32::WHITE,
                                    Color32::from_rgba_unmultiplied(255, 255, 255, 32),
                                    Color32::from_rgba_unmultiplied(255, 255, 255, 72),
                                );
                                pill(
                                    ui,
                                    &format!(
                                        "{} · {}",
                                        self.currency,
                                        self.accent_theme.label(lang)
                                    ),
                                    Color32::from_rgb(0xE2, 0xE8, 0xF0),
                                    Color32::from_rgba_unmultiplied(255, 255, 255, 20),
                                    Color32::from_rgba_unmultiplied(255, 255, 255, 48),
                                );
                            });
                        });
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            let pdf_btn = egui::Button::new(
                                egui::RichText::new(tr(lang, "Taarifa PDF", "Statement PDF"))
                                    .size(12.5)
                                    .strong()
                                    .color(Color32::WHITE),
                            )
                            .fill(Color32::from_rgba_unmultiplied(255, 255, 255, 36))
                            .stroke(Stroke::new(
                                1.0_f32,
                                Color32::from_rgba_unmultiplied(255, 255, 255, 86),
                            ))
                            .rounding(Rounding::same(12.0))
                            .min_size(Vec2::new(124.0, 38.0));
                            if ui.add(pdf_btn).clicked() {
                                self.export_statement_pdf(snap);
                            }
                        });
                    });
                });
            let r = resp.response.rect;
            ui.painter().set(
                bg_idx,
                build_hero_gradient_shape(r, p.hero_start, p.hero_end, 22.0),
            );
            // Soft geometric sheen circles in the banner corner
            ui.painter().circle_filled(
                Pos2::new(r.right() - 48.0, r.top() + 18.0),
                64.0,
                Color32::from_rgba_unmultiplied(255, 255, 255, 16),
            );
            ui.painter().circle_filled(
                Pos2::new(r.right() - 120.0, r.bottom() + 12.0),
                52.0,
                Color32::from_rgba_unmultiplied(255, 255, 255, 11),
            );
        }

        ui.add_space(16.0);

        let sections: [(SettingsSection, &str, &str); 5] = [
            (
                SettingsSection::Business,
                tr(lang, "Biashara", "Business"),
                tr(lang, "Wasifu na Ankara", "Profile & Invoices"),
            ),
            (
                SettingsSection::Appearance,
                tr(lang, "Muonekano", "Appearance"),
                tr(lang, "Mandhari na Rangi", "Themes & Density"),
            ),
            (
                SettingsSection::Security,
                tr(lang, "Usalama", "Security"),
                tr(lang, "Kufuli la PIN", "PIN Lock & Access"),
            ),
            (
                SettingsSection::Backup,
                tr(lang, "Hifadhi", "Backup & Data"),
                tr(lang, "Simu ↔ PC & SQLite", "Sync & Telemetry"),
            ),
            (
                SettingsSection::System,
                tr(lang, "Mfumo", "System"),
                tr(lang, "Update na Mikato", "Updates & Shortcuts"),
            ),
        ];

        let avail = ui.available_width();
        let cols_count = if avail >= 860.0 {
            3
        } else if avail >= 520.0 {
            2
        } else {
            1
        };
        let gap = 14.0;
        let card_w = ((avail - gap * (cols_count as f32 - 1.0)) / cols_count as f32).max(200.0);

        ui.label(
            egui::RichText::new(tr(
                lang,
                "Bofya kategoria yoyote kufungua mipangilio yake katika dirisha la pop-up",
                "Select any category below to open its focused settings pop-up",
            ))
            .size(12.5)
            .color(p.ink_muted),
        );
        ui.add_space(10.0);

        for chunk in sections.chunks(cols_count) {
            ui.horizontal(|ui| {
                ui.spacing_mut().item_spacing.x = gap;
                for &(sec, title, sub) in chunk {
                    let badge = match sec {
                        SettingsSection::Business => {
                            let n = self.profile.business_name.trim();
                            if n.is_empty() { tr(lang, "Haijajazwa", "Setup") } else { n }
                        }
                        SettingsSection::Appearance => self.ui_scale_mode.label(lang),
                        SettingsSection::Security => {
                            if self.pin_enabled { tr(lang, "PIN Imewashwa", "PIN Active") } else { tr(lang, "PIN Haijawashwa", "No PIN") }
                        }
                        SettingsSection::Backup => tr(lang, "SQLite", "SQLite"),
                        SettingsSection::System => concat!("v", env!("CARGO_PKG_VERSION")),
                    };
                    let badge_col = match sec {
                        SettingsSection::Security if self.pin_enabled => p.emerald,
                        SettingsSection::Appearance => p.cherry,
                        _ => p.ink_muted,
                    };
                    let (rect, resp) = ui.allocate_exact_size(Vec2::new(card_w, 118.0), Sense::click());
                    let bg = if resp.hovered() { p.card_high } else { p.card };
                    let bd = if resp.hovered() { p.cherry } else { p.border_soft };
                    ui.painter().rect(
                        rect,
                        Rounding::same(18.0),
                        bg,
                        Stroke::new(if resp.hovered() { 1.4_f32 } else { 1.0_f32 }, bd),
                    );
                    let ic_center = Pos2::new(rect.left() + 30.0, rect.top() + 32.0);
                    ui.painter().circle_filled(
                        ic_center,
                        18.0,
                        Color32::from_rgba_unmultiplied(p.cherry.r(), p.cherry.g(), p.cherry.b(), 26),
                    );
                    draw_settings_icon(ui.painter(), ic_center, 18.0, sec, p.cherry);

                    let clip = ui.painter().with_clip_rect(rect.shrink(14.0));
                    clip.text(
                        Pos2::new(rect.left() + 16.0, rect.top() + 68.0),
                        egui::Align2::LEFT_CENTER,
                        title,
                        font_bold(15.0),
                        p.ink,
                    );
                    clip.text(
                        Pos2::new(rect.left() + 16.0, rect.top() + 90.0),
                        egui::Align2::LEFT_CENTER,
                        sub,
                        egui::FontId::proportional(11.8),
                        p.ink_muted,
                    );
                    clip.text(
                        Pos2::new(rect.right() - 16.0, rect.top() + 32.0),
                        egui::Align2::RIGHT_CENTER,
                        badge,
                        font_semi(10.8),
                        badge_col,
                    );
                    clip.text(
                        Pos2::new(rect.right() - 16.0, rect.top() + 90.0),
                        egui::Align2::RIGHT_CENTER,
                        tr(lang, "Fungua →", "Open →"),
                        font_semi(11.5),
                        if resp.hovered() { p.cherry } else { p.ink_muted },
                    );
                    if resp.clicked() {
                        self.settings_section = sec;
                        self.open_popup = Some(PopupModal::SettingsSection(sec));
                    }
                }
            });
            ui.add_space(gap);
        }
    }

    pub(crate) fn draw_settings_section_body(
        &mut self,
        ui: &mut egui::Ui,
        ctx: &egui::Context,
        snap: &FullWalletSnapshot,
        section: SettingsSection,
        p: Palette,
    ) {
        let lang = self.lang;
        let app = self;
        match section {
                SettingsSection::Business => {
                    card_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        card_header(
                            ui,
                            tr(lang, "Wasifu wa Biashara & Ankara", "Business Identity & Invoice Defaults"),
                            tr(
                                lang,
                                "Maelezo haya yanaonekana moja kwa moja kwenye kichwa cha PDF na HTML za ankara zako",
                                "These details appear automatically on every exported A4 PDF and HTML invoice",
                            ),
                            p,
                        );
                        ui.add_space(14.0);
                        let wide_form = ui.available_width() >= 540.0;
                        if wide_form {
                            ui.columns(2, |cols| {
                                let w = (cols[0].available_width() - 8.0).max(160.0);
                                labeled_input(&mut cols[0], tr(lang, "Jina la Biashara", "Business Name"), &mut app.profile.business_name, w, "Mengi Data Ltd", p);
                                cols[0].add_space(10.0);
                                labeled_input(&mut cols[0], tr(lang, "Simu ya Biashara", "Business Phone"), &mut app.profile.phone, w, "+255 7XX XXX XXX", p);
                                cols[0].add_space(10.0);
                                labeled_input(&mut cols[0], tr(lang, "Kauli Mbiu", "Tagline"), &mut app.profile.tagline, w, tr(lang, "Huduma bora kwa wakati", "Reliable quality service"), p);
                                cols[0].add_space(10.0);
                                labeled_input(&mut cols[0], tr(lang, "Kiambishi Ankara", "Invoice Prefix"), &mut app.profile.invoice_prefix, w, "MD", p);

                                let wr = (cols[1].available_width() - 8.0).max(160.0);
                                labeled_input(&mut cols[1], tr(lang, "Mmiliki / Mkurugenzi", "Owner Name"), &mut app.profile.owner_name, wr, "", p);
                                cols[1].add_space(10.0);
                                labeled_input(&mut cols[1], "Email", &mut app.profile.email, wr, "info@company.co.tz", p);
                                cols[1].add_space(10.0);
                                labeled_input(&mut cols[1], tr(lang, "Anwani / Jiji", "Address / City"), &mut app.profile.address, wr, "Dar es Salaam, TZ", p);
                                cols[1].add_space(10.0);
                                labeled_input(&mut cols[1], tr(lang, "VAT ya Kawaida (%)", "Default VAT (%)"), &mut app.default_vat_pct, wr, "18", p);
                            });
                        } else {
                            let w = (ui.available_width() - 8.0).max(160.0);
                            labeled_input(ui, tr(lang, "Jina la Biashara", "Business Name"), &mut app.profile.business_name, w, "Mengi Data Ltd", p);
                            ui.add_space(8.0);
                            labeled_input(ui, tr(lang, "Mmiliki / Mkurugenzi", "Owner Name"), &mut app.profile.owner_name, w, "", p);
                            ui.add_space(8.0);
                            labeled_input(ui, tr(lang, "Simu ya Biashara", "Business Phone"), &mut app.profile.phone, w, "+255...", p);
                            ui.add_space(8.0);
                            labeled_input(ui, "Email", &mut app.profile.email, w, "info@company.co.tz", p);
                            ui.add_space(8.0);
                            labeled_input(ui, tr(lang, "Kauli Mbiu", "Tagline"), &mut app.profile.tagline, w, "", p);
                            ui.add_space(8.0);
                            labeled_input(ui, tr(lang, "Anwani / Jiji", "Address / City"), &mut app.profile.address, w, "Dar es Salaam", p);
                            ui.add_space(8.0);
                            labeled_input(ui, tr(lang, "Kiambishi Ankara", "Invoice Prefix"), &mut app.profile.invoice_prefix, w, "MD", p);
                            ui.add_space(8.0);
                            labeled_input(ui, tr(lang, "VAT ya Kawaida (%)", "Default VAT (%)"), &mut app.default_vat_pct, w, "18", p);
                        }
                        ui.add_space(10.0);
                        let terms_w = (ui.available_width() - 8.0).max(180.0);
                        labeled_input(
                            ui,
                            tr(lang, "Masharti ya Malipo ya Ankara (Chaguomsingi)", "Default Invoice Payment Terms / Notes"),
                            &mut app.default_invoice_terms,
                            terms_w,
                            tr(lang, "Malipo ndani ya siku 14 kupitia M-Pesa / Benki", "Payment due within 14 days via M-Pesa / Bank"),
                            p,
                        );
                        ui.add_space(14.0);
                        ui.horizontal_wrapped(|ui| {
                            if primary_button(
                                ui,
                                tr(lang, "Hifadhi Wasifu & Mipangilio", "Save Business & Defaults"),
                                p,
                            )
                            .clicked()
                            {
                                let clean_vat = app
                                    .default_vat_pct
                                    .trim()
                                    .parse::<f64>()
                                    .unwrap_or(0.0)
                                    .clamp(0.0, 100.0);
                                app.default_vat_pct = if (clean_vat - clean_vat.round()).abs() < 0.01 {
                                    format!("{:.0}", clean_vat)
                                } else {
                                    format!("{:.2}", clean_vat)
                                };
                                match app.store.save_profile(&app.profile) {
                                    Ok(_) => {
                                        let _ = app.store.set_pref("default_vat_pct", &app.default_vat_pct);
                                        let _ = app.store.set_pref(
                                            "default_invoice_terms",
                                            app.default_invoice_terms.trim(),
                                        );
                                        if app.i_editing_id.is_none() {
                                            app.i_vat = app.default_vat_pct.clone();
                                            app.i_notes = app.default_invoice_terms.clone();
                                        }
                                        app.set_ok(tr(
                                            lang,
                                            "Wasifu wa biashara na chaguomsingi za ankara zimehifadhiwa.",
                                            "Business profile & invoice defaults saved.",
                                        ));
                                    }
                                    Err(e) => app.set_err(e.to_string()),
                                }
                            }
                            if secondary_button(
                                ui,
                                tr(lang, "Fungua Ankara →", "Go to Invoices →"),
                                p,
                            )
                            .clicked()
                            {
                                app.active_tab = NavTab::Invoices;
                            }
                        });
                    });

                    ui.add_space(14.0);

                    // Live Invoice Header Preview Card
                    card_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        card_header(
                            ui,
                            tr(lang, "Mwonekano wa Kichwa cha Ankara (PDF)", "Live Invoice Masthead Preview"),
                            tr(
                                lang,
                                "Hivi ndivyo kichwa cha PDF ya ankara yako kitakavyoonekana",
                                "Preview of how your exported A4 invoice header will render",
                            ),
                            p,
                        );
                        ui.add_space(10.0);
                        let pfx = if app.profile.invoice_prefix.trim().is_empty() {
                            "MD"
                        } else {
                            app.profile.invoice_prefix.trim()
                        };
                        let name_prev = if app.profile.business_name.trim().is_empty() {
                            "VaultLedger Business"
                        } else {
                            app.profile.business_name.trim()
                        };
                        let contact_parts: Vec<&str> = [
                            app.profile.phone.trim(),
                            app.profile.email.trim(),
                            app.profile.address.trim(),
                        ]
                        .into_iter()
                        .filter(|s| !s.is_empty())
                        .collect();
                        let contact_line = if contact_parts.is_empty() {
                            tr(lang, "Weka simu, email na anwani hapo juu", "Add phone, email & address above")
                                .to_string()
                        } else {
                            contact_parts.join("  ·  ")
                        };
                        egui::Frame::none()
                            .fill(Color32::from_rgb(0x18, 0x1B, 0x24))
                            .stroke(Stroke::new(1.0_f32, Color32::from_rgb(0x2D, 0x33, 0x42)))
                            .rounding(Rounding::same(14.0))
                            .inner_margin(Margin::same(0.0))
                            .show(ui, |ui| {
                                ui.set_width(ui.available_width());
                                let (stripe_r, _) = ui.allocate_exact_size(
                                    Vec2::new(ui.available_width(), 5.0),
                                    Sense::hover(),
                                );
                                ui.painter().rect_filled(
                                    stripe_r,
                                    Rounding { nw: 14.0, ne: 14.0, sw: 0.0, se: 0.0 },
                                    p.hero_end,
                                );
                                egui::Frame::none()
                                    .inner_margin(Margin::symmetric(18.0, 14.0))
                                    .show(ui, |ui| {
                                        ui.horizontal_wrapped(|ui| {
                                            ui.vertical(|ui| {
                                                ui.label(
                                                    egui::RichText::new(name_prev)
                                                        .size(16.5)
                                                        .strong()
                                                        .color(Color32::WHITE),
                                                );
                                                if !app.profile.tagline.trim().is_empty() {
                                                    ui.label(
                                                        egui::RichText::new(app.profile.tagline.trim())
                                                            .size(11.5)
                                                            .color(Color32::from_rgb(0xC6, 0xCF, 0xDF)),
                                                    );
                                                }
                                                ui.add_space(3.0);
                                                ui.label(
                                                    egui::RichText::new(&contact_line)
                                                        .size(11.0)
                                                        .color(Color32::from_rgb(0x9C, 0xA6, 0xB8)),
                                                );
                                            });
                                            ui.with_layout(
                                                egui::Layout::right_to_left(egui::Align::Center),
                                                |ui| {
                                                    ui.vertical(|ui| {
                                                        ui.label(
                                                            egui::RichText::new("TAX INVOICE")
                                                                .size(13.0)
                                                                .strong()
                                                                .color(Color32::from_rgb(0xF8, 0xFA, 0xFC)),
                                                        );
                                                        ui.label(
                                                            egui::RichText::new(format!("#{pfx}-001"))
                                                                .size(12.0)
                                                                .monospace()
                                                                .color(accent_swatch_color(app.accent_theme, true)),
                                                        );
                                                        let vat_disp = if app.default_vat_pct.trim().is_empty() {
                                                            "0"
                                                        } else {
                                                            app.default_vat_pct.trim()
                                                        };
                                                        ui.label(
                                                            egui::RichText::new(format!("VAT: {vat_disp}%"))
                                                                .size(10.5)
                                                                .color(Color32::from_rgb(0x9C, 0xA6, 0xB8)),
                                                        );
                                                    });
                                                },
                                            );
                                        });
                                        if !app.default_invoice_terms.trim().is_empty() {
                                            ui.add_space(8.0);
                                            ui.label(
                                                egui::RichText::new(format!(
                                                    "{}: {}",
                                                    tr(lang, "Masharti", "Terms"),
                                                    app.default_invoice_terms.trim()
                                                ))
                                                .size(10.5)
                                                .color(Color32::from_rgb(0xB8, 0xC2, 0xD3)),
                                            );
                                        }
                                    });
                            });
                    });
                }
                SettingsSection::Appearance => {
                    card_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        card_header(
                            ui,
                            tr(lang, "Mandhari ya Mwonekano", "Theme Mode"),
                            tr(
                                lang,
                                "Chagua kati ya giza la Obsidian au mwanga wa Porcelain",
                                "Pick between deep Obsidian Dark or crisp Porcelain Light",
                            ),
                            p,
                        );
                        ui.add_space(12.0);
                        ui.columns(2, |cols| {
                            if draw_theme_preview_card(
                                &mut cols[0],
                                "theme_dark_card",
                                true,
                                app.theme_mode == DesktopThemeMode::Dark,
                                tr(lang, "Giza (Obsidian)", "Obsidian Dark"),
                                tr(lang, "Nyeusi safi & rangi laini kwa macho", "High-contrast studio dark canvas"),
                                p,
                            )
                            .clicked()
                            {
                                app.theme_mode = DesktopThemeMode::Dark;
                                let _ = app.store.set_pref("theme_mode", app.theme_mode.code());
                            }
                            if draw_theme_preview_card(
                                &mut cols[1],
                                "theme_light_card",
                                false,
                                app.theme_mode == DesktopThemeMode::Light,
                                tr(lang, "Mwanga (Porcelain)", "Porcelain Light"),
                                tr(lang, "Nyeupe angavu kwa mchana", "Clean daylight executive workspace"),
                                p,
                            )
                            .clicked()
                            {
                                app.theme_mode = DesktopThemeMode::Light;
                                let _ = app.store.set_pref("theme_mode", app.theme_mode.code());
                            }
                        });
                    });

                    ui.add_space(14.0);

                    card_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        card_header(
                            ui,
                            tr(lang, "Rangi Kuu ya Programu (Accent)", "Accent Color Theme"),
                            tr(
                                lang,
                                "Inabadilisha vitufe, kadi ya Hero, viashiria vya menyu na michoro",
                                "Updates buttons, Hero banner gradient, active navigation and toggles",
                            ),
                            p,
                        );
                        ui.add_space(12.0);
                        ui.horizontal_wrapped(|ui| {
                            for &accent in AccentTheme::ALL {
                                let sw = accent_swatch_color(accent, p.is_dark);
                                let selected = app.accent_theme == accent;
                                let (rect, resp) =
                                    ui.allocate_exact_size(Vec2::new(174.0, 58.0), Sense::click());
                                let bg = if selected {
                                    p.card_high
                                } else if resp.hovered() {
                                    p.input_bg
                                } else {
                                    p.card_low
                                };
                                let bd = if selected { sw } else { p.border_soft };
                                ui.painter().rect(
                                    rect,
                                    Rounding::same(14.0),
                                    bg,
                                    Stroke::new(if selected { 1.8_f32 } else { 1.0_f32 }, bd),
                                );
                                let c = Pos2::new(rect.left() + 24.0, rect.center().y);
                                ui.painter().circle_filled(c, 11.0, sw);
                                if selected {
                                    ui.painter().circle_stroke(
                                        c,
                                        14.5,
                                        Stroke::new(1.5_f32, sw),
                                    );
                                    ui.painter().circle_filled(c, 3.8, Color32::WHITE);
                                }
                                let lp = ui.painter().with_clip_rect(rect.shrink(6.0));
                                lp.text(
                                    Pos2::new(rect.left() + 46.0, rect.center().y - 7.0),
                                    egui::Align2::LEFT_CENTER,
                                    accent.label(lang),
                                    egui::FontId::proportional(12.0),
                                    p.ink,
                                );
                                lp.text(
                                    Pos2::new(rect.left() + 46.0, rect.center().y + 9.0),
                                    egui::Align2::LEFT_CENTER,
                                    if selected {
                                        tr(lang, "Inatumika", "Active")
                                    } else {
                                        tr(lang, "Bofya kuchagua", "Click to apply")
                                    },
                                    egui::FontId::proportional(10.5),
                                    if selected { sw } else { p.ink_muted },
                                );
                                if resp.clicked() {
                                    app.accent_theme = accent;
                                    let _ = app.store.set_pref("accent_theme", accent.code());
                                }
                            }
                        });
                    });

                    ui.add_space(14.0);

                    card_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        card_header(
                            ui,
                            tr(lang, "Lugha, Sarafu & Mpangilio", "Language, Currency & Display"),
                            "",
                            p,
                        );
                        ui.add_space(10.0);
                        ui.horizontal_wrapped(|ui| {
                            labeled_slot(ui, tr(lang, "Lugha ya Programu", "Interface Language"), p, |ui| {
                                seg_tray_frame(p).show(ui, |ui| {
                                    ui.horizontal(|ui| {
                                        if seg_pill(ui, app.lang == AppLanguage::Sw, "Kiswahili", p).clicked() {
                                            app.lang = AppLanguage::Sw;
                                            let _ = app.store.set_pref("language", app.lang.code());
                                        }
                                        if seg_pill(ui, app.lang == AppLanguage::En, "English", p).clicked() {
                                            app.lang = AppLanguage::En;
                                            let _ = app.store.set_pref("language", app.lang.code());
                                        }
                                    });
                                });
                            });
                            labeled_slot(ui, tr(lang, "Sarafu Kuu", "Default Currency"), p, |ui| {
                                let prev = app.currency.clone();
                                egui::ComboBox::from_id_salt("set_curr")
                                    .selected_text(prev.clone())
                                    .width(132.0)
                                    .show_ui(ui, |ui| {
                                        for &c in CURRENCIES {
                                            ui.selectable_value(&mut app.currency, c.to_string(), c);
                                        }
                                    });
                                if app.currency != prev {
                                    let _ = app.store.set_pref("currency", &app.currency);
                                }
                            });
                        });
                        ui.add_space(12.0);
                        labeled_slot(
                            ui,
                            tr(lang, "Ukubwa wa Fonti & Dirisha (Windows Scale)", "Font & Window Scale"),
                            p,
                            |ui| {
                                let cur_zoom = (ui.ctx().zoom_factor() * 100.0).round() as i32;
                                ui.horizontal_wrapped(|ui| {
                                    for mode in UiScaleMode::all() {
                                        if seg_pill(
                                            ui,
                                            app.ui_scale_mode == mode,
                                            mode.label(lang),
                                            p,
                                        )
                                        .clicked()
                                        {
                                            app.ui_scale_mode = mode;
                                            let _ = app.store.set_pref("ui_scale_mode", mode.code());
                                            apply_window_scale(ui.ctx(), mode);
                                        }
                                    }
                                    pill(
                                        ui,
                                        &format!("{cur_zoom}%"),
                                        p.cherry,
                                        p.cherry_soft,
                                        p.border_soft,
                                    );
                                });
                                ui.add_space(4.0);
                                ui.label(
                                    egui::RichText::new(tr(
                                        lang,
                                        "Auto inafuata ukubwa wa dirisha na mipangilio ya Windows System Text Scale.",
                                        "Auto tracks both your window size and Windows System Text Scale.",
                                    ))
                                    .size(11.0)
                                    .color(p.ink_muted),
                                );
                            },
                        );
                        ui.add_space(12.0);
                        if draw_toggle_row(
                            ui,
                            "set_compact_ui",
                            tr(lang, "Mwonekano wa Kubana (Compact Density)", "Compact UI Density"),
                            tr(
                                lang,
                                "Punguza nafasi kati ya kadi ili kuona taarifa nyingi kwenye skrini ndogo",
                                "Tighter spacing and padding to fit more rows on smaller laptop displays",
                            ),
                            &mut app.compact_ui,
                            p,
                        ) {
                            let _ = app.store.set_pref("compact_ui", if app.compact_ui { "1" } else { "0" });
                        }
                        ui.add_space(8.0);
                        if draw_toggle_row(
                            ui,
                            "set_start_masked",
                            tr(lang, "Ficha Kiasi Wakati wa Kufungua", "Mask Amounts on Startup"),
                            tr(
                                lang,
                                "Weka faragha kwa kuficha salio na namba za fedha kila app inapofunguka (Ctrl+H)",
                                "Start in privacy mode with hidden monetary amounts until toggled (Ctrl+H)",
                            ),
                            &mut app.start_masked,
                            p,
                        ) {
                            let _ = app.store.set_pref("start_masked", if app.start_masked { "1" } else { "0" });
                            app.hide_amounts = app.start_masked;
                        }
                    });
                }
                SettingsSection::Security => {
                    card_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal_wrapped(|ui| {
                            card_header(
                                ui,
                                tr(lang, "Usalama wa Kufuli la PIN", "PIN Lock Security"),
                                tr(
                                    lang,
                                    "Linda miamala, ankara na salio lako kwa namba ya siri ya ndani (4–8)",
                                    "Protect ledger records, invoices and balances with a local 4–8 digit PIN",
                                ),
                                p,
                            );
                            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                if app.pin_enabled {
                                    pill(ui, tr(lang, "Imewashwa", "Protected"), p.emerald, p.emerald_soft, p.emerald_border);
                                } else {
                                    pill(ui, tr(lang, "Haijawashwa", "Not Set"), p.ink_muted, p.neutral_soft, p.neutral_border);
                                }
                            });
                        });
                        ui.add_space(12.0);
                        ui.horizontal_wrapped(|ui| {
                            if app.pin_enabled {
                                labeled_password(ui, tr(lang, "PIN ya Sasa", "Current PIN"), &mut app.pin_current_input, 150.0, "••••", p);
                            }
                            labeled_password(ui, tr(lang, "PIN Mpya (4-8)", "New PIN (4-8)"), &mut app.pin_new_input, 160.0, "••••", p);
                            labeled_password(ui, tr(lang, "Thibitisha PIN", "Confirm PIN"), &mut app.pin_confirm_input, 160.0, "••••", p);
                        });
                        ui.add_space(12.0);
                        ui.horizontal_wrapped(|ui| {
                            if primary_button(
                                ui,
                                if app.pin_enabled {
                                    tr(lang, "Sasisha PIN", "Update PIN")
                                } else {
                                    tr(lang, "Washa Kufuli la PIN", "Enable PIN Lock")
                                },
                                p,
                            )
                            .clicked()
                            {
                                if app.pin_enabled && !app.store.verify_pin(&app.pin_current_input) {
                                    app.set_err(tr(lang, "PIN ya sasa si sahihi.", "Current PIN is incorrect."));
                                } else if app.pin_new_input != app.pin_confirm_input {
                                    app.set_err(tr(lang, "PIN hazifanani.", "PINs do not match."));
                                } else {
                                    match app.store.set_pin(&app.pin_new_input) {
                                        Ok(_) => {
                                            app.pin_current_input.clear();
                                            app.pin_new_input.clear();
                                            app.pin_confirm_input.clear();
                                            app.reload();
                                            app.set_ok(tr(lang, "PIN imehifadhiwa kikamilifu.", "PIN saved successfully."));
                                        }
                                        Err(e) => app.set_err(e),
                                    }
                                }
                            }
                            if app.pin_enabled {
                                if secondary_button(
                                    ui,
                                    tr(lang, "Funga Sasa (Ctrl+L)", "Lock Now (Ctrl+L)"),
                                    p,
                                )
                                .clicked()
                                {
                                    app.app_locked = true;
                                }
                                if danger_button(ui, tr(lang, "Ondoa PIN", "Remove PIN"), p).clicked() {
                                    if !app.store.verify_pin(&app.pin_current_input) {
                                        app.set_err(tr(lang, "Weka PIN ya sasa kwanza.", "Enter current PIN first."));
                                    } else {
                                        let _ = app.store.clear_pin();
                                        app.pin_current_input.clear();
                                        app.pin_new_input.clear();
                                        app.pin_confirm_input.clear();
                                        app.app_locked = false;
                                        app.reload();
                                        app.set_ok(tr(lang, "PIN imeondolewa.", "PIN removed."));
                                    }
                                }
                            }
                        });
                        ui.add_space(12.0);
                        recessed_frame(p).show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            ui.label(
                                egui::RichText::new(tr(
                                    lang,
                                    "Usalama wa Ndani: PIN yako inahifadhiwa ikiwa imefichwa kwa hash (SHA-256) kwenye hifadhidata ya kompyuta yako pekee — haitumwi mtandaoni.",
                                    "Local-only protection: Your PIN is stored as a salted SHA-256 hash inside your local SQLite database and never leaves this PC.",
                                ))
                                .size(12.0)
                                .color(p.ink_muted),
                            );
                        });
                    });
                }
                SettingsSection::Backup => {
                    let db_bytes = fs::metadata(app.store.db_path())
                        .map(|m| m.len())
                        .unwrap_or(0);
                    let db_size_txt = format_file_size(db_bytes);

                    card_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        card_header(
                            ui,
                            tr(lang, "Hali ya Hifadhidata (SQLite)", "Database Telemetry"),
                            &format!("{}", app.store.db_path().display()),
                            p,
                        );
                        ui.add_space(12.0);
                        let stats: [(&str, String); 6] = [
                            (tr(lang, "Miamala", "Transactions"), app.transactions.len().to_string()),
                            (tr(lang, "Ankara", "Invoices"), app.invoices.len().to_string()),
                            (tr(lang, "Bili", "Bills"), app.bills.len().to_string()),
                            (tr(lang, "Zinazosubiri", "Pending"), app.pending.len().to_string()),
                            (tr(lang, "Akiba", "Goals"), app.savings_goals.len().to_string()),
                            (tr(lang, "Ukubwa wa DB", "DB Size"), db_size_txt),
                        ];
                        ui.horizontal_wrapped(|ui| {
                            for (lbl, val) in stats {
                                egui::Frame::none()
                                    .fill(p.card_low)
                                    .stroke(Stroke::new(1.0_f32, p.border_soft))
                                    .rounding(Rounding::same(12.0))
                                    .inner_margin(Margin::symmetric(14.0, 10.0))
                                    .show(ui, |ui| {
                                        ui.set_min_width(96.0);
                                        ui.label(
                                            egui::RichText::new(lbl)
                                                .size(11.0)
                                                .color(p.ink_muted),
                                        );
                                        ui.label(
                                            egui::RichText::new(val)
                                                .size(17.0)
                                                .strong()
                                                .color(p.ink),
                                        );
                                    });
                            }
                        });
                        ui.add_space(10.0);
                        ui.horizontal_wrapped(|ui| {
                            if secondary_button(
                                ui,
                                tr(lang, "Fungua Folda ya Data", "Open Data Folder"),
                                p,
                            )
                            .clicked()
                            {
                                if let Some(parent) = app.store.db_path().parent() {
                                    let ps = parent.to_string_lossy().into_owned();
                                    if let Err(e) = open_path_or_url_natively(&ps) {
                                        app.set_err(e);
                                    }
                                }
                            }
                            if secondary_button(ui, tr(lang, "Boresha DB (WAL)", "Optimize DB (WAL)"), p).clicked() {
                                match app.store.checkpoint_wal() {
                                    Ok(_) => app.set_ok(tr(lang, "Database imeboreshwa.", "Database optimized.")),
                                    Err(e) => app.set_err(e.to_string()),
                                }
                            }
                        });
                    });

                    ui.add_space(14.0);

                    card_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        card_header(
                            ui,
                            tr(lang, "Hifadhi, Rejesha & Ripoti (Simu ↔ PC)", "Backup, Restore & Exports"),
                            tr(
                                lang,
                                "Hamisha taarifa za PDF/CSV au sawazisha nakala za Android JSON na Windows",
                                "Export PDF statements, CSV ledgers, and interoperable Android v4 / PC JSON backups",
                            ),
                            p,
                        );
                        ui.add_space(12.0);
                        ui.horizontal_wrapped(|ui| {
                            if primary_button(ui, tr(lang, "Taarifa ya Fedha (PDF)", "Export Statement (PDF)"), p).clicked() {
                                app.export_statement_pdf(snap);
                            }
                            if secondary_button(ui, tr(lang, "Backup ya Simu (Android JSON)", "Export Android JSON"), p).clicked() {
                                match app.store.export_android_compat_json(&app.currency) {
                                    Ok(json) => {
                                        if let Some(path) = rfd::FileDialog::new()
                                            .add_filter("JSON Backup", &["json"])
                                            .set_file_name("mengidata_android_backup.json")
                                            .save_file()
                                        {
                                            let path = if path.extension().is_none() {
                                                path.with_extension("json")
                                            } else {
                                                path
                                            };
                                            match fs::write(&path, json) {
                                                Ok(_) => app.set_ok(format!("Android JSON: {}", path.display())),
                                                Err(e) => app.set_err(e.to_string()),
                                            }
                                        }
                                    }
                                    Err(e) => app.set_err(e),
                                }
                            }
                            if secondary_button(ui, tr(lang, "Backup ya PC (JSON)", "Export PC JSON"), p).clicked() {
                                match app.store.export_backup_json(&app.currency) {
                                    Ok(json) => {
                                        if let Some(path) = rfd::FileDialog::new()
                                            .add_filter("JSON Backup", &["json"])
                                            .set_file_name("vaultledger_pc_backup.json")
                                            .save_file()
                                        {
                                            let path = if path.extension().is_none() {
                                                path.with_extension("json")
                                            } else {
                                                path
                                            };
                                            match fs::write(&path, json) {
                                                Ok(_) => app.set_ok(format!("Backup: {}", path.display())),
                                                Err(e) => app.set_err(e.to_string()),
                                            }
                                        }
                                    }
                                    Err(e) => app.set_err(e),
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
                                            match app.store.import_backup_json(&json) {
                                                Ok(sum) => {
                                                    app.reload();
                                                    app.set_ok(format!(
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
                                                Err(e) => app.set_err(e),
                                            }
                                        }
                                        Err(e) => app.set_err(format!(
                                            "{}: {}",
                                            tr(lang, "Imeshindwa kusoma faili", "Failed to read file"),
                                            e
                                        )),
                                    }
                                }
                            }
                            if secondary_button(ui, tr(lang, "Hamisha Ledger CSV", "Export Ledger CSV"), p).clicked() {
                                let csv = VaultStorage::export_transactions_csv(&app.transactions, &app.currency);
                                if let Some(path) = rfd::FileDialog::new()
                                    .add_filter("CSV Spreadsheet", &["csv"])
                                    .set_file_name("vaultledger_ledger.csv")
                                    .save_file()
                                {
                                    let path = if path.extension().is_none() {
                                        path.with_extension("csv")
                                    } else {
                                        path
                                    };
                                    match fs::write(&path, csv) {
                                        Ok(_) => app.set_ok(format!("CSV: {}", path.display())),
                                        Err(e) => app.set_err(e.to_string()),
                                    }
                                }
                            }
                        });
                    });
                }
                SettingsSection::System => {
                    card_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal_wrapped(|ui| {
                            card_header(
                                ui,
                                tr(lang, "Masasisho ya App (Software Update)", "Software Update"),
                                &format!("VaultLedger Windows x64 · v{}", env!("CARGO_PKG_VERSION")),
                                p,
                            );
                            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                let (st_ink, st_bg, st_bd) = match app.updater.stage {
                                    UpdateStage::UpToDate => (p.emerald, p.emerald_soft, p.emerald_border),
                                    UpdateStage::Available
                                    | UpdateStage::ReadyToInstall
                                    | UpdateStage::Downloading => (p.amber, p.amber_soft, p.amber_border),
                                    UpdateStage::Failed => (p.crimson, p.crimson_soft, p.crimson_border),
                                    UpdateStage::Checking | UpdateStage::Idle => {
                                        (p.ink_muted, p.neutral_soft, p.neutral_border)
                                    }
                                };
                                let badge_txt = if !app.updater.status_text.is_empty() {
                                    app.updater.status_text.clone()
                                } else {
                                    format!("v{}", env!("CARGO_PKG_VERSION"))
                                };
                                pill(ui, &badge_txt, st_ink, st_bg, st_bd);
                            });
                        });
                        ui.add_space(10.0);
                        if draw_toggle_row(
                            ui,
                            "sys_auto_upd",
                            tr(lang, "Kagua Masasisho Kiotomatiki", "Auto-Check on Startup"),
                            tr(
                                lang,
                                "Kagua toleo jipya la GitHub kila programu inapofunguka",
                                "Silently check GitHub Releases whenever VaultLedger launches",
                            ),
                            &mut app.auto_update_check,
                            p,
                        ) {
                            let _ = app.store.set_pref(
                                "auto_update_check",
                                if app.auto_update_check { "1" } else { "0" },
                            );
                        }
                        ui.add_space(10.0);
                        ui.horizontal_wrapped(|ui| {
                            if primary_button(
                                ui,
                                tr(lang, "Fungua Kituo cha Masasisho →", "Open Update Center →"),
                                p,
                            )
                            .clicked()
                            {
                                app.active_tab = NavTab::Updates;
                            }
                            if secondary_button(
                                ui,
                                tr(lang, "Angalia Update Sasa", "Check Now"),
                                p,
                            )
                            .clicked()
                            {
                                app.updater.start_check(ctx, lang, false);
                                app.active_tab = NavTab::Updates;
                            }
                        });
                    });

                    ui.add_space(14.0);

                    card_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        card_header(
                            ui,
                            tr(lang, "Ikoni ya Windows & Taskbar", "Windows Shortcuts & Taskbar"),
                            tr(
                                lang,
                                "Weka shortcut ya Desktop/Start Menu au pini VaultLedger chini kwenye Taskbar",
                                "Create Desktop/Start Menu shortcuts or pin the app to your Taskbar",
                            ),
                            p,
                        );
                        ui.add_space(10.0);
                        ui.horizontal(|ui| {
                            draw_app_brand_icon(ui, 38.0, p.cherry);
                            ui.add_space(8.0);
                            ui.vertical(|ui| {
                                ui.label(
                                    egui::RichText::new(tr(
                                        lang,
                                        "Bofya kulia ikoni ya VaultLedger chini kwenye Taskbar -> 'Pin to taskbar'.",
                                        "Right-click the VaultLedger icon on your bottom Windows Taskbar -> 'Pin to taskbar'.",
                                    ))
                                    .size(12.5)
                                    .color(p.ink),
                                );
                                ui.label(
                                    egui::RichText::new(tr(
                                        lang,
                                        "Unaweza pia kutengeneza shortcut zenye ikoni rasmi ya programu.",
                                        "You can also generate official Desktop & Start Menu shortcuts below.",
                                    ))
                                    .size(11.5)
                                    .color(p.ink_muted),
                                );
                            });
                        });
                        ui.add_space(10.0);
                        ui.horizontal_wrapped(|ui| {
                            if primary_button(
                                ui,
                                tr(lang, "Unda Shortcut (Desktop & Start Menu)", "Create Shortcuts"),
                                p,
                            )
                            .clicked()
                            {
                                match create_windows_shortcuts_native(lang) {
                                    Ok(msg) => app.set_ok(msg),
                                    Err(e) => app.set_err(e),
                                }
                            }
                            if secondary_button(
                                ui,
                                tr(lang, "Onyesha kwenye Explorer", "Show App in Explorer"),
                                p,
                            )
                            .clicked()
                            {
                                if let Err(e) = reveal_exe_in_explorer() {
                                    app.set_err(e);
                                }
                            }
                        });
                    });

                    ui.add_space(14.0);

                    card_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        card_header(
                            ui,
                            tr(lang, "Mikato ya Kibodi", "Keyboard Shortcuts"),
                            tr(
                                lang,
                                "Endesha programu kwa haraka zaidi bila kutumia kipanya",
                                "Navigate and control VaultLedger rapidly from the keyboard",
                            ),
                            p,
                        );
                        ui.add_space(10.0);
                        draw_keycap_row(ui, "Ctrl + K", tr(lang, "Tafuta Popote (Miamala, Ankara, Bili)", "Global Quick Search"), p);
                        ui.add_space(6.0);
                        draw_keycap_row(ui, "Ctrl + 0", tr(lang, "Fungua Pipeline Board (Kanban)", "Open Kanban Pipeline Board"), p);
                        ui.add_space(6.0);
                        draw_keycap_row(ui, "Ctrl + 1..9", tr(lang, "Badilisha kurasa (Tabs)", "Switch navigation tabs"), p);
                        ui.add_space(6.0);
                        draw_keycap_row(ui, "Ctrl + D", tr(lang, "Badili Mandhari (Giza / Mwanga)", "Toggle Dark / Light theme"), p);
                        ui.add_space(6.0);
                        draw_keycap_row(ui, "Ctrl + H", tr(lang, "Ficha / Onyesha Kiasi cha Fedha", "Hide / Reveal monetary amounts"), p);
                        ui.add_space(6.0);
                        draw_keycap_row(ui, "Ctrl + L", tr(lang, "Funga Programu kwa PIN", "Lock workspace with PIN"), p);
                        ui.add_space(6.0);
                        draw_keycap_row(ui, "F5", tr(lang, "Onyesha upya taarifa kutoka SQLite", "Reload data from SQLite"), p);
                    });
                }
            }
    }

    pub(crate) fn draw_updates(
        &mut self,
        ui: &mut egui::Ui,
        ctx: &egui::Context,
        p: Palette,
    ) {
        let lang = self.lang;
        let now_t = ctx.input(|i| i.time);
        let current_ver = env!("CARGO_PKG_VERSION");

        page_header(
            ui,
            tr(lang, "Masasisho ya App", "Software Update"),
            tr(
                lang,
                "Kituo rasmi cha masasisho ya VaultLedger Windows x64 moja kwa moja kutoka GitHub",
                "Official VaultLedger Windows x64 release channel synced directly with GitHub",
            ),
            p,
        );

        let avail = ui.available_width();
        let col_w = avail.min(720.0);
        let side_pad = ((avail - col_w) * 0.5).max(0.0);

        egui::Frame::none()
            .inner_margin(Margin::symmetric(side_pad, 0.0))
            .show(ui, |ui| {
                ui.set_width(col_w);

                let has_update = self.updater.has_newer_update();
                let is_error = self.updater.stage == UpdateStage::Failed;
                let is_checking = self.updater.stage == UpdateStage::Checking;
                let is_downloading = self.updater.stage == UpdateStage::Downloading;
                let is_ready = self.updater.stage == UpdateStage::ReadyToInstall;

                let status_col = if has_update || self.updater.stage == UpdateStage::UpToDate {
                    p.emerald
                } else if is_error {
                    p.crimson
                } else if is_checking {
                    p.amber
                } else {
                    p.ink_muted
                };
                let pill_bg = if has_update || self.updater.stage == UpdateStage::UpToDate {
                    p.emerald_soft
                } else if is_error {
                    p.crimson_soft
                } else if is_checking {
                    p.amber_soft
                } else {
                    p.card_high
                };
                let pill_bd = if has_update || self.updater.stage == UpdateStage::UpToDate {
                    p.emerald_border
                } else if is_error {
                    p.crimson_border
                } else if is_checking {
                    p.amber_border
                } else {
                    p.border
                };

                // 1. Signature Samsung One UI 8.5 Centered System Update Hero Stage
                card_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());
                    ui.add_space(6.0);
                    ui.vertical_centered(|ui| {
                        // Top Status Pill
                        let status_caps = match self.updater.stage {
                            UpdateStage::Available => {
                                tr(lang, "TOLEO JIPYA LINAPATIKANA", "NEW UPDATE AVAILABLE")
                            }
                            UpdateStage::Downloading => {
                                tr(lang, "INAPAKUA SASISHO", "DOWNLOADING UPDATE")
                            }
                            UpdateStage::ReadyToInstall => tr(
                                lang,
                                "IMEPAKULIWA — TAYARI KUSAKINISHA",
                                "DOWNLOADED — READY TO INSTALL",
                            ),
                            UpdateStage::Checking => {
                                tr(lang, "INAKAGUA GITHUB...", "CHECKING FOR UPDATES...")
                            }
                            UpdateStage::Failed => tr(lang, "ILANI YA SASISHO", "UPDATE NOTICE"),
                            UpdateStage::UpToDate => {
                                tr(lang, "UKO KWENYE TOLEO LA KISASA", "UP TO DATE")
                            }
                            UpdateStage::Idle => {
                                tr(lang, "TOLEO RASMI LA GITHUB", "OFFICIAL RELEASE CHANNEL")
                            }
                        };
                        egui::Frame::none()
                            .fill(pill_bg)
                            .stroke(Stroke::new(1.0_f32, pill_bd))
                            .rounding(Rounding::same(16.0))
                            .inner_margin(Margin::symmetric(14.0, 5.0))
                            .show(ui, |ui| {
                                ui.horizontal(|ui| {
                                    if has_update || is_checking {
                                        let (dr, _) =
                                            ui.allocate_exact_size(Vec2::splat(9.0), Sense::hover());
                                        draw_pulse_dot(
                                            ui.painter(),
                                            dr.center(),
                                            3.2,
                                            now_t,
                                            status_col,
                                        );
                                    }
                                    ui.label(
                                        egui::RichText::new(status_caps)
                                            .size(11.0)
                                            .strong()
                                            .color(status_col),
                                    );
                                });
                            });

                        ui.add_space(18.0);

                        // Centered VaultLedger Squircle Emblem with Floating Status Badge
                        let emblem_size = 86.0_f32;
                        let (emblem_r, _) =
                            ui.allocate_exact_size(Vec2::splat(emblem_size), Sense::hover());
                        let squircle_bg = if p.is_dark { p.card_low } else { p.card_high };
                        ui.painter().rect(
                            emblem_r,
                            Rounding::same(24.0),
                            squircle_bg,
                            Stroke::new(1.2_f32, p.border),
                        );
                        let inner_icon_r = emblem_r.shrink(12.0);
                        draw_app_brand_icon_in_rect(ctx, ui.painter(), inner_icon_r, p.cherry);

                        // Floating bottom-right status badge
                        let badge_c = Pos2::new(emblem_r.right() - 10.0, emblem_r.bottom() - 10.0);
                        let badge_col = if has_update || self.updater.stage == UpdateStage::UpToDate {
                            p.emerald
                        } else if is_error {
                            p.crimson
                        } else {
                            p.cherry
                        };
                        ui.painter().circle_filled(badge_c, 15.0, badge_col);
                        ui.painter()
                            .circle_stroke(badge_c, 15.0, Stroke::new(2.5_f32, p.card));
                        if is_checking || is_downloading {
                            let st = Stroke::new(1.8_f32, Color32::WHITE);
                            ui.painter().line_segment(
                                [
                                    Pos2::new(badge_c.x, badge_c.y - 5.0),
                                    Pos2::new(badge_c.x, badge_c.y + 4.0),
                                ],
                                st,
                            );
                            ui.painter().line_segment(
                                [
                                    Pos2::new(badge_c.x - 4.0, badge_c.y + 0.5),
                                    Pos2::new(badge_c.x, badge_c.y + 4.5),
                                ],
                                st,
                            );
                            ui.painter().line_segment(
                                [
                                    Pos2::new(badge_c.x + 4.0, badge_c.y + 0.5),
                                    Pos2::new(badge_c.x, badge_c.y + 4.5),
                                ],
                                st,
                            );
                        } else if is_error {
                            ui.painter().text(
                                badge_c,
                                egui::Align2::CENTER_CENTER,
                                "!",
                                egui::FontId::proportional(14.5),
                                Color32::WHITE,
                            );
                        } else {
                            // Crisp Checkmark
                            let st = Stroke::new(2.0_f32, Color32::WHITE);
                            ui.painter().line_segment(
                                [
                                    Pos2::new(badge_c.x - 4.5, badge_c.y + 0.5),
                                    Pos2::new(badge_c.x - 1.2, badge_c.y + 4.0),
                                ],
                                st,
                            );
                            ui.painter().line_segment(
                                [
                                    Pos2::new(badge_c.x - 1.2, badge_c.y + 4.0),
                                    Pos2::new(badge_c.x + 5.0, badge_c.y - 3.5),
                                ],
                                st,
                            );
                        }

                        ui.add_space(16.0);

                        // Bold Expressive Headline
                        let target_ver = self
                            .updater
                            .release
                            .as_ref()
                            .map(|r| r.version.as_str())
                            .unwrap_or(current_ver);
                        let pct = (self.updater.download_fraction() * 100.0).round() as u32;
                        let headline = match self.updater.stage {
                            UpdateStage::Available => format!(
                                "VaultLedger v{} {}",
                                target_ver,
                                tr(lang, "Inapatikana", "Available")
                            ),
                            UpdateStage::Downloading => format!(
                                "{} v{} ({pct}%)",
                                tr(lang, "Inapakua", "Downloading"),
                                target_ver
                            ),
                            UpdateStage::ReadyToInstall => format!(
                                "v{} {}",
                                target_ver,
                                tr(lang, "Ipo Tayari Kusakinishwa", "Ready to Install")
                            ),
                            UpdateStage::Checking => {
                                tr(lang, "Inatafuta Toleo Jipya...", "Checking for Updates...")
                                    .to_string()
                            }
                            UpdateStage::Failed => {
                                tr(lang, "Ukaguzi Umesitishwa", "Update Interrupted").to_string()
                            }
                            _ => tr(
                                lang,
                                "Programu Iko Kwenye Toleo Jipya",
                                "Your App Is Up to Date",
                            )
                            .to_string(),
                        };
                        ui.label(egui::RichText::new(headline).size(22.0).strong().color(p.ink));

                        ui.add_space(10.0);

                        // Version Transition Pill Row: [v10.9.0] -> [vX.Y.Z]
                        ui.horizontal(|ui| {
                            let pill_w_est = if has_update && target_ver != current_ver {
                                182.0
                            } else {
                                72.0
                            };
                            ui.add_space(((ui.available_width() - pill_w_est) * 0.5).max(0.0));
                            pill(
                                ui,
                                &format!("v{current_ver}"),
                                p.ink_muted,
                                p.card_high,
                                p.border,
                            );
                            if has_update && target_ver != current_ver {
                                ui.label(
                                    egui::RichText::new("→")
                                        .size(14.0)
                                        .strong()
                                        .color(p.emerald),
                                );
                                pill(
                                    ui,
                                    &format!("v{target_ver}"),
                                    p.emerald,
                                    p.emerald_soft,
                                    p.emerald_border,
                                );
                            }
                        });

                        // 4-Step Animated Update Pipeline Stepper
                        let active_step: i32 = match self.updater.stage {
                            UpdateStage::Checking => 0,
                            UpdateStage::Available => 1,
                            UpdateStage::Downloading => 1,
                            UpdateStage::ReadyToInstall => 3,
                            _ => -1,
                        };
                        if active_step >= 0 {
                            ui.add_space(16.0);
                            draw_update_pipeline_stepper(ui, active_step, lang, p);
                        }

                        // Subtitle / Error / Size Metadata
                        let sub_info = match self.updater.stage {
                            UpdateStage::Available => self.updater.release.as_ref().map(|r| {
                                let sz = if r.asset_size_bytes > 0 {
                                    format_bytes_mb(r.asset_size_bytes)
                                } else {
                                    "Windows x64 .exe".to_string()
                                };
                                if r.published_at.is_empty() {
                                    sz
                                } else {
                                    format!("{sz} · {}", r.published_at)
                                }
                            }),
                            UpdateStage::ReadyToInstall => Some(
                                tr(
                                    lang,
                                    "Faili la Windows (.exe) limethibitishwa na liko tayari.",
                                    "Windows executable verified and ready to install.",
                                )
                                .to_string(),
                            ),
                            UpdateStage::Failed => Some(self.updater.status_text.clone()),
                            UpdateStage::UpToDate => Some(format!(
                                "Windows x64 · v{current_ver} · {}",
                                tr(lang, "Hakuna sasisho jipya", "Latest release active")
                            )),
                            _ => None,
                        };
                        if let Some(txt) = sub_info {
                            if !txt.trim().is_empty() {
                                ui.add_space(8.0);
                                ui.label(
                                    egui::RichText::new(txt)
                                        .size(12.5)
                                        .color(if is_error { p.crimson } else { p.ink_muted }),
                                );
                            }
                        }

                        ui.add_space(18.0);

                        // Dynamic Action Area & Live Download Telemetry
                        if is_downloading {
                            let frac = self.updater.download_fraction();
                            let (bar_r, _) = ui.allocate_exact_size(
                                Vec2::new(ui.available_width(), 9.0),
                                Sense::hover(),
                            );
                            draw_animated_bar(
                                ui.painter(),
                                bar_r,
                                frac.max(0.02),
                                p.card_high,
                                p.emerald,
                                now_t,
                                4.5,
                            );
                            ui.add_space(12.0);

                            // 3-Column Live Telemetry Metric Pills (Kasi | Ukubwa | Muda)
                            let done_str = format_bytes_mb(self.updater.dl_bytes);
                            let total_str = if self.updater.dl_total_bytes > 0 {
                                format_bytes_mb(self.updater.dl_total_bytes)
                            } else {
                                "...".to_string()
                            };
                            let speed_str = format_speed(self.updater.dl_speed_bps);
                            let eta_str = format_eta(self.updater.eta_seconds());

                            ui.columns(3, |cols| {
                                draw_update_metric_pill(
                                    &mut cols[0],
                                    tr(lang, "Kasi", "Speed"),
                                    &speed_str,
                                    p.emerald,
                                    p,
                                );
                                draw_update_metric_pill(
                                    &mut cols[1],
                                    tr(lang, "Imepakuliwa", "Downloaded"),
                                    &format!("{done_str} / {total_str}"),
                                    p.ink,
                                    p,
                                );
                                draw_update_metric_pill(
                                    &mut cols[2],
                                    tr(lang, "Muda", "ETA"),
                                    &eta_str,
                                    p.amber,
                                    p,
                                );
                            });

                            ui.add_space(12.0);
                            if danger_button(
                                ui,
                                tr(lang, "Sitisha Upakuaji", "Cancel Download"),
                                p,
                            )
                            .clicked()
                            {
                                self.updater.cancel(lang);
                            }
                        } else if is_checking {
                            let pulse = ((now_t * 1.4).sin() * 0.5 + 0.5) as f32;
                            let (bar_r, _) = ui.allocate_exact_size(
                                Vec2::new(ui.available_width(), 6.0),
                                Sense::hover(),
                            );
                            draw_animated_bar(
                                ui.painter(),
                                bar_r,
                                0.25 + pulse * 0.55,
                                p.card_high,
                                p.cherry,
                                now_t,
                                3.0,
                            );
                            ui.add_space(12.0);
                            if secondary_button(ui, tr(lang, "Ghairi", "Cancel"), p).clicked() {
                                self.updater.cancel(lang);
                            }
                        } else if let Some(asset) = self.updater.downloaded.clone().filter(|_| is_ready) {
                            let install_btn = ui.add(
                                egui::Button::new(
                                    egui::RichText::new(tr(
                                        lang,
                                        "Sakinisha & Anzisha Upya",
                                        "Install & Restart Now",
                                    ))
                                    .size(14.0)
                                    .strong()
                                    .color(Color32::WHITE),
                                )
                                .fill(p.emerald)
                                .stroke(Stroke::new(1.0_f32, p.emerald))
                                .rounding(Rounding::same(22.0))
                                .min_size(Vec2::new(ui.available_width(), 44.0)),
                            );
                            if install_btn.clicked() {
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
                            let dl_btn = ui.add(
                                egui::Button::new(
                                    egui::RichText::new(tr(
                                        lang,
                                        "Pakua & Sakinisha Sasa",
                                        "Download & Install Update",
                                    ))
                                    .size(14.0)
                                    .strong()
                                    .color(Color32::WHITE),
                                )
                                .fill(p.emerald)
                                .stroke(Stroke::new(1.0_f32, p.emerald))
                                .rounding(Rounding::same(22.0))
                                .min_size(Vec2::new(ui.available_width(), 44.0)),
                            );
                            if dl_btn.clicked() {
                                self.updater.start_download(ctx, lang);
                            }
                        } else {
                            let check_btn = ui.add(
                                egui::Button::new(
                                    egui::RichText::new(tr(
                                        lang,
                                        "Angalia Masasisho Sasa",
                                        "Check for Updates",
                                    ))
                                    .size(14.0)
                                    .strong()
                                    .color(Color32::WHITE),
                                )
                                .fill(p.cherry)
                                .stroke(Stroke::new(1.0_f32, p.cherry))
                                .rounding(Rounding::same(22.0))
                                .min_size(Vec2::new(ui.available_width(), 44.0)),
                            );
                            if check_btn.clicked() {
                                self.updater.start_check(ctx, lang, false);
                            }
                        }
                    });
                    ui.add_space(4.0);
                });

                // 2. Formatted Release Notes Card
                if let Some(rel) = self.updater.release.clone() {
                    if !rel.notes_lines.is_empty() || !rel.notes.trim().is_empty() {
                        ui.add_space(14.0);
                        card_frame(p).show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            ui.horizontal(|ui| {
                                card_header(
                                    ui,
                                    &format!(
                                        "{} v{}",
                                        tr(lang, "Maboresho", "What's New in"),
                                        rel.version
                                    ),
                                    rel.name.trim(),
                                    p,
                                );
                                ui.with_layout(
                                    egui::Layout::right_to_left(egui::Align::Center),
                                    |ui| {
                                        if rel.asset_size_bytes > 0 {
                                            pill(
                                                ui,
                                                &format_bytes_mb(rel.asset_size_bytes),
                                                p.emerald,
                                                p.emerald_soft,
                                                p.emerald_border,
                                            );
                                        }
                                        if !rel.published_at.is_empty() {
                                            pill(
                                                ui,
                                                &rel.published_at,
                                                p.ink_muted,
                                                p.card_high,
                                                p.border,
                                            );
                                        }
                                    },
                                );
                            });
                            ui.add_space(10.0);
                            recessed_frame(p).show(ui, |ui| {
                                ui.set_width(ui.available_width());
                                if !rel.notes_lines.is_empty() {
                                    for (idx, line) in rel.notes_lines.iter().enumerate() {
                                        if idx > 0 {
                                            ui.add_space(6.0);
                                        }
                                        ui.horizontal(|ui| {
                                            let (dot_r, _) = ui.allocate_exact_size(
                                                Vec2::splat(10.0),
                                                Sense::hover(),
                                            );
                                            ui.painter().circle_filled(
                                                dot_r.center(),
                                                3.0,
                                                p.emerald,
                                            );
                                            ui.label(
                                                egui::RichText::new(line)
                                                    .size(12.5)
                                                    .color(p.ink),
                                            );
                                        });
                                    }
                                } else {
                                    ui.label(
                                        egui::RichText::new(rel.notes.trim())
                                            .size(12.5)
                                            .color(p.ink),
                                    );
                                }
                            });
                        });
                    }
                }

                // 3. Grouped Update Settings, Zero-Loss Safety & Cache Card
                ui.add_space(14.0);
                card_frame(p).show(ui, |ui| {
                    ui.set_width(ui.available_width());

                    // Auto-Check Toggle Row
                    ui.horizontal(|ui| {
                        ui.vertical(|ui| {
                            ui.label(
                                egui::RichText::new(tr(
                                    lang,
                                    "Kagua Masasisho Kiotomatiki",
                                    "Auto-Check on Startup",
                                ))
                                .size(13.5)
                                .strong()
                                .color(p.ink),
                            );
                            ui.label(
                                egui::RichText::new(tr(
                                    lang,
                                    "Hukagua toleo jipya kimyakimya kila programu inapofunguka.",
                                    "Silently checks GitHub Releases each time VaultLedger opens.",
                                ))
                                .size(12.0)
                                .color(p.ink_muted),
                            );
                        });
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            if toggle_switch(ui, "upd_auto_check", &mut self.auto_update_check, p).clicked() {
                                let _ = self.store.set_pref(
                                    "auto_update_check",
                                    if self.auto_update_check { "1" } else { "0" },
                                );
                            }
                        });
                    });

                    ui.add_space(10.0);

                    // Last Checked & Zero-Loss Safety Box
                    recessed_frame(p).show(ui, |ui| {
                        ui.set_width(ui.available_width());
                        ui.horizontal(|ui| {
                            ui.label(
                                egui::RichText::new(tr(lang, "Ukaguzi wa Mwisho", "Last Checked"))
                                    .size(12.5)
                                    .strong()
                                    .color(p.ink),
                            );
                            ui.with_layout(
                                egui::Layout::right_to_left(egui::Align::Center),
                                |ui| {
                                    ui.label(
                                        egui::RichText::new(self.updater.format_last_checked(lang))
                                            .size(12.0)
                                            .color(p.ink_muted),
                                    );
                                },
                            );
                        });
                    });

                    ui.add_space(8.0);

                    egui::Frame::none()
                        .fill(p.emerald_soft)
                        .stroke(Stroke::new(1.0_f32, p.emerald_border))
                        .rounding(Rounding::same(12.0))
                        .inner_margin(Margin::symmetric(12.0, 9.0))
                        .show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            ui.horizontal(|ui| {
                                let (dot_r, _) =
                                    ui.allocate_exact_size(Vec2::splat(9.0), Sense::hover());
                                ui.painter()
                                    .circle_filled(dot_r.center(), 3.2, p.emerald);
                                ui.label(
                                    egui::RichText::new(tr(
                                        lang,
                                        "Hifadhi Salama: Data zako za SQLite zinahifadhiwa salama kabla na baada ya kusakinisha toleo jipya.",
                                        "Zero-Loss Safety: Your SQLite ledger data remains safely preserved across every update.",
                                    ))
                                    .size(12.0)
                                    .color(p.ink),
                                );
                            });
                        });

                    ui.add_space(12.0);
                    ui.horizontal_wrapped(|ui| {
                        let cache_lbl = if self.updater.cache_bytes > 0 {
                            format!(
                                "{} ({})",
                                tr(lang, "Safisha Cache ya Update", "Clear Update Cache"),
                                format_bytes_mb(self.updater.cache_bytes)
                            )
                        } else {
                            tr(lang, "Safisha Cache ya Update", "Clear Update Cache").to_string()
                        };
                        if secondary_button(ui, &cache_lbl, p).clicked() {
                            match self.updater.clear_cache(lang) {
                                Ok(freed) => self.set_ok(format!(
                                    "{}: {}",
                                    tr(lang, "Cache imesafishwa", "Cleared update cache"),
                                    format_bytes_mb(freed)
                                )),
                                Err(e) => self.set_err(e),
                            }
                        }

                        if secondary_button(
                            ui,
                            tr(lang, "Fungua Folda ya Update", "Open Updates Folder"),
                            p,
                        )
                        .clicked()
                        {
                            if let Err(e) = open_updates_folder() {
                                self.set_err(e);
                            }
                        }

                        let url = self
                            .updater
                            .release
                            .as_ref()
                            .map(|r| r.html_url.clone())
                            .filter(|u| !u.is_empty())
                            .unwrap_or_else(|| RELEASES_LATEST_URL.to_string());
                        if secondary_button(
                            ui,
                            tr(lang, "GitHub Releases →", "GitHub Releases →"),
                            p,
                        )
                        .clicked()
                        {
                            open_url_in_browser(ctx, &url);
                        }
                    });
                });
            });
    }
}

fn draw_update_pipeline_stepper(
    ui: &mut egui::Ui,
    active_step: i32,
    lang: AppLanguage,
    p: Palette,
) {
    let steps = [
        tr(lang, "Kagua", "Check"),
        tr(lang, "Pakua", "Download"),
        tr(lang, "Thibitisha", "Verify"),
        tr(lang, "Sakinisha", "Install"),
    ];
    let total_w = ui.available_width().min(540.0);
    let (rect, _) = ui.allocate_exact_size(Vec2::new(total_w, 46.0), Sense::hover());
    let painter = ui.painter();
    let count = steps.len();
    let pad_x = 34.0_f32;
    let span = (rect.width() - pad_x * 2.0).max(60.0);
    let y_nodes = rect.top() + 14.0;

    for i in 0..(count - 1) {
        let x1 = rect.left() + pad_x + span * (i as f32 / (count - 1) as f32);
        let x2 = rect.left() + pad_x + span * ((i + 1) as f32 / (count - 1) as f32);
        let col = if active_step > i as i32 {
            p.emerald
        } else {
            p.border
        };
        painter.line_segment(
            [Pos2::new(x1 + 14.0, y_nodes), Pos2::new(x2 - 14.0, y_nodes)],
            Stroke::new(2.0_f32, col),
        );
    }

    for (idx, lbl) in steps.iter().enumerate() {
        let cx = rect.left() + pad_x + span * (idx as f32 / (count - 1) as f32);
        let center = Pos2::new(cx, y_nodes);
        let completed = active_step > idx as i32;
        let current = active_step == idx as i32;
        let node_col = if completed {
            p.emerald
        } else if current {
            p.cherry
        } else {
            p.card_high
        };
        let txt_col = if completed {
            p.emerald
        } else if current {
            p.ink
        } else {
            p.ink_muted
        };
        painter.circle_filled(center, 11.0, node_col);
        if !completed && !current {
            painter.circle_stroke(center, 11.0, Stroke::new(1.0_f32, p.border));
        }
        painter.text(
            center,
            egui::Align2::CENTER_CENTER,
            if completed { "✓".to_string() } else { format!("{}", idx + 1) },
            egui::FontId::proportional(10.5),
            if completed || current { Color32::WHITE } else { p.ink_muted },
        );
        painter.text(
            Pos2::new(cx, y_nodes + 22.0),
            egui::Align2::CENTER_CENTER,
            *lbl,
            egui::FontId::proportional(10.5),
            txt_col,
        );
    }
}

fn draw_update_metric_pill(
    ui: &mut egui::Ui,
    label: &str,
    value: &str,
    accent: Color32,
    p: Palette,
) {
    recessed_frame(p).show(ui, |ui| {
        ui.set_width(ui.available_width());
        ui.vertical_centered(|ui| {
            ui.label(egui::RichText::new(label).size(10.5).color(p.ink_muted));
            ui.label(egui::RichText::new(value).size(12.5).strong().color(accent));
        });
    });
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
            if self.auto_update_check {
                self.updater.start_check(ctx, lang, true);
            }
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
        let p = Palette::for_mode_alert_and_accent(
            self.theme_mode,
            spending_alert.severity,
            self.accent_theme,
        );
        apply_window_scale(ctx, self.ui_scale_mode);
        apply_theme_with_density(ctx, p, self.compact_ui);
        let (now_t, enter_p) = self.motion.tick(
            ctx,
            self.active_tab,
            self.period,
            snap.wallet_balance.cents() as i64,
            snap.all_cash_in.cents() as i64,
            snap.all_cash_out.cents() as i64,
        );

        // Global Escape closes overlays even while typing in search box
        if !self.app_locked && ctx.input(|i| i.key_pressed(egui::Key::Escape)) {
            if self.search_open {
                self.search_open = false;
            }
            if self.notif_open {
                self.notif_open = false;
            }
            if let Some(m) = self.open_popup.take() {
                if matches!(m, PopupModal::EditTxn) {
                    self.txn_editing_id = None;
                }
            }
        }
        // Global Ctrl+K Command Search works anywhere when unlocked
        if !self.app_locked && ctx.input(|i| (i.modifiers.ctrl || i.modifiers.command) && i.key_pressed(egui::Key::K)) {
            self.search_open = !self.search_open;
            self.notif_open = false;
            if self.search_open {
                self.search_query.clear();
            }
        }

        // Windows Desktop Keyboard Shortcuts (only when not locked & not typing inside an input)
        if !self.app_locked && !ctx.wants_keyboard_input() {
            let (f5, ctrl_d, ctrl_h, ctrl_l, tab_num) = ctx.input(|i| {
                let ctrl = i.modifiers.ctrl || i.modifiers.command;
                let tab = if ctrl && i.key_pressed(egui::Key::Num0) {
                    Some(NavTab::Pipeline)
                } else if ctrl && i.key_pressed(egui::Key::Num1) {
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
                                    ui.label(
                                        egui::RichText::new("VaultLedger")
                                            .font(font_bold(16.0))
                                            .color(p.ink),
                                    );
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
                                                .font(font_semi(10.0))
                                                .color(p.ink_muted),
                                        );
                                    });
                                    ui.add_space(3.0);
                                    ui.add(
                                        egui::Label::new(
                                            egui::RichText::new(format_money_cents(
                                                self.motion.animated_balance_cents(),
                                                &self.currency,
                                                self.hide_amounts,
                                            ))
                                            .font(font_mono_bold(16.0))
                                            .color(if snap.wallet_balance.cents() >= 0 { p.emerald } else { p.crimson }),
                                        )
                                        .truncate(),
                                    );
                                });
                            ui.add_space(8.0);
                        }

                        egui::ScrollArea::vertical().show(ui, |ui| {
                            if !is_compact {
                                draw_nav_section_label(ui, tr(lang, "MUHTASARI", "OVERVIEW"), p);
                            }
                            let pipe_total_badge = {
                                let t = pending_badge.unwrap_or(0)
                                    + bills_badge.unwrap_or(0)
                                    + invoices_badge.unwrap_or(0);
                                (t > 0).then_some(t)
                            };
                            for (tab, label, badge) in [
                                (NavTab::Dashboard, tr(lang, "Mwanzo", "Dashboard"), None),
                                (NavTab::Pipeline, tr(lang, "Pipeline", "Pipeline"), pipe_total_badge),
                                (NavTab::Wallet, tr(lang, "Wallet & Transfer", "Wallet & Transfer"), None),
                                (NavTab::Transactions, tr(lang, "Ledger (Miamala)", "Ledger"), None),
                            ] {
                                if draw_sidebar_item(ui, self.active_tab == tab, is_compact, tab, label, badge, now_t, p).clicked() {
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
                                self.active_tab == NavTab::Updates,
                                is_compact,
                                NavTab::Updates,
                                tr(lang, "Masasisho ya App", "Software Update"),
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
                                self.active_tab = NavTab::Updates;
                            }
                            ui.add_space(2.0);
                            if draw_sidebar_item(
                                ui,
                                self.active_tab == NavTab::Settings,
                                is_compact,
                                NavTab::Settings,
                                tr(lang, "Mipangilio", "Settings"),
                                None,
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

                        // Global Notification Bell circular button (real overdue/open alerts + update indicator)
                        let overdue_alerts = {
                            let inv_ov = self.invoices.iter().filter(|i| i.is_overdue(&self.today_iso)).count();
                            let bill_ov = self.bills.iter().filter(|b| b.is_overdue(&self.today_iso)).count();
                            let pend_ov = self.pending.iter().filter(|x| x.is_overdue(&self.today_iso)).count();
                            let upd = if self.updater.has_newer_update() { 1 } else { 0 };
                            inv_ov + bill_ov + pend_ov + upd
                        };
                        let notif_tip = if overdue_alerts > 0 {
                            format!("{} ({})", tr(lang, "Arifa", "Notifications"), overdue_alerts)
                        } else {
                            tr(lang, "Arifa & Tahadhari", "Notifications").to_string()
                        };
                        if icon_circle_btn(
                            ui,
                            "top_notif",
                            32.0,
                            if self.notif_open { p.cherry_soft } else { p.card_high },
                            if self.notif_open { p.cherry } else { p.border },
                            &notif_tip,
                            |painter, center| {
                                let bell_col = if self.notif_open { p.cherry } else { p.ink };
                                let st = Stroke::new(1.5_f32, bell_col);
                                painter.line_segment(
                                    [Pos2::new(center.x - 5.5, center.y + 3.0), Pos2::new(center.x + 5.5, center.y + 3.0)],
                                    st,
                                );
                                painter.rect_stroke(
                                    egui::Rect::from_center_size(Pos2::new(center.x, center.y - 0.8), Vec2::new(8.2, 7.6)),
                                    Rounding { nw: 4.1, ne: 4.1, sw: 1.0, se: 1.0 },
                                    st,
                                );
                                painter.circle_filled(Pos2::new(center.x, center.y + 5.2), 1.4, bell_col);
                                if overdue_alerts > 0 {
                                    painter.circle_filled(Pos2::new(center.x + 7.5, center.y - 7.5), 4.2, p.crimson);
                                    painter.circle_stroke(
                                        Pos2::new(center.x + 7.5, center.y - 7.5),
                                        4.2,
                                        Stroke::new(1.0_f32, p.card_high),
                                    );
                                }
                            },
                        )
                        .clicked()
                        {
                            self.notif_open = !self.notif_open;
                            if self.notif_open {
                                self.search_open = false;
                            }
                        }

                        // Global Command Search circular button (Ctrl+K)
                        if icon_circle_btn(
                            ui,
                            "top_search",
                            32.0,
                            if self.search_open { p.cherry_soft } else { p.card_high },
                            if self.search_open { p.cherry } else { p.border },
                            tr(lang, "Tafuta Popote (Ctrl+K)", "Quick Search (Ctrl+K)"),
                            |painter, center| {
                                let sc = if self.search_open { p.cherry } else { p.ink };
                                let st = Stroke::new(1.55_f32, sc);
                                painter.circle_stroke(Pos2::new(center.x - 1.5, center.y - 1.5), 4.6, st);
                                painter.line_segment(
                                    [Pos2::new(center.x + 1.9, center.y + 1.9), Pos2::new(center.x + 5.6, center.y + 5.6)],
                                    st,
                                );
                            },
                        )
                        .clicked()
                        {
                            self.search_open = !self.search_open;
                            if self.search_open {
                                self.notif_open = false;
                                self.search_query.clear();
                            }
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
                let show_live_pill = avail_w >= 820.0;
                let dock_w_id = ui.id().with("bottom_dock_capsule_w").with(show_live_pill);
                let fallback_w = if show_live_pill { 690.0 } else { 440.0 };
                let last_w = ctx.data(|d| d.get_temp::<f32>(dock_w_id)).unwrap_or(fallback_w);
                let left_pad = ((avail_w - last_w) * 0.5).max(0.0);

                ui.horizontal(|ui| {
                    ui.add_space(left_pad);
                    let cap_resp = egui::Frame::none()
                        .fill(if p.is_dark {
                            Color32::from_rgba_unmultiplied(0x1B, 0x1D, 0x26, 238)
                        } else {
                            Color32::from_rgba_unmultiplied(0xFF, 0xFF, 0xFF, 240)
                        })
                        .stroke(Stroke::new(
                            1.0_f32,
                            if p.is_dark {
                                Color32::from_rgba_unmultiplied(255, 255, 255, 34)
                            } else {
                                p.border
                            },
                        ))
                        .rounding(Rounding::same(28.0))
                        .inner_margin(Margin::symmetric(14.0, 5.0))
                        .show(ui, |ui| {
                            ui.horizontal(|ui| {
                                ui.spacing_mut().item_spacing.x = if avail_w < 920.0 { 4.0 } else { 6.0 };
                                // Signature Admin Dashboard V45 vibrant multi-color dock tiles
                                let dock_items = [
                                    (NavTab::Dashboard, Color32::from_rgb(0x25, 0x63, 0xEB), tr(lang, "Mwanzo", "Dashboard")),
                                    (NavTab::Pipeline, Color32::from_rgb(0x0E, 0xA5, 0xE9), tr(lang, "Pipeline", "Pipeline Board")),
                                    (NavTab::Wallet, Color32::from_rgb(0x63, 0x66, 0xF1), tr(lang, "Wallet & Transfer", "Wallet & Transfer")),
                                    (NavTab::Transactions, p.cherry, tr(lang, "Ledger (Miamala)", "Ledger")),
                                    (NavTab::Pending, Color32::from_rgb(0xF5, 0x9E, 0x0B), tr(lang, "Zinazosubiri", "Pending")),
                                    (NavTab::Bills, Color32::from_rgb(0xF9, 0x73, 0x16), tr(lang, "Bili", "Bills")),
                                    (NavTab::Invoices, Color32::from_rgb(0xEC, 0x48, 0x99), tr(lang, "Ankara", "Invoices")),
                                    (NavTab::Analytics, Color32::from_rgb(0x10, 0xB9, 0x81), tr(lang, "Takwimu", "Analytics")),
                                    (NavTab::Savings, Color32::from_rgb(0x8B, 0x5C, 0xF6), tr(lang, "Akiba", "Savings")),
                                ];
                                for (tab, accent_col, tip) in dock_items {
                                    if dock_tab_circle(ui, self.active_tab == tab, tab, accent_col, tip, p).clicked() {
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
                // Soft ambient studio glow behind floating glass dashboard cards
                draw_ambient_glass_backdrop(ui.painter(), ui.max_rect(), p);
                let avail = ui.available_width();
                let max_w = 1380.0_f32.min(avail);
                let side_pad = ((avail - max_w) * 0.5).max(0.0);

                egui::Frame::none()
                    .inner_margin(Margin::symmetric(side_pad, 0.0))
                    .show(ui, |ui| {
                        ui.set_width(max_w);

                        let banner_ver = self
                            .updater
                            .release
                            .as_ref()
                            .map(|r| r.tag.clone())
                            .unwrap_or_default();
                        let show_banner = self.updater.has_newer_update()
                            && self.active_tab != NavTab::Updates
                            && (self.updater.stage != UpdateStage::Available
                                || self.update_banner_dismissed.as_deref() != Some(banner_ver.as_str()));

                        if show_banner {
                            egui::Frame::none()
                                .fill(p.card)
                                .stroke(Stroke::new(1.0_f32, p.emerald_border))
                                .rounding(Rounding::same(16.0))
                                .inner_margin(Margin::symmetric(14.0, 11.0))
                                .show(ui, |ui| {
                                    ui.set_width(ui.available_width());
                                    ui.horizontal(|ui| {
                                        let (sq, _) = ui.allocate_exact_size(
                                            Vec2::splat(36.0),
                                            Sense::hover(),
                                        );
                                        ui.painter().rect(
                                            sq,
                                            Rounding::same(11.0),
                                            p.emerald_soft,
                                            Stroke::new(1.0_f32, p.emerald_border),
                                        );
                                        draw_nav_icon(
                                            ui.painter(),
                                            sq.center(),
                                            16.0,
                                            NavTab::Updates,
                                            p.emerald,
                                        );
                                        ui.add_space(4.0);
                                        let tag_lbl = self
                                            .updater
                                            .release
                                            .as_ref()
                                            .map(|r| r.tag.as_str())
                                            .unwrap_or("New");
                                        ui.vertical(|ui| {
                                            ui.horizontal(|ui| {
                                                let title_txt = match self.updater.stage {
                                                    UpdateStage::Downloading => format!(
                                                        "{} ({})",
                                                        tr(
                                                            lang,
                                                            "Inapakua sasisho la Windows",
                                                            "Downloading Windows update"
                                                        ),
                                                        tag_lbl
                                                    ),
                                                    UpdateStage::ReadyToInstall => format!(
                                                        "{} ({})",
                                                        tr(
                                                            lang,
                                                            "Toleo jipya liko tayari kusakinishwa",
                                                            "New update ready to install"
                                                        ),
                                                        tag_lbl
                                                    ),
                                                    _ => format!(
                                                        "VaultLedger {} {} (v{} → {})",
                                                        tag_lbl,
                                                        tr(lang, "Tayari", "Available"),
                                                        env!("CARGO_PKG_VERSION"),
                                                        tag_lbl
                                                    ),
                                                };
                                                ui.label(
                                                    egui::RichText::new(title_txt)
                                                        .size(13.0)
                                                        .strong()
                                                        .color(p.ink),
                                                );
                                                pill(
                                                    ui,
                                                    tr(lang, "MABORESHO", "UPDATE"),
                                                    p.amber,
                                                    p.amber_soft,
                                                    p.amber_border,
                                                );
                                            });
                                            let sub_txt = if self.updater.stage == UpdateStage::Downloading {
                                                format!(
                                                    "{} / {} · {} · ETA {}",
                                                    format_bytes_mb(self.updater.dl_bytes),
                                                    format_bytes_mb(self.updater.dl_total_bytes),
                                                    format_speed(self.updater.dl_speed_bps),
                                                    format_eta(self.updater.eta_seconds())
                                                )
                                            } else {
                                                let sz = self
                                                    .updater
                                                    .release
                                                    .as_ref()
                                                    .map(|r| r.asset_size_bytes)
                                                    .unwrap_or(0);
                                                if sz > 0 {
                                                    format!(
                                                        "{} · {}",
                                                        format_bytes_mb(sz),
                                                        tr(
                                                            lang,
                                                            "Pakua haraka na usakinishe kwa usalama",
                                                            "Direct download & safe installation"
                                                        )
                                                    )
                                                } else {
                                                    tr(
                                                        lang,
                                                        "Bofya kusakinisha au kusoma maboresho",
                                                        "Click to install or inspect release notes",
                                                    )
                                                    .to_string()
                                                }
                                            };
                                            ui.label(
                                                egui::RichText::new(sub_txt)
                                                    .size(11.5)
                                                    .color(p.ink_muted),
                                            );
                                        });

                                        ui.with_layout(
                                            egui::Layout::right_to_left(egui::Align::Center),
                                            |ui| {
                                                if self.updater.stage == UpdateStage::Available
                                                    && compact_action_btn(
                                                        ui,
                                                        "×",
                                                        p.ink_muted,
                                                        p.card_low,
                                                        p.border_soft,
                                                    )
                                                    .clicked()
                                                {
                                                    self.update_banner_dismissed =
                                                        Some(banner_ver.clone());
                                                }
                                                if compact_action_btn(
                                                    ui,
                                                    tr(lang, "Maelezo", "Details"),
                                                    p.ink,
                                                    p.card_high,
                                                    p.border,
                                                )
                                                .clicked()
                                                {
                                                    self.active_tab = NavTab::Updates;
                                                }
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
                                                } else if self.updater.stage == UpdateStage::Downloading {
                                                    if compact_action_btn(
                                                        ui,
                                                        tr(lang, "Sitisha", "Cancel"),
                                                        p.crimson,
                                                        p.crimson_soft,
                                                        p.crimson_border,
                                                    )
                                                    .clicked()
                                                    {
                                                        self.updater.cancel(lang);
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
                                                            tr(lang, "Pakua Haraka", "Fast Download"),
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
                                                        p.card_high,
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
                                            },
                                        );
                                    });
                                    if self.updater.stage == UpdateStage::Downloading {
                                        let frac = self.updater.download_fraction();
                                        ui.add_space(8.0);
                                        let (bar_r, _) = ui.allocate_exact_size(
                                            Vec2::new(ui.available_width(), 6.0),
                                            Sense::hover(),
                                        );
                                        draw_animated_bar(
                                            ui.painter(),
                                            bar_r,
                                            frac.max(0.02),
                                            p.card_high,
                                            p.emerald,
                                            now_t,
                                            3.0,
                                        );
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
                                NavTab::Pipeline => self.draw_pipeline(ui, p),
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
                                NavTab::Updates => self.draw_updates(ui, ctx, p),
                                NavTab::Settings => self.draw_settings(ui, ctx, &snap, p),
                            }
                            ui.add_space(28.0);
                        });
                    });
            });

        // Floating V45 Global Command Search & Notification Center Overlays
        if self.search_open {
            self.draw_global_search_modal(ctx, p);
        }
        if self.notif_open {
            self.draw_notifications_modal(ctx, p);
        }
        if self.open_popup.is_some() {
            self.draw_active_popup_modal(ctx, &snap, p);
        }
    }
}

impl VaultLedgerApp {
    pub(crate) fn draw_active_popup_modal(
        &mut self,
        ctx: &egui::Context,
        snap: &FullWalletSnapshot,
        p: Palette,
    ) {
        let Some(modal) = self.open_popup else {
            return;
        };
        let lang = self.lang;
        let mut done = false;

        let close_req = match modal {
            PopupModal::NewTxn => show_popup_modal(
                ctx,
                "popup_new_txn",
                tr(lang, "Muamala Mpya", "New Transaction"),
                tr(lang, "Rekodi mapato au matumizi kwenye Ledger", "Log an income or expense entry to the Ledger"),
                740.0,
                p,
                |ui| {
                    done = self.draw_new_txn_form(ui, p);
                },
            ),
            PopupModal::EditTxn => show_popup_modal(
                ctx,
                "popup_edit_txn",
                tr(lang, "Hariri Muamala", "Edit Transaction"),
                tr(lang, "Sasisha taarifa za muamala uliopo", "Update the selected ledger transaction"),
                740.0,
                p,
                |ui| {
                    done = self.draw_edit_txn_form(ui, p);
                },
            ),
            PopupModal::TxnFilters => show_popup_modal(
                ctx,
                "popup_txn_filters",
                tr(lang, "Vichujio & Tafuta", "Filters & Search"),
                tr(lang, "Chuja miamala kwa aina, njia ya malipo au neno", "Filter ledger entries by type, channel or keyword"),
                640.0,
                p,
                |ui| {
                    done = self.draw_txn_filters_form(ui, p);
                },
            ),
            PopupModal::WalletAction => show_popup_modal(
                ctx,
                "popup_wallet_action",
                tr(lang, "Hatua ya Mkoba", "Wallet Action"),
                tr(lang, "Weka, toa, hamisha au sawazisha salio halisi", "Deposit, withdraw, transfer or sync actual balance"),
                740.0,
                p,
                |ui| {
                    done = self.draw_wallet_action_form(ui, p);
                },
            ),
            PopupModal::SmsParser => show_popup_modal(
                ctx,
                "popup_sms_parser",
                tr(lang, "Soma SMS ya Muamala", "Parse Payment SMS"),
                tr(lang, "Bandika ujumbe wa M-Pesa, Mixx, Airtel au Benki", "Paste a mobile money or bank SMS to auto-fill a record"),
                720.0,
                p,
                |ui| {
                    done = self.draw_sms_parser_form(ui, p);
                },
            ),
            PopupModal::NewPending => show_popup_modal(
                ctx,
                "popup_new_pending",
                tr(lang, "Ongeza Madai / Ahadi", "Add Pending Entry"),
                tr(lang, "Fuatilia pesa unayodai au ahadi ya kulipa", "Track expected incoming or outgoing obligations"),
                760.0,
                p,
                |ui| {
                    done = self.draw_new_pending_form(ui, p);
                },
            ),
            PopupModal::PendingFilters => show_popup_modal(
                ctx,
                "popup_pending_filters",
                tr(lang, "Vichujio vya Madai", "Pending Filters"),
                tr(lang, "Chuja madai au tafuta jina, simu au eneo", "Filter pending records or search by party, phone or location"),
                640.0,
                p,
                |ui| {
                    done = self.draw_pending_filters_form(ui, p);
                },
            ),
            PopupModal::NewBill => show_popup_modal(
                ctx,
                "popup_new_bill",
                tr(lang, "Ongeza Bili Mpya", "Add New Bill"),
                tr(lang, "Rekodi bili ya biashara au nyumbani", "Schedule a recurring business or household bill"),
                720.0,
                p,
                |ui| {
                    done = self.draw_new_bill_form(ui, p);
                },
            ),
            PopupModal::InvoiceBuilder => {
                let is_ed = self.i_editing_id.is_some();
                show_popup_modal(
                    ctx,
                    "popup_invoice_builder",
                    if is_ed {
                        tr(lang, "Hariri Ankara", "Edit Invoice")
                    } else {
                        tr(lang, "Tengeneza Ankara Mpya", "Create Itemized Invoice")
                    },
                    tr(
                        lang,
                        "Ongeza bidhaa na gharama za ufundi, punguzo na VAT",
                        "Add itemized products & labour lines, discount and VAT",
                    ),
                    860.0,
                    p,
                    |ui| {
                        done = self.draw_invoice_builder_form(ui, p);
                    },
                )
            }
            PopupModal::InvoiceDetail(inv_id) => {
                let hdr = self
                    .invoices
                    .iter()
                    .find(|i| i.id == inv_id)
                    .map(|i| {
                        (
                            format!("{} #{} · {}", tr(lang, "Ankara", "Invoice"), i.number, i.customer),
                            format!(
                                "{} {} -> {} {}",
                                tr(lang, "Imetolewa", "Issued"),
                                i.issue_date,
                                tr(lang, "Mwisho", "Due"),
                                i.due_date
                            ),
                        )
                    })
                    .unwrap_or_else(|| (tr(lang, "Ankara", "Invoice").to_string(), String::new()));
                show_popup_modal(
                    ctx,
                    "popup_invoice_detail",
                    &hdr.0,
                    &hdr.1,
                    780.0,
                    p,
                    |ui| {
                        done = self.draw_invoice_detail_popup(ui, inv_id, p);
                    },
                )
            }
            PopupModal::NewSavingsGoal => show_popup_modal(
                ctx,
                "popup_new_savings_goal",
                tr(lang, "Lengo Jipya la Akiba", "New Savings Goal"),
                tr(lang, "Weka jina na kiasi unacholenga kuhifadhi", "Define a goal title and target amount"),
                540.0,
                p,
                |ui| {
                    done = self.draw_new_savings_goal_form(ui, p);
                },
            ),
            PopupModal::SavingsEntry => show_popup_modal(
                ctx,
                "popup_savings_entry",
                tr(lang, "Weka / Toa Akiba", "Deposit / Withdraw Savings"),
                tr(lang, "Sasisha salio la lengo lako na usawazishe na Ledger", "Record a savings deposit or withdrawal synced to Ledger"),
                700.0,
                p,
                |ui| {
                    done = self.draw_savings_entry_form(ui, p);
                },
            ),
            PopupModal::NewNetworkFee => show_popup_modal(
                ctx,
                "popup_new_network_fee",
                tr(lang, "Rekodi Makato ya Mtandao", "Record Network Fee"),
                tr(lang, "Ada za M-Pesa, Mixx, Airtel au Benki zinaingia Ledger", "Mobile money and bank charges sync directly to Ledger"),
                660.0,
                p,
                |ui| {
                    done = self.draw_new_network_fee_form(ui, p);
                },
            ),
            PopupModal::NewCategory => show_popup_modal(
                ctx,
                "popup_new_category",
                tr(lang, "Ongeza Kategoria Mpya", "Add New Category"),
                tr(lang, "Unda kategoria ya mapato au matumizi", "Create a custom income or expense category"),
                520.0,
                p,
                |ui| {
                    done = self.draw_new_category_form(ui, p);
                },
            ),
            PopupModal::SettingsSection(sec) => {
                let (title, sub) = match sec {
                    SettingsSection::Business => (
                        tr(lang, "Mipangilio ya Biashara", "Business Profile & Defaults"),
                        tr(lang, "Taarifa za PDF/HTML na VAT chaguomsingi", "PDF/HTML invoice branding and default VAT"),
                    ),
                    SettingsSection::Appearance => (
                        tr(lang, "Mwonekano & Ukubwa wa Fonti", "Appearance & Window Scale"),
                        tr(lang, "Mandhari, rangi kuu, lugha na ukubwa wa fonti", "Themes, accent colors, language and system font scaling"),
                    ),
                    SettingsSection::Security => (
                        tr(lang, "Usalama wa Programu", "Security & PIN Lock"),
                        tr(lang, "Dhibiti namba ya siri ya ndani (4–8)", "Manage local 4–8 digit PIN access lock"),
                    ),
                    SettingsSection::Backup => (
                        tr(lang, "Hifadhi & Usawazishaji", "Backup, Sync & Data"),
                        tr(lang, "Simu ↔ PC JSON, CSV, PDF na SQLite", "Android ↔ PC JSON sync, CSV, PDF and SQLite"),
                    ),
                    SettingsSection::System => (
                        tr(lang, "Mfumo & Mikato", "System, Updates & Shortcuts"),
                        tr(lang, "Masasisho ya Windows na njia za mkato", "Windows updates, shortcuts and desktop integration"),
                    ),
                };
                show_popup_modal(
                    ctx,
                    "popup_settings_section",
                    title,
                    sub,
                    820.0,
                    p,
                    |ui| {
                        self.draw_settings_section_body(ui, ctx, snap, sec, p);
                    },
                )
            }
        };

        if close_req || done {
            if matches!(modal, PopupModal::EditTxn) {
                self.txn_editing_id = None;
            }
            self.open_popup = None;
        }
    }

    pub(crate) fn draw_new_pending_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        let mut done = false;
        seg_tray_frame(p).show(ui, |ui| {
            ui.horizontal(|ui| {
                if seg_pill(ui, self.p_is_income, tr(lang, "Pesa Inayokuja (Ninadai)", "Incoming (Receivable)"), p).clicked() {
                    self.p_is_income = true;
                }
                if seg_pill(ui, !self.p_is_income, tr(lang, "Pesa Inayotoka (Ahadi)", "Outgoing (Payable)"), p).clicked() {
                    self.p_is_income = false;
                }
            });
        });
        ui.add_space(10.0);
        ui.horizontal_wrapped(|ui| {
            labeled_input(ui, tr(lang, "Mhusika", "Party"), &mut self.p_party, 190.0, tr(lang, "Jina la mteja", "Name"), p);
            labeled_input(ui, tr(lang, "Simu", "Phone"), &mut self.p_phone, 145.0, "+255...", p);
            labeled_input(ui, tr(lang, "Kiasi Jumla", "Total Amount"), &mut self.p_amount, 130.0, "50000", p);
            labeled_input(ui, tr(lang, "Amelipa Tayari", "Paid So Far"), &mut self.p_paid, 125.0, "0", p);
        });
        ui.add_space(8.0);
        ui.horizontal_wrapped(|ui| {
            labeled_slot(ui, tr(lang, "Njia", "Channel"), p, |ui| {
                channel_picker(ui, "p_chan_popup", &mut self.p_channel);
            });
            labeled_input(ui, tr(lang, "Kategoria", "Category"), &mut self.p_category, 145.0, tr(lang, "Biashara", "General"), p);
            labeled_input(ui, tr(lang, "Eneo", "Location"), &mut self.p_location, 145.0, tr(lang, "Mtaa / Jiji", "City / Area"), p);
            labeled_input(ui, tr(lang, "Tarehe Tarajiwa", "Expected Date"), &mut self.p_expected_date, 130.0, "YYYY-MM-DD", p);
        });
        ui.add_space(8.0);
        labeled_input(ui, tr(lang, "Maelezo", "Note"), &mut self.p_note, (ui.available_width() - 8.0).max(200.0), tr(lang, "Maelezo ya ziada...", "Optional note..."), p);
        ui.add_space(14.0);
        ui.horizontal(|ui| {
            if primary_button(ui, tr(lang, "Hifadhi Madai", "Save Pending"), p).clicked() {
                if let Some(amt) = parse_major_to_cents(&self.p_amount) {
                    if amt > 0 {
                        let paid = parse_major_to_cents(&self.p_paid).unwrap_or(0).clamp(0, amt);
                        let rec = PendingRecord {
                            id: 0,
                            is_income: self.p_is_income,
                            amount_cents: amt,
                            paid_cents: paid,
                            category: if self.p_category.trim().is_empty() {
                                "General".into()
                            } else {
                                self.p_category.trim().into()
                            },
                            party: if self.p_party.trim().is_empty() {
                                tr(lang, "Mhusika", "Party").into()
                            } else {
                                self.p_party.trim().into()
                            },
                            phone: self.p_phone.trim().to_string(),
                            location: self.p_location.trim().to_string(),
                            expected_date: if self.p_expected_date.trim().is_empty() {
                                self.today_iso.clone()
                            } else {
                                self.p_expected_date.trim().into()
                            },
                            note: self.p_note.trim().to_string(),
                            channel: self.p_channel.clone(),
                            linked_txn_id: None,
                        };
                        match self.store.add_pending(&rec) {
                            Ok(_) => {
                                self.p_party.clear();
                                self.p_phone.clear();
                                self.p_amount.clear();
                                self.p_paid.clear();
                                self.p_location.clear();
                                self.p_note.clear();
                                self.reload();
                                self.set_ok(tr(lang, "Rekodi ya madai imehifadhiwa.", "Pending record saved."));
                                done = true;
                            }
                            Err(e) => self.set_err(e.to_string()),
                        }
                    } else {
                        self.set_err(tr(lang, "Weka kiasi zaidi ya sifuri.", "Enter an amount greater than zero."));
                    }
                } else {
                    self.set_err(tr(lang, "Weka kiasi sahihi.", "Enter a valid amount."));
                }
            }
            if secondary_button(ui, tr(lang, "Ghairi", "Cancel"), p).clicked() {
                done = true;
            }
        });
        done
    }

    pub(crate) fn draw_pending_filters_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        let mut done = false;
        labeled_input(
            ui,
            tr(lang, "Tafuta (Jina, Simu, Eneo, Maelezo)", "Search (Party, Phone, Location, Note)"),
            &mut self.p_search,
            (ui.available_width() - 8.0).max(220.0),
            tr(lang, "Andika hapa...", "Type keyword..."),
            p,
        );
        ui.add_space(12.0);
        ui.label(egui::RichText::new(tr(lang, "Hali ya Madai", "Pending Status")).font(font_semi(12.0)).color(p.ink_muted));
        ui.add_space(6.0);
        ui.horizontal_wrapped(|ui| {
            for (mode, lbl) in [
                (PendingFilter::All, tr(lang, "Zote", "All")),
                (PendingFilter::Incoming, tr(lang, "Zinazoingia", "Incoming")),
                (PendingFilter::Outgoing, tr(lang, "Zinazotoka", "Outgoing")),
                (PendingFilter::Unpaid, tr(lang, "Hazijalipwa", "Unpaid")),
                (PendingFilter::Partial, tr(lang, "Sehemu", "Partial")),
                (PendingFilter::Paid, tr(lang, "Zimelipwa", "Paid")),
                (PendingFilter::Overdue, tr(lang, "Zimechelewa", "Overdue")),
            ] {
                if filter_chip(ui, self.p_filter == mode, lbl, p).clicked() {
                    self.p_filter = mode;
                }
            }
        });
        ui.add_space(14.0);
        ui.horizontal(|ui| {
            if primary_button(ui, tr(lang, "Tumia Vichujio", "Apply"), p).clicked() {
                done = true;
            }
            if secondary_button(ui, tr(lang, "Futa Zote", "Reset All"), p).clicked() {
                self.p_filter = PendingFilter::All;
                self.p_search.clear();
                done = true;
            }
        });
        done
    }

    pub(crate) fn draw_new_bill_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        let mut done = false;
        ui.horizontal_wrapped(|ui| {
            labeled_input(ui, tr(lang, "Mlipwaji / Bili", "Payee"), &mut self.b_payee, 200.0, tr(lang, "Mf. TANESCO / Kodi", "e.g. Utility / Rent"), p);
            labeled_input(ui, tr(lang, "Kategoria", "Category"), &mut self.b_category, 145.0, tr(lang, "Huduma", "Utilities"), p);
            labeled_input(ui, tr(lang, "Kiasi", "Amount"), &mut self.b_amount, 130.0, "35000", p);
        });
        ui.add_space(8.0);
        ui.horizontal_wrapped(|ui| {
            labeled_input(ui, tr(lang, "Tarehe ya Mwisho", "Due Date"), &mut self.b_due, 140.0, "YYYY-MM-DD", p);
            labeled_slot(ui, tr(lang, "Njia ya Malipo", "Channel"), p, |ui| {
                channel_picker(ui, "b_chan_popup", &mut self.b_channel);
            });
            labeled_slot(ui, tr(lang, "Aina", "Scope"), p, |ui| {
                ui.checkbox(&mut self.b_is_household, tr(lang, "Bili ya Nyumbani", "Household Bill"));
            });
        });
        ui.add_space(14.0);
        ui.horizontal(|ui| {
            if primary_button(ui, tr(lang, "Hifadhi Bili", "Save Bill"), p).clicked() {
                if let Some(amt) = parse_major_to_cents(&self.b_amount) {
                    if amt > 0 {
                        let rec = BillRecord {
                            id: 0,
                            payee: if self.b_payee.trim().is_empty() {
                                tr(lang, "Bili", "Bill").into()
                            } else {
                                self.b_payee.trim().into()
                            },
                            category: if self.b_category.trim().is_empty() {
                                "Utilities".into()
                            } else {
                                self.b_category.trim().into()
                            },
                            amount_cents: amt,
                            due_date: if self.b_due.trim().is_empty() {
                                self.today_iso.clone()
                            } else {
                                self.b_due.trim().into()
                            },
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
                                done = true;
                            }
                            Err(e) => self.set_err(e.to_string()),
                        }
                    } else {
                        self.set_err(tr(lang, "Weka kiasi zaidi ya sifuri.", "Enter an amount greater than zero."));
                    }
                } else {
                    self.set_err(tr(lang, "Weka kiasi sahihi.", "Enter a valid amount."));
                }
            }
            if secondary_button(ui, tr(lang, "Ghairi", "Cancel"), p).clicked() {
                done = true;
            }
        });
        done
    }

    pub(crate) fn draw_invoice_builder_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let is_editing = self.i_editing_id.is_some();
        let mut done = false;

        let mut known_customers: Vec<String> = self
            .invoices
            .iter()
            .map(|i| i.customer.trim().to_string())
            .filter(|s| !s.is_empty())
            .collect();
        known_customers.sort();
        known_customers.dedup();

        ui.horizontal_wrapped(|ui| {
            let prefix = if self.profile.invoice_prefix.trim().is_empty() {
                "MD"
            } else {
                self.profile.invoice_prefix.trim()
            };
            let hint_num = format!("{prefix}-{:03}", self.invoices.len() + 1);
            labeled_input(ui, tr(lang, "Namba ya Ankara", "Invoice #"), &mut self.i_number, 130.0, &hint_num, p);
            labeled_input(ui, tr(lang, "Jina la Mteja", "Customer Name"), &mut self.i_customer, 210.0, tr(lang, "Mf. Juma Hardware", "e.g. Acme Ltd"), p);
            labeled_input(ui, tr(lang, "Tarehe", "Issue Date"), &mut self.i_issue, 115.0, "YYYY-MM-DD", p);
            labeled_input(ui, tr(lang, "Mwisho wa Kulipa", "Due Date"), &mut self.i_due, 115.0, "YYYY-MM-DD", p);
            labeled_slot(ui, tr(lang, "Njia ya Malipo", "Channel"), p, |ui| {
                channel_picker(ui, "i_chan_popup", &mut self.i_channel);
            });
        });

        if !known_customers.is_empty() {
            let cq = self.i_customer.trim().to_ascii_lowercase();
            let matches: Vec<&String> = known_customers
                .iter()
                .filter(|c| cq.is_empty() || (c.to_ascii_lowercase().contains(&cq) && c.to_ascii_lowercase() != cq))
                .take(6)
                .collect();
            if !matches.is_empty() {
                ui.add_space(6.0);
                ui.horizontal_wrapped(|ui| {
                    ui.label(egui::RichText::new(tr(lang, "Wateja:", "Clients:")).size(11.0).color(p.ink_muted));
                    for cust in matches {
                        if compact_action_btn(ui, cust, p.ink_muted, p.card_low, p.border_soft).clicked() {
                            self.i_customer = cust.clone();
                        }
                    }
                });
            }
        }

        ui.add_space(12.0);
        recessed_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal(|ui| {
                ui.label(
                    egui::RichText::new(tr(lang, "Mstari wa Bidhaa au Ufundi", "Line Items (Goods & Labour)"))
                        .font(font_semi(12.5))
                        .color(p.ink),
                );
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    pill(
                        ui,
                        &format!("{} {}", self.i_items.len(), tr(lang, "mistari", "lines")),
                        p.ink_muted,
                        p.card,
                        p.border_soft,
                    );
                });
            });
            ui.add_space(6.0);
            ui.horizontal_wrapped(|ui| {
                labeled_input(
                    ui,
                    tr(lang, "Maelezo ya Bidhaa/Kazi", "Description"),
                    &mut self.i_item_desc,
                    225.0,
                    tr(lang, "Mf. Mifuko ya Sementi / Ufundi", "e.g. Cement bags / Installation"),
                    p,
                );
                labeled_input(ui, tr(lang, "Idadi", "Qty"), &mut self.i_item_qty, 70.0, "1", p);
                labeled_input(ui, tr(lang, "Bei ya Kimoja", "Unit Price"), &mut self.i_item_price, 118.0, "25000", p);
                labeled_slot(ui, tr(lang, "Aina", "Kind"), p, |ui| {
                    seg_tray_frame(p).show(ui, |ui| {
                        ui.horizontal(|ui| {
                            if seg_pill(ui, !self.i_item_is_labour, tr(lang, "Bidhaa", "Item"), p).clicked() {
                                self.i_item_is_labour = false;
                            }
                            if seg_pill(ui, self.i_item_is_labour, tr(lang, "Ufundi", "Labour"), p).clicked() {
                                self.i_item_is_labour = true;
                            }
                        });
                    });
                });
                ui.vertical(|ui| {
                    ui.add_space(18.0);
                    if secondary_button(ui, tr(lang, "+ Ongeza Mstari", "+ Add Line"), p).clicked() {
                        let unit_c = parse_major_to_cents(&self.i_item_price).unwrap_or(0);
                        let qty_v: f64 = self.i_item_qty.trim().replace(',', "").parse().unwrap_or(1.0);
                        if (!self.i_item_desc.trim().is_empty() || unit_c > 0) && qty_v > 0.0 {
                            self.i_items.push(InvoiceLineDraft {
                                description: if self.i_item_desc.trim().is_empty() {
                                    if self.i_item_is_labour {
                                        tr(lang, "Gharama ya Ufundi", "Labour Charge").to_string()
                                    } else {
                                        tr(lang, "Bidhaa / Huduma", "Item / Service").to_string()
                                    }
                                } else {
                                    self.i_item_desc.trim().to_string()
                                },
                                quantity: if self.i_item_qty.trim().is_empty() {
                                    "1".to_string()
                                } else {
                                    self.i_item_qty.trim().to_string()
                                },
                                unit_price: self.i_item_price.trim().to_string(),
                                is_labour: self.i_item_is_labour,
                            });
                            self.i_item_desc.clear();
                            self.i_item_qty = "1".into();
                            self.i_item_price.clear();
                        }
                    }
                });
            });

            if !self.i_items.is_empty() {
                ui.add_space(8.0);
                let mut remove_idx: Option<usize> = None;
                for (idx, d) in self.i_items.iter().enumerate() {
                    let qty = d.quantity.trim().replace(',', "").parse::<f64>().unwrap_or(1.0).max(0.0);
                    let unit_c = parse_major_to_cents(&d.unit_price).unwrap_or(0);
                    let line_c = (qty * (unit_c as f64)).round() as i64;
                    egui::Frame::none()
                        .fill(p.card)
                        .stroke(Stroke::new(0.8_f32, p.border_soft))
                        .rounding(Rounding::same(10.0))
                        .inner_margin(Margin::symmetric(10.0, 6.0))
                        .show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            ui.horizontal(|ui| {
                                if d.is_labour {
                                    pill(ui, tr(lang, "Ufundi", "Labour"), p.amber, p.amber_soft, p.amber_border);
                                } else {
                                    pill(ui, tr(lang, "Bidhaa", "Item"), p.ink_muted, p.neutral_soft, p.neutral_border);
                                }
                                ui.label(egui::RichText::new(&d.description).font(font_semi(12.5)).color(p.ink));
                                ui.label(
                                    egui::RichText::new(format!("({} × {})", d.quantity, format_money_cents(unit_c, &currency, masked)))
                                        .size(11.5)
                                        .color(p.ink_muted),
                                );
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    if compact_action_btn(ui, "×", p.crimson, p.crimson_soft, p.crimson_border).clicked() {
                                        remove_idx = Some(idx);
                                    }
                                    ui.label(
                                        egui::RichText::new(format_money_cents(line_c, &currency, masked))
                                            .font(font_mono_bold(12.5))
                                            .color(p.ink),
                                    );
                                });
                            });
                        });
                    ui.add_space(4.0);
                }
                if let Some(rm) = remove_idx {
                    self.i_items.remove(rm);
                }
            }
        });

        ui.add_space(10.0);
        ui.horizontal_wrapped(|ui| {
            if self.i_items.is_empty() {
                labeled_input(ui, tr(lang, "Jumla ya Bidhaa", "Goods Subtotal"), &mut self.i_subtotal, 125.0, "100000", p);
                labeled_input(ui, tr(lang, "Gharama ya Ufundi", "Labour Charge"), &mut self.i_labour, 120.0, "0", p);
            }
            labeled_input(ui, tr(lang, "Punguzo", "Discount"), &mut self.i_discount, 100.0, "0", p);
            labeled_input(ui, "VAT %", &mut self.i_vat, 75.0, "18", p);
            labeled_input(ui, tr(lang, "Amelipa Sasa", "Paid Now"), &mut self.i_paid, 115.0, "0", p);
            labeled_input(ui, tr(lang, "Maelezo / Masharti", "Notes / Terms"), &mut self.i_notes, 230.0, tr(lang, "Masharti ya malipo...", "Payment terms..."), p);
        });

        let mut built_items: Vec<InvoiceItemRecord> = Vec::new();
        let (sub_cents, lab_cents) = if !self.i_items.is_empty() {
            let mut sc = 0i64;
            let mut lc = 0i64;
            for d in &self.i_items {
                let q = d.quantity.trim().replace(',', "").parse::<f64>().unwrap_or(1.0).max(0.0);
                let u = parse_major_to_cents(&d.unit_price).unwrap_or(0).max(0);
                let rec = InvoiceItemRecord {
                    id: 0,
                    invoice_id: self.i_editing_id.unwrap_or(0),
                    description: d.description.clone(),
                    quantity: q,
                    unit_price_cents: u,
                    is_labour: d.is_labour,
                };
                let tot = rec.line_total_cents();
                if rec.is_labour {
                    lc = lc.saturating_add(tot);
                } else {
                    sc = sc.saturating_add(tot);
                }
                built_items.push(rec);
            }
            (sc, lc)
        } else {
            (
                parse_major_to_cents(&self.i_subtotal).unwrap_or(0),
                parse_major_to_cents(&self.i_labour).unwrap_or(0),
            )
        };
        let disc_cents = parse_major_to_cents(&self.i_discount).unwrap_or(0);
        let vat_pct: f64 = self.i_vat.trim().parse::<f64>().unwrap_or(0.0).clamp(0.0, 100.0);
        let paid_cents = parse_major_to_cents(&self.i_paid).unwrap_or(0);
        let breakdown = compute_invoice_breakdown(
            &[(1.0, Money::from_cents((sub_cents + lab_cents) as i128))],
            Money::from_cents(disc_cents as i128),
            vat_pct,
            Money::from_cents(paid_cents as i128),
        );
        let live_total = breakdown.total.cents() as i64;
        let live_bal = (live_total - (breakdown.effective_paid.cents() as i64)).max(0);

        ui.add_space(12.0);
        recessed_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.horizontal_wrapped(|ui| {
                pill(
                    ui,
                    &format!("{}: {}", tr(lang, "Bidhaa+Ufundi", "Subtotal"), format_money_cents(sub_cents + lab_cents, &currency, masked)),
                    p.ink_muted,
                    p.card,
                    p.border_soft,
                );
                if disc_cents > 0 {
                    pill(
                        ui,
                        &format!("{}: -{}", tr(lang, "Punguzo", "Disc"), format_compact_cents(disc_cents, &currency)),
                        p.amber,
                        p.amber_soft,
                        p.amber_border,
                    );
                }
                pill(
                    ui,
                    &format!("VAT ({:.0}%): {}", vat_pct, format_compact_cents(breakdown.vat_amount.cents() as i64, &currency)),
                    p.ink_muted,
                    p.card,
                    p.border_soft,
                );
                pill(
                    ui,
                    &format!("{}: {}", tr(lang, "JUMLA", "TOTAL"), format_money_cents(live_total, &currency, masked)),
                    p.cherry,
                    p.crimson_soft,
                    p.crimson_border,
                );
                pill(
                    ui,
                    &format!("{}: {}", tr(lang, "BAKI", "BALANCE"), format_money_cents(live_bal, &currency, masked)),
                    if live_bal == 0 && live_total > 0 { p.emerald } else { p.amber },
                    if live_bal == 0 && live_total > 0 { p.emerald_soft } else { p.amber_soft },
                    if live_bal == 0 && live_total > 0 { p.emerald_border } else { p.amber_border },
                );
            });
        });

        ui.add_space(12.0);
        ui.horizontal_wrapped(|ui| {
            let btn_lbl = if is_editing {
                tr(lang, "Hifadhi Mabadiliko", "Update Invoice")
            } else {
                tr(lang, "Hifadhi Ankara", "Save Invoice")
            };
            if primary_button(ui, btn_lbl, p).clicked() {
                if live_total > 0 {
                    let prefix = if self.profile.invoice_prefix.trim().is_empty() {
                        "MD"
                    } else {
                        self.profile.invoice_prefix.trim()
                    };
                    let num = if self.i_number.trim().is_empty() {
                        format!("{prefix}-{:03}", self.invoices.len() + 1)
                    } else {
                        self.i_number.trim().to_string()
                    };
                    let inv = InvoiceRecord {
                        id: self.i_editing_id.unwrap_or(0),
                        number: num,
                        customer: if self.i_customer.trim().is_empty() {
                            "Customer".into()
                        } else {
                            self.i_customer.trim().into()
                        },
                        subtotal_cents: sub_cents,
                        labour_cents: lab_cents,
                        discount_cents: breakdown.effective_discount.cents() as i64,
                        vat_rate_pct: vat_pct,
                        total_cents: live_total,
                        paid_cents: breakdown.effective_paid.cents() as i64,
                        issue_date: if self.i_issue.trim().is_empty() {
                            self.today_iso.clone()
                        } else {
                            self.i_issue.trim().into()
                        },
                        due_date: self.i_due.trim().to_string(),
                        notes: self.i_notes.trim().to_string(),
                        items: built_items,
                    };
                    let res = if is_editing {
                        self.store.update_invoice(&inv, &self.i_channel).map(|_| inv.id)
                    } else {
                        self.store.add_invoice(&inv, &self.i_channel)
                    };
                    match res {
                        Ok(_) => {
                            self.i_editing_id = None;
                            self.i_number.clear();
                            self.i_customer.clear();
                            self.i_items.clear();
                            self.i_subtotal.clear();
                            self.i_labour.clear();
                            self.i_discount.clear();
                            self.i_vat = self.default_vat_pct.clone();
                            self.i_paid.clear();
                            self.i_notes = self.default_invoice_terms.clone();
                            self.reload();
                            self.set_ok(if is_editing {
                                tr(lang, "Ankara imesasishwa.", "Invoice updated.")
                            } else {
                                tr(lang, "Ankara imehifadhiwa.", "Invoice saved.")
                            });
                            done = true;
                        }
                        Err(e) => self.set_err(e.to_string()),
                    }
                } else {
                    self.set_err(tr(
                        lang,
                        "Ongeza angalau bidhaa moja au weka kiasi sahihi.",
                        "Add at least one item or enter a valid subtotal.",
                    ));
                }
            }
            if is_editing && secondary_button(ui, tr(lang, "Ghairi Kuhariri", "Cancel Edit"), p).clicked() {
                self.i_editing_id = None;
                self.i_number.clear();
                self.i_customer.clear();
                self.i_items.clear();
                self.i_subtotal.clear();
                self.i_labour.clear();
                self.i_discount.clear();
                self.i_vat = self.default_vat_pct.clone();
                self.i_paid.clear();
                self.i_notes = self.default_invoice_terms.clone();
                done = true;
            }
            if !is_editing && secondary_button(ui, tr(lang, "Ghairi", "Cancel"), p).clicked() {
                done = true;
            }
        });
        done
    }

    pub(crate) fn draw_invoice_detail_popup(&mut self, ui: &mut egui::Ui, inv_id: i64, p: Palette) -> bool {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let Some(det) = self.invoices.iter().find(|i| i.id == inv_id).cloned() else {
            ui.label(egui::RichText::new(tr(lang, "Ankara haijapatikana.", "Invoice not found.")).color(p.ink_muted));
            return true;
        };
        let mut done = false;
        recessed_frame(p).show(ui, |ui| {
            ui.set_width(ui.available_width());
            if det.items.is_empty() {
                ui.label(
                    egui::RichText::new(format!(
                        "{}: {}  ·  {}: {}",
                        tr(lang, "Bidhaa", "Subtotal"),
                        format_money_cents(det.subtotal_cents, &currency, masked),
                        tr(lang, "Ufundi", "Labour"),
                        format_money_cents(det.labour_cents, &currency, masked),
                    ))
                    .size(13.0)
                    .color(p.ink),
                );
            } else {
                for it in &det.items {
                    ui.horizontal(|ui| {
                        if it.is_labour {
                            pill(ui, tr(lang, "Ufundi", "Labour"), p.amber, p.amber_soft, p.amber_border);
                        } else {
                            pill(ui, tr(lang, "Bidhaa", "Item"), p.ink_muted, p.card, p.border_soft);
                        }
                        ui.label(egui::RichText::new(&it.description).font(font_semi(13.0)).color(p.ink));
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            ui.label(
                                egui::RichText::new(format_money_cents(it.line_total_cents(), &currency, masked))
                                    .font(font_mono_bold(13.0))
                                    .color(p.ink),
                            );
                            ui.label(
                                egui::RichText::new(format!("{:.2} × {}", it.quantity, format_money_cents(it.unit_price_cents, &currency, masked)))
                                    .size(11.5)
                                    .color(p.ink_muted),
                            );
                        });
                    });
                    ui.add_space(4.0);
                }
            }
        });
        ui.add_space(10.0);
        ui.horizontal_wrapped(|ui| {
            pill(ui, &format!("{}: {}", tr(lang, "JUMLA", "TOTAL"), format_money_cents(det.total_cents, &currency, masked)), p.cherry, p.crimson_soft, p.crimson_border);
            pill(ui, &format!("{}: {}", tr(lang, "IMELIPWA", "PAID"), format_money_cents(det.paid_cents, &currency, masked)), p.emerald, p.emerald_soft, p.emerald_border);
            pill(ui, &format!("{}: {}", tr(lang, "BAKI", "BALANCE"), format_money_cents(det.balance_cents(), &currency, masked)), p.amber, p.amber_soft, p.amber_border);
        });
        if !det.notes.trim().is_empty() {
            ui.add_space(8.0);
            ui.label(
                egui::RichText::new(format!("{}: {}", tr(lang, "Maelezo", "Notes"), det.notes.trim()))
                    .size(12.0)
                    .color(p.ink_muted),
            );
        }
        ui.add_space(14.0);
        ui.horizontal_wrapped(|ui| {
            if primary_button(ui, tr(lang, "Chapisha PDF", "Export A4 PDF"), p).clicked() {
                self.export_invoice_pdf(&det);
            }
            if secondary_button(ui, tr(lang, "HTML", "HTML"), p).clicked() {
                self.export_invoice_html(&det);
            }
            if secondary_button(ui, tr(lang, "Funga", "Close"), p).clicked() {
                done = true;
            }
        });
        done
    }

    pub(crate) fn draw_new_savings_goal_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        let mut done = false;
        labeled_input(ui, tr(lang, "Jina la Lengo", "Goal Title"), &mut self.sg_title, (ui.available_width() - 8.0).max(200.0), tr(lang, "Mf. Akiba ya Dharura", "e.g. Emergency Fund"), p);
        ui.add_space(8.0);
        labeled_input(ui, tr(lang, "Lengo (Kiasi)", "Target Amount"), &mut self.sg_target, 200.0, "1000000", p);
        ui.add_space(14.0);
        ui.horizontal(|ui| {
            if primary_button(ui, tr(lang, "Ongeza Lengo", "Add Goal"), p).clicked() {
                if !self.sg_title.trim().is_empty() {
                    let tgt = parse_major_to_cents(&self.sg_target).unwrap_or(0);
                    if let Ok(id) = self.store.add_savings_goal(self.sg_title.trim(), tgt, &self.today_iso) {
                        self.sl_goal_id = id;
                        self.sg_title.clear();
                        self.sg_target.clear();
                        self.reload();
                        self.set_ok(tr(lang, "Lengo limeongezwa.", "Goal created."));
                        done = true;
                    }
                } else {
                    self.set_err(tr(lang, "Andika jina la lengo.", "Enter a goal title."));
                }
            }
            if secondary_button(ui, tr(lang, "Ghairi", "Cancel"), p).clicked() {
                done = true;
            }
        });
        done
    }

    pub(crate) fn draw_savings_entry_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        if self.savings_goals.is_empty() {
            ui.label(egui::RichText::new(tr(lang, "Tengeneza lengo kwanza.", "Create a goal first.")).color(p.ink_muted));
            return false;
        }
        if !self.savings_goals.iter().any(|g| g.id == self.sl_goal_id) {
            self.sl_goal_id = self.savings_goals[0].id;
        }
        let sel_title = self
            .savings_goals
            .iter()
            .find(|g| g.id == self.sl_goal_id)
            .map(|g| g.title.clone())
            .unwrap_or_default();
        let mut done = false;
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
                egui::ComboBox::from_id_salt("sg_sel_popup")
                    .selected_text(&sel_title)
                    .width(175.0)
                    .show_ui(ui, |ui| {
                        for g in &self.savings_goals {
                            ui.selectable_value(&mut self.sl_goal_id, g.id, &g.title);
                        }
                    });
            });
            labeled_input(ui, tr(lang, "Kiasi", "Amount"), &mut self.sl_amount, 130.0, "20000", p);
            labeled_slot(ui, tr(lang, "Njia", "Channel"), p, |ui| {
                channel_picker(ui, "sl_chan_popup", &mut self.sl_channel);
            });
            labeled_input(ui, tr(lang, "Tarehe", "Date"), &mut self.sl_date, 120.0, "YYYY-MM-DD", p);
        });
        ui.add_space(8.0);
        ui.checkbox(&mut self.sl_is_external, tr(lang, "Nje ya Ledger (usikate salio)", "External (skip Ledger)"));
        ui.add_space(8.0);
        labeled_input(ui, tr(lang, "Maelezo", "Note"), &mut self.sl_note, (ui.available_width() - 8.0).max(220.0), tr(lang, "Maelezo...", "Note..."), p);
        ui.add_space(14.0);
        ui.horizontal(|ui| {
            if primary_button(ui, tr(lang, "Hifadhi Akiba", "Record Savings"), p).clicked() {
                if let Some(amt) = parse_major_to_cents(&self.sl_amount) {
                    if amt > 0 {
                        let log = SavingsLogRecord {
                            id: 0,
                            goal_id: self.sl_goal_id,
                            is_deposit: self.sl_is_deposit,
                            amount_cents: amt,
                            note: self.sl_note.trim().to_string(),
                            date_iso: if self.sl_date.trim().is_empty() {
                                self.today_iso.clone()
                            } else {
                                self.sl_date.trim().to_string()
                            },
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
                                done = true;
                            }
                            Err(e) => self.set_err(e.to_string()),
                        }
                    } else {
                        self.set_err(tr(lang, "Weka kiasi zaidi ya sifuri.", "Enter an amount greater than zero."));
                    }
                } else {
                    self.set_err(tr(lang, "Weka kiasi sahihi.", "Enter a valid amount."));
                }
            }
            if secondary_button(ui, tr(lang, "Ghairi", "Cancel"), p).clicked() {
                done = true;
            }
        });
        done
    }

    pub(crate) fn draw_new_network_fee_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        let mut done = false;
        ui.horizontal_wrapped(|ui| {
            labeled_slot(ui, tr(lang, "Mtandao", "Channel"), p, |ui| {
                channel_picker(ui, "nf_chan_popup", &mut self.nf_channel);
            });
            labeled_input(ui, tr(lang, "Kiasi cha Ada", "Fee Amount"), &mut self.nf_amount, 135.0, "1500", p);
            labeled_input(ui, tr(lang, "Tarehe", "Date"), &mut self.nf_date, 125.0, "YYYY-MM-DD", p);
        });
        ui.add_space(8.0);
        labeled_input(ui, tr(lang, "Maelezo", "Note"), &mut self.nf_note, (ui.available_width() - 8.0).max(200.0), tr(lang, "Mf. Ada ya kutoa", "e.g. Cashout fee"), p);
        ui.add_space(14.0);
        ui.horizontal(|ui| {
            if primary_button(ui, tr(lang, "Hifadhi & Ledger", "Add & Sync"), p).clicked() {
                if let Some(amt) = parse_major_to_cents(&self.nf_amount) {
                    if amt > 0 {
                        let d = if self.nf_date.trim().is_empty() {
                            self.today_iso.as_str()
                        } else {
                            self.nf_date.trim()
                        };
                        match self.store.add_network_fee_with_ledger(&self.nf_channel, amt, &self.nf_note, d) {
                            Ok(_) => {
                                self.nf_amount.clear();
                                self.nf_note.clear();
                                self.reload();
                                self.set_ok(tr(lang, "Ada imeingia Ledger.", "Fee synced to Ledger."));
                                done = true;
                            }
                            Err(e) => self.set_err(e.to_string()),
                        }
                    } else {
                        self.set_err(tr(lang, "Weka kiasi zaidi ya sifuri.", "Enter an amount greater than zero."));
                    }
                } else {
                    self.set_err(tr(lang, "Weka kiasi sahihi.", "Enter a valid amount."));
                }
            }
            if secondary_button(ui, tr(lang, "Ghairi", "Cancel"), p).clicked() {
                done = true;
            }
        });
        done
    }

    pub(crate) fn draw_new_category_form(&mut self, ui: &mut egui::Ui, p: Palette) -> bool {
        let lang = self.lang;
        let mut done = false;
        labeled_input(
            ui,
            tr(lang, "Jina la Kategoria", "Category Name"),
            &mut self.cat_name,
            (ui.available_width() - 8.0).max(200.0),
            tr(lang, "Mf. Kodi ya Duka", "e.g. Shop Rent"),
            p,
        );
        ui.add_space(10.0);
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
        ui.add_space(14.0);
        ui.horizontal(|ui| {
            if primary_button(ui, tr(lang, "Ongeza", "Add Category"), p).clicked() {
                if !self.cat_name.trim().is_empty() {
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
                            done = true;
                        }
                        Err(e) => self.set_err(e.to_string()),
                    }
                } else {
                    self.set_err(tr(lang, "Andika jina la kategoria.", "Enter a category name."));
                }
            }
            if secondary_button(ui, tr(lang, "Ghairi", "Cancel"), p).clicked() {
                done = true;
            }
        });
        done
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

fn business_initials(name: &str) -> String {
    let words: Vec<&str> = name.split_whitespace().filter(|w| !w.is_empty()).collect();
    let mut out = String::new();
    for w in words.iter().take(2) {
        if let Some(ch) = w.chars().next() {
            for up in ch.to_uppercase() {
                out.push(up);
            }
        }
    }
    if out.is_empty() {
        "VL".to_string()
    } else {
        out
    }
}

fn format_file_size(bytes: u64) -> String {
    if bytes >= 1024 * 1024 {
        format!("{:.2} MB", (bytes as f64) / (1024.0 * 1024.0))
    } else if bytes >= 1024 {
        format!("{:.1} KB", (bytes as f64) / 1024.0)
    } else {
        format!("{} B", bytes)
    }
}

fn draw_theme_preview_card(
    ui: &mut egui::Ui,
    _id_salt: &str,
    is_dark_card: bool,
    selected: bool,
    title: &str,
    subtitle: &str,
    p: Palette,
) -> egui::Response {
    let w = (ui.available_width() - 4.0).max(160.0);
    let (rect, resp) = ui.allocate_exact_size(Vec2::new(w, 128.0), Sense::click());
    let outer_bg = if selected {
        p.card_high
    } else if resp.hovered() {
        p.input_bg
    } else {
        p.card_low
    };
    let outer_bd = if selected { p.cherry } else { p.border_soft };
    ui.painter().rect(
        rect,
        Rounding::same(14.0),
        outer_bg,
        Stroke::new(if selected { 1.8_f32 } else { 1.0_f32 }, outer_bd),
    );

    // Mini window thumbnail
    let prev_r = egui::Rect::from_min_max(
        Pos2::new(rect.left() + 12.0, rect.top() + 12.0),
        Pos2::new(rect.right() - 12.0, rect.top() + 80.0),
    );
    let win_bg = if is_dark_card {
        Color32::from_rgb(0x09, 0x0A, 0x0E)
    } else {
        Color32::from_rgb(0xEE, 0xF2, 0xF7)
    };
    let card_col = if is_dark_card {
        Color32::from_rgb(0x1C, 0x1D, 0x22)
    } else {
        Color32::from_rgb(0xFF, 0xFF, 0xFF)
    };
    let side_col = if is_dark_card {
        Color32::from_rgb(0x11, 0x12, 0x17)
    } else {
        Color32::from_rgb(0xE2, 0xE8, 0xF0)
    };
    ui.painter().rect(
        prev_r,
        Rounding::same(8.0),
        win_bg,
        Stroke::new(1.0_f32, if is_dark_card { Color32::from_rgb(0x2B, 0x2E, 0x38) } else { Color32::from_rgb(0xCB, 0xD5, 0xE1) }),
    );
    let side_r = egui::Rect::from_min_max(prev_r.min, Pos2::new(prev_r.left() + 34.0, prev_r.bottom()));
    ui.painter().rect_filled(
        side_r,
        Rounding { nw: 8.0, ne: 0.0, sw: 8.0, se: 0.0 },
        side_col,
    );
    let hero_r = egui::Rect::from_min_max(
        Pos2::new(prev_r.left() + 42.0, prev_r.top() + 8.0),
        Pos2::new(prev_r.right() - 8.0, prev_r.top() + 30.0),
    );
    ui.painter().rect_filled(hero_r, Rounding::same(5.0), p.hero_end);
    let tile_y = prev_r.top() + 36.0;
    let tile_w = ((prev_r.right() - 8.0) - (prev_r.left() + 42.0) - 6.0) * 0.5;
    let t1 = egui::Rect::from_min_max(
        Pos2::new(prev_r.left() + 42.0, tile_y),
        Pos2::new(prev_r.left() + 42.0 + tile_w, prev_r.bottom() - 8.0),
    );
    let t2 = egui::Rect::from_min_max(
        Pos2::new(t1.right() + 6.0, tile_y),
        Pos2::new(prev_r.right() - 8.0, prev_r.bottom() - 8.0),
    );
    ui.painter().rect_filled(t1, Rounding::same(4.0), card_col);
    ui.painter().rect_filled(t2, Rounding::same(4.0), card_col);

    // Mini sidebar dots
    for i in 0..3 {
        let dy = prev_r.top() + 14.0 + (i as f32) * 14.0;
        let dc = if i == 0 { p.cherry } else { if is_dark_card { Color32::from_rgb(0x46, 0x4A, 0x57) } else { Color32::from_rgb(0x94, 0xA3, 0xB8) } };
        ui.painter().rect_filled(
            egui::Rect::from_center_size(Pos2::new(prev_r.left() + 17.0, dy), Vec2::new(18.0, 5.0)),
            Rounding::same(2.5),
            dc,
        );
    }

    // Label + Active radio dot
    ui.painter().text(
        Pos2::new(rect.left() + 14.0, rect.bottom() - 32.0),
        egui::Align2::LEFT_CENTER,
        title,
        egui::FontId::proportional(13.0),
        p.ink,
    );
    ui.painter().text(
        Pos2::new(rect.left() + 14.0, rect.bottom() - 16.0),
        egui::Align2::LEFT_CENTER,
        subtitle,
        egui::FontId::proportional(10.5),
        p.ink_muted,
    );
    let radio_c = Pos2::new(rect.right() - 22.0, rect.bottom() - 24.0);
    if selected {
        ui.painter().circle_filled(radio_c, 8.0, p.cherry);
        ui.painter().circle_filled(radio_c, 3.0, Color32::WHITE);
    } else {
        ui.painter().circle_stroke(radio_c, 7.5, Stroke::new(1.4_f32, p.border));
    }
    resp
}

fn draw_toggle_row(
    ui: &mut egui::Ui,
    id_salt: &str,
    title: &str,
    subtitle: &str,
    value: &mut bool,
    p: Palette,
) -> bool {
    let mut changed = false;
    recessed_frame(p).show(ui, |ui| {
        ui.set_width(ui.available_width());
        ui.horizontal(|ui| {
            ui.vertical(|ui| {
                ui.label(egui::RichText::new(title).size(13.0).strong().color(p.ink));
                ui.label(egui::RichText::new(subtitle).size(11.5).color(p.ink_muted));
            });
            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                if toggle_switch(ui, id_salt, value, p).clicked() {
                    changed = true;
                }
            });
        });
    });
    changed
}

fn draw_keycap_row(ui: &mut egui::Ui, keycap: &str, desc: &str, p: Palette) {
    ui.horizontal(|ui| {
        egui::Frame::none()
            .fill(p.card_low)
            .stroke(Stroke::new(1.0_f32, p.border))
            .rounding(Rounding::same(7.0))
            .inner_margin(Margin::symmetric(10.0, 4.0))
            .show(ui, |ui| {
                ui.set_min_width(86.0);
                ui.label(
                    egui::RichText::new(keycap)
                        .size(11.5)
                        .strong()
                        .monospace()
                        .color(p.ink),
                );
            });
        ui.add_space(6.0);
        ui.label(egui::RichText::new(desc).size(12.5).color(p.ink_muted));
    });
}

#[derive(Clone)]
struct KanbanCardData {
    title: String,
    subtitle: String,
    amount_cents: i64,
    status_label: String,
    status_color: Color32,
    icon_color: Color32,
    initials: String,
    nav_tab: NavTab,
    invoice_detail_id: Option<i64>,
    badge_glyph: &'static str,
}

fn draw_kanban_card(
    ui: &mut egui::Ui,
    card: &KanbanCardData,
    currency: &str,
    masked: bool,
    p: Palette,
) -> egui::Response {
    let w = ui.available_width();
    let (rect, resp) = ui.allocate_exact_size(Vec2::new(w, 98.0), Sense::click());
    let hv = resp.hovered();
    let bg = if hv {
        p.card_high
    } else if p.is_dark {
        Color32::from_rgba_unmultiplied(0x1D, 0x1F, 0x28, 240)
    } else {
        p.card
    };
    let bd = if hv {
        card.icon_color
    } else if p.is_dark {
        Color32::from_rgba_unmultiplied(255, 255, 255, 22)
    } else {
        p.border_soft
    };
    ui.painter().rect(
        rect,
        Rounding::same(14.0),
        bg,
        Stroke::new(if hv { 1.3_f32 } else { 1.0_f32 }, bd),
    );

    // Circular vibrant icon badge (Admin Dashboard V45 signature card header)
    let ic_c = Pos2::new(rect.left() + 26.0, rect.top() + 28.0);
    ui.painter().circle_filled(
        ic_c,
        14.0,
        Color32::from_rgba_unmultiplied(card.icon_color.r(), card.icon_color.g(), card.icon_color.b(), 38),
    );
    ui.painter().circle_stroke(
        ic_c,
        14.0,
        Stroke::new(1.0_f32, Color32::from_rgba_unmultiplied(card.icon_color.r(), card.icon_color.g(), card.icon_color.b(), 120)),
    );
    ui.painter().text(
        ic_c,
        egui::Align2::CENTER_CENTER,
        card.badge_glyph,
        egui::FontId::proportional(12.0),
        card.icon_color,
    );

    let title_disp = if card.title.chars().count() > 28 {
        let mut s: String = card.title.chars().take(27).collect();
        s.push('…');
        s
    } else {
        card.title.clone()
    };
    let sub_disp = if card.subtitle.chars().count() > 32 {
        let mut s: String = card.subtitle.chars().take(31).collect();
        s.push('…');
        s
    } else {
        card.subtitle.clone()
    };

    let text_clip = rect.shrink(6.0);
    let tp = ui.painter().with_clip_rect(text_clip);
    tp.text(
        Pos2::new(rect.left() + 48.0, rect.top() + 20.5),
        egui::Align2::LEFT_CENTER,
        title_disp,
        font_semi(12.5),
        p.ink,
    );
    tp.text(
        Pos2::new(rect.left() + 48.0, rect.top() + 36.5),
        egui::Align2::LEFT_CENTER,
        sub_disp,
        egui::FontId::proportional(10.5),
        p.ink_muted,
    );

    // Dedicated amount line above the footer row so long figures never collide with pill/avatar
    tp.text(
        Pos2::new(rect.left() + 14.0, rect.bottom() - 37.5),
        egui::Align2::LEFT_CENTER,
        format_money_cents(card.amount_cents, currency, masked),
        font_mono_bold(13.0),
        p.ink,
    );

    // Footer row: status pill (left) + circular initials avatar (right)
    let av_c = Pos2::new(rect.right() - 21.0, rect.bottom() - 16.5);
    ui.painter().circle_filled(av_c, 10.0, card.icon_color);
    ui.painter().text(
        av_c,
        egui::Align2::CENTER_CENTER,
        &card.initials,
        font_bold(8.5),
        Color32::WHITE,
    );

    let pill_txt = &card.status_label;
    let max_pw = (av_c.x - 16.0 - (rect.left() + 14.0)).max(38.0);
    let pw = ((pill_txt.chars().count() as f32) * 6.0 + 12.0).clamp(38.0, max_pw.min(110.0));
    let pr = egui::Rect::from_min_max(
        Pos2::new(rect.left() + 14.0, rect.bottom() - 25.0),
        Pos2::new(rect.left() + 14.0 + pw, rect.bottom() - 8.0),
    );
    ui.painter().rect(
        pr,
        Rounding::same(8.5),
        Color32::from_rgba_unmultiplied(card.status_color.r(), card.status_color.g(), card.status_color.b(), 32),
        Stroke::new(0.8_f32, Color32::from_rgba_unmultiplied(card.status_color.r(), card.status_color.g(), card.status_color.b(), 105)),
    );
    ui.painter().with_clip_rect(pr.shrink(3.0)).text(
        pr.center(),
        egui::Align2::CENTER_CENTER,
        pill_txt,
        font_semi(9.2),
        card.status_color,
    );

    resp
}

impl VaultLedgerApp {
    pub(crate) fn draw_pipeline(&mut self, ui: &mut egui::Ui, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let today = self.today_iso.clone();

        ui.horizontal_wrapped(|ui| {
            page_header(
                ui,
                tr(lang, "Pipeline ya Fedha", "Financial Pipeline"),
                tr(
                    lang,
                    "Mwonekano wa Kanban wa madai yanayosubiri, bili, ankara na mapato yaliyokamilika",
                    "V45 Kanban overview across receivables, unpaid bills, open invoices & won collections",
                ),
                p,
            );
            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                if primary_button(ui, tr(lang, "+ Ankara Mpya", "+ New Invoice"), p).clicked() {
                    self.active_tab = NavTab::Invoices;
                }
                if secondary_button(ui, tr(lang, "+ Bili Mpya", "+ New Bill"), p).clicked() {
                    self.active_tab = NavTab::Bills;
                }
                if secondary_button(ui, tr(lang, "+ Dai Jipya", "+ Pending"), p).clicked() {
                    self.active_tab = NavTab::Pending;
                }
            });
        });

        // Scope filter tray
        ui.horizontal_wrapped(|ui| {
            seg_tray_frame(p).show(ui, |ui| {
                ui.horizontal(|ui| {
                    for (code, lbl) in [
                        (0u8, tr(lang, "Zote", "All")),
                        (1u8, tr(lang, "Zilizochelewa", "Overdue")),
                        (2u8, tr(lang, "Biashara", "Business")),
                        (3u8, tr(lang, "Binafsi / Nyumbani", "Personal")),
                    ] {
                        if seg_pill(ui, self.pipeline_scope == code, lbl, p).clicked() {
                            self.pipeline_scope = code;
                        }
                    }
                });
            });
        });
        ui.add_space(12.0);

        let scope = self.pipeline_scope;
        let blue = Color32::from_rgb(0x3B, 0x82, 0xF6);
        let amber = Color32::from_rgb(0xF5, 0x9E, 0x0B);
        let violet = Color32::from_rgb(0xA8, 0x55, 0xF7);
        let emerald = Color32::from_rgb(0x10, 0xB9, 0x81);
        let crimson = Color32::from_rgb(0xEF, 0x44, 0x44);

        let mut col_pending: Vec<KanbanCardData> = Vec::new();
        let mut col_bills: Vec<KanbanCardData> = Vec::new();
        let mut col_invoices: Vec<KanbanCardData> = Vec::new();
        let mut col_won: Vec<KanbanCardData> = Vec::new();

        // Column 1: Open Receivables (Pending money in)
        if scope != 3 {
            for x in &self.pending {
                if !x.is_income || x.is_fully_paid() {
                    continue;
                }
                let overdue = x.is_overdue(&today);
                if scope == 1 && !overdue {
                    continue;
                }
                let rem = x.remaining_cents();
                let (st_lbl, st_col) = if overdue {
                    (tr(lang, "Imechelewa", "Overdue").to_string(), crimson)
                } else if x.is_partially_paid() {
                    (tr(lang, "Nusu", "Partial").to_string(), amber)
                } else {
                    (tr(lang, "Inasubiri", "Pending").to_string(), blue)
                };
                col_pending.push(KanbanCardData {
                    title: if x.party.trim().is_empty() {
                        x.category.clone()
                    } else {
                        x.party.clone()
                    },
                    subtitle: format!("{} · {}", x.channel, x.expected_date),
                    amount_cents: rem,
                    status_label: st_lbl,
                    status_color: st_col,
                    icon_color: blue,
                    initials: business_initials(&x.party),
                    nav_tab: NavTab::Pending,
                    invoice_detail_id: None,
                    badge_glyph: "↙",
                });
            }
        }

        // Column 2: Unpaid Bills
        for b in &self.bills {
            if b.paid {
                continue;
            }
            if scope == 2 && b.is_household {
                continue;
            }
            if scope == 3 && !b.is_household {
                continue;
            }
            let overdue = b.is_overdue(&today);
            if scope == 1 && !overdue {
                continue;
            }
            col_bills.push(KanbanCardData {
                title: b.payee.clone(),
                subtitle: format!("{} · {}", b.category, b.due_date),
                amount_cents: b.amount_cents,
                status_label: if overdue {
                    tr(lang, "Imechelewa", "Overdue").to_string()
                } else {
                    tr(lang, "Inadaiwa", "Due").to_string()
                },
                status_color: if overdue { crimson } else { amber },
                icon_color: amber,
                initials: business_initials(&b.payee),
                nav_tab: NavTab::Bills,
                invoice_detail_id: None,
                badge_glyph: "!",
            });
        }

        // Column 3 & 4: Open Invoices vs Paid Invoices (Won)
        if scope != 3 {
            for inv in &self.invoices {
                if inv.is_paid() {
                    if scope == 1 {
                        continue;
                    }
                    col_won.push(KanbanCardData {
                        title: inv.customer.clone(),
                        subtitle: format!("#{} · {}", inv.number, inv.issue_date),
                        amount_cents: inv.total_cents,
                        status_label: tr(lang, "Imelipwa", "Paid").to_string(),
                        status_color: emerald,
                        icon_color: emerald,
                        initials: business_initials(&inv.customer),
                        nav_tab: NavTab::Invoices,
                        invoice_detail_id: Some(inv.id),
                        badge_glyph: "✓",
                    });
                } else {
                    let overdue = inv.is_overdue(&today);
                    if scope == 1 && !overdue {
                        continue;
                    }
                    let due_amt = (inv.total_cents - inv.paid_cents).max(0);
                    let (st_lbl, st_col) = if overdue {
                        (tr(lang, "Imechelewa", "Overdue").to_string(), crimson)
                    } else if inv.is_partial() {
                        (tr(lang, "Nusu", "Partial").to_string(), amber)
                    } else {
                        (tr(lang, "Imetumwa", "Open").to_string(), violet)
                    };
                    col_invoices.push(KanbanCardData {
                        title: inv.customer.clone(),
                        subtitle: format!("#{} · {}", inv.number, inv.due_date),
                        amount_cents: due_amt,
                        status_label: st_lbl,
                        status_color: st_col,
                        icon_color: violet,
                        initials: business_initials(&inv.customer),
                        nav_tab: NavTab::Invoices,
                        invoice_detail_id: Some(inv.id),
                        badge_glyph: "#",
                    });
                }
            }
        }

        // Also enrich Won column with recent income ledger entries
        if scope != 1 {
            for t in self.transactions.iter().filter(|t| t.is_income).take(8) {
                if scope == 2 && t.is_household {
                    continue;
                }
                if scope == 3 && !t.is_household {
                    continue;
                }
                if col_won.len() >= 12 {
                    break;
                }
                col_won.push(KanbanCardData {
                    title: if t.party.trim().is_empty() {
                        t.category.clone()
                    } else {
                        t.party.clone()
                    },
                    subtitle: format!("{} · {}", t.channel, t.date_iso),
                    amount_cents: t.amount_cents,
                    status_label: tr(lang, "Mapato", "Won").to_string(),
                    status_color: emerald,
                    icon_color: emerald,
                    initials: business_initials(if t.party.trim().is_empty() {
                        &t.category
                    } else {
                        &t.party
                    }),
                    nav_tab: NavTab::Transactions,
                    invoice_detail_id: None,
                    badge_glyph: "↗",
                });
            }
        }

        let columns_data: [(&str, Color32, Vec<KanbanCardData>, NavTab); 4] = [
            (tr(lang, "Madai Wazi", "Pending Claims"), blue, col_pending, NavTab::Pending),
            (tr(lang, "Bili Wazi", "Unpaid Bills"), amber, col_bills, NavTab::Bills),
            (tr(lang, "Ankara Wazi", "Open Invoices"), violet, col_invoices, NavTab::Invoices),
            (tr(lang, "Zilizolipwa", "Collected"), emerald, col_won, NavTab::Transactions),
        ];

        // Total open summary banner
        let open_sum: i64 = columns_data[0..3]
            .iter()
            .flat_map(|c| c.2.iter())
            .map(|k| k.amount_cents)
            .sum();
        let open_cnt: usize = columns_data[0..3].iter().map(|c| c.2.len()).sum();
        let won_sum: i64 = columns_data[3].2.iter().map(|k| k.amount_cents).sum();
        ui.horizontal_wrapped(|ui| {
            pill(
                ui,
                &format!(
                    "{}: {} ({})",
                    tr(lang, "Wazi", "Active"),
                    format_money_cents(open_sum, &currency, masked),
                    open_cnt
                ),
                blue,
                Color32::from_rgba_unmultiplied(blue.r(), blue.g(), blue.b(), 28),
                Color32::from_rgba_unmultiplied(blue.r(), blue.g(), blue.b(), 95),
            );
            pill(
                ui,
                &format!(
                    "{}: {}",
                    tr(lang, "Yaliyokamilika", "Won / Collected"),
                    format_money_cents(won_sum, &currency, masked)
                ),
                emerald,
                Color32::from_rgba_unmultiplied(emerald.r(), emerald.g(), emerald.b(), 28),
                Color32::from_rgba_unmultiplied(emerald.r(), emerald.g(), emerald.b(), 95),
            );
        });
        ui.add_space(12.0);

        let mut jump_to: Option<(NavTab, Option<i64>)> = None;
        let avail_w = ui.available_width();
        let num_cols = if avail_w >= 1020.0 {
            4
        } else if avail_w >= 580.0 {
            2
        } else {
            1
        };

        for (ri, chunk) in columns_data.chunks(num_cols).enumerate() {
            if ri > 0 {
                ui.add_space(12.0);
            }
            ui.columns(num_cols, |cols| {
                for (ci, (stage_title, accent, items, fallback_tab)) in chunk.iter().enumerate() {
                    let ui_c = &mut cols[ci];
                    let stage_sum: i64 = items.iter().map(|k| k.amount_cents).sum();
                    let col_bg = if p.is_dark {
                        Color32::from_rgba_unmultiplied(0x13, 0x15, 0x1C, 218)
                    } else {
                        Color32::from_rgba_unmultiplied(0xF8, 0xFA, 0xFC, 232)
                    };
                    egui::Frame::none()
                        .fill(col_bg)
                        .stroke(Stroke::new(
                            1.0_f32,
                            if p.is_dark {
                                Color32::from_rgba_unmultiplied(255, 255, 255, 20)
                            } else {
                                p.border_soft
                            },
                        ))
                        .rounding(Rounding::same(18.0))
                        .inner_margin(Margin::same(12.0))
                        .show(ui_c, |ui| {
                            ui.set_width(ui.available_width());
                            // Stage header bar (dot + title + count + total)
                            ui.horizontal(|ui| {
                                let (dot_r, _) = ui.allocate_exact_size(Vec2::splat(10.0), Sense::hover());
                                ui.painter().circle_filled(dot_r.center(), 4.2, *accent);
                                ui.label(
                                    egui::RichText::new(*stage_title)
                                        .size(13.0)
                                        .strong()
                                        .color(p.ink),
                                );
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    ui.label(
                                        egui::RichText::new(format!("{}", items.len()))
                                            .size(11.5)
                                            .strong()
                                            .color(*accent),
                                    );
                                });
                            });
                            ui.label(
                                egui::RichText::new(format_money_cents(stage_sum, &currency, masked))
                                    .size(12.0)
                                    .strong()
                                    .color(p.ink_muted),
                            );
                            let (bar_r, _) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 2.5), Sense::hover());
                            ui.painter().rect_filled(bar_r, Rounding::same(1.5), *accent);
                            ui.add_space(10.0);

                            if items.is_empty() {
                                recessed_frame(p).show(ui, |ui| {
                                    ui.set_width(ui.available_width());
                                    ui.vertical_centered(|ui| {
                                        ui.add_space(8.0);
                                        ui.label(
                                            egui::RichText::new(tr(lang, "Hakuna rekodi", "No items here"))
                                                .size(12.0)
                                                .color(p.ink_muted),
                                        );
                                        ui.add_space(4.0);
                                        if secondary_button(ui, tr(lang, "+ Ongeza", "+ Add"), p).clicked() {
                                            jump_to = Some((*fallback_tab, None));
                                        }
                                        ui.add_space(6.0);
                                    });
                                });
                            } else {
                                for card in items.iter().take(12) {
                                    if draw_kanban_card(ui, card, &currency, masked, p).clicked() {
                                        jump_to = Some((card.nav_tab, card.invoice_detail_id));
                                    }
                                    ui.add_space(8.0);
                                }
                                if items.len() > 12 && secondary_button(
                                    ui,
                                    &format!("+{} {}", items.len() - 12, tr(lang, "zaidi →", "more →")),
                                    p,
                                ).clicked() {
                                    jump_to = Some((*fallback_tab, None));
                                }
                            }
                        });
                }
            });
        }

        if let Some((tab, inv_id)) = jump_to {
            if let Some(id) = inv_id {
                self.i_detail_id = Some(id);
                self.open_popup = Some(PopupModal::InvoiceDetail(id));
            }
            self.active_tab = tab;
        }
    }

    pub(crate) fn draw_global_search_modal(&mut self, ctx: &egui::Context, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let mut close_it = false;
        let mut jump_to: Option<(NavTab, Option<i64>)> = None;

        // Subtle dimmed click-away scrim
        let screen = ctx.screen_rect();
        egui::Area::new(egui::Id::new("search_scrim"))
            .order(egui::Order::Middle)
            .fixed_pos(screen.min)
            .show(ctx, |ui| {
                let (_, resp) = ui.allocate_exact_size(screen.size(), Sense::click());
                ui.painter().rect_filled(screen, Rounding::ZERO, Color32::from_rgba_unmultiplied(0, 0, 0, 125));
                if resp.clicked() {
                    close_it = true;
                }
            });

        egui::Window::new("global_search_modal")
            .title_bar(false)
            .collapsible(false)
            .resizable(false)
            .anchor(egui::Align2::CENTER_TOP, Vec2::new(0.0, 88.0))
            .fixed_size(Vec2::new((screen.width() - 36.0).clamp(320.0, 620.0), 420.0))
            .order(egui::Order::Foreground)
            .frame(
                egui::Frame::none()
                    .fill(p.card)
                    .stroke(Stroke::new(1.2_f32, p.border))
                    .rounding(Rounding::same(20.0))
                    .inner_margin(Margin::same(16.0)),
            )
            .show(ctx, |ui| {
                let edit_id = ui.id().with("cmd_search_input");
                ui.horizontal(|ui| {
                    let (s_rect, _) = ui.allocate_exact_size(Vec2::splat(20.0), Sense::hover());
                    let sc = Pos2::new(s_rect.center().x - 1.5, s_rect.center().y - 1.5);
                    let sst = Stroke::new(1.8_f32, p.ink_muted);
                    ui.painter().circle_stroke(sc, 5.5, sst);
                    ui.painter().line_segment(
                        [Pos2::new(sc.x + 4.0, sc.y + 4.0), Pos2::new(sc.x + 8.0, sc.y + 8.0)],
                        sst,
                    );
                    let resp = ui.add_sized(
                        Vec2::new((ui.available_width() - 68.0).max(160.0), 32.0),
                        egui::TextEdit::singleline(&mut self.search_query)
                            .id(edit_id)
                            .hint_text(tr(
                                lang,
                                "Tafuta miamala, ankara, bili, wateja au kurasa...",
                                "Search transactions, invoices, bills, pending or jump to a tab...",
                            )),
                    );
                    if ui.memory(|m| m.focused().is_none()) {
                        resp.request_focus();
                    }
                    if secondary_button(ui, "Esc", p).clicked() {
                        close_it = true;
                    }
                });
                ui.add_space(10.0);

                let q = self.search_query.trim().to_ascii_lowercase();
                egui::ScrollArea::vertical().max_height(330.0).show(ui, |ui| {
                    if q.is_empty() {
                        ui.label(
                            egui::RichText::new(tr(lang, "KURASA ZA HARAKA", "QUICK JUMP"))
                                .size(10.5)
                                .strong()
                                .color(p.ink_muted),
                        );
                        ui.add_space(6.0);
                        for (tab, label, hint, col) in [
                            (NavTab::Pipeline, tr(lang, "Pipeline Board", "Pipeline Board"), "Ctrl+0", Color32::from_rgb(0x0E, 0xA5, 0xE9)),
                            (NavTab::Transactions, tr(lang, "Ledger (Miamala)", "Ledger"), "Ctrl+3", p.cherry),
                            (NavTab::Invoices, tr(lang, "Ankara (Invoices)", "Invoices"), "Ctrl+6", Color32::from_rgb(0xEC, 0x48, 0x99)),
                            (NavTab::Bills, tr(lang, "Bili (Bills)", "Bills"), "Ctrl+5", Color32::from_rgb(0xF9, 0x73, 0x16)),
                            (NavTab::Pending, tr(lang, "Zinazosubiri", "Pending"), "Ctrl+4", Color32::from_rgb(0xF5, 0x9E, 0x0B)),
                            (NavTab::Settings, tr(lang, "Mipangilio", "Settings Hub"), "", Color32::from_rgb(0x63, 0x66, 0xF1)),
                        ] {
                            let (r, resp) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 38.0), Sense::click());
                            if resp.hovered() {
                                ui.painter().rect_filled(r, Rounding::same(10.0), p.card_high);
                            }
                            let ic_c = Pos2::new(r.left() + 20.0, r.center().y);
                            ui.painter().circle_filled(ic_c, 11.0, Color32::from_rgba_unmultiplied(col.r(), col.g(), col.b(), 38));
                            draw_nav_icon(ui.painter(), ic_c, 12.0, tab, col);
                            ui.painter().text(Pos2::new(r.left() + 40.0, r.center().y), egui::Align2::LEFT_CENTER, label, egui::FontId::proportional(13.0), p.ink);
                            if !hint.is_empty() {
                                ui.painter().text(Pos2::new(r.right() - 12.0, r.center().y), egui::Align2::RIGHT_CENTER, hint, egui::FontId::monospace(10.5), p.ink_muted);
                            }
                            if resp.clicked() {
                                jump_to = Some((tab, None));
                                close_it = true;
                            }
                        }
                    } else {
                        let mut hits = 0usize;
                        for inv in &self.invoices {
                            if hits >= 24 {
                                break;
                            }
                            if inv.number.to_ascii_lowercase().contains(&q)
                                || inv.customer.to_ascii_lowercase().contains(&q)
                                || inv.notes.to_ascii_lowercase().contains(&q)
                            {
                                hits += 1;
                                let (r, resp) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 44.0), Sense::click());
                                if resp.hovered() {
                                    ui.painter().rect_filled(r, Rounding::same(10.0), p.card_high);
                                }
                                let ic_c = Pos2::new(r.left() + 20.0, r.center().y);
                                let col = Color32::from_rgb(0xEC, 0x48, 0x99);
                                ui.painter().circle_filled(ic_c, 11.0, Color32::from_rgba_unmultiplied(col.r(), col.g(), col.b(), 38));
                                draw_nav_icon(ui.painter(), ic_c, 11.5, NavTab::Invoices, col);
                                let tp = ui.painter().with_clip_rect(egui::Rect::from_min_max(r.min, Pos2::new((r.right() - 124.0).max(r.left() + 80.0), r.bottom())));
                                tp.text(Pos2::new(r.left() + 40.0, r.center().y - 7.0), egui::Align2::LEFT_CENTER, format!("{} #{} · {}", tr(lang, "Ankara", "Invoice"), inv.number, inv.customer), egui::FontId::proportional(12.5), p.ink);
                                tp.text(Pos2::new(r.left() + 40.0, r.center().y + 8.5), egui::Align2::LEFT_CENTER, format!("{} · {}", inv.issue_date, inv.due_date), egui::FontId::proportional(10.5), p.ink_muted);
                                ui.painter().with_clip_rect(r.shrink(4.0)).text(Pos2::new(r.right() - 10.0, r.center().y), egui::Align2::RIGHT_CENTER, format_money_cents(inv.total_cents, &currency, masked), egui::FontId::proportional(12.0), col);
                                if resp.clicked() {
                                    jump_to = Some((NavTab::Invoices, Some(inv.id)));
                                    close_it = true;
                                }
                            }
                        }
                        for b in &self.bills {
                            if hits >= 24 {
                                break;
                            }
                            if b.payee.to_ascii_lowercase().contains(&q) || b.category.to_ascii_lowercase().contains(&q) {
                                hits += 1;
                                let (r, resp) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 44.0), Sense::click());
                                if resp.hovered() {
                                    ui.painter().rect_filled(r, Rounding::same(10.0), p.card_high);
                                }
                                let ic_c = Pos2::new(r.left() + 20.0, r.center().y);
                                let col = Color32::from_rgb(0xF9, 0x73, 0x16);
                                ui.painter().circle_filled(ic_c, 11.0, Color32::from_rgba_unmultiplied(col.r(), col.g(), col.b(), 38));
                                draw_nav_icon(ui.painter(), ic_c, 11.5, NavTab::Bills, col);
                                let tp = ui.painter().with_clip_rect(egui::Rect::from_min_max(r.min, Pos2::new((r.right() - 124.0).max(r.left() + 80.0), r.bottom())));
                                tp.text(Pos2::new(r.left() + 40.0, r.center().y - 7.0), egui::Align2::LEFT_CENTER, format!("{} · {}", b.payee, b.category), egui::FontId::proportional(12.5), p.ink);
                                tp.text(Pos2::new(r.left() + 40.0, r.center().y + 8.5), egui::Align2::LEFT_CENTER, &b.due_date, egui::FontId::proportional(10.5), p.ink_muted);
                                ui.painter().with_clip_rect(r.shrink(4.0)).text(Pos2::new(r.right() - 10.0, r.center().y), egui::Align2::RIGHT_CENTER, format_money_cents(b.amount_cents, &currency, masked), egui::FontId::proportional(12.0), col);
                                if resp.clicked() {
                                    jump_to = Some((NavTab::Bills, None));
                                    close_it = true;
                                }
                            }
                        }
                        for x in &self.pending {
                            if hits >= 24 {
                                break;
                            }
                            if x.party.to_ascii_lowercase().contains(&q)
                                || x.category.to_ascii_lowercase().contains(&q)
                                || x.note.to_ascii_lowercase().contains(&q)
                            {
                                hits += 1;
                                let (r, resp) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 44.0), Sense::click());
                                if resp.hovered() {
                                    ui.painter().rect_filled(r, Rounding::same(10.0), p.card_high);
                                }
                                let ic_c = Pos2::new(r.left() + 20.0, r.center().y);
                                let col = Color32::from_rgb(0xF5, 0x9E, 0x0B);
                                ui.painter().circle_filled(ic_c, 11.0, Color32::from_rgba_unmultiplied(col.r(), col.g(), col.b(), 38));
                                draw_nav_icon(ui.painter(), ic_c, 11.5, NavTab::Pending, col);
                                let tp = ui.painter().with_clip_rect(egui::Rect::from_min_max(r.min, Pos2::new((r.right() - 124.0).max(r.left() + 80.0), r.bottom())));
                                tp.text(Pos2::new(r.left() + 40.0, r.center().y - 7.0), egui::Align2::LEFT_CENTER, format!("{} · {}", x.party, x.category), egui::FontId::proportional(12.5), p.ink);
                                tp.text(Pos2::new(r.left() + 40.0, r.center().y + 8.5), egui::Align2::LEFT_CENTER, &x.expected_date, egui::FontId::proportional(10.5), p.ink_muted);
                                ui.painter().with_clip_rect(r.shrink(4.0)).text(Pos2::new(r.right() - 10.0, r.center().y), egui::Align2::RIGHT_CENTER, format_money_cents(x.remaining_cents(), &currency, masked), egui::FontId::proportional(12.0), col);
                                if resp.clicked() {
                                    jump_to = Some((NavTab::Pending, None));
                                    close_it = true;
                                }
                            }
                        }
                        for t in &self.transactions {
                            if hits >= 24 {
                                break;
                            }
                            if t.party.to_ascii_lowercase().contains(&q)
                                || t.category.to_ascii_lowercase().contains(&q)
                                || t.note.to_ascii_lowercase().contains(&q)
                                || t.channel.to_ascii_lowercase().contains(&q)
                            {
                                hits += 1;
                                let (r, resp) = ui.allocate_exact_size(Vec2::new(ui.available_width(), 44.0), Sense::click());
                                if resp.hovered() {
                                    ui.painter().rect_filled(r, Rounding::same(10.0), p.card_high);
                                }
                                let ic_c = Pos2::new(r.left() + 20.0, r.center().y);
                                let col = if t.is_income { p.emerald } else { p.crimson };
                                ui.painter().circle_filled(ic_c, 11.0, Color32::from_rgba_unmultiplied(col.r(), col.g(), col.b(), 38));
                                draw_nav_icon(ui.painter(), ic_c, 11.5, NavTab::Transactions, col);
                                let tp = ui.painter().with_clip_rect(egui::Rect::from_min_max(r.min, Pos2::new((r.right() - 124.0).max(r.left() + 80.0), r.bottom())));
                                tp.text(Pos2::new(r.left() + 40.0, r.center().y - 7.0), egui::Align2::LEFT_CENTER, format!("{} · {}", if t.party.is_empty() { &t.category } else { &t.party }, t.channel), egui::FontId::proportional(12.5), p.ink);
                                tp.text(Pos2::new(r.left() + 40.0, r.center().y + 8.5), egui::Align2::LEFT_CENTER, &t.date_iso, egui::FontId::proportional(10.5), p.ink_muted);
                                ui.painter().with_clip_rect(r.shrink(4.0)).text(Pos2::new(r.right() - 10.0, r.center().y), egui::Align2::RIGHT_CENTER, format_money_cents(t.amount_cents, &currency, masked), egui::FontId::proportional(12.0), col);
                                if resp.clicked() {
                                    jump_to = Some((NavTab::Transactions, None));
                                    close_it = true;
                                }
                            }
                        }
                        if hits == 0 {
                            ui.add_space(20.0);
                            ui.vertical_centered(|ui| {
                                ui.label(
                                    egui::RichText::new(tr(
                                        lang,
                                        "Hakuna matokeo yanayolingana.",
                                        "No matching records found.",
                                    ))
                                    .color(p.ink_muted),
                                );
                            });
                        }
                    }
                });
            });

        if let Some((tab, inv_id)) = jump_to {
            if let Some(id) = inv_id {
                self.i_detail_id = Some(id);
                self.open_popup = Some(PopupModal::InvoiceDetail(id));
            }
            self.active_tab = tab;
        }
        if close_it {
            self.search_open = false;
        }
    }

    pub(crate) fn draw_notifications_modal(&mut self, ctx: &egui::Context, p: Palette) {
        let lang = self.lang;
        let currency = self.currency.clone();
        let masked = self.hide_amounts;
        let today = self.today_iso.clone();
        let mut close_it = false;
        let mut jump_to: Option<(NavTab, Option<i64>)> = None;

        let screen = ctx.screen_rect();
        egui::Area::new(egui::Id::new("notif_scrim"))
            .order(egui::Order::Middle)
            .fixed_pos(screen.min)
            .show(ctx, |ui| {
                let (_, resp) = ui.allocate_exact_size(screen.size(), Sense::click());
                ui.painter().rect_filled(screen, Rounding::ZERO, Color32::from_rgba_unmultiplied(0, 0, 0, 80));
                if resp.clicked() {
                    close_it = true;
                }
            });

        egui::Window::new("notif_center_modal")
            .title_bar(false)
            .collapsible(false)
            .resizable(false)
            .anchor(egui::Align2::RIGHT_TOP, Vec2::new(-18.0, 62.0))
            .fixed_size(Vec2::new((screen.width() - 36.0).clamp(300.0, 380.0), 400.0))
            .order(egui::Order::Foreground)
            .frame(
                egui::Frame::none()
                    .fill(p.card)
                    .stroke(Stroke::new(1.2_f32, p.border))
                    .rounding(Rounding::same(18.0))
                    .inner_margin(Margin::same(16.0)),
            )
            .show(ctx, |ui| {
                ui.horizontal(|ui| {
                    ui.label(
                        egui::RichText::new(tr(lang, "Arifa & Tahadhari", "Notifications"))
                            .size(15.0)
                            .strong()
                            .color(p.ink),
                    );
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if compact_action_btn(ui, "×", p.ink_muted, p.card_low, p.border_soft).clicked() {
                            close_it = true;
                        }
                    });
                });
                ui.add_space(10.0);

                egui::ScrollArea::vertical().max_height(330.0).show(ui, |ui| {
                    let mut count = 0usize;

                    if self.updater.has_newer_update() {
                        count += 1;
                        let tag = self.updater.release.as_ref().map(|r| r.tag.as_str()).unwrap_or("New");
                        recessed_frame(p).show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            ui.horizontal(|ui| {
                                ui.vertical(|ui| {
                                    ui.label(egui::RichText::new(format!("VaultLedger {tag}")).size(12.5).strong().color(p.emerald));
                                    ui.label(egui::RichText::new(tr(lang, "Toleo jipya la Windows lipo tayari.", "New Windows update available.")).size(11.0).color(p.ink_muted));
                                });
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    if compact_action_btn(ui, "→", Color32::WHITE, p.emerald, p.emerald).clicked() {
                                        jump_to = Some((NavTab::Updates, None));
                                        close_it = true;
                                    }
                                });
                            });
                        });
                        ui.add_space(6.0);
                    }

                    for inv in self.invoices.iter().filter(|i| i.is_overdue(&today)).take(6) {
                        count += 1;
                        let rem = (inv.total_cents - inv.paid_cents).max(0);
                        recessed_frame(p).show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            ui.horizontal(|ui| {
                                ui.vertical(|ui| {
                                    ui.label(egui::RichText::new(format!("{} #{}", tr(lang, "Ankara Imechelewa", "Overdue Invoice"), inv.number)).size(12.0).strong().color(p.crimson));
                                    ui.label(egui::RichText::new(format!("{} · {}", inv.customer, format_money_cents(rem, &currency, masked))).size(11.0).color(p.ink_muted));
                                });
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    if compact_action_btn(ui, "→", p.ink, p.card_high, p.border).clicked() {
                                        jump_to = Some((NavTab::Invoices, Some(inv.id)));
                                        close_it = true;
                                    }
                                });
                            });
                        });
                        ui.add_space(6.0);
                    }

                    for b in self.bills.iter().filter(|b| b.is_overdue(&today)).take(6) {
                        count += 1;
                        recessed_frame(p).show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            ui.horizontal(|ui| {
                                ui.vertical(|ui| {
                                    ui.label(egui::RichText::new(format!("{}: {}", tr(lang, "Bili Imechelewa", "Overdue Bill"), b.payee)).size(12.0).strong().color(p.amber));
                                    ui.label(egui::RichText::new(format!("{} · {}", b.due_date, format_money_cents(b.amount_cents, &currency, masked))).size(11.0).color(p.ink_muted));
                                });
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    if compact_action_btn(ui, "→", p.ink, p.card_high, p.border).clicked() {
                                        jump_to = Some((NavTab::Bills, None));
                                        close_it = true;
                                    }
                                });
                            });
                        });
                        ui.add_space(6.0);
                    }

                    for x in self.pending.iter().filter(|x| x.is_overdue(&today)).take(6) {
                        count += 1;
                        recessed_frame(p).show(ui, |ui| {
                            ui.set_width(ui.available_width());
                            ui.horizontal(|ui| {
                                ui.vertical(|ui| {
                                    ui.label(egui::RichText::new(format!("{}: {}", tr(lang, "Dai Limechelewa", "Overdue Pending"), x.party)).size(12.0).strong().color(Color32::from_rgb(0x3B, 0x82, 0xF6)));
                                    ui.label(egui::RichText::new(format!("{} · {}", x.expected_date, format_money_cents(x.remaining_cents(), &currency, masked))).size(11.0).color(p.ink_muted));
                                });
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    if compact_action_btn(ui, "→", p.ink, p.card_high, p.border).clicked() {
                                        jump_to = Some((NavTab::Pending, None));
                                        close_it = true;
                                    }
                                });
                            });
                        });
                        ui.add_space(6.0);
                    }

                    if count == 0 {
                        ui.add_space(28.0);
                        ui.vertical_centered(|ui| {
                            ui.label(
                                egui::RichText::new(tr(
                                    lang,
                                    "Kila kitu kipo sawa! Hakuna tahadhari za dharura.",
                                    "All caught up! No overdue bills or invoices.",
                                ))
                                .size(12.5)
                                .color(p.emerald),
                            );
                        });
                    }
                });
            });

        if let Some((tab, inv_id)) = jump_to {
            if let Some(id) = inv_id {
                self.i_detail_id = Some(id);
                self.open_popup = Some(PopupModal::InvoiceDetail(id));
            }
            self.active_tab = tab;
        }
        if close_it {
            self.notif_open = false;
        }
    }
}


