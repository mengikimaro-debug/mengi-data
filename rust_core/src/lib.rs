//! VaultLedger Core (`vaultledger_core`)
//!
//! Standalone, zero-dependency Rust engine mirroring VaultLedger's Kotlin core:
//! - Exact fixed-point integer minor-unit arithmetic (`math`)
//! - Strict 100% single-month date isolation (`period`)
//! - Independent monthly Wallet, Ledger & Savings engine (`wallet`)
//! - Tanzanian Bank & Mobile Money alert parser with duplicate suppression (`alert_parser`)

pub mod alert_parser;
pub mod math;
pub mod period;
pub mod wallet;

pub use alert_parser::{is_duplicate_alert, parse_alert, AccountKind, ParsedAlert};
pub use math::{compute_invoice_breakdown, InvoiceMathBreakdown, Money};
pub use period::{is_date_in_period, resolve_past_month_key, PeriodFilter, SimpleDate};
pub use wallet::{
    compute_full_wallet_snapshot, compute_month_wallet_snapshot, is_depends_channel, FlowKind,
    FullWalletSnapshot, LedgerTxn, RichLedgerTxn, SavingsEntry, WalletMonthSnapshot,
    DEPENDS_CHANNEL,
};

/// Minimal C-FFI helper ready for Android JNI (`System.loadLibrary("vaultledger_core")`).
/// Returns exact net balance in minor units (`in_cents - out_cents`), clamped safely.
#[no_mangle]
pub extern "C" fn vl_compute_month_net_cents(in_cents: i64, out_cents: i64) -> i64 {
    let net = Money::from_cents(in_cents as i128)
        .non_negative()
        .checked_sub(Money::from_cents(out_cents as i128).non_negative());
    net.cents().clamp(i64::MIN as i128, i64::MAX as i128) as i64
}
