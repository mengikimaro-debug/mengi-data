//! Pure Rust multi-page A4 Executive Financial Statement PDF (`%PDF-1.4`) generator.
//! Zero external crates — writes clean Type1 Helvetica/Courier typography and vector shapes
//! with exact byte-offset cross-reference (`xref`) tables so Adobe Reader, Edge, Chrome,
//! and SumatraPDF open and print cleanly.

use std::fmt::Write as _;

use chrono::Local;
use vaultledger_core::{is_date_in_period, FlowKind, FullWalletSnapshot, PeriodFilter, SimpleDate};

use crate::models::{
    format_money_cents, tr, AppLanguage, BillRecord, BusinessProfile, InvoiceRecord,
    PendingRecord, SavingsGoal, SavingsLogRecord, TxnRecord, PAYMENT_CHANNELS,
};

const PAGE_W: f32 = 595.0;
const PAGE_H: f32 = 842.0;
const MARGIN_L: f32 = 36.0;
const MARGIN_R: f32 = 36.0;
const CONTENT_W: f32 = PAGE_W - MARGIN_L - MARGIN_R;

struct PdfCanvas {
    buf: String,
}

impl PdfCanvas {
    fn new() -> Self {
        Self {
            buf: String::with_capacity(8192),
        }
    }

    /// Top-down Y (0 = top of page) -> PDF bottom-up Y.
    #[inline]
    fn py(y_top: f32) -> f32 {
        PAGE_H - y_top
    }

    fn set_fill_rgb(&mut self, r: u8, g: u8, b: u8) {
        let _ = writeln!(
            self.buf,
            "{:.3} {:.3} {:.3} rg",
            r as f32 / 255.0,
            g as f32 / 255.0,
            b as f32 / 255.0
        );
    }

    fn set_stroke_rgb(&mut self, r: u8, g: u8, b: u8) {
        let _ = writeln!(
            self.buf,
            "{:.3} {:.3} {:.3} RG",
            r as f32 / 255.0,
            g as f32 / 255.0,
            b as f32 / 255.0
        );
    }

    fn fill_rect(&mut self, x: f32, y_top: f32, w: f32, h: f32, r: u8, g: u8, b: u8) {
        self.set_fill_rgb(r, g, b);
        let y_bot = Self::py(y_top + h);
        let _ = writeln!(self.buf, "{x:.2} {y_bot:.2} {w:.2} {h:.2} re f");
    }

    fn stroke_rect(&mut self, x: f32, y_top: f32, w: f32, h: f32, lw: f32, r: u8, g: u8, b: u8) {
        self.set_stroke_rgb(r, g, b);
        let y_bot = Self::py(y_top + h);
        let _ = writeln!(
            self.buf,
            "{lw:.2} w {x:.2} {y_bot:.2} {w:.2} {h:.2} re S"
        );
    }

    fn h_line(&mut self, x1: f32, x2: f32, y_top: f32, lw: f32, r: u8, g: u8, b: u8) {
        self.set_stroke_rgb(r, g, b);
        let y = Self::py(y_top);
        let _ = writeln!(
            self.buf,
            "{lw:.2} w {x1:.2} {y:.2} m {x2:.2} {y:.2} l S"
        );
    }

    fn text_left(
        &mut self,
        font: &str,
        size: f32,
        x: f32,
        y_baseline_top: f32,
        txt: &str,
        r: u8,
        g: u8,
        b: u8,
    ) {
        self.set_fill_rgb(r, g, b);
        let y = Self::py(y_baseline_top);
        let esc = escape_pdf_str(txt);
        let _ = writeln!(
            self.buf,
            "BT /{font} {size:.1} Tf 1 0 0 1 {x:.2} {y:.2} Tm ({esc}) Tj ET"
        );
    }

    fn text_right(
        &mut self,
        font: &str,
        size: f32,
        x_right: f32,
        y_baseline_top: f32,
        txt: &str,
        r: u8,
        g: u8,
        b: u8,
    ) {
        let est_w = estimate_text_width(font, size, txt);
        self.text_left(font, size, (x_right - est_w).max(MARGIN_L), y_baseline_top, txt, r, g, b);
    }
}

fn sanitize_ascii(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    for ch in s.chars() {
        match ch {
            '–' | '—' => out.push('-'),
            '·' => out.push_str(" - "),
            '→' => out.push_str("->"),
            '↑' => out.push('+'),
            '↓' => out.push('-'),
            '×' => out.push('x'),
            '÷' => out.push('/'),
            '★' | '◈' | '▤' | '≡' | '◷' | '◧' | '▣' | '◎' | '◔' | '⊘' | '⚙' => {}
            '‘' | '’' => out.push('\''),
            '“' | '”' => out.push('"'),
            c if (c as u32) >= 32 && (c as u32) <= 126 => out.push(c),
            '\n' | '\r' | '\t' => out.push(' '),
            _ => {}
        }
    }
    out
}

fn escape_pdf_str(raw: &str) -> String {
    let clean = sanitize_ascii(raw);
    let mut out = String::with_capacity(clean.len() + 8);
    for ch in clean.chars() {
        match ch {
            '\\' => out.push_str("\\\\"),
            '(' => out.push_str("\\("),
            ')' => out.push_str("\\)"),
            c => out.push(c),
        }
    }
    out
}

fn truncate_str(raw: &str, max_chars: usize) -> String {
    let clean = sanitize_ascii(raw);
    let chars: Vec<char> = clean.chars().collect();
    if chars.len() <= max_chars {
        clean
    } else if max_chars > 3 {
        let mut s: String = chars[..max_chars - 3].iter().collect();
        s.push_str("...");
        s
    } else {
        chars[..max_chars].iter().collect()
    }
}

fn estimate_text_width(font: &str, size: f32, raw: &str) -> f32 {
    let clean = sanitize_ascii(raw);
    if font == "F3" {
        return clean.chars().count() as f32 * size * 0.60;
    }
    let mut units = 0.0_f32;
    for ch in clean.chars() {
        units += match ch {
            'i' | 'l' | 'I' | '!' | '.' | ',' | ':' | ';' | '\'' | '|' => 0.28,
            'f' | 'j' | 'r' | 't' | '-' | '/' => 0.34,
            'm' | 'w' | 'M' | 'W' => 0.80,
            'A'..='Z' => 0.65,
            '0'..='9' => 0.55,
            ' ' => 0.28,
            _ => 0.52,
        };
    }
    units * size
}

#[allow(clippy::too_many_arguments)]
pub fn build_financial_statement_pdf(
    profile: &BusinessProfile,
    currency: &str,
    lang: AppLanguage,
    period: PeriodFilter,
    period_label: &str,
    selected_past_month: Option<&str>,
    today: SimpleDate,
    snap: &FullWalletSnapshot,
    transactions: &[TxnRecord],
    bills: &[BillRecord],
    invoices: &[InvoiceRecord],
    pending: &[PendingRecord],
    savings_goals: &[SavingsGoal],
    savings_logs: &[SavingsLogRecord],
) -> Vec<u8> {
    let mut pages: Vec<String> = Vec::new();
    let mut c = PdfCanvas::new();
    let now_str = Local::now().format("%Y-%m-%d %H:%M").to_string();
    let doc_ref = format!("VL-{:04}{:02}{:02}", today.year, today.month, today.day);

    let biz_name = if profile.business_name.trim().is_empty() {
        "VaultLedger Business Ledger".to_string()
    } else {
        profile.business_name.trim().to_string()
    };

    // --- Page 1 Header Masthead ---
    c.fill_rect(0.0, 0.0, PAGE_W, 108.0, 20, 29, 43);
    c.fill_rect(0.0, 105.0, PAGE_W, 3.0, 225, 29, 72); // Cherry red accent stripe

    c.text_left("F2", 18.0, MARGIN_L, 38.0, &truncate_str(&biz_name, 42), 255, 255, 255);
    c.text_left(
        "F1",
        10.0,
        MARGIN_L,
        55.0,
        tr(lang, "TAARIFA RASMI YA FEDHA (FINANCIAL STATEMENT)", "EXECUTIVE FINANCIAL STATEMENT"),
        203,
        213,
        225,
    );

    let mut contact_parts: Vec<String> = Vec::new();
    if !profile.phone.trim().is_empty() {
        contact_parts.push(profile.phone.trim().to_string());
    }
    if !profile.email.trim().is_empty() {
        contact_parts.push(profile.email.trim().to_string());
    }
    if !profile.address.trim().is_empty() {
        contact_parts.push(profile.address.trim().to_string());
    }
    if !contact_parts.is_empty() {
        c.text_left(
            "F1",
            8.5,
            MARGIN_L,
            73.0,
            &truncate_str(&contact_parts.join("  |  "), 68),
            148,
            163,
            184,
        );
    }

    c.text_right("F2", 10.0, PAGE_W - MARGIN_R, 36.0, &format!("{}: {period_label}", tr(lang, "KIPINDI", "PERIOD")), 255, 255, 255);
    c.text_right("F1", 8.5, PAGE_W - MARGIN_R, 52.0, &format!("Ref: {doc_ref}"), 148, 163, 184);
    c.text_right("F1", 8.5, PAGE_W - MARGIN_R, 66.0, &format!("{}: {now_str}", tr(lang, "Imetolewa", "Generated")), 148, 163, 184);
    c.text_right("F2", 9.0, PAGE_W - MARGIN_R, 82.0, &format!("{}: {currency}", tr(lang, "Sarafu", "Currency")), 244, 63, 94);

    // --- Executive Summary 4 Cards ---
    let mut y = 126.0_f32;
    c.text_left(
        "F2",
        10.5,
        MARGIN_L,
        y,
        tr(lang, "MUHTASARI WA KIFEDHA (EXECUTIVE SUMMARY)", "EXECUTIVE FINANCIAL SUMMARY"),
        20,
        29,
        43,
    );
    y += 10.0;

    let wallet_c = snap.wallet_balance.cents() as i64;
    let in_c = snap.all_cash_in.cents() as i64;
    let out_c = snap.all_cash_out.cents() as i64;
    let net_c = (snap.operating_income.cents() - snap.real_expense_out.cents()) as i64;
    let sav_c = snap.savings_deposits_out.cents() as i64;
    let dep_c = snap.depends_balance.cents() as i64;

    let card_gap = 8.0_f32;
    let card_w = (CONTENT_W - card_gap * 3.0) / 4.0;
    let card_h = 54.0_f32;
    let summary_cards = [
        (
            tr(lang, "SALIO LA WALLET", "WALLET BALANCE"),
            format_money_cents(wallet_c, currency, false),
            if wallet_c >= 0 { (16, 185, 129) } else { (225, 29, 72) },
        ),
        (
            tr(lang, "FEDHA ZILIZOINGIA", "TOTAL CASH IN"),
            format_money_cents(in_c, currency, false),
            (4, 120, 87),
        ),
        (
            tr(lang, "FEDHA ZILIZOTOKA", "TOTAL CASH OUT"),
            format_money_cents(out_c, currency, false),
            (190, 18, 60),
        ),
        (
            tr(lang, "MTIRIRIKO HALISI", "NET OPERATING"),
            format_money_cents(net_c, currency, false),
            if net_c >= 0 { (30, 64, 175) } else { (190, 18, 60) },
        ),
    ];

    for (idx, (lbl, val, (ar, ag, ab))) in summary_cards.iter().enumerate() {
        let cx = MARGIN_L + idx as f32 * (card_w + card_gap);
        c.fill_rect(cx, y, card_w, card_h, 248, 250, 252);
        c.stroke_rect(cx, y, card_w, card_h, 0.7, 203, 213, 225);
        c.fill_rect(cx, y, card_w, 3.0, *ar, *ag, *ab);
        c.text_left("F2", 7.2, cx + 8.0, y + 17.0, lbl, 100, 116, 139);
        c.text_left("F2", 11.0, cx + 8.0, y + 38.0, &truncate_str(val, 18), 15, 23, 42);
    }
    y += card_h + 10.0;

    // Secondary strip: Household, Savings, Depends, Unpaid Bills, Open Receivables
    let unpaid_bills: i64 = bills.iter().filter(|b| !b.paid).map(|b| b.amount_cents).sum();
    let open_invoices: i64 = invoices.iter().map(|i| i.balance_cents()).sum();
    let open_pending_in: i64 = pending.iter().filter(|x| x.is_income).map(|x| x.remaining_cents()).sum();

    c.fill_rect(MARGIN_L, y, CONTENT_W, 24.0, 241, 245, 249);
    c.stroke_rect(MARGIN_L, y, CONTENT_W, 24.0, 0.5, 226, 232, 240);
    let sec_line = format!(
        "{}: {}   |   {}: {}   |   Depends: {}   |   {}: {}   |   {}: {}",
        tr(lang, "Akiba", "Savings"),
        format_money_cents(sav_c, currency, false),
        tr(lang, "Nyumbani", "Home"),
        format_money_cents(snap.household_out.cents() as i64, currency, false),
        format_money_cents(dep_c, currency, false),
        tr(lang, "Bili Wazi", "Unpaid Bills"),
        format_money_cents(unpaid_bills, currency, false),
        tr(lang, "Tunadai", "Receivables"),
        format_money_cents(open_invoices + open_pending_in, currency, false),
    );
    c.text_left("F1", 7.8, MARGIN_L + 8.0, y + 15.5, &truncate_str(&sec_line, 112), 51, 65, 85);
    y += 38.0;

    // --- Channel Balances Table ---
    c.text_left(
        "F2",
        10.0,
        MARGIN_L,
        y,
        tr(lang, "MGAWANYO KWA AKAUNTI / NJIA ZA MALIPO", "CHANNEL & ACCOUNT BREAKDOWN"),
        20,
        29,
        43,
    );
    y += 8.0;

    c.fill_rect(MARGIN_L, y, CONTENT_W, 20.0, 30, 41, 59);
    c.text_left("F2", 8.0, MARGIN_L + 8.0, y + 13.5, tr(lang, "Akaunti", "Channel"), 255, 255, 255);
    c.text_right("F2", 8.0, MARGIN_L + 230.0, y + 13.5, tr(lang, "Miamala", "Txns"), 255, 255, 255);
    c.text_right("F2", 8.0, MARGIN_L + 335.0, y + 13.5, tr(lang, "Kuingia (+)", "Cash In"), 255, 255, 255);
    c.text_right("F2", 8.0, MARGIN_L + 435.0, y + 13.5, tr(lang, "Kutoka (-)", "Cash Out"), 255, 255, 255);
    c.text_right("F2", 8.0, PAGE_W - MARGIN_R - 8.0, y + 13.5, tr(lang, "Salio", "Balance"), 255, 255, 255);
    y += 20.0;

    for (idx, &ch) in PAYMENT_CHANNELS.iter().enumerate() {
        let bal = snap.channel_balances.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
        let cin = snap.channel_in.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
        let cout = snap.channel_out.get(ch).map(|m| m.cents() as i64).unwrap_or(0);
        let cnt = *snap.channel_counts.get(ch).unwrap_or(&0);
        if idx % 2 == 1 {
            c.fill_rect(MARGIN_L, y, CONTENT_W, 18.0, 248, 250, 252);
        }
        c.text_left("F2", 8.3, MARGIN_L + 8.0, y + 12.5, ch, 15, 23, 42);
        c.text_right("F1", 8.3, MARGIN_L + 230.0, y + 12.5, &format!("{cnt}"), 71, 85, 105);
        c.text_right("F1", 8.3, MARGIN_L + 335.0, y + 12.5, &format_money_cents(cin, currency, false), 4, 120, 87);
        c.text_right("F1", 8.3, MARGIN_L + 435.0, y + 12.5, &format_money_cents(cout, currency, false), 190, 18, 60);
        let (br, bg, bb) = if bal >= 0 { (15, 23, 42) } else { (190, 18, 60) };
        c.text_right("F2", 8.3, PAGE_W - MARGIN_R - 8.0, y + 12.5, &format_money_cents(bal, currency, false), br, bg, bb);
        c.h_line(MARGIN_L, PAGE_W - MARGIN_R, y + 18.0, 0.35, 226, 232, 240);
        y += 18.0;
    }
    y += 18.0;

    // --- Itemized Chronological Ledger Table (Auto-paginated) ---
    let mut scoped_txns: Vec<&TxnRecord> = transactions
        .iter()
        .filter(|t| is_date_in_period(&t.date_iso, period, selected_past_month, today))
        .collect();
    scoped_txns.sort_by(|a, b| b.date_iso.cmp(&a.date_iso).then_with(|| b.id.cmp(&a.id)));

    let draw_ledger_header = |cv: &mut PdfCanvas, top_y: f32| -> f32 {
        cv.text_left(
            "F2",
            10.0,
            MARGIN_L,
            top_y,
            &format!(
                "{} ({})",
                tr(lang, "ORODHA YA MIAMALA YA KIPINDI", "ITEMIZED LEDGER TRANSACTIONS"),
                scoped_txns.len()
            ),
            20,
            29,
            43,
        );
        let hy = top_y + 8.0;
        cv.fill_rect(MARGIN_L, hy, CONTENT_W, 20.0, 30, 41, 59);
        cv.text_left("F2", 8.0, MARGIN_L + 6.0, hy + 13.5, tr(lang, "Tarehe", "Date"), 255, 255, 255);
        cv.text_left("F2", 8.0, MARGIN_L + 72.0, hy + 13.5, tr(lang, "Mhusika / Maelezo", "Party & Note"), 255, 255, 255);
        cv.text_left("F2", 8.0, MARGIN_L + 275.0, hy + 13.5, tr(lang, "Kategoria", "Category"), 255, 255, 255);
        cv.text_left("F2", 8.0, MARGIN_L + 370.0, hy + 13.5, tr(lang, "Njia", "Channel"), 255, 255, 255);
        cv.text_right("F2", 8.0, PAGE_W - MARGIN_R - 6.0, hy + 13.5, tr(lang, "Kiasi", "Amount"), 255, 255, 255);
        hy + 20.0
    };

    y = draw_ledger_header(&mut c, y);

    if scoped_txns.is_empty() {
        c.fill_rect(MARGIN_L, y, CONTENT_W, 26.0, 248, 250, 252);
        c.text_left(
            "F1",
            9.0,
            MARGIN_L + 10.0,
            y + 16.5,
            tr(lang, "Hakuna miamala katika kipindi hiki.", "No transactions recorded in this period."),
            100,
            116,
            139,
        );
        y += 32.0;
    } else {
        for (idx, t) in scoped_txns.iter().enumerate() {
            if y > PAGE_H - 64.0 {
                pages.push(c.buf);
                c = PdfCanvas::new();
                // Compact continuation masthead on pages 2..N
                c.fill_rect(0.0, 0.0, PAGE_W, 38.0, 20, 29, 43);
                c.fill_rect(0.0, 36.0, PAGE_W, 2.0, 225, 29, 72);
                c.text_left("F2", 10.0, MARGIN_L, 23.0, &truncate_str(&biz_name, 42), 255, 255, 255);
                c.text_right("F1", 8.5, PAGE_W - MARGIN_R, 23.0, &format!("{period_label} · {doc_ref}"), 203, 213, 225);
                y = draw_ledger_header(&mut c, 56.0);
            }

            if idx % 2 == 1 {
                c.fill_rect(MARGIN_L, y, CONTENT_W, 18.0, 248, 250, 252);
            }
            let fk = t.parsed_flow_kind();
            let party_or_note = if !t.party.trim().is_empty() && !t.note.trim().is_empty() && t.party != t.note {
                format!("{} - {}", t.party.trim(), t.note.trim())
            } else if !t.party.trim().is_empty() {
                t.party.trim().to_string()
            } else {
                t.note.trim().to_string()
            };
            let sign = if fk == FlowKind::Transfer {
                "~ "
            } else if t.is_income {
                "+ "
            } else {
                "- "
            };
            let (ar, ag, ab) = if fk == FlowKind::Transfer {
                (71, 85, 105)
            } else if t.is_income {
                (4, 120, 87)
            } else {
                (190, 18, 60)
            };

            c.text_left("F1", 7.8, MARGIN_L + 6.0, y + 12.5, &truncate_str(&t.date_iso, 10), 71, 85, 105);
            c.text_left("F1", 8.0, MARGIN_L + 72.0, y + 12.5, &truncate_str(&party_or_note, 38), 15, 23, 42);
            c.text_left("F1", 7.8, MARGIN_L + 275.0, y + 12.5, &truncate_str(&t.category, 16), 71, 85, 105);
            c.text_left("F1", 7.8, MARGIN_L + 370.0, y + 12.5, &truncate_str(&t.channel, 12), 71, 85, 105);
            c.text_right(
                "F2",
                8.0,
                PAGE_W - MARGIN_R - 6.0,
                y + 12.5,
                &format!("{sign}{}", format_money_cents(t.amount_cents, currency, false)),
                ar,
                ag,
                ab,
            );
            c.h_line(MARGIN_L, PAGE_W - MARGIN_R, y + 18.0, 0.3, 226, 232, 240);
            y += 18.0;
        }
    }

    // --- Closing Totals & Savings Vault Block ---
    if y > PAGE_H - 120.0 {
        pages.push(c.buf);
        c = PdfCanvas::new();
        c.fill_rect(0.0, 0.0, PAGE_W, 38.0, 20, 29, 43);
        c.fill_rect(0.0, 36.0, PAGE_W, 2.0, 225, 29, 72);
        c.text_left("F2", 10.0, MARGIN_L, 23.0, &truncate_str(&biz_name, 42), 255, 255, 255);
        c.text_right("F1", 8.5, PAGE_W - MARGIN_R, 23.0, &format!("{period_label} · {doc_ref}"), 203, 213, 225);
        y = 58.0;
    } else {
        y += 14.0;
    }

    let total_savings_vault: i64 = savings_logs
        .iter()
        .map(|l| if l.is_deposit { l.amount_cents } else { -l.amount_cents })
        .sum::<i64>()
        .max(0);

    c.fill_rect(MARGIN_L, y, CONTENT_W, 52.0, 20, 29, 43);
    c.fill_rect(MARGIN_L, y, 4.0, 52.0, 225, 29, 72);
    c.text_left(
        "F2",
        8.5,
        MARGIN_L + 14.0,
        y + 18.0,
        tr(lang, "JUMLA YA KUFUNGA KIPINDI (CLOSING POSITION)", "CLOSING PERIOD FINANCIAL POSITION"),
        203,
        213,
        225,
    );
    let close_sub = format!(
        "{}: {}   |   {}: {}   |   {}: {} ({})",
        tr(lang, "Mapato", "In"),
        format_money_cents(in_c, currency, false),
        tr(lang, "Matumizi", "Out"),
        format_money_cents(out_c, currency, false),
        tr(lang, "Akiba Vault", "Savings Vault"),
        format_money_cents(total_savings_vault, currency, false),
        savings_goals.len(),
    );
    c.text_left("F1", 8.0, MARGIN_L + 14.0, y + 36.0, &truncate_str(&close_sub, 72), 148, 163, 184);
    c.text_right(
        "F2",
        13.0,
        PAGE_W - MARGIN_R - 14.0,
        y + 30.0,
        &format_money_cents(wallet_c, currency, false),
        if wallet_c >= 0 { 52 } else { 251 },
        if wallet_c >= 0 { 211 } else { 113 },
        if wallet_c >= 0 { 153 } else { 133 },
    );

    pages.push(c.buf);

    // Stamp page footers onto every page cleanly
    let total_pages = pages.len();
    for (idx, body) in pages.iter_mut().enumerate() {
        let mut fc = PdfCanvas::new();
        fc.h_line(MARGIN_L, PAGE_W - MARGIN_R, PAGE_H - 36.0, 0.5, 203, 213, 225);
        fc.text_left(
            "F1",
            7.5,
            MARGIN_L,
            PAGE_H - 22.0,
            &format!("VaultLedger Windows x64 v{} · {doc_ref}", env!("CARGO_PKG_VERSION")),
            100,
            116,
            139,
        );
        fc.text_right(
            "F2",
            7.5,
            PAGE_W - MARGIN_R,
            PAGE_H - 22.0,
            &format!("{} {} / {}", tr(lang, "Ukurasa", "Page"), idx + 1, total_pages),
            71,
            85,
            105,
        );
        body.push_str(&fc.buf);
    }

    assemble_pdf_document(&pages)
}

/// Builds a crisp A4 Commercial Invoice PDF (`%PDF-1.4`) matching Android VaultLedger Invoice PDF.
pub fn build_invoice_pdf(
    inv: &InvoiceRecord,
    profile: &BusinessProfile,
    currency: &str,
    lang: AppLanguage,
) -> Vec<u8> {
    let biz_name = if profile.business_name.trim().is_empty() {
        "VaultLedger Business".to_string()
    } else {
        profile.business_name.trim().to_string()
    };
    let contact = [
        profile.phone.trim(),
        profile.email.trim(),
        profile.address.trim(),
    ]
    .iter()
    .filter(|s| !s.is_empty())
    .copied()
    .collect::<Vec<_>>()
    .join(" | ");

    let today_str = Local::now().format("%Y-%m-%d").to_string();
    let status_lbl = if inv.is_paid() {
        "PAID / IMELIPWA"
    } else if inv.is_overdue(&today_str) {
        "OVERDUE / IMECHELEWA"
    } else if inv.is_partial() {
        "PARTIAL / NUSU"
    } else {
        "UNPAID / INADAIWA"
    };
    let (sr, sg, sb) = if inv.is_paid() {
        (16u8, 185u8, 129u8)
    } else if inv.is_overdue(&today_str) {
        (225u8, 29u8, 72u8)
    } else {
        (245u8, 158u8, 11u8)
    };

    let mut c = PdfCanvas::new();
    // Dark Slate + Hero Cherry Masthead Banner
    c.fill_rect(0.0, 0.0, PAGE_W, 108.0, 18, 20, 26);
    c.fill_rect(0.0, 104.0, PAGE_W, 4.0, 158, 25, 56);
    c.text_left("F2", 18.0, MARGIN_L, 38.0, &truncate_str(&biz_name, 42), 255, 255, 255);
    let contact_line = if contact.is_empty() {
        "Official Commercial Invoice".to_string()
    } else {
        truncate_str(&contact, 68)
    };
    c.text_left(
        "F1",
        9.0,
        MARGIN_L,
        56.0,
        &contact_line,
        196,
        204,
        218,
    );
    let sub_meta = if !profile.tagline.trim().is_empty() {
        profile.tagline.trim().to_string()
    } else if !profile.owner_name.trim().is_empty() {
        profile.owner_name.trim().to_string()
    } else {
        String::new()
    };
    if !sub_meta.is_empty() {
        c.text_left(
            "F1",
            8.5,
            MARGIN_L,
            72.0,
            &truncate_str(&sub_meta, 56),
            148,
            163,
            184,
        );
    }

    // Right side INVOICE badge & status
    c.text_right("F2", 20.0, PAGE_W - MARGIN_R, 38.0, "INVOICE", 255, 255, 255);
    c.text_right(
        "F3",
        11.0,
        PAGE_W - MARGIN_R,
        56.0,
        &format!("#{}", truncate_str(&inv.number, 24)),
        251,
        113,
        133,
    );
    c.fill_rect(PAGE_W - MARGIN_R - 132.0, 66.0, 132.0, 20.0, sr, sg, sb);
    c.text_right("F2", 8.5, PAGE_W - MARGIN_R - 8.0, 79.0, status_lbl, 255, 255, 255);

    // Bill To + Dates Info Row
    let mut y = 128.0;
    c.fill_rect(MARGIN_L, y, CONTENT_W, 56.0, 248, 250, 252);
    c.stroke_rect(MARGIN_L, y, CONTENT_W, 56.0, 0.7, 226, 232, 240);
    c.text_left("F2", 8.0, MARGIN_L + 12.0, y + 16.0, tr(lang, "MLETEWA ANKARA (BILL TO)", "BILL TO"), 100, 116, 139);
    c.text_left(
        "F2",
        13.0,
        MARGIN_L + 12.0,
        y + 34.0,
        &truncate_str(&inv.customer, 42),
        15,
        23,
        42,
    );
    c.text_right(
        "F1",
        9.0,
        PAGE_W - MARGIN_R - 12.0,
        y + 20.0,
        &format!("{}: {}", tr(lang, "Imetolewa", "Issued"), inv.issue_date),
        71,
        85,
        105,
    );
    let due_txt = if inv.due_date.trim().is_empty() {
        "-".to_string()
    } else {
        inv.due_date.clone()
    };
    c.text_right(
        "F2",
        9.0,
        PAGE_W - MARGIN_R - 12.0,
        y + 38.0,
        &format!("{}: {}", tr(lang, "Mwisho", "Due"), due_txt),
        158,
        25,
        56,
    );
    y += 74.0;

    // Table Header
    c.fill_rect(MARGIN_L, y, CONTENT_W, 22.0, 31, 33, 39);
    c.text_left("F2", 8.5, MARGIN_L + 10.0, y + 14.5, tr(lang, "MAELEZO / ITEM", "DESCRIPTION"), 255, 255, 255);
    c.text_right("F2", 8.5, MARGIN_L + 310.0, y + 14.5, tr(lang, "IDADI", "QTY"), 255, 255, 255);
    c.text_right("F2", 8.5, MARGIN_L + 415.0, y + 14.5, tr(lang, "BEI", "UNIT PRICE"), 255, 255, 255);
    c.text_right("F2", 8.5, PAGE_W - MARGIN_R - 10.0, y + 14.5, tr(lang, "JUMLA", "AMOUNT"), 255, 255, 255);
    y += 24.0;

    let mut pages: Vec<String> = Vec::new();
    let row_h = 20.0;

    // Build rows from itemized lines or legacy subtotal/labour summary
    let mut rows: Vec<(String, String, i64, i64, bool)> = Vec::new();
    if !inv.items.is_empty() {
        for it in &inv.items {
            let qty_s = if (it.quantity - it.quantity.round()).abs() < 0.001 {
                format!("{:.0}", it.quantity)
            } else {
                format!("{:.2}", it.quantity)
            };
            rows.push((
                it.description.clone(),
                qty_s,
                it.unit_price_cents,
                it.line_total_cents(),
                it.is_labour,
            ));
        }
    } else {
        if inv.subtotal_cents > 0 {
            rows.push((
                tr(lang, "Bidhaa / Huduma", "Goods / Services").to_string(),
                "1".to_string(),
                inv.subtotal_cents,
                inv.subtotal_cents,
                false,
            ));
        }
        if inv.labour_cents > 0 {
            rows.push((
                tr(lang, "Gharama ya Ufundi", "Labour / Installation").to_string(),
                "1".to_string(),
                inv.labour_cents,
                inv.labour_cents,
                true,
            ));
        }
    }

    for (idx, (desc, qty_s, unit_c, line_c, is_lab)) in rows.iter().enumerate() {
        if y + row_h > PAGE_H - 180.0 {
            pages.push(std::mem::replace(&mut c.buf, PdfCanvas::new().buf));
            y = 48.0;
            c.fill_rect(MARGIN_L, y, CONTENT_W, 22.0, 31, 33, 39);
            c.text_left("F2", 8.5, MARGIN_L + 10.0, y + 14.5, tr(lang, "MAELEZO / ITEM", "DESCRIPTION"), 255, 255, 255);
            c.text_right("F2", 8.5, MARGIN_L + 310.0, y + 14.5, tr(lang, "IDADI", "QTY"), 255, 255, 255);
            c.text_right("F2", 8.5, MARGIN_L + 415.0, y + 14.5, tr(lang, "BEI", "UNIT PRICE"), 255, 255, 255);
            c.text_right("F2", 8.5, PAGE_W - MARGIN_R - 10.0, y + 14.5, tr(lang, "JUMLA", "AMOUNT"), 255, 255, 255);
            y += 24.0;
        }
        if idx % 2 == 0 {
            c.fill_rect(MARGIN_L, y, CONTENT_W, row_h, 249, 250, 251);
        }
        let label = if *is_lab {
            format!("{} [Labour]", desc)
        } else {
            desc.clone()
        };
        c.text_left("F1", 9.0, MARGIN_L + 10.0, y + 13.5, &truncate_str(&label, 42), 15, 23, 42);
        c.text_right("F3", 9.0, MARGIN_L + 310.0, y + 13.5, qty_s, 71, 85, 105);
        c.text_right("F3", 8.5, MARGIN_L + 415.0, y + 13.5, &format_money_cents(*unit_c, currency, false), 71, 85, 105);
        c.text_right("F2", 9.0, PAGE_W - MARGIN_R - 10.0, y + 13.5, &format_money_cents(*line_c, currency, false), 15, 23, 42);
        c.h_line(MARGIN_L, PAGE_W - MARGIN_R, y + row_h, 0.4, 226, 232, 240);
        y += row_h;
    }

    if y > PAGE_H - 220.0 {
        pages.push(std::mem::replace(&mut c.buf, PdfCanvas::new().buf));
        c.fill_rect(0.0, 0.0, PAGE_W, 38.0, 18, 20, 26);
        c.fill_rect(0.0, 36.0, PAGE_W, 2.0, 158, 25, 56);
        c.text_left("F2", 10.0, MARGIN_L, 23.0, &truncate_str(&biz_name, 42), 255, 255, 255);
        c.text_right("F1", 8.5, PAGE_W - MARGIN_R, 23.0, &format!("Invoice #{}", truncate_str(&inv.number, 24)), 203, 213, 225);
        y = 58.0;
    } else {
        y += 14.0;
    }
    let sum_w = 246.0;
    let sum_x = PAGE_W - MARGIN_R - sum_w;
    let vat_cents = ((inv.subtotal_cents + inv.labour_cents - inv.discount_cents).max(0) as f64
        * (inv.vat_rate_pct / 100.0))
        .round() as i64;

    let mut draw_sum_line = |lbl: &str, val: &str, bold: bool| {
        let f = if bold { "F2" } else { "F1" };
        c.text_left(f, 9.0, sum_x + 10.0, y + 13.0, lbl, 71, 85, 105);
        c.text_right(f, 9.0, PAGE_W - MARGIN_R - 10.0, y + 13.0, val, 15, 23, 42);
        y += 18.0;
    };

    draw_sum_line(
        tr(lang, "Bidhaa / Subtotal", "Items Subtotal"),
        &format_money_cents(inv.subtotal_cents, currency, false),
        false,
    );
    if inv.labour_cents > 0 {
        draw_sum_line(
            tr(lang, "Ufundi / Labour", "Labour Charge"),
            &format_money_cents(inv.labour_cents, currency, false),
            false,
        );
    }
    if inv.discount_cents > 0 {
        draw_sum_line(
            tr(lang, "Punguzo / Discount", "Discount"),
            &format!("-{}", format_money_cents(inv.discount_cents, currency, false)),
            false,
        );
    }
    if inv.vat_rate_pct > 0.0 || vat_cents > 0 {
        draw_sum_line(
            &format!("VAT ({:.1}%)", inv.vat_rate_pct),
            &format_money_cents(vat_cents, currency, false),
            false,
        );
    }

    y += 4.0;
    c.fill_rect(sum_x, y, sum_w, 26.0, 31, 33, 39);
    c.text_left("F2", 10.5, sum_x + 10.0, y + 17.0, tr(lang, "JUMLA KUU", "TOTAL DUE"), 255, 255, 255);
    c.text_right("F2", 11.0, PAGE_W - MARGIN_R - 10.0, y + 17.0, &format_money_cents(inv.total_cents, currency, false), 255, 255, 255);
    y += 30.0;

    c.text_left("F1", 9.0, sum_x + 10.0, y + 12.0, tr(lang, "Imelipwa", "Amount Paid"), 16, 185, 129);
    c.text_right("F2", 9.0, PAGE_W - MARGIN_R - 10.0, y + 12.0, &format_money_cents(inv.paid_cents, currency, false), 16, 185, 129);
    y += 20.0;

    c.fill_rect(sum_x, y, sum_w, 24.0, 254, 242, 242);
    c.stroke_rect(sum_x, y, sum_w, 24.0, 0.8, 158, 25, 56);
    c.text_left("F2", 9.5, sum_x + 10.0, y + 16.0, tr(lang, "BAKI INAYODAIWA", "BALANCE DUE"), 158, 25, 56);
    c.text_right("F2", 10.0, PAGE_W - MARGIN_R - 10.0, y + 16.0, &format_money_cents(inv.balance_cents(), currency, false), 158, 25, 56);
    y += 34.0;

    if !inv.notes.trim().is_empty() {
        c.fill_rect(MARGIN_L, y, CONTENT_W, 42.0, 248, 250, 252);
        c.stroke_rect(MARGIN_L, y, CONTENT_W, 42.0, 0.6, 226, 232, 240);
        c.text_left("F2", 8.0, MARGIN_L + 10.0, y + 14.0, tr(lang, "MAELEZO / MASHARTI", "NOTES & PAYMENT TERMS"), 100, 116, 139);
        c.text_left("F1", 8.5, MARGIN_L + 10.0, y + 29.0, &truncate_str(&inv.notes, 86), 51, 65, 85);
    }

    pages.push(c.buf);
    let total_pages = pages.len();
    for (idx, body) in pages.iter_mut().enumerate() {
        let mut fc = PdfCanvas::new();
        fc.h_line(MARGIN_L, PAGE_W - MARGIN_R, PAGE_H - 36.0, 0.5, 203, 213, 225);
        fc.text_left(
            "F1",
            7.5,
            MARGIN_L,
            PAGE_H - 22.0,
            &format!("{} · Invoice #{} · {}", truncate_str(&biz_name, 26), truncate_str(&inv.number, 18), today_str),
            100,
            116,
            139,
        );
        fc.text_right(
            "F2",
            7.5,
            PAGE_W - MARGIN_R,
            PAGE_H - 22.0,
            &format!("{} {} / {}", tr(lang, "Ukurasa", "Page"), idx + 1, total_pages),
            71,
            85,
            105,
        );
        body.push_str(&fc.buf);
    }

    assemble_pdf_document(&pages)
}

fn assemble_pdf_document(page_streams: &[String]) -> Vec<u8> {
    // Object layout:
    // 1: Catalog (/Pages 2 0 R)
    // 2: Pages (/Kids [...] /Count N)
    // 3: Font F1 Helvetica
    // 4: Font F2 Helvetica-Bold
    // 5: Font F3 Courier
    // Then for each page i (0..N):
    //   page_obj_id = 6 + i*2
    //   content_obj_id = 7 + i*2
    let mut out: Vec<u8> = Vec::with_capacity(16384);
    out.extend_from_slice(b"%PDF-1.4\n%\xE2\xE3\xCF\xD3\n");

    let mut offsets: Vec<usize> = Vec::new();
    let n = page_streams.len().max(1);

    let push_obj = |out: &mut Vec<u8>, offsets: &mut Vec<usize>, id: usize, body: &[u8]| {
        offsets.push(out.len());
        let header = format!("{id} 0 obj\n");
        out.extend_from_slice(header.as_bytes());
        out.extend_from_slice(body);
        out.extend_from_slice(b"\nendobj\n");
    };

    push_obj(&mut out, &mut offsets, 1, b"<< /Type /Catalog /Pages 2 0 R >>");

    let mut kids = String::new();
    for i in 0..n {
        let pid = 6 + i * 2;
        let _ = write!(kids, "{pid} 0 R ");
    }
    let pages_dict = format!("<< /Type /Pages /Kids [ {kids}] /Count {n} >>");
    push_obj(&mut out, &mut offsets, 2, pages_dict.as_bytes());

    push_obj(&mut out, &mut offsets, 3, b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");
    push_obj(&mut out, &mut offsets, 4, b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>");
    push_obj(&mut out, &mut offsets, 5, b"<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>");

    for (i, stream_str) in page_streams.iter().enumerate() {
        let pid = 6 + i * 2;
        let cid = 7 + i * 2;
        let page_obj = format!(
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 {PAGE_W:.0} {PAGE_H:.0}] /Resources << /Font << /F1 3 0 R /F2 4 0 R /F3 5 0 R >> >> /Contents {cid} 0 R >>"
        );
        push_obj(&mut out, &mut offsets, pid, page_obj.as_bytes());

        let raw_stream = stream_str.as_bytes();
        let stream_hdr = format!("<< /Length {} >>\nstream\n", raw_stream.len());
        let mut content_obj = Vec::with_capacity(stream_hdr.len() + raw_stream.len() + 16);
        content_obj.extend_from_slice(stream_hdr.as_bytes());
        content_obj.extend_from_slice(raw_stream);
        content_obj.extend_from_slice(b"\nendstream");
        push_obj(&mut out, &mut offsets, cid, &content_obj);
    }

    let xref_offset = out.len();
    let total_objs = offsets.len() + 1;
    let mut xref_buf = format!("xref\n0 {total_objs}\n0000000000 65535 f \n");
    for off in offsets {
        let _ = writeln!(xref_buf, "{off:010} 00000 n ");
    }
    let _ = write!(
        xref_buf,
        "trailer\n<< /Size {total_objs} /Root 1 0 R >>\nstartxref\n{xref_offset}\n%%EOF\n"
    );
    out.extend_from_slice(xref_buf.as_bytes());
    out
}
