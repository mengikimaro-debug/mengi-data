//! Strict single-month Wallet & Savings snapshot engine.
//! Guarantees every month is 100% independent — zero cross-month carryover.

use std::collections::BTreeMap;

use crate::math::Money;
use crate::period::{is_date_in_period, PeriodFilter, SimpleDate};

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct LedgerTxn {
    pub is_income: bool,
    pub amount: Money,
    pub channel: String,
    pub date_iso: String,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct SavingsEntry {
    pub is_deposit: bool,
    pub amount: Money,
    pub date_iso: String,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct WalletMonthSnapshot {
    pub total_in: Money,
    pub total_out: Money,
    pub net_balance: Money,
    pub today_in: Money,
    pub today_out: Money,
    pub savings_deposits: Money,
    pub savings_withdrawals: Money,
    pub savings_net: Money,
    pub channel_balances: BTreeMap<String, Money>,
    pub transaction_count: usize,
}

pub fn compute_month_wallet_snapshot(
    transactions: &[LedgerTxn],
    savings_logs: &[SavingsEntry],
    period: PeriodFilter,
    selected_past_month: Option<&str>,
    today: SimpleDate,
) -> WalletMonthSnapshot {
    let mut total_in = Money::ZERO;
    let mut total_out = Money::ZERO;
    let mut today_in = Money::ZERO;
    let mut today_out = Money::ZERO;
    let mut channel_balances: BTreeMap<String, Money> = BTreeMap::new();
    let mut count = 0usize;

    for txn in transactions {
        if !is_date_in_period(&txn.date_iso, period, selected_past_month, today) {
            continue;
        }
        let amt = txn.amount.non_negative();
        let entry = channel_balances.entry(txn.channel.clone()).or_insert(Money::ZERO);
        let is_today = period != PeriodFilter::LastMonth
            && SimpleDate::parse_iso(&txn.date_iso) == Some(today);

        if txn.is_income {
            total_in = total_in.checked_add(amt);
            *entry = entry.checked_add(amt);
            if is_today {
                today_in = today_in.checked_add(amt);
            }
        } else {
            total_out = total_out.checked_add(amt);
            *entry = entry.checked_sub(amt);
            if is_today {
                today_out = today_out.checked_add(amt);
            }
        }
        count += 1;
    }

    let mut savings_deposits = Money::ZERO;
    let mut savings_withdrawals = Money::ZERO;
    for log in savings_logs {
        if !is_date_in_period(&log.date_iso, period, selected_past_month, today) {
            continue;
        }
        let amt = log.amount.non_negative();
        if log.is_deposit {
            savings_deposits = savings_deposits.checked_add(amt);
        } else {
            savings_withdrawals = savings_withdrawals.checked_add(amt);
        }
    }

    WalletMonthSnapshot {
        total_in,
        total_out,
        net_balance: total_in.checked_sub(total_out),
        today_in,
        today_out,
        savings_deposits,
        savings_withdrawals,
        savings_net: savings_deposits.checked_sub(savings_withdrawals),
        channel_balances,
        transaction_count: count,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn isolates_current_and_previous_month_completely() {
        let today = SimpleDate { year: 2026, month: 12, day: 19 };
        let txns = vec![
            LedgerTxn {
                is_income: true,
                amount: Money::from_cents(400_000_00),
                channel: "M-Pesa".into(),
                date_iso: "2026-11-10".into(),
            },
            LedgerTxn {
                is_income: false,
                amount: Money::from_cents(100_000_00),
                channel: "M-Pesa".into(),
                date_iso: "2026-11-18".into(),
            },
            LedgerTxn {
                is_income: true,
                amount: Money::from_cents(150_000_00),
                channel: "M-Pesa".into(),
                date_iso: "2026-12-19".into(),
            },
            LedgerTxn {
                is_income: false,
                amount: Money::from_cents(25_000_00),
                channel: "M-Pesa".into(),
                date_iso: "2026-12-19".into(),
            },
        ];
        let logs = vec![
            SavingsEntry {
                is_deposit: true,
                amount: Money::from_cents(120_000_00),
                date_iso: "2026-11-20".into(),
            },
            SavingsEntry {
                is_deposit: true,
                amount: Money::from_cents(50_000_00),
                date_iso: "2026-12-10".into(),
            },
        ];

        let dec = compute_month_wallet_snapshot(&txns, &logs, PeriodFilter::Month, None, today);
        let nov = compute_month_wallet_snapshot(
            &txns,
            &logs,
            PeriodFilter::LastMonth,
            Some("2026-11"),
            today,
        );

        assert_eq!(dec.net_balance.cents(), 125_000_00);
        assert_eq!(dec.savings_net.cents(), 50_000_00);
        assert_eq!(dec.today_in.cents(), 150_000_00);

        assert_eq!(nov.net_balance.cents(), 300_000_00);
        assert_eq!(nov.savings_net.cents(), 120_000_00);
        // Past-month view must NEVER include today's stats
        assert_eq!(nov.today_in, Money::ZERO);
        assert_eq!(nov.today_out, Money::ZERO);
    }
}
