//! Deterministic Tanzanian Bank & Mobile Money alert parser with OTP rejection
//! and 60-second duplicate alert suppression.

use crate::math::Money;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AccountKind {
    MobileMoney,
    Bank,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ParsedAlert {
    pub provider_key: &'static str,
    pub display_name: &'static str,
    pub kind: AccountKind,
    pub wallet_channel: &'static str,
    pub balance: Money,
    pub reference: String,
    pub updated_at_millis: u64,
}

const PROVIDERS: &[(&str, &str, AccountKind, &str, &[&str])] = &[
    ("mpesa", "M-Pesa", AccountKind::MobileMoney, "M-Pesa", &["m-pesa", "mpesa", "vodacom"]),
    ("tigopesa", "Mixx by Yas (Tigo Pesa)", AccountKind::MobileMoney, "Tigo Pesa", &["mixx", "tigo pesa", "tigopesa"]),
    ("airtelmoney", "Airtel Money", AccountKind::MobileMoney, "Airtel Money", &["airtel money", "airtelmoney", "airtel"]),
    ("halopesa", "HaloPesa", AccountKind::MobileMoney, "HaloPesa", &["halopesa", "halo pesa", "halotel"]),
    ("crdb", "CRDB Bank", AccountKind::Bank, "Bank", &["crdb", "simbanking", "sim banking"]),
    ("nmb", "NMB Bank", AccountKind::Bank, "Bank", &["nmb", "nmb mkononi"]),
    ("nbc", "NBC Bank", AccountKind::Bank, "Bank", &["nbc bank", "nbc"]),
    ("equity", "Equity Bank", AccountKind::Bank, "Bank", &["equity bank", "equity"]),
];

const BALANCE_MARKERS: &[&str] = &[
    "salio lako jipya",
    "salio jipya",
    "salio lako la sasa",
    "new m-pesa balance",
    "available balance",
    "current balance",
    "balance is",
];

const REJECT_MARKERS: &[&str] = &[
    "otp",
    "one-time password",
    "namba yako ya siri",
    "do not share",
    "usimpe mtu",
];

pub fn parse_alert(
    sender_or_title: &str,
    body: &str,
    updated_at_millis: u64,
) -> Option<ParsedAlert> {
    let combined_lower = format!("{} {}", sender_or_title, body).to_lowercase();
    if REJECT_MARKERS.iter().any(|m| combined_lower.contains(m)) {
        return None;
    }

    let provider = PROVIDERS.iter().find(|(_, _, _, _, tokens)| {
        tokens.iter().any(|t| combined_lower.contains(t))
    })?;

    let body_lower = body.to_lowercase();
    let balance = extract_balance_after_marker(&body_lower)?;

    let reference = body
        .split_whitespace()
        .find(|w| {
            let clean = w.trim_matches(|c: char| !c.is_ascii_alphanumeric());
            clean.len() >= 8
                && clean.len() <= 16
                && clean.chars().all(|c| c.is_ascii_uppercase() || c.is_ascii_digit())
                && clean.chars().any(|c| c.is_ascii_digit())
                && clean.chars().any(|c| c.is_ascii_alphabetic())
        })
        .map(|w| w.trim_matches(|c: char| !c.is_ascii_alphanumeric()).to_string())
        .unwrap_or_default();

    Some(ParsedAlert {
        provider_key: provider.0,
        display_name: provider.1,
        kind: provider.2,
        wallet_channel: provider.3,
        balance,
        reference,
        updated_at_millis,
    })
}

/// Returns `true` when an auto-notification repeats the exact same balance & reference within `window_ms`.
pub fn is_duplicate_alert(existing: &ParsedAlert, incoming: &ParsedAlert, window_ms: u64) -> bool {
    let delta = incoming.updated_at_millis.abs_diff(existing.updated_at_millis);
    existing.provider_key == incoming.provider_key
        && existing.balance == incoming.balance
        && existing.reference.eq_ignore_ascii_case(&incoming.reference)
        && delta <= window_ms
}

fn extract_balance_after_marker(text_lower: &str) -> Option<Money> {
    for marker in BALANCE_MARKERS {
        if let Some(pos) = text_lower.find(marker) {
            let tail = &text_lower[pos + marker.len()..];
            if let Some(val) = parse_first_amount(tail) {
                return Some(val);
            }
        }
    }
    None
}

fn parse_first_amount(slice: &str) -> Option<Money> {
    let start = slice.find(|c: char| c.is_ascii_digit())?;
    let mut num_buf = String::new();
    for ch in slice[start..].chars() {
        if ch.is_ascii_digit() || ch == '.' {
            num_buf.push(ch);
        } else if ch == ',' {
            continue;
        } else {
            break;
        }
    }
    let clean = num_buf.trim_end_matches('.');
    let parsed: f64 = clean.parse().ok()?;
    Some(Money::from_major_f64(parsed))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_mpesa_and_crdb_and_rejects_otp() {
        let mpesa = parse_alert(
            "M-PESA",
            "BL94K82Q1X Imethibitishwa. Umepokea Tsh 150,000.00. Salio lako jipya la M-Pesa ni Tsh 450,200.00.",
            1_000,
        )
        .unwrap();
        assert_eq!(mpesa.provider_key, "mpesa");
        assert_eq!(mpesa.balance.cents(), 450_200_00);
        assert_eq!(mpesa.reference, "BL94K82Q1X");

        let crdb = parse_alert(
            "CRDB Bank",
            "SimBanking credited TZS 250,000.00. Salio jipya: TZS 1,850,000.00.",
            2_000,
        )
        .unwrap();
        assert_eq!(crdb.provider_key, "crdb");
        assert_eq!(crdb.kind, AccountKind::Bank);
        assert_eq!(crdb.balance.cents(), 1_850_000_00);

        let otp = parse_alert("CRDB", "Namba yako ya siri (OTP) ni 482910.", 3_000);
        assert!(otp.is_none());

        let dup = parse_alert(
            "M-PESA",
            "BL94K82Q1X Imethibitishwa. Umepokea Tsh 150,000.00. Salio lako jipya la M-Pesa ni Tsh 450,200.00.",
            20_000,
        )
        .unwrap();
        assert!(is_duplicate_alert(&mpesa, &dup, 60_000));
    }
}
