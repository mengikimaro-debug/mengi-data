use vaultledger_core::{is_date_in_period, FlowKind, PeriodFilter, SimpleDate};

use crate::models::{
    format_compact_cents, BillRecord, BusinessHealthSnapshot, HealthGrade, InsightItem,
    InsightSeverity, InvoiceRecord, SavingsLogRecord, TxnRecord,
};

/// Single-month independent Business Health engine matching Android `BusinessHealthEngine.kt`.
pub fn evaluate_business_health(
    transactions: &[TxnRecord],
    bills: &[BillRecord],
    invoices: &[InvoiceRecord],
    savings_logs: &[SavingsLogRecord],
    period: PeriodFilter,
    selected_past_month: Option<&str>,
    today: SimpleDate,
    today_iso: &str,
    currency: &str,
) -> BusinessHealthSnapshot {
    let p_txns: Vec<&TxnRecord> = transactions
        .iter()
        .filter(|t| is_date_in_period(&t.date_iso, period, selected_past_month, today))
        .collect();
    let p_bills: Vec<&BillRecord> = bills
        .iter()
        .filter(|b| {
            let d = if b.paid && !b.paid_date.is_empty() {
                b.paid_date.as_str()
            } else {
                b.due_date.as_str()
            };
            is_date_in_period(d, period, selected_past_month, today)
        })
        .collect();
    let p_invoices: Vec<&InvoiceRecord> = invoices
        .iter()
        .filter(|i| is_date_in_period(&i.issue_date, period, selected_past_month, today))
        .collect();

    if p_txns.is_empty() && p_bills.is_empty() && p_invoices.is_empty() {
        return BusinessHealthSnapshot {
            score: 0,
            grade: HealthGrade::Critical,
            is_empty: true,
            profit_margin_pct: 0.0,
            collection_rate_pct: 0.0,
            cash_runway_months: 0.0,
            overdue_bills_count: 0,
            overdue_invoices_count: 0,
            insights: vec![InsightItem {
                title_sw: "Hakuna miamala".into(),
                title_en: "No entries yet".into(),
                detail_sw: "Ongeza muamala kuanza hesabu.".into(),
                detail_en: "Add an entry to calculate health.".into(),
                severity: InsightSeverity::Info,
            }],
        };
    }

    let income_cents: i64 = p_txns
        .iter()
        .filter(|t| t.is_income && t.parsed_flow_kind() == FlowKind::Normal)
        .map(|t| t.amount_cents.max(0))
        .sum();
    let expense_cents: i64 = p_txns
        .iter()
        .filter(|t| {
            !t.is_income
                && matches!(
                    t.parsed_flow_kind(),
                    FlowKind::Normal | FlowKind::DependsSpend | FlowKind::NetworkFee
                )
        })
        .map(|t| t.amount_cents.max(0))
        .sum();
    let net_cents = income_cents - expense_cents;

    let profit_margin_pct = if income_cents > 0 {
        ((net_cents as f64) / (income_cents as f64)) * 100.0
    } else if expense_cents > 0 {
        -100.0
    } else {
        0.0
    };

    let inv_total: i64 = p_invoices.iter().map(|i| i.total_cents.max(0)).sum();
    let inv_paid: i64 = p_invoices.iter().map(|i| i.paid_cents.max(0)).sum();
    let collection_rate_pct = if inv_total > 0 {
        (((inv_paid as f64) / (inv_total as f64)) * 100.0).clamp(0.0, 100.0)
    } else {
        100.0
    };

    let savings_net_cents: i64 = savings_logs
        .iter()
        .filter(|s| is_date_in_period(&s.date_iso, period, selected_past_month, today))
        .map(|s| if s.is_deposit { s.amount_cents } else { -s.amount_cents })
        .sum::<i64>()
        .max(0);

    let buffer_cents = net_cents.max(0).saturating_add(savings_net_cents);
    let cash_runway_months = if expense_cents > 0 {
        ((buffer_cents as f64) / (expense_cents as f64)).clamp(0.0, 36.0)
    } else {
        0.0
    };

    let overdue_bills: Vec<&&BillRecord> = p_bills
        .iter()
        .filter(|b| !b.paid && !b.due_date.is_empty() && b.due_date.as_str() < today_iso)
        .collect();
    let overdue_invoices: Vec<&&InvoiceRecord> = p_invoices
        .iter()
        .filter(|i| i.is_overdue(today_iso))
        .collect();

    let margin_pts = if income_cents == 0 && expense_cents == 0 {
        24.0
    } else if profit_margin_pct >= 30.0 {
        35.0
    } else if profit_margin_pct >= 15.0 {
        28.0 + ((profit_margin_pct - 15.0) / 15.0) * 7.0
    } else if profit_margin_pct >= 0.0 {
        15.0 + (profit_margin_pct / 15.0) * 13.0
    } else {
        (15.0 + profit_margin_pct * 0.25).max(0.0)
    };
    let collection_pts =
        ((collection_rate_pct / 100.0) * 20.0 - (overdue_invoices.len() as f64 * 3.0).min(10.0))
            .max(0.0);
    let bill_pts = (20.0 - overdue_bills.len() as f64 * 6.0).max(0.0);
    let resilience_pts = (cash_runway_months / 3.0).min(1.0) * 15.0;
    let budget_pts = 10.0;

    let score = (margin_pts + collection_pts + bill_pts + resilience_pts + budget_pts)
        .round()
        .clamp(0.0, 100.0) as i32;

    let grade = if score >= 80 {
        HealthGrade::Excellent
    } else if score >= 62 {
        HealthGrade::Good
    } else if score >= 42 {
        HealthGrade::Caution
    } else {
        HealthGrade::Critical
    };

    let mut insights = Vec::new();
    if !overdue_bills.is_empty() {
        let sum: i64 = overdue_bills.iter().map(|b| b.amount_cents).sum();
        insights.push(InsightItem {
            title_sw: format!("Bili {} zimechelewa", overdue_bills.len()),
            title_en: format!("{} overdue bill(s)", overdue_bills.len()),
            detail_sw: format!("Jumla {}.", format_compact_cents(sum, currency)),
            detail_en: format!("Total {}.", format_compact_cents(sum, currency)),
            severity: InsightSeverity::Action,
        });
    }
    let open_inv_cents: i64 = p_invoices.iter().map(|i| i.balance_cents()).sum();
    if open_inv_cents > 0 {
        let count = p_invoices.iter().filter(|i| !i.is_paid()).count();
        insights.push(InsightItem {
            title_sw: format!("Madai ya ankara ({count})"),
            title_en: format!("Unpaid invoices ({count})"),
            detail_sw: format!("Due: {}.", format_compact_cents(open_inv_cents, currency)),
            detail_en: format!("Due: {}.", format_compact_cents(open_inv_cents, currency)),
            severity: if overdue_invoices.is_empty() {
                InsightSeverity::Info
            } else {
                InsightSeverity::Warning
            },
        });
    }
    if net_cents > 0 {
        insights.push(InsightItem {
            title_sw: "Mwezi una faida".into(),
            title_en: "Positive cashflow".into(),
            detail_sw: format!("Baki {}.", format_compact_cents(net_cents, currency)),
            detail_en: format!("Net {}.", format_compact_cents(net_cents, currency)),
            severity: InsightSeverity::Positive,
        });
    } else if expense_cents > income_cents {
        insights.push(InsightItem {
            title_sw: "Matumizi yamezidi mapato".into(),
            title_en: "Spending exceeds income".into(),
            detail_sw: format!("Pengo {}.", format_compact_cents(expense_cents - income_cents, currency)),
            detail_en: format!("Gap {}.", format_compact_cents(expense_cents - income_cents, currency)),
            severity: InsightSeverity::Warning,
        });
    }

    BusinessHealthSnapshot {
        score,
        grade,
        is_empty: false,
        profit_margin_pct,
        collection_rate_pct,
        cash_runway_months,
        overdue_bills_count: overdue_bills.len(),
        overdue_invoices_count: overdue_invoices.len(),
        insights,
    }
}
