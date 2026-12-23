//! Exact fixed-point financial arithmetic using `i128` minor units (cents).
//! Eliminates all IEEE-754 floating-point drift (e.g., 0.1 + 0.2 == 0.30 exactly)
//! and protects against overflow, NaN, and Infinity.

/// Signed monetary value stored in minor units (1 TZS = 100 cents).
#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Default)]
pub struct Money(i128);

pub const MAX_AMOUNT_CENTS: i128 = 100_000_000_000_000_000; // 1 Quadrillion units

impl Money {
    pub const ZERO: Money = Money(0);

    #[inline]
    pub const fn from_cents(cents: i128) -> Self {
        let clamped = if cents > MAX_AMOUNT_CENTS {
            MAX_AMOUNT_CENTS
        } else if cents < -MAX_AMOUNT_CENTS {
            -MAX_AMOUNT_CENTS
        } else {
            cents
        };
        Money(clamped)
    }

    /// Converts a floating-point amount safely using half-away-from-zero rounding.
    pub fn from_major_f64(value: f64) -> Self {
        if !value.is_finite() {
            return Self::ZERO;
        }
        let scaled = (value * 100.0).round();
        if !scaled.is_finite() {
            return Self::ZERO;
        }
        Self::from_cents(scaled as i128)
    }

    /// Non-negative clamped value (matches `FinancialMathEngine.safeMoney`).
    #[inline]
    pub const fn non_negative(self) -> Self {
        if self.0 < 0 {
            Self::ZERO
        } else {
            self
        }
    }

    #[inline]
    pub const fn cents(self) -> i128 {
        self.0
    }

    #[inline]
    pub fn as_f64(self) -> f64 {
        (self.0 as f64) / 100.0
    }

    #[inline]
    pub fn checked_add(self, rhs: Money) -> Money {
        Self::from_cents(self.0.saturating_add(rhs.0))
    }

    #[inline]
    pub fn checked_sub(self, rhs: Money) -> Money {
        Self::from_cents(self.0.saturating_sub(rhs.0))
    }

    /// Multiplies `self` by a percentage in `[0.0, 100.0]` with half-away-from-zero rounding.
    pub fn percent_of(self, pct: f64) -> Money {
        if !pct.is_finite() || pct <= 0.0 || self.0 == 0 {
            return Self::ZERO;
        }
        let clamped = pct.clamp(0.0, 100.0);
        // Scale percentage to basis points * 100 (10_000_000 for 100%) for precision.
        let scaled_pct = (clamped * 10_000.0).round() as i128;
        let numerator = self.0.saturating_mul(scaled_pct);
        let denom = 1_000_000_i128;
        let rounded = if numerator >= 0 {
            (numerator + denom / 2) / denom
        } else {
            (numerator - denom / 2) / denom
        };
        Self::from_cents(rounded)
    }

    /// Sums an iterator of monetary amounts safely without drift.
    pub fn sum_non_negative<I: IntoIterator<Item = Money>>(items: I) -> Money {
        let mut acc: i128 = 0;
        for item in items {
            let v = item.non_negative().0;
            acc = acc.saturating_add(v);
        }
        Self::from_cents(acc)
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct InvoiceMathBreakdown {
    pub subtotal: Money,
    pub effective_discount: Money,
    pub vat_amount: Money,
    pub total: Money,
    pub effective_paid: Money,
    pub balance: Money,
}

pub fn compute_invoice_breakdown(
    line_items: &[(f64, Money)],
    discount: Money,
    vat_rate_pct: f64,
    amount_paid: Money,
) -> InvoiceMathBreakdown {
    let mut subtotal_cents: i128 = 0;
    for &(qty, unit_price) in line_items {
        if qty.is_finite() && qty > 0.0 && unit_price.0 > 0 {
            let line = ((unit_price.0 as f64) * qty).round() as i128;
            subtotal_cents = subtotal_cents.saturating_add(line);
        }
    }
    let subtotal = Money::from_cents(subtotal_cents).non_negative();
    let effective_discount = discount.non_negative().min(subtotal);
    let taxable = subtotal.checked_sub(effective_discount).non_negative();
    let vat_amount = taxable.percent_of(vat_rate_pct).non_negative();
    let total = taxable.checked_add(vat_amount).non_negative();
    let effective_paid = amount_paid.non_negative().min(total);
    let balance = total.checked_sub(effective_paid).non_negative();

    InvoiceMathBreakdown {
        subtotal,
        effective_discount,
        vat_amount,
        total,
        effective_paid,
        balance,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn avoids_ieee754_drift() {
        let a = Money::from_major_f64(0.1);
        let b = Money::from_major_f64(0.2);
        assert_eq!(a.checked_add(b), Money::from_cents(30));
    }

    #[test]
    fn ignores_nan_and_infinity() {
        assert_eq!(Money::from_major_f64(f64::NAN), Money::ZERO);
        assert_eq!(Money::from_major_f64(f64::INFINITY), Money::ZERO);
        assert_eq!(Money::from_major_f64(f64::NEG_INFINITY), Money::ZERO);
    }

    #[test]
    fn invoice_breakdown_matches_banking_rounding() {
        let items = [(2.0, Money::from_cents(100_000_00)), (1.0, Money::from_cents(50_000_00))];
        let bd = compute_invoice_breakdown(
            &items,
            Money::from_cents(10_000_00),
            18.0,
            Money::from_cents(100_000_00),
        );
        assert_eq!(bd.subtotal.cents(), 250_000_00);
        assert_eq!(bd.effective_discount.cents(), 10_000_00);
        assert_eq!(bd.vat_amount.cents(), 43_200_00);
        assert_eq!(bd.total.cents(), 283_200_00);
        assert_eq!(bd.balance.cents(), 183_200_00);
    }
}
