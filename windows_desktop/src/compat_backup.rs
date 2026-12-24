use std::collections::HashMap;

use chrono::Local;
use serde_json::{json, Value};
use vaultledger_core::{compute_invoice_breakdown, Money};

use crate::models::{
    BackupBundle, BillRecord, BusinessProfile, CategoryRecord, InvoiceItemRecord, InvoiceRecord,
    PendingRecord, SavingsGoal, SavingsLogRecord, TxnRecord,
};

pub fn hash_pin(pin: &str) -> String {
    let input = format!("VaultLedgerPinSaltV1::{}", pin.trim());
    let digest = sha256_bytes(input.as_bytes());
    let mut out = String::with_capacity(64);
    for b in digest {
        out.push_str(&format!("{b:02x}"));
    }
    out
}

pub fn normalize_android_channel(raw: &str) -> String {
    let low = raw.trim().to_ascii_lowercase();
    match low.as_str() {
        "cash" | "taslimu" => "Taslimu".to_string(),
        "bank" | "benki" => "Benki".to_string(),
        "m-pesa" | "mpesa" => "M-Pesa".to_string(),
        "tigo pesa" | "tigopesa" | "mixx by yas" | "mixx" | "tigo" => "Tigo Pesa".to_string(),
        "airtel money" | "airtel" => "Airtel Money".to_string(),
        "halopesa" | "halo pesa" => "HaloPesa".to_string(),
        "depends" | "depend" | "depends (binafsi)" | "depends (personal)" => {
            "Depends".to_string()
        }
        _ => {
            let trimmed = raw.trim();
            if trimmed.is_empty() {
                "M-Pesa".to_string()
            } else {
                trimmed.to_string()
            }
        }
    }
}

pub fn is_android_v4_value(v: &Value) -> bool {
    let obj = unwrap_backup_root(v);
    if obj.get("business_profile").is_some()
        || obj.get("pending_transactions").is_some()
        || obj.get("savings_goals").is_some()
        || obj.get("savings_logs").is_some()
    {
        return false;
    }
    obj.get("version").and_then(|x| x.as_u64()).is_some()
        || obj.get("settings").and_then(|x| x.as_object()).is_some()
        || obj.get("exportedAt").is_some()
        || obj.get("pendingTransactions").and_then(|x| x.as_array()).is_some()
        || obj.get("savings").and_then(|x| x.as_array()).is_some()
        || obj.get("savingsLogs").and_then(|x| x.as_array()).is_some()
        || obj
            .get("transactions")
            .and_then(|x| x.as_array())
            .and_then(|arr| arr.first())
            .map(|first| first.get("method").is_some() || first.get("date").is_some())
            .unwrap_or(false)
}

pub fn unwrap_backup_root(v: &Value) -> &Value {
    if let Some(inner) = v.get("data").filter(|d| d.is_object()) {
        if inner.get("transactions").is_some()
            || inner.get("invoices").is_some()
            || inner.get("bills").is_some()
            || inner.get("settings").is_some()
        {
            return inner;
        }
    }
    v
}

fn to_cents(v: Option<&Value>) -> i64 {
    let Some(val) = v else {
        return 0;
    };
    let num_opt = if let Some(n) = val.as_f64() {
        Some(n)
    } else if let Some(i) = val.as_i64() {
        Some(i as f64)
    } else if let Some(u) = val.as_u64() {
        Some(u as f64)
    } else if let Some(s) = val.as_str() {
        let cleaned: String = s
            .trim()
            .chars()
            .filter(|c| c.is_ascii_digit() || *c == '.' || *c == '-')
            .collect();
        if cleaned.is_empty() {
            None
        } else {
            cleaned.parse::<f64>().ok()
        }
    } else {
        None
    };

    if let Some(num) = num_opt {
        if num.is_finite() && num >= 0.0 {
            return Money::from_major_f64(num).cents().clamp(0, i64::MAX as i128) as i64;
        }
    }
    0
}

fn f_field(v: Option<&Value>, default: f64) -> f64 {
    let Some(val) = v else {
        return default;
    };
    if let Some(n) = val.as_f64() {
        return if n.is_finite() { n } else { default };
    }
    if let Some(s) = val.as_str() {
        if let Ok(n) = s.trim().replace(',', "").parse::<f64>() {
            if n.is_finite() {
                return n;
            }
        }
    }
    default
}

fn b_field(obj: &Value, key: &str, default: bool) -> bool {
    match obj.get(key) {
        Some(Value::Bool(b)) => *b,
        Some(Value::Number(n)) => n.as_i64().unwrap_or(0) != 0,
        Some(Value::String(s)) => matches!(s.trim().to_ascii_lowercase().as_str(), "true" | "1" | "yes"),
        _ => default,
    }
}

fn s_field(obj: &Value, key: &str) -> String {
    match obj.get(key) {
        Some(Value::String(s)) => s.trim().to_string(),
        Some(Value::Number(n)) => n.to_string(),
        _ => String::new(),
    }
}

fn s_field_any(obj: &Value, keys: &[&str]) -> String {
    for &k in keys {
        let val = s_field(obj, k);
        if !val.is_empty() && !val.eq_ignore_ascii_case("null") {
            return val;
        }
    }
    String::new()
}

pub fn parse_android_v4_to_bundle(raw_root: &Value) -> Result<BackupBundle, String> {
    let root = unwrap_backup_root(raw_root);
    let has_any_table = root.get("transactions").is_some()
        || root.get("invoices").is_some()
        || root.get("bills").is_some()
        || root.get("savings").is_some()
        || root.get("pendingTransactions").is_some()
        || root.get("categories").is_some();
    if !has_any_table {
        return Err(
            "Faili hili si backup halali ya VaultLedger/Mengidata (halina jedwali lolote)."
                .to_string(),
        );
    }

    let empty_arr: Vec<Value> = Vec::new();
    let txns_arr = root
        .get("transactions")
        .and_then(|v| v.as_array())
        .unwrap_or(&empty_arr);

    let settings = root.get("settings");
    let currency = settings
        .and_then(|s| s.get("currency"))
        .and_then(|v| v.as_str())
        .map(str::trim)
        .filter(|s| !s.is_empty())
        .unwrap_or("TZS")
        .to_string();

    let business_profile = if let Some(s) = settings {
        BusinessProfile {
            business_name: s_field(s, "businessName"),
            owner_name: s_field(s, "ownerName"),
            tagline: s_field(s, "tagline"),
            phone: s_field(s, "phone"),
            email: s_field(s, "email"),
            address: s_field(s, "address"),
            invoice_prefix: {
                let p = s_field(s, "invoicePrefix");
                if p.is_empty() {
                    "MD".to_string()
                } else {
                    p
                }
            },
        }
    } else {
        BusinessProfile::default()
    };

    // 1. Transactions
    let mut txn_id_map: HashMap<String, i64> = HashMap::new();
    let mut transactions: Vec<TxnRecord> = Vec::with_capacity(txns_arr.len());
    let mut pending_linked_strings: Vec<Option<String>> = Vec::with_capacity(txns_arr.len());
    let mut derived_network_fees: Vec<crate::models::NetworkFeeRecord> = Vec::new();

    for (idx, o) in txns_arr.iter().enumerate() {
        let new_id = (idx as i64) + 1;
        let orig_id = s_field(o, "id");
        if !orig_id.is_empty() {
            txn_id_map.insert(orig_id, new_id);
        }
        let t_type = s_field(o, "type");
        let is_income = t_type.eq_ignore_ascii_case("income") || b_field(o, "isIncome", false);
        let category = {
            let c = s_field(o, "category");
            if c.is_empty() {
                if is_income {
                    "Mapato mengine".to_string()
                } else {
                    "Matumizi mengine".to_string()
                }
            } else {
                c
            }
        };
        let channel = normalize_android_channel(&s_field_any(o, &["method", "channel"]));
        let source = s_field(o, "source").to_ascii_lowercase();
        let reference = s_field(o, "reference");
        let desc = s_field(o, "description");
        let notes = s_field_any(o, &["notes", "note"]);
        let note = match (desc.is_empty(), notes.is_empty()) {
            (false, false) => {
                if desc == notes {
                    desc
                } else {
                    format!("{desc} · {notes}")
                }
            }
            (false, true) => desc,
            (true, false) => notes,
            (true, true) => String::new(),
        };
        let party = {
            let p = s_field(o, "party");
            if p.is_empty() {
                channel.clone()
            } else {
                p
            }
        };
        let date_iso = {
            let d = s_field_any(o, &["date", "date_iso", "createdAt"]);
            if d.len() >= 10 {
                d[..10].to_string()
            } else if d.is_empty() {
                Local::now().format("%Y-%m-%d").to_string()
            } else {
                d
            }
        };

        let is_household = source == "household"
            || b_field(o, "isHousehold", false)
            || category.to_ascii_lowercase().contains("nyumbani")
            || category.to_ascii_lowercase().contains("household");

        let flow_kind = if source == "wallet_transfer" {
            "transfer"
        } else if reference.to_ascii_uppercase().starts_with("BAL-SYNC")
            || (source == "wallet"
                && (category.eq_ignore_ascii_case("Marekebisho ya Salio")
                    || category.eq_ignore_ascii_case("Balance Sync")))
        {
            "balance_sync"
        } else if source == "network_fee" {
            "network_fee"
        } else if source == "depends" || (channel.eq_ignore_ascii_case("Depends") && !is_income) {
            "depends_spend"
        } else if source == "savings_deposit" {
            "savings_deposit"
        } else if source == "savings_withdraw" {
            "savings_withdraw"
        } else {
            "normal"
        }
        .to_string();

        let amount_cents = to_cents(o.get("amount"));
        if flow_kind == "network_fee" && amount_cents > 0 {
            derived_network_fees.push(crate::models::NetworkFeeRecord {
                id: (derived_network_fees.len() as i64) + 1,
                channel: channel.clone(),
                fee_cents: amount_cents,
                note: note.clone(),
                date_iso: date_iso.clone(),
                linked_txn_id: Some(new_id),
            });
        }

        let linked_str = {
            let s = s_field_any(o, &["linkedId", "linked_id"]);
            if s.is_empty() {
                None
            } else {
                Some(s)
            }
        };
        pending_linked_strings.push(linked_str);

        transactions.push(TxnRecord {
            id: new_id,
            is_income,
            amount_cents,
            category,
            party,
            channel,
            note,
            date_iso,
            is_household,
            flow_kind,
            reference,
            linked_id: None,
            source: if source.is_empty() {
                "manual".to_string()
            } else {
                source
            },
        });
    }
    for (idx, linked_str_opt) in pending_linked_strings.into_iter().enumerate() {
        if let Some(ls) = linked_str_opt {
            transactions[idx].linked_id = txn_id_map.get(&ls).copied();
        }
    }

    // 2. Categories
    let mut categories: Vec<CategoryRecord> = Vec::new();
    if let Some(arr) = root.get("categories").and_then(|v| v.as_array()) {
        for (idx, o) in arr.iter().enumerate() {
            let name = s_field(o, "name");
            if name.is_empty() {
                continue;
            }
            let is_income = s_field(o, "type").eq_ignore_ascii_case("income");
            let color_hex = {
                let c = s_field(o, "colorHex");
                if c.is_empty() {
                    if is_income {
                        "#3FB984".to_string()
                    } else {
                        "#EF5370".to_string()
                    }
                } else {
                    c
                }
            };
            categories.push(CategoryRecord {
                id: (idx as i64) + 1,
                name,
                is_income,
                color_hex,
            });
        }
    }

    // 3. Invoices
    let mut invoices: Vec<InvoiceRecord> = Vec::new();
    if let Some(arr) = root.get("invoices").and_then(|v| v.as_array()) {
        for (idx, o) in arr.iter().enumerate() {
            let mut subtotal_cents: i64 = 0;
            let mut labour_cents: i64 = 0;
            let mut parsed_items: Vec<InvoiceItemRecord> = Vec::new();
            let inv_id = (idx as i64) + 1;
            if let Some(items) = o.get("items").and_then(|v| v.as_array()) {
                for (it_idx, it) in items.iter().enumerate() {
                    let qty = f_field(it.get("qty"), 1.0).max(0.0);
                    let unit_cents = to_cents(it.get("price"));
                    let is_lab = s_field(it, "itemType").eq_ignore_ascii_case("labour");
                    let desc = s_field_any(it, &["description", "title", "name"]);
                    let line_cents = Money::from_major_f64(qty * ((unit_cents as f64) / 100.0))
                        .cents()
                        .clamp(0, i64::MAX as i128) as i64;
                    if is_lab {
                        labour_cents = labour_cents.saturating_add(line_cents);
                    } else {
                        subtotal_cents = subtotal_cents.saturating_add(line_cents);
                    }
                    parsed_items.push(InvoiceItemRecord {
                        id: (it_idx as i64) + 1,
                        invoice_id: inv_id,
                        description: if desc.is_empty() {
                            if is_lab { "Ufundi / Labour".to_string() } else { "Bidhaa / Huduma".to_string() }
                        } else {
                            desc
                        },
                        quantity: qty,
                        unit_price_cents: unit_cents,
                        is_labour: is_lab,
                    });
                }
            }
            if subtotal_cents == 0 && labour_cents == 0 {
                subtotal_cents = to_cents(o.get("subtotal").or_else(|| o.get("total")));
                labour_cents = to_cents(o.get("labour"));
            }
            let disc_cents = to_cents(o.get("discount"));
            let vat_pct = f_field(o.get("vatRate"), 0.0).clamp(0.0, 100.0);
            let paid_cents = to_cents(o.get("amountPaid").or_else(|| o.get("paid")));
            let bd = compute_invoice_breakdown(
                &[(1.0, Money::from_cents((subtotal_cents + labour_cents) as i128))],
                Money::from_cents(disc_cents as i128),
                vat_pct,
                Money::from_cents(paid_cents as i128),
            );
            let issue_date = {
                let d = s_field_any(o, &["issueDate", "date", "createdAt"]);
                if d.len() >= 10 {
                    d[..10].to_string()
                } else {
                    Local::now().format("%Y-%m-%d").to_string()
                }
            };
            invoices.push(InvoiceRecord {
                id: inv_id,
                number: {
                    let n = s_field(o, "number");
                    if n.is_empty() {
                        format!("INV-{:03}", idx + 1)
                    } else {
                        n
                    }
                },
                customer: s_field_any(o, &["customerName", "customer"]),
                subtotal_cents,
                labour_cents,
                discount_cents: bd.effective_discount.cents() as i64,
                vat_rate_pct: vat_pct,
                total_cents: bd.total.cents() as i64,
                paid_cents: bd.effective_paid.cents() as i64,
                issue_date,
                due_date: s_field(o, "dueDate"),
                notes: s_field(o, "notes"),
                items: parsed_items,
            });
        }
    }

    // 4. Bills
    let mut bills: Vec<BillRecord> = Vec::new();
    if let Some(arr) = root.get("bills").and_then(|v| v.as_array()) {
        for (idx, o) in arr.iter().enumerate() {
            let payee = {
                let p = s_field_any(o, &["payee", "name"]);
                if p.is_empty() {
                    "Bill".to_string()
                } else {
                    p
                }
            };
            let cat = s_field(o, "category");
            let scope = s_field(o, "billScope").to_ascii_lowercase();
            let is_household = scope == "household"
                || cat.to_ascii_lowercase().contains("nyumbani")
                || cat.to_ascii_lowercase().contains("household");
            let linked_txn_id = {
                let s = s_field(o, "linkedTxnId");
                if s.is_empty() {
                    None
                } else {
                    txn_id_map.get(&s).copied()
                }
            };

            bills.push(BillRecord {
                id: (idx as i64) + 1,
                payee,
                category: if cat.is_empty() {
                    "Bili".to_string()
                } else {
                    cat
                },
                amount_cents: to_cents(o.get("amount")),
                due_date: {
                    let d = s_field(o, "dueDate");
                    if d.is_empty() {
                        Local::now().format("%Y-%m-%d").to_string()
                    } else {
                        d
                    }
                },
                paid: b_field(o, "paid", false),
                paid_date: s_field(o, "paidDate"),
                is_household,
                channel: normalize_android_channel(&s_field_any(o, &["method", "channel"])),
                linked_txn_id,
            });
        }
    }

    // 5. Savings Goals & Logs
    let mut goal_id_map: HashMap<String, i64> = HashMap::new();
    let mut savings_goals: Vec<SavingsGoal> = Vec::new();
    if let Some(arr) = root.get("savings").and_then(|v| v.as_array()) {
        for (idx, o) in arr.iter().enumerate() {
            let new_gid = (idx as i64) + 1;
            let orig_gid = s_field(o, "id");
            if !orig_gid.is_empty() {
                goal_id_map.insert(orig_gid, new_gid);
            }
            savings_goals.push(SavingsGoal {
                id: new_gid,
                title: {
                    let t = s_field(o, "title");
                    if t.is_empty() {
                        format!("Lengo {}", idx + 1)
                    } else {
                        t
                    }
                },
                target_cents: to_cents(o.get("targetAmount")),
                created_at: {
                    let c = s_field(o, "createdAt");
                    if c.is_empty() {
                        Local::now().format("%Y-%m-%d").to_string()
                    } else {
                        c
                    }
                },
            });
        }
    }

    let mut savings_logs: Vec<SavingsLogRecord> = Vec::new();
    if let Some(arr) = root.get("savingsLogs").and_then(|v| v.as_array()) {
        for (idx, o) in arr.iter().enumerate() {
            let s_id = s_field(o, "savingsId");
            let mapped_gid = goal_id_map.get(&s_id).copied().or_else(|| {
                if savings_goals.len() == 1 {
                    Some(savings_goals[0].id)
                } else {
                    None
                }
            });
            if let Some(gid) = mapped_gid {
                let is_deposit = !s_field(o, "type").eq_ignore_ascii_case("withdraw");
                savings_logs.push(SavingsLogRecord {
                    id: (idx as i64) + 1,
                    goal_id: gid,
                    is_deposit,
                    amount_cents: to_cents(o.get("amount")),
                    note: s_field(o, "note"),
                    date_iso: {
                        let d = s_field(o, "date");
                        if d.is_empty() {
                            Local::now().format("%Y-%m-%d").to_string()
                        } else {
                            d
                        }
                    },
                    channel: normalize_android_channel(&s_field_any(o, &["method", "channel"])),
                    is_external: b_field(o, "isExternal", false),
                    linked_txn_id: None,
                });
            }
        }
    }

    // 6. Pending Transactions
    let mut pending_transactions: Vec<PendingRecord> = Vec::new();
    if let Some(arr) = root.get("pendingTransactions").and_then(|v| v.as_array()) {
        for (idx, o) in arr.iter().enumerate() {
            let is_income = s_field(o, "type").eq_ignore_ascii_case("income");
            let party = {
                let p = s_field_any(o, &["party", "description"]);
                if p.is_empty() {
                    "Mteja".to_string()
                } else {
                    p
                }
            };
            let note = s_field_any(o, &["details", "description"]);
            let linked_txn_id = {
                let s = s_field(o, "linkedTxnId");
                if s.is_empty() {
                    None
                } else {
                    txn_id_map.get(&s).copied()
                }
            };

            pending_transactions.push(PendingRecord {
                id: (idx as i64) + 1,
                is_income,
                amount_cents: to_cents(o.get("amount")),
                paid_cents: to_cents(o.get("paidAmount")),
                category: {
                    let c = s_field(o, "category");
                    if c.is_empty() {
                        "Nyingine".to_string()
                    } else {
                        c
                    }
                },
                party,
                phone: s_field(o, "phoneNumber"),
                location: s_field(o, "location"),
                expected_date: {
                    let d = s_field(o, "expectedDate");
                    if d.is_empty() {
                        Local::now().format("%Y-%m-%d").to_string()
                    } else {
                        d
                    }
                },
                note,
                channel: normalize_android_channel(&s_field_any(o, &["method", "channel"])),
                linked_txn_id,
            });
        }
    }

    Ok(BackupBundle {
        version: env!("CARGO_PKG_VERSION").to_string(),
        exported_at: s_field(root, "exportedAt"),
        currency,
        business_profile,
        transactions,
        pending_transactions,
        categories,
        bills,
        invoices,
        savings_goals,
        savings_logs,
        network_fees: derived_network_fees,
    })
}

pub fn build_android_v4_json(bundle: &BackupBundle) -> Result<String, String> {
    let today = Local::now().format("%Y-%m-%d").to_string();
    let millis = Local::now().timestamp_millis();

    let txns: Vec<Value> = bundle
        .transactions
        .iter()
        .map(|t| {
            let source = match t.flow_kind.as_str() {
                "transfer" => "wallet_transfer",
                "balance_sync" => "wallet",
                "network_fee" => "network_fee",
                "depends_spend" => "depends",
                "savings_deposit" => "savings_deposit",
                "savings_withdraw" => "savings_withdraw",
                _ if t.is_household => "household",
                _ => {
                    if t.source.trim().is_empty() {
                        "manual"
                    } else {
                        t.source.as_str()
                    }
                }
            };
            let reference = if t.flow_kind == "balance_sync" && t.reference.trim().is_empty() {
                "BAL-SYNC".to_string()
            } else {
                t.reference.clone()
            };
            json!({
                "id": format!("txn_{}", t.id),
                "type": if t.is_income { "income" } else { "expense" },
                "date": t.date_iso,
                "description": if t.note.trim().is_empty() { t.party.clone() } else { t.note.clone() },
                "party": t.party,
                "category": t.category,
                "amount": (t.amount_cents as f64) / 100.0,
                "method": t.channel,
                "reference": reference,
                "notes": t.note,
                "source": source,
                "linkedId": t.linked_id.map(|id| format!("txn_{id}")),
                "createdAt": t.date_iso
            })
        })
        .collect();

    let invoices: Vec<Value> = bundle
        .invoices
        .iter()
        .map(|inv| {
            let mut items: Vec<Value> = Vec::new();
            if !inv.items.is_empty() {
                for it in &inv.items {
                    items.push(json!({
                        "description": it.description,
                        "qty": it.quantity,
                        "price": (it.unit_price_cents as f64) / 100.0,
                        "itemType": if it.is_labour { "labour" } else { "item" }
                    }));
                }
            } else {
                if inv.subtotal_cents > 0 || inv.labour_cents == 0 {
                    items.push(json!({
                        "description": format!("Huduma / Bidhaa ({})", inv.number),
                        "qty": 1.0,
                        "price": (inv.subtotal_cents as f64) / 100.0,
                        "itemType": "item"
                    }));
                }
                if inv.labour_cents > 0 {
                    items.push(json!({
                        "description": "Ufundi / Labour",
                        "qty": 1.0,
                        "price": (inv.labour_cents as f64) / 100.0,
                        "itemType": "labour"
                    }));
                }
            }
            let state = if inv.is_paid() {
                "paid"
            } else if inv.is_partial() {
                "partial"
            } else {
                "unpaid"
            };
            json!({
                "id": format!("inv_{}", inv.id),
                "number": inv.number,
                "customerName": inv.customer,
                "customerPhone": "",
                "customerEmail": "",
                "customerAddress": "",
                "issueDate": inv.issue_date,
                "dueDate": inv.due_date,
                "discount": (inv.discount_cents as f64) / 100.0,
                "vatRate": inv.vat_rate_pct,
                "amountPaid": (inv.paid_cents as f64) / 100.0,
                "state": state,
                "paidDate": if inv.is_paid() { inv.issue_date.clone() } else { String::new() },
                "notes": inv.notes,
                "linkedTxnId": Value::Null,
                "createdAt": inv.issue_date,
                "updatedAt": inv.issue_date,
                "items": items
            })
        })
        .collect();

    let bills: Vec<Value> = bundle
        .bills
        .iter()
        .map(|b| {
            json!({
                "id": format!("bill_{}", b.id),
                "name": b.payee,
                "category": b.category,
                "payee": b.payee,
                "amount": (b.amount_cents as f64) / 100.0,
                "dueDate": b.due_date,
                "paid": b.paid,
                "paidDate": b.paid_date,
                "method": b.channel,
                "recurring": false,
                "notes": "",
                "linkedTxnId": b.linked_txn_id.map(|id| format!("txn_{id}")),
                "createdAt": b.due_date,
                "billScope": if b.is_household { "household" } else { "personal" }
            })
        })
        .collect();

    let savings: Vec<Value> = bundle
        .savings_goals
        .iter()
        .map(|g| {
            let cur: i64 = bundle
                .savings_logs
                .iter()
                .filter(|l| l.goal_id == g.id)
                .map(|l| if l.is_deposit { l.amount_cents } else { -l.amount_cents })
                .sum::<i64>()
                .max(0);
            json!({
                "id": format!("svg_{}", g.id),
                "title": g.title,
                "targetAmount": (g.target_cents as f64) / 100.0,
                "currentAmount": (cur as f64) / 100.0,
                "targetDate": "",
                "notes": "",
                "createdAt": g.created_at,
                "updatedAt": g.created_at
            })
        })
        .collect();

    let savings_logs: Vec<Value> = bundle
        .savings_logs
        .iter()
        .map(|l| {
            json!({
                "id": format!("slog_{}", l.id),
                "savingsId": format!("svg_{}", l.goal_id),
                "type": if l.is_deposit { "deposit" } else { "withdraw" },
                "amount": (l.amount_cents as f64) / 100.0,
                "date": l.date_iso,
                "note": l.note,
                "createdAt": l.date_iso
            })
        })
        .collect();

    let categories: Vec<Value> = bundle
        .categories
        .iter()
        .map(|c| {
            json!({
                "id": format!("cat_{}", c.id),
                "name": c.name,
                "type": if c.is_income { "income" } else { "expense" },
                "iconKey": "tag",
                "colorHex": c.color_hex,
                "monthlyBudget": 0.0,
                "isDefault": false,
                "createdAt": today
            })
        })
        .collect();

    let pending: Vec<Value> = bundle
        .pending_transactions
        .iter()
        .map(|p| {
            json!({
                "id": format!("ptx_{}", p.id),
                "type": if p.is_income { "income" } else { "expense" },
                "description": if p.party.trim().is_empty() { p.note.clone() } else { p.party.clone() },
                "details": p.note,
                "party": p.party,
                "phoneNumber": p.phone,
                "location": p.location,
                "category": p.category,
                "amount": (p.amount_cents as f64) / 100.0,
                "paidAmount": (p.paid_cents as f64) / 100.0,
                "method": p.channel,
                "expectedDate": p.expected_date,
                "linkedTxnId": p.linked_txn_id.map(|id| format!("txn_{id}")),
                "createdAt": p.expected_date
            })
        })
        .collect();

    let root = json!({
        "version": 4,
        "exportedAt": today,
        "exportedAtMillis": millis,
        "settings": {
            "businessName": bundle.business_profile.business_name,
            "ownerName": bundle.business_profile.owner_name,
            "tagline": bundle.business_profile.tagline,
            "address": bundle.business_profile.address,
            "phone": bundle.business_profile.phone,
            "email": bundle.business_profile.email,
            "tin": "",
            "website": "",
            "invoicePrefix": bundle.business_profile.invoice_prefix,
            "vatRate": 18.0,
            "paymentDetails": "",
            "invoiceNote": "",
            "currency": bundle.currency,
            "demo": false
        },
        "transactions": txns,
        "invoices": invoices,
        "bills": bills,
        "savings": savings,
        "savingsLogs": savings_logs,
        "categories": categories,
        "pendingTransactions": pending,
        "deletedRecords": []
    });

    serde_json::to_string_pretty(&root).map_err(|e| e.to_string())
}

// Self-contained FIPS 180-4 SHA-256 so desktop PIN storage requires zero new crates.
fn sha256_bytes(data: &[u8]) -> [u8; 32] {
    const K: [u32; 64] = [
        0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4,
        0xab1c5ed5, 0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe,
        0x9bdc06a7, 0xc19bf174, 0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f,
        0x4a7484aa, 0x5cb0a9dc, 0x76f988da, 0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7,
        0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967, 0x27b70a85, 0x2e1b2138, 0x4d2c6dfc,
        0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85, 0xa2bfe8a1, 0xa81a664b,
        0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070, 0x19a4c116,
        0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7,
        0xc67178f2,
    ];

    let mut h: [u32; 8] = [
        0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a, 0x510e527f, 0x9b05688c, 0x1f83d9ab,
        0x5be0cd19,
    ];

    let bit_len = (data.len() as u64).wrapping_mul(8);
    let mut padded = Vec::with_capacity(data.len() + 72);
    padded.extend_from_slice(data);
    padded.push(0x80);
    while (padded.len() % 64) != 56 {
        padded.push(0);
    }
    padded.extend_from_slice(&bit_len.to_be_bytes());

    for chunk in padded.chunks_exact(64) {
        let mut w = [0u32; 64];
        for i in 0..16 {
            w[i] = u32::from_be_bytes([
                chunk[i * 4],
                chunk[i * 4 + 1],
                chunk[i * 4 + 2],
                chunk[i * 4 + 3],
            ]);
        }
        for i in 16..64 {
            let s0 = w[i - 15].rotate_right(7) ^ w[i - 15].rotate_right(18) ^ (w[i - 15] >> 3);
            let s1 = w[i - 2].rotate_right(17) ^ w[i - 2].rotate_right(19) ^ (w[i - 2] >> 10);
            w[i] = w[i - 16]
                .wrapping_add(s0)
                .wrapping_add(w[i - 7])
                .wrapping_add(s1);
        }

        let [mut a, mut b, mut c, mut d, mut e, mut f, mut g, mut hh] = h;
        for i in 0..64 {
            let s1 = e.rotate_right(6) ^ e.rotate_right(11) ^ e.rotate_right(25);
            let ch = (e & f) ^ ((!e) & g);
            let temp1 = hh
                .wrapping_add(s1)
                .wrapping_add(ch)
                .wrapping_add(K[i])
                .wrapping_add(w[i]);
            let s0 = a.rotate_right(2) ^ a.rotate_right(13) ^ a.rotate_right(22);
            let maj = (a & b) ^ (a & c) ^ (b & c);
            let temp2 = s0.wrapping_add(maj);

            hh = g;
            g = f;
            f = e;
            e = d.wrapping_add(temp1);
            d = c;
            c = b;
            b = a;
            a = temp1.wrapping_add(temp2);
        }

        h[0] = h[0].wrapping_add(a);
        h[1] = h[1].wrapping_add(b);
        h[2] = h[2].wrapping_add(c);
        h[3] = h[3].wrapping_add(d);
        h[4] = h[4].wrapping_add(e);
        h[5] = h[5].wrapping_add(f);
        h[6] = h[6].wrapping_add(g);
        h[7] = h[7].wrapping_add(hh);
    }

    let mut out = [0u8; 32];
    for (idx, word) in h.iter().enumerate() {
        out[idx * 4..idx * 4 + 4].copy_from_slice(&word.to_be_bytes());
    }
    out
}
