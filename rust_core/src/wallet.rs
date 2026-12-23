//! Strict single-month Wallet, Ledger & Savings snapshot engine.
//! Guarantees:
//! 1. Every month is 100% independent — zero cross-month carryover.
//! 2. Wallet totals are derived 1:1 from Ledger transactions:
//!    - all_cash_in = operating_income + savings_withdrawals_in + balance_sync_in
//!    - all_cash_out = real_expense_out + savings_deposits_out + balance_sync_out
//!    - total_cash_with_depends = all_cash_in - all_cash_out + unpaired_transfer_delta
//!    - wallet_balance = total_cash_with_depends - depends_balance == sum(liquid_channel_balances)

use std::collections::BTreeMap;

use crate::math::Money;
use crate::period::{is_date_in_period, PeriodFilter, SimpleDate};

pub const DEPENDS_CHANNEL: &str = "Depends";

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum FlowKind {
    Normal,
    Transfer,
    BalanceSync,
    SavingsDeposit,
    SavingsWithdraw,
    DependsSpend,
    NetworkFee,
}

impl FlowKind {
    pub fn as_str(self) -> &'static str {
        match self {
            FlowKind::Normal => "normal",
            FlowKind::Transfer => "transfer",
            FlowKind::BalanceSync => "balance_sync",
            FlowKind::SavingsDeposit => "savings_deposit",
            FlowKind::SavingsWithdraw => "savings_withdraw",
            FlowKind::DependsSpend => "depends_spend",
            FlowKind::NetworkFee => "network_fee",
        }
    }

    pub fn from_code(raw: &str) -> Self {
        match raw.trim().to_ascii_lowercase().as_str() {
            "transfer" | "wallet_transfer" => FlowKind::Transfer,
            "balance_sync" | "sync" => FlowKind::BalanceSync,
            "savings_deposit" => FlowKind::SavingsDeposit,
            "savings_withdraw" => FlowKind::SavingsWithdraw,
            "depends_spend" | "depends" => FlowKind::DependsSpend,
            "network_fee" | "fee" => FlowKind::NetworkFee,
            _ => FlowKind::Normal,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct LedgerTxn {
    pub is_income: bool,
    pub amount: Money,
    pub channel: String,
    pub date_iso: String,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct RichLedgerTxn {
    pub is_income: bool,
    pub amount: Money,
    pub channel: String,
    pub date_iso: String,
    pub flow_kind: FlowKind,
    pub is_household: bool,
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

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct FullWalletSnapshot {
    pub operating_income: Money,
    pub savings_withdrawals_in: Money,
    pub balance_sync_in: Money,
    pub all_cash_in: Money,

    pub real_expense_out: Money,
    pub household_out: Money,
    pub network_fees_out: Money,
    pub depends_spent_out: Money,
    pub savings_deposits_out: Money,
    pub balance_sync_out: Money,
    pub all_cash_out: Money,

    pub transfer_volume: Money,
    pub unpaired_transfer_delta: Money,
    pub depends_in: Money,
    pub depends_out: Money,
    pub depends_balance: Money,

    pub total_cash_with_depends: Money,
    pub wallet_balance: Money,
    pub today_in: Money,
    pub today_out: Money,
    pub savings_net: Money,

    pub channel_balances: BTreeMap<String, Money>,
    pub channel_in: BTreeMap<String, Money>,
    pub channel_out: BTreeMap<String, Money>,
    pub channel_fees: BTreeMap<String, Money>,
    pub channel_counts: BTreeMap<String, usize>,
    pub transaction_count: usize,
}

pub fn is_depends_channel(channel: &str) -> bool {
    channel.trim().eq_ignore_ascii_case(DEPENDS_CHANNEL)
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

/// Computes the exact 1:1 Android-parity Ledger & Wallet snapshot strictly scoped to `period`.
pub fn compute_full_wallet_snapshot(
    transactions: &[RichLedgerTxn],
    savings_logs: &[SavingsEntry],
    period: PeriodFilter,
    selected_past_month: Option<&str>,
    today: SimpleDate,
) -> FullWalletSnapshot {
    let mut operating_income = Money::ZERO;
    let mut savings_withdrawals_in = Money::ZERO;
    let mut balance_sync_in = Money::ZERO;

    let mut real_expense_out = Money::ZERO;
    let mut household_out = Money::ZERO;
    let mut network_fees_out = Money::ZERO;
    let mut depends_spent_out = Money::ZERO;
    let mut savings_deposits_out = Money::ZERO;
    let mut balance_sync_out = Money::ZERO;

    let mut transfer_in = Money::ZERO;
    let mut transfer_out = Money::ZERO;

    let mut depends_in = Money::ZERO;
    let mut depends_out = Money::ZERO;

    let mut today_in = Money::ZERO;
    let mut today_out = Money::ZERO;

    let mut channel_balances: BTreeMap<String, Money> = BTreeMap::new();
    let mut channel_in: BTreeMap<String, Money> = BTreeMap::new();
    let mut channel_out: BTreeMap<String, Money> = BTreeMap::new();
    let mut channel_fees: BTreeMap<String, Money> = BTreeMap::new();
    let mut channel_counts: BTreeMap<String, usize> = BTreeMap::new();
    let mut count = 0usize;

    for txn in transactions {
        if !is_date_in_period(&txn.date_iso, period, selected_past_month, today) {
            continue;
        }
        let amt = txn.amount.non_negative();
        if amt.cents() <= 0 {
            continue;
        }
        count += 1;
        let is_today = period != PeriodFilter::LastMonth
            && SimpleDate::parse_iso(&txn.date_iso) == Some(today);

        if is_depends_channel(&txn.channel) {
            if txn.is_income {
                depends_in = depends_in.checked_add(amt);
            } else {
                depends_out = depends_out.checked_add(amt);
            }
        } else {
            let bal = channel_balances.entry(txn.channel.clone()).or_insert(Money::ZERO);
            let c_in = channel_in.entry(txn.channel.clone()).or_insert(Money::ZERO);
            let c_out = channel_out.entry(txn.channel.clone()).or_insert(Money::ZERO);
            let c_cnt = channel_counts.entry(txn.channel.clone()).or_insert(0);
            *c_cnt += 1;
            if txn.is_income {
                *bal = bal.checked_add(amt);
                *c_in = c_in.checked_add(amt);
            } else {
                *bal = bal.checked_sub(amt);
                *c_out = c_out.checked_add(amt);
                if txn.flow_kind == FlowKind::NetworkFee {
                    let c_fee = channel_fees.entry(txn.channel.clone()).or_insert(Money::ZERO);
                    *c_fee = c_fee.checked_add(amt);
                }
            }
        }

        match txn.flow_kind {
            FlowKind::Transfer => {
                if txn.is_income {
                    transfer_in = transfer_in.checked_add(amt);
                } else {
                    transfer_out = transfer_out.checked_add(amt);
                }
            }
            FlowKind::BalanceSync => {
                if txn.is_income {
                    balance_sync_in = balance_sync_in.checked_add(amt);
                    if is_today {
                        today_in = today_in.checked_add(amt);
                    }
                } else {
                    balance_sync_out = balance_sync_out.checked_add(amt);
                    if is_today {
                        today_out = today_out.checked_add(amt);
                    }
                }
            }
            FlowKind::SavingsDeposit => {
                savings_deposits_out = savings_deposits_out.checked_add(amt);
                if is_today {
                    today_out = today_out.checked_add(amt);
                }
            }
            FlowKind::SavingsWithdraw => {
                savings_withdrawals_in = savings_withdrawals_in.checked_add(amt);
                if is_today {
                    today_in = today_in.checked_add(amt);
                }
            }
            FlowKind::NetworkFee => {
                real_expense_out = real_expense_out.checked_add(amt);
                network_fees_out = network_fees_out.checked_add(amt);
                if is_today {
                    today_out = today_out.checked_add(amt);
                }
            }
            FlowKind::DependsSpend => {
                real_expense_out = real_expense_out.checked_add(amt);
                depends_spent_out = depends_spent_out.checked_add(amt);
                if is_today {
                    today_out = today_out.checked_add(amt);
                }
            }
            FlowKind::Normal => {
                if txn.is_income {
                    operating_income = operating_income.checked_add(amt);
                    if is_today {
                        today_in = today_in.checked_add(amt);
                    }
                } else {
                    real_expense_out = real_expense_out.checked_add(amt);
                    if txn.is_household {
                        household_out = household_out.checked_add(amt);
                    } else if is_depends_channel(&txn.channel) {
                        depends_spent_out = depends_spent_out.checked_add(amt);
                    }
                    if is_today {
                        today_out = today_out.checked_add(amt);
                    }
                }
            }
        }
    }

    let all_cash_in = operating_income
        .checked_add(savings_withdrawals_in)
        .checked_add(balance_sync_in);
    let all_cash_out = real_expense_out
        .checked_add(savings_deposits_out)
        .checked_add(balance_sync_out);
    let unpaired_transfer_delta = transfer_in.checked_sub(transfer_out);
    let total_cash_with_depends = all_cash_in
        .checked_sub(all_cash_out)
        .checked_add(unpaired_transfer_delta);
    let depends_balance = depends_in.checked_sub(depends_out);
    let wallet_balance = total_cash_with_depends.checked_sub(depends_balance);

    let mut savings_dep = Money::ZERO;
    let mut savings_wdr = Money::ZERO;
    for log in savings_logs {
        if !is_date_in_period(&log.date_iso, period, selected_past_month, today) {
            continue;
        }
        let amt = log.amount.non_negative();
        if log.is_deposit {
            savings_dep = savings_dep.checked_add(amt);
        } else {
            savings_wdr = savings_wdr.checked_add(amt);
        }
    }

    FullWalletSnapshot {
        operating_income,
        savings_withdrawals_in,
        balance_sync_in,
        all_cash_in,
        real_expense_out,
        household_out,
        network_fees_out,
        depends_spent_out,
        savings_deposits_out,
        balance_sync_out,
        all_cash_out,
        transfer_volume: transfer_out,
        unpaired_transfer_delta,
        depends_in,
        depends_out,
        depends_balance,
        total_cash_with_depends,
        wallet_balance,
        today_in,
        today_out,
        savings_net: savings_dep.checked_sub(savings_wdr),
        channel_balances,
        channel_in,
        channel_out,
        channel_fees,
        channel_counts,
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
        assert_eq!(nov.today_in, Money::ZERO);
        assert_eq!(nov.today_out, Money::ZERO);
    }

    #[test]
    fn full_snapshot_matches_ledger_and_wallet_1_to_1_with_depends_savings_and_sync() {
        let today = SimpleDate { year: 2026, month: 12, day: 19 };
        let txns = vec![
            RichLedgerTxn {
                is_income: true,
                amount: Money::from_cents(500_000_00),
                channel: "M-Pesa".into(),
                date_iso: "2026-12-10".into(),
                flow_kind: FlowKind::Normal,
                is_household: false,
            },
            RichLedgerTxn {
                is_income: false,
                amount: Money::from_cents(100_000_00),
                channel: "M-Pesa".into(),
                date_iso: "2026-12-11".into(),
                flow_kind: FlowKind::Transfer,
                is_household: false,
            },
            RichLedgerTxn {
                is_income: true,
                amount: Money::from_cents(100_000_00),
                channel: DEPENDS_CHANNEL.into(),
                date_iso: "2026-12-11".into(),
                flow_kind: FlowKind::Transfer,
                is_household: false,
            },
            RichLedgerTxn {
                is_income: false,
                amount: Money::from_cents(30_000_00),
                channel: DEPENDS_CHANNEL.into(),
                date_iso: "2026-12-12".into(),
                flow_kind: FlowKind::DependsSpend,
                is_household: false,
            },
            RichLedgerTxn {
                is_income: false,
                amount: Money::from_cents(80_000_00),
                channel: "M-Pesa".into(),
                date_iso: "2026-12-13".into(),
                flow_kind: FlowKind::SavingsDeposit,
                is_household: false,
            },
            RichLedgerTxn {
                is_income: true,
                amount: Money::from_cents(20_000_00),
                channel: "M-Pesa".into(),
                date_iso: "2026-12-14".into(),
                flow_kind: FlowKind::BalanceSync,
                is_household: false,
            },
        ];
        let snap = compute_full_wallet_snapshot(&txns, &[], PeriodFilter::Month, None, today);
        // all_cash_in = 500k + 20k = 520k
        // all_cash_out = 30k + 80k = 110k
        // total_cash_with_depends = 410k
        // depends_balance = 70k
        // wallet_balance = 340k == M-Pesa (500k - 100k - 80k + 20k)
        assert_eq!(snap.all_cash_in.cents(), 520_000_00);
        assert_eq!(snap.all_cash_out.cents(), 110_000_00);
        assert_eq!(snap.total_cash_with_depends.cents(), 410_000_00);
        assert_eq!(snap.depends_balance.cents(), 70_000_00);
        assert_eq!(snap.wallet_balance.cents(), 340_000_00);
        let sum_ch: i128 = snap.channel_balances.values().map(|m| m.cents()).sum();
        assert_eq!(sum_ch, snap.wallet_balance.cents());
    }
}
