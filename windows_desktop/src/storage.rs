use std::fs;
use std::path::{Path, PathBuf};

use chrono::Local;
use directories::ProjectDirs;
use rusqlite::{params, Connection, Result as SqlResult};
use vaultledger_core::{
    compute_full_wallet_snapshot, PeriodFilter, RichLedgerTxn, SimpleDate, DEPENDS_CHANNEL,
};

use crate::compat_backup::{
    build_android_v4_json, hash_pin, is_android_v4_value, parse_android_v4_to_bundle,
    unwrap_backup_root,
};
use crate::models::{
    default_categories, AppLanguage, BackupBundle, BillRecord, BusinessProfile, CategoryRecord,
    DeletedRecord, DesktopThemeMode, InvoiceItemRecord, InvoiceRecord, NetworkFeeRecord,
    PendingRecord, RestoreSummary, SavingsGoal, SavingsLogRecord, TxnRecord,
};

pub struct VaultStorage {
    conn: Connection,
    db_path: PathBuf,
}

impl VaultStorage {
    pub fn open_default() -> SqlResult<Self> {
        let db_path = default_db_path();
        if let Some(parent) = db_path.parent() {
            let _ = fs::create_dir_all(parent);
        }
        let conn = Connection::open(&db_path)?;
        let store = Self { conn, db_path };
        store.migrate()?;
        Ok(store)
    }

    pub fn db_path(&self) -> &Path {
        &self.db_path
    }

    fn add_column_if_missing(&self, table: &str, column: &str, sql_def: &str) {
        let sql = format!("ALTER TABLE {table} ADD COLUMN {column} {sql_def}");
        let _ = self.conn.execute(&sql, []);
    }

    fn migrate(&self) -> SqlResult<()> {
        self.conn.execute_batch(
            r#"
            PRAGMA journal_mode = WAL;
            PRAGMA synchronous = NORMAL;
            PRAGMA foreign_keys = ON;

            CREATE TABLE IF NOT EXISTS prefs (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            );

            CREATE TABLE IF NOT EXISTS transactions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                is_income INTEGER NOT NULL,
                amount_cents INTEGER NOT NULL,
                category TEXT NOT NULL,
                party TEXT NOT NULL,
                channel TEXT NOT NULL,
                note TEXT NOT NULL,
                date_iso TEXT NOT NULL,
                is_household INTEGER NOT NULL DEFAULT 0,
                flow_kind TEXT NOT NULL DEFAULT 'normal',
                reference TEXT NOT NULL DEFAULT '',
                linked_id INTEGER,
                source TEXT NOT NULL DEFAULT 'manual'
            );
            CREATE INDEX IF NOT EXISTS idx_txn_date ON transactions(date_iso);
            CREATE INDEX IF NOT EXISTS idx_txn_channel ON transactions(channel);

            CREATE TABLE IF NOT EXISTS pending_transactions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                is_income INTEGER NOT NULL,
                amount_cents INTEGER NOT NULL,
                paid_cents INTEGER NOT NULL DEFAULT 0,
                category TEXT NOT NULL,
                party TEXT NOT NULL,
                phone TEXT NOT NULL DEFAULT '',
                location TEXT NOT NULL DEFAULT '',
                expected_date TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                channel TEXT NOT NULL DEFAULT 'M-Pesa',
                linked_txn_id INTEGER
            );
            CREATE INDEX IF NOT EXISTS idx_pending_date ON pending_transactions(expected_date);

            CREATE TABLE IF NOT EXISTS categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                is_income INTEGER NOT NULL,
                color_hex TEXT NOT NULL DEFAULT '#8E8E94'
            );

            CREATE TABLE IF NOT EXISTS bills (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                payee TEXT NOT NULL,
                category TEXT NOT NULL,
                amount_cents INTEGER NOT NULL,
                due_date TEXT NOT NULL,
                paid INTEGER NOT NULL DEFAULT 0,
                paid_date TEXT NOT NULL DEFAULT '',
                is_household INTEGER NOT NULL DEFAULT 0,
                channel TEXT NOT NULL DEFAULT 'M-Pesa',
                linked_txn_id INTEGER
            );
            CREATE INDEX IF NOT EXISTS idx_bills_due ON bills(due_date);

            CREATE TABLE IF NOT EXISTS invoices (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                number TEXT NOT NULL,
                customer TEXT NOT NULL,
                subtotal_cents INTEGER NOT NULL,
                labour_cents INTEGER NOT NULL DEFAULT 0,
                discount_cents INTEGER NOT NULL DEFAULT 0,
                vat_rate_pct REAL NOT NULL DEFAULT 0.0,
                total_cents INTEGER NOT NULL,
                paid_cents INTEGER NOT NULL DEFAULT 0,
                issue_date TEXT NOT NULL,
                due_date TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT ''
            );
            CREATE INDEX IF NOT EXISTS idx_inv_issue ON invoices(issue_date);

            CREATE TABLE IF NOT EXISTS invoice_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                invoice_id INTEGER NOT NULL,
                description TEXT NOT NULL,
                quantity REAL NOT NULL DEFAULT 1.0,
                unit_price_cents INTEGER NOT NULL DEFAULT 0,
                is_labour INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(invoice_id) REFERENCES invoices(id) ON DELETE CASCADE
            );
            CREATE INDEX IF NOT EXISTS idx_inv_items_inv ON invoice_items(invoice_id);

            CREATE TABLE IF NOT EXISTS savings_goals (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                target_cents INTEGER NOT NULL,
                created_at TEXT NOT NULL
            );

            CREATE TABLE IF NOT EXISTS savings_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                goal_id INTEGER NOT NULL,
                is_deposit INTEGER NOT NULL,
                amount_cents INTEGER NOT NULL,
                note TEXT NOT NULL,
                date_iso TEXT NOT NULL,
                channel TEXT NOT NULL DEFAULT 'M-Pesa',
                is_external INTEGER NOT NULL DEFAULT 0,
                linked_txn_id INTEGER,
                FOREIGN KEY(goal_id) REFERENCES savings_goals(id) ON DELETE CASCADE
            );
            CREATE INDEX IF NOT EXISTS idx_slogs_date ON savings_logs(date_iso);

            CREATE TABLE IF NOT EXISTS network_fees (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                channel TEXT NOT NULL,
                fee_cents INTEGER NOT NULL,
                note TEXT NOT NULL,
                date_iso TEXT NOT NULL,
                linked_txn_id INTEGER
            );
            CREATE INDEX IF NOT EXISTS idx_fees_date ON network_fees(date_iso);

            CREATE TABLE IF NOT EXISTS deleted_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                entity_type TEXT NOT NULL,
                original_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                subtitle TEXT NOT NULL,
                amount_cents INTEGER NOT NULL DEFAULT 0,
                payload_json TEXT NOT NULL,
                deleted_at TEXT NOT NULL
            );
            CREATE INDEX IF NOT EXISTS idx_deleted_at ON deleted_records(deleted_at DESC, id DESC);
            "#,
        )?;

        // Backward-compatible migrations for existing v10.1/v10.2 Windows databases
        self.add_column_if_missing("transactions", "flow_kind", "TEXT NOT NULL DEFAULT 'normal'");
        self.add_column_if_missing("transactions", "reference", "TEXT NOT NULL DEFAULT ''");
        self.add_column_if_missing("transactions", "linked_id", "INTEGER");
        self.add_column_if_missing("transactions", "source", "TEXT NOT NULL DEFAULT 'manual'");
        self.add_column_if_missing("bills", "linked_txn_id", "INTEGER");
        self.add_column_if_missing("invoices", "labour_cents", "INTEGER NOT NULL DEFAULT 0");
        self.add_column_if_missing("invoices", "notes", "TEXT NOT NULL DEFAULT ''");
        self.add_column_if_missing("savings_logs", "channel", "TEXT NOT NULL DEFAULT 'M-Pesa'");
        self.add_column_if_missing("savings_logs", "is_external", "INTEGER NOT NULL DEFAULT 0");
        self.add_column_if_missing("savings_logs", "linked_txn_id", "INTEGER");
        self.add_column_if_missing("network_fees", "linked_txn_id", "INTEGER");

        // Seed default categories once when empty
        let cat_count: i64 = self
            .conn
            .query_row("SELECT COUNT(*) FROM categories", [], |r| r.get(0))
            .unwrap_or(0);
        if cat_count == 0 {
            for (name, is_income, hex) in default_categories() {
                let _ = self.conn.execute(
                    "INSERT INTO categories(name, is_income, color_hex) VALUES (?1, ?2, ?3)",
                    params![name, if is_income { 1 } else { 0 }, hex],
                );
            }
        }
        Ok(())
    }

    pub fn get_pref(&self, key: &str) -> Option<String> {
        self.conn
            .query_row("SELECT value FROM prefs WHERE key = ?1", params![key], |r| {
                r.get(0)
            })
            .ok()
    }

    pub fn set_pref(&self, key: &str, value: &str) -> SqlResult<()> {
        self.conn.execute(
            "INSERT INTO prefs(key, value) VALUES (?1, ?2)
             ON CONFLICT(key) DO UPDATE SET value = excluded.value",
            params![key, value],
        )?;
        Ok(())
    }

    pub fn load_language(&self) -> AppLanguage {
        self.get_pref("language")
            .map(|v| AppLanguage::from_code(&v))
            .unwrap_or(AppLanguage::Sw)
    }

    pub fn load_theme_mode(&self) -> DesktopThemeMode {
        self.get_pref("theme_mode")
            .map(|v| DesktopThemeMode::from_code(&v))
            .unwrap_or(DesktopThemeMode::Dark)
    }

    pub fn load_currency(&self) -> String {
        self.get_pref("currency").unwrap_or_else(|| "TZS".to_string())
    }

    pub fn load_profile(&self) -> BusinessProfile {
        BusinessProfile {
            business_name: self.get_pref("business_name").unwrap_or_default(),
            owner_name: self.get_pref("owner_name").unwrap_or_default(),
            tagline: self.get_pref("tagline").unwrap_or_default(),
            phone: self.get_pref("phone").unwrap_or_default(),
            email: self.get_pref("email").unwrap_or_default(),
            address: self.get_pref("address").unwrap_or_default(),
            invoice_prefix: self
                .get_pref("invoice_prefix")
                .filter(|s| !s.trim().is_empty())
                .unwrap_or_else(|| "MD".to_string()),
        }
    }

    pub fn save_profile(&self, p: &BusinessProfile) -> SqlResult<()> {
        self.set_pref("business_name", p.business_name.trim())?;
        self.set_pref("owner_name", p.owner_name.trim())?;
        self.set_pref("tagline", p.tagline.trim())?;
        self.set_pref("phone", p.phone.trim())?;
        self.set_pref("email", p.email.trim())?;
        self.set_pref("address", p.address.trim())?;
        let prefix = if p.invoice_prefix.trim().is_empty() {
            "MD"
        } else {
            p.invoice_prefix.trim()
        };
        self.set_pref("invoice_prefix", prefix)?;
        Ok(())
    }

    // --- Desktop App PIN Lock (SHA-256 hashed in SQLite prefs) ---

    pub fn has_pin(&self) -> bool {
        self.get_pref("desktop_pin_hash")
            .map(|h| !h.trim().is_empty())
            .unwrap_or(false)
    }

    pub fn set_pin(&self, pin: &str) -> Result<(), String> {
        let trimmed = pin.trim();
        if trimmed.len() < 4 || trimmed.len() > 8 || !trimmed.chars().all(|c| c.is_ascii_digit()) {
            return Err("PIN must be 4 to 8 digits.".to_string());
        }
        let digest = hash_pin(trimmed);
        self.set_pref("desktop_pin_hash", &digest)
            .map_err(|e| e.to_string())
    }

    pub fn verify_pin(&self, pin: &str) -> bool {
        match self.get_pref("desktop_pin_hash") {
            Some(saved) if !saved.trim().is_empty() => hash_pin(pin) == saved.trim(),
            _ => true,
        }
    }

    pub fn clear_pin(&self) -> SqlResult<()> {
        self.conn
            .execute("DELETE FROM prefs WHERE key = 'desktop_pin_hash'", [])?;
        Ok(())
    }

    // --- Recycle Bin / Trash helpers ---

    fn archive_deleted(
        &self,
        entity_type: &str,
        original_id: i64,
        title: &str,
        subtitle: &str,
        amount_cents: i64,
        payload_json: &str,
    ) {
        let today = Local::now().format("%Y-%m-%d").to_string();
        let _ = self.conn.execute(
            "INSERT INTO deleted_records(entity_type, original_id, title, subtitle, amount_cents, payload_json, deleted_at)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)",
            params![
                entity_type,
                original_id,
                title,
                subtitle,
                amount_cents.max(0),
                payload_json,
                today
            ],
        );
    }

    pub fn list_deleted_records(&self) -> SqlResult<Vec<DeletedRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, entity_type, original_id, title, subtitle, amount_cents, payload_json, deleted_at
             FROM deleted_records ORDER BY id DESC",
        )?;
        let rows = stmt.query_map([], |r| {
            Ok(DeletedRecord {
                id: r.get(0)?,
                entity_type: r.get(1)?,
                original_id: r.get(2)?,
                title: r.get(3)?,
                subtitle: r.get(4)?,
                amount_cents: r.get(5)?,
                payload_json: r.get(6)?,
                deleted_at: r.get(7)?,
            })
        })?;
        rows.collect()
    }

    pub fn purge_deleted_record(&self, trash_id: i64) -> SqlResult<()> {
        self.conn
            .execute("DELETE FROM deleted_records WHERE id = ?1", params![trash_id])?;
        Ok(())
    }

    pub fn empty_trash(&self) -> SqlResult<()> {
        self.conn.execute("DELETE FROM deleted_records", [])?;
        Ok(())
    }

    pub fn restore_deleted_record(&self, trash_id: i64) -> Result<(), String> {
        let (entity_type, payload): (String, String) = self
            .conn
            .query_row(
                "SELECT entity_type, payload_json FROM deleted_records WHERE id = ?1",
                params![trash_id],
                |r| Ok((r.get(0)?, r.get(1)?)),
            )
            .map_err(|e| e.to_string())?;

        match entity_type.as_str() {
            "transaction" => {
                let txn: TxnRecord = serde_json::from_str(&payload).map_err(|e| e.to_string())?;
                self.add_transaction(&txn).map_err(|e| e.to_string())?;
            }
            "pending" => {
                let p: PendingRecord = serde_json::from_str(&payload).map_err(|e| e.to_string())?;
                self.add_pending(&p).map_err(|e| e.to_string())?;
            }
            "bill" => {
                let b: BillRecord = serde_json::from_str(&payload).map_err(|e| e.to_string())?;
                let was_paid = b.paid;
                let paid_date = b.paid_date.clone();
                let mut clean = b;
                clean.paid = false;
                clean.paid_date = String::new();
                clean.linked_txn_id = None;
                let new_id = self.add_bill(&clean).map_err(|e| e.to_string())?;
                if was_paid {
                    let d = if paid_date.trim().is_empty() {
                        Local::now().format("%Y-%m-%d").to_string()
                    } else {
                        paid_date
                    };
                    self.toggle_bill_paid(new_id, true, &d)
                        .map_err(|e| e.to_string())?;
                }
            }
            "invoice" => {
                let inv: InvoiceRecord =
                    serde_json::from_str(&payload).map_err(|e| e.to_string())?;
                self.add_invoice(&inv, "M-Pesa")
                    .map_err(|e| e.to_string())?;
            }
            "savings_log" => {
                let l: SavingsLogRecord =
                    serde_json::from_str(&payload).map_err(|e| e.to_string())?;
                let title: String = self
                    .conn
                    .query_row(
                        "SELECT title FROM savings_goals WHERE id = ?1",
                        params![l.goal_id],
                        |r| r.get(0),
                    )
                    .unwrap_or_else(|_| "Akiba".to_string());
                self.add_savings_log(&l, &title)
                    .map_err(|e| e.to_string())?;
            }
            "network_fee" => {
                let f: NetworkFeeRecord =
                    serde_json::from_str(&payload).map_err(|e| e.to_string())?;
                self.add_network_fee_with_ledger(&f.channel, f.fee_cents, &f.note, &f.date_iso)
                    .map_err(|e| e.to_string())?;
            }
            other => return Err(format!("Unsupported trash entity: {other}")),
        }

        self.purge_deleted_record(trash_id)
            .map_err(|e| e.to_string())
    }

    // --- Transactions (Single Source of Truth for Ledger & Wallet) ---

    pub fn list_transactions(&self) -> SqlResult<Vec<TxnRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, is_income, amount_cents, category, party, channel, note, date_iso,
                    is_household, flow_kind, reference, linked_id, source
             FROM transactions ORDER BY date_iso DESC, id DESC",
        )?;
        let rows = stmt.query_map([], |r| {
            Ok(TxnRecord {
                id: r.get(0)?,
                is_income: r.get::<_, i64>(1)? != 0,
                amount_cents: r.get(2)?,
                category: r.get(3)?,
                party: r.get(4)?,
                channel: r.get(5)?,
                note: r.get(6)?,
                date_iso: r.get(7)?,
                is_household: r.get::<_, i64>(8)? != 0,
                flow_kind: r.get::<_, String>(9).unwrap_or_else(|_| "normal".into()),
                reference: r.get::<_, String>(10).unwrap_or_default(),
                linked_id: r.get(11)?,
                source: r.get::<_, String>(12).unwrap_or_else(|_| "manual".into()),
            })
        })?;
        rows.collect()
    }

    pub fn add_transaction(&self, txn: &TxnRecord) -> SqlResult<i64> {
        self.conn.execute(
            "INSERT INTO transactions(is_income, amount_cents, category, party, channel, note,
                                      date_iso, is_household, flow_kind, reference, linked_id, source)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12)",
            params![
                if txn.is_income { 1 } else { 0 },
                txn.amount_cents.max(0),
                txn.category,
                txn.party,
                txn.channel,
                txn.note,
                txn.date_iso,
                if txn.is_household { 1 } else { 0 },
                txn.flow_kind,
                txn.reference,
                txn.linked_id,
                txn.source
            ],
        )?;
        Ok(self.conn.last_insert_rowid())
    }

    pub fn update_transaction(&self, txn: &TxnRecord) -> SqlResult<()> {
        self.conn.execute(
            "UPDATE transactions
             SET is_income = ?1, amount_cents = ?2, category = ?3, party = ?4,
                 channel = ?5, note = ?6, date_iso = ?7, is_household = ?8
             WHERE id = ?9",
            params![
                if txn.is_income { 1 } else { 0 },
                txn.amount_cents.max(0),
                txn.category,
                txn.party,
                txn.channel,
                txn.note,
                txn.date_iso,
                if txn.is_household { 1 } else { 0 },
                txn.id
            ],
        )?;
        Ok(())
    }

    pub fn delete_transaction(&self, id: i64) -> SqlResult<()> {
        if let Ok(rec) = self.conn.query_row(
            "SELECT id, is_income, amount_cents, category, party, channel, note, date_iso,
                    is_household, flow_kind, reference, linked_id, source
             FROM transactions WHERE id = ?1",
            params![id],
            |r| {
                Ok(TxnRecord {
                    id: r.get(0)?,
                    is_income: r.get::<_, i64>(1)? != 0,
                    amount_cents: r.get(2)?,
                    category: r.get(3)?,
                    party: r.get(4)?,
                    channel: r.get(5)?,
                    note: r.get(6)?,
                    date_iso: r.get(7)?,
                    is_household: r.get::<_, i64>(8)? != 0,
                    flow_kind: r.get::<_, String>(9).unwrap_or_else(|_| "normal".into()),
                    reference: r.get::<_, String>(10).unwrap_or_default(),
                    linked_id: r.get(11)?,
                    source: r.get::<_, String>(12).unwrap_or_else(|_| "manual".into()),
                })
            },
        ) {
            if let Ok(json) = serde_json::to_string(&rec) {
                let title = if rec.party.trim().is_empty() {
                    rec.category.clone()
                } else {
                    rec.party.clone()
                };
                self.archive_deleted(
                    "transaction",
                    rec.id,
                    &title,
                    &format!("{} · {} · {}", rec.date_iso, rec.category, rec.channel),
                    rec.amount_cents,
                    &json,
                );
            }
        }
        let linked: Option<i64> = self
            .conn
            .query_row(
                "SELECT linked_id FROM transactions WHERE id = ?1 AND flow_kind = 'transfer'",
                params![id],
                |r| r.get(0),
            )
            .ok()
            .flatten();
        self.conn
            .execute("DELETE FROM transactions WHERE id = ?1", params![id])?;
        if let Some(pair_id) = linked {
            let _ = self.conn.execute(
                "DELETE FROM transactions WHERE id = ?1 AND flow_kind = 'transfer'",
                params![pair_id],
            );
        }
        Ok(())
    }

    /// Creates a paired 2-leg internal transfer so Ledger operating income/expense is never inflated.
    pub fn record_wallet_transfer(
        &self,
        from_channel: &str,
        to_channel: &str,
        amount_cents: i64,
        fee_cents: i64,
        note: &str,
        date_iso: &str,
    ) -> SqlResult<()> {
        if amount_cents <= 0 || from_channel.eq_ignore_ascii_case(to_channel) {
            return Ok(());
        }
        let desc = if note.trim().is_empty() {
            format!("{from_channel} -> {to_channel}")
        } else {
            note.trim().to_string()
        };
        let cat = if from_channel.eq_ignore_ascii_case(DEPENDS_CHANNEL)
            || to_channel.eq_ignore_ascii_case(DEPENDS_CHANNEL)
        {
            "Depends"
        } else {
            "Uhamisho wa Wallet"
        };
        let out_id = self.add_transaction(&TxnRecord {
            id: 0,
            is_income: false,
            amount_cents,
            category: cat.into(),
            party: to_channel.into(),
            channel: from_channel.into(),
            note: desc.clone(),
            date_iso: date_iso.into(),
            is_household: false,
            flow_kind: "transfer".into(),
            reference: "TRF".into(),
            linked_id: None,
            source: "wallet_transfer".into(),
        })?;
        let in_id = self.add_transaction(&TxnRecord {
            id: 0,
            is_income: true,
            amount_cents,
            category: cat.into(),
            party: from_channel.into(),
            channel: to_channel.into(),
            note: desc,
            date_iso: date_iso.into(),
            is_household: false,
            flow_kind: "transfer".into(),
            reference: "TRF".into(),
            linked_id: Some(out_id),
            source: "wallet_transfer".into(),
        })?;
        self.conn.execute(
            "UPDATE transactions SET linked_id = ?1 WHERE id = ?2",
            params![in_id, out_id],
        )?;
        if fee_cents > 0 && !from_channel.eq_ignore_ascii_case(DEPENDS_CHANNEL) {
            let _ = self.add_network_fee_with_ledger(
                from_channel,
                fee_cents,
                &format!("Ada: {from_channel} -> {to_channel}"),
                date_iso,
            );
        }
        Ok(())
    }

    /// Calibrates a Wallet account balance for the given date's month by writing a BALANCE_SYNC entry to Ledger.
    pub fn reconcile_channel_balance(
        &self,
        channel: &str,
        actual_cents: i64,
        note: &str,
        date_iso: &str,
    ) -> SqlResult<i64> {
        let target_date = SimpleDate::parse_iso(date_iso).unwrap_or(SimpleDate {
            year: Local::now().format("%Y").to_string().parse().unwrap_or(2026),
            month: Local::now().format("%m").to_string().parse().unwrap_or(1),
            day: Local::now().format("%d").to_string().parse().unwrap_or(1),
        });
        let all = self.list_transactions()?;
        let rich: Vec<RichLedgerTxn> = all
            .iter()
            .map(|t| RichLedgerTxn {
                is_income: t.is_income,
                amount: t.money(),
                channel: t.channel.clone(),
                date_iso: t.date_iso.clone(),
                flow_kind: t.parsed_flow_kind(),
                is_household: t.is_household,
            })
            .collect();
        let snap = compute_full_wallet_snapshot(
            &rich,
            &[],
            PeriodFilter::LastMonth,
            Some(&format!("{:04}-{:02}", target_date.year, target_date.month)),
            target_date,
        );
        let current = snap
            .channel_balances
            .get(channel)
            .map(|m| m.cents() as i64)
            .unwrap_or(0);
        let delta = actual_cents - current;
        if delta == 0 {
            return Ok(0);
        }
        let is_income = delta > 0;
        let desc = if note.trim().is_empty() {
            format!("Salio Halisi ({channel})")
        } else {
            note.trim().to_string()
        };
        self.add_transaction(&TxnRecord {
            id: 0,
            is_income,
            amount_cents: delta.abs(),
            category: "Marekebisho ya Salio".into(),
            party: channel.into(),
            channel: channel.into(),
            note: desc,
            date_iso: date_iso.into(),
            is_household: false,
            flow_kind: "balance_sync".into(),
            reference: "BAL-SYNC".into(),
            linked_id: None,
            source: "wallet".into(),
        })?;
        Ok(delta)
    }

    // --- Pending Transactions (with auto-sync to Ledger) ---

    pub fn list_pending(&self) -> SqlResult<Vec<PendingRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, is_income, amount_cents, paid_cents, category, party, phone, location,
                    expected_date, note, channel, linked_txn_id
             FROM pending_transactions ORDER BY expected_date ASC, id DESC",
        )?;
        let rows = stmt.query_map([], |r| {
            Ok(PendingRecord {
                id: r.get(0)?,
                is_income: r.get::<_, i64>(1)? != 0,
                amount_cents: r.get(2)?,
                paid_cents: r.get(3)?,
                category: r.get(4)?,
                party: r.get(5)?,
                phone: r.get(6)?,
                location: r.get(7)?,
                expected_date: r.get(8)?,
                note: r.get(9)?,
                channel: r.get(10)?,
                linked_txn_id: r.get(11)?,
            })
        })?;
        rows.collect()
    }

    pub fn add_pending(&self, p: &PendingRecord) -> SqlResult<i64> {
        self.conn.execute(
            "INSERT INTO pending_transactions(is_income, amount_cents, paid_cents, category, party,
                                              phone, location, expected_date, note, channel, linked_txn_id)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, NULL)",
            params![
                if p.is_income { 1 } else { 0 },
                p.amount_cents.max(0),
                p.paid_cents.clamp(0, p.amount_cents.max(0)),
                p.category,
                p.party,
                p.phone,
                p.location,
                p.expected_date,
                p.note,
                p.channel
            ],
        )?;
        let id = self.conn.last_insert_rowid();
        if p.paid_cents > 0 {
            let _ = self.record_pending_payment(id, 0, &p.expected_date);
        }
        Ok(id)
    }

    pub fn record_pending_payment(&self, id: i64, add_cents: i64, date_iso: &str) -> SqlResult<()> {
        let p = self.conn.query_row(
            "SELECT is_income, amount_cents, paid_cents, category, party, note, channel, linked_txn_id
             FROM pending_transactions WHERE id = ?1",
            params![id],
            |r| {
                Ok((
                    r.get::<_, i64>(0)? != 0,
                    r.get::<_, i64>(1)?,
                    r.get::<_, i64>(2)?,
                    r.get::<_, String>(3)?,
                    r.get::<_, String>(4)?,
                    r.get::<_, String>(5)?,
                    r.get::<_, String>(6)?,
                    r.get::<_, Option<i64>>(7)?,
                ))
            },
        )?;
        let new_paid = (p.2 + add_cents.max(0)).clamp(0, p.1.max(0));
        let linked_id = if new_paid > 0 {
            if let Some(existing) = p.7 {
                self.conn.execute(
                    "UPDATE transactions SET amount_cents = ?1, date_iso = ?2 WHERE id = ?3",
                    params![new_paid, date_iso, existing],
                )?;
                Some(existing)
            } else {
                let tid = self.add_transaction(&TxnRecord {
                    id: 0,
                    is_income: p.0,
                    amount_cents: new_paid,
                    category: p.3,
                    party: p.4,
                    channel: p.6,
                    note: if p.5.is_empty() {
                        "Pending".into()
                    } else {
                        p.5
                    },
                    date_iso: date_iso.into(),
                    is_household: false,
                    flow_kind: "normal".into(),
                    reference: format!("PND-{id}"),
                    linked_id: Some(id),
                    source: "pending".into(),
                })?;
                Some(tid)
            }
        } else {
            p.7
        };
        self.conn.execute(
            "UPDATE pending_transactions SET paid_cents = ?1, linked_txn_id = ?2 WHERE id = ?3",
            params![new_paid, linked_id, id],
        )?;
        Ok(())
    }

    pub fn delete_pending(&self, id: i64) -> SqlResult<()> {
        if let Ok(rec) = self.conn.query_row(
            "SELECT id, is_income, amount_cents, paid_cents, category, party, phone, location,
                    expected_date, note, channel, linked_txn_id
             FROM pending_transactions WHERE id = ?1",
            params![id],
            |r| {
                Ok(PendingRecord {
                    id: r.get(0)?,
                    is_income: r.get::<_, i64>(1)? != 0,
                    amount_cents: r.get(2)?,
                    paid_cents: r.get(3)?,
                    category: r.get(4)?,
                    party: r.get(5)?,
                    phone: r.get(6)?,
                    location: r.get(7)?,
                    expected_date: r.get(8)?,
                    note: r.get(9)?,
                    channel: r.get(10)?,
                    linked_txn_id: r.get(11)?,
                })
            },
        ) {
            if let Ok(json) = serde_json::to_string(&rec) {
                self.archive_deleted(
                    "pending",
                    rec.id,
                    &rec.party,
                    &format!("Pending · {} · {}", rec.expected_date, rec.category),
                    rec.amount_cents,
                    &json,
                );
            }
        }
        self.conn
            .execute("DELETE FROM pending_transactions WHERE id = ?1", params![id])?;
        Ok(())
    }

    // --- Categories ---

    pub fn list_categories(&self) -> SqlResult<Vec<CategoryRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, name, is_income, color_hex FROM categories ORDER BY is_income DESC, name ASC",
        )?;
        let rows = stmt.query_map([], |r| {
            Ok(CategoryRecord {
                id: r.get(0)?,
                name: r.get(1)?,
                is_income: r.get::<_, i64>(2)? != 0,
                color_hex: r.get(3)?,
            })
        })?;
        rows.collect()
    }

    pub fn add_category(&self, name: &str, is_income: bool, color_hex: &str) -> SqlResult<i64> {
        self.conn.execute(
            "INSERT INTO categories(name, is_income, color_hex) VALUES (?1, ?2, ?3)",
            params![name.trim(), if is_income { 1 } else { 0 }, color_hex],
        )?;
        Ok(self.conn.last_insert_rowid())
    }

    pub fn delete_category(&self, id: i64) -> SqlResult<()> {
        self.conn
            .execute("DELETE FROM categories WHERE id = ?1", params![id])?;
        Ok(())
    }

    // --- Bills (auto-synced to Ledger when marked paid) ---

    pub fn list_bills(&self) -> SqlResult<Vec<BillRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, payee, category, amount_cents, due_date, paid, paid_date, is_household, channel, linked_txn_id
             FROM bills ORDER BY paid ASC, due_date ASC, id DESC",
        )?;
        let rows = stmt.query_map([], |r| {
            Ok(BillRecord {
                id: r.get(0)?,
                payee: r.get(1)?,
                category: r.get(2)?,
                amount_cents: r.get(3)?,
                due_date: r.get(4)?,
                paid: r.get::<_, i64>(5)? != 0,
                paid_date: r.get(6)?,
                is_household: r.get::<_, i64>(7)? != 0,
                channel: r.get(8)?,
                linked_txn_id: r.get(9)?,
            })
        })?;
        rows.collect()
    }

    pub fn add_bill(&self, bill: &BillRecord) -> SqlResult<i64> {
        self.conn.execute(
            "INSERT INTO bills(payee, category, amount_cents, due_date, paid, paid_date, is_household, channel, linked_txn_id)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, NULL)",
            params![
                bill.payee,
                bill.category,
                bill.amount_cents.max(0),
                bill.due_date,
                if bill.paid { 1 } else { 0 },
                bill.paid_date,
                if bill.is_household { 1 } else { 0 },
                bill.channel
            ],
        )?;
        Ok(self.conn.last_insert_rowid())
    }

    pub fn toggle_bill_paid(&self, id: i64, paid: bool, paid_date: &str) -> SqlResult<()> {
        let b = self.conn.query_row(
            "SELECT payee, category, amount_cents, is_household, channel, linked_txn_id
             FROM bills WHERE id = ?1",
            params![id],
            |r| {
                Ok((
                    r.get::<_, String>(0)?,
                    r.get::<_, String>(1)?,
                    r.get::<_, i64>(2)?,
                    r.get::<_, i64>(3)? != 0,
                    r.get::<_, String>(4)?,
                    r.get::<_, Option<i64>>(5)?,
                ))
            },
        )?;
        let linked = if paid {
            if let Some(tid) = b.5 {
                Some(tid)
            } else {
                let tid = self.add_transaction(&TxnRecord {
                    id: 0,
                    is_income: false,
                    amount_cents: b.2,
                    category: if b.3 {
                        "Bili ya Nyumbani".into()
                    } else if b.1.trim().is_empty() {
                        "Bili".into()
                    } else {
                        b.1
                    },
                    party: b.0.clone(),
                    channel: b.4,
                    note: format!("Bili: {}", b.0),
                    date_iso: paid_date.into(),
                    is_household: b.3,
                    flow_kind: "normal".into(),
                    reference: format!("BILL-{id}"),
                    linked_id: Some(id),
                    source: "bill".into(),
                })?;
                Some(tid)
            }
        } else {
            if let Some(tid) = b.5 {
                let _ = self
                    .conn
                    .execute("DELETE FROM transactions WHERE id = ?1", params![tid]);
            }
            None
        };
        self.conn.execute(
            "UPDATE bills SET paid = ?1, paid_date = ?2, linked_txn_id = ?3 WHERE id = ?4",
            params![if paid { 1 } else { 0 }, paid_date, linked, id],
        )?;
        Ok(())
    }

    pub fn delete_bill(&self, id: i64) -> SqlResult<()> {
        if let Ok(rec) = self.conn.query_row(
            "SELECT id, payee, category, amount_cents, due_date, paid, paid_date, is_household, channel, linked_txn_id
             FROM bills WHERE id = ?1",
            params![id],
            |r| {
                Ok(BillRecord {
                    id: r.get(0)?,
                    payee: r.get(1)?,
                    category: r.get(2)?,
                    amount_cents: r.get(3)?,
                    due_date: r.get(4)?,
                    paid: r.get::<_, i64>(5)? != 0,
                    paid_date: r.get(6)?,
                    is_household: r.get::<_, i64>(7)? != 0,
                    channel: r.get(8)?,
                    linked_txn_id: r.get(9)?,
                })
            },
        ) {
            if let Ok(json) = serde_json::to_string(&rec) {
                self.archive_deleted(
                    "bill",
                    rec.id,
                    &rec.payee,
                    &format!("Bill · {} · {}", rec.due_date, rec.category),
                    rec.amount_cents,
                    &json,
                );
            }
        }
        let linked: Option<i64> = self
            .conn
            .query_row("SELECT linked_txn_id FROM bills WHERE id = ?1", params![id], |r| {
                r.get(0)
            })
            .ok()
            .flatten();
        self.conn.execute("DELETE FROM bills WHERE id = ?1", params![id])?;
        if let Some(tid) = linked {
            let _ = self
                .conn
                .execute("DELETE FROM transactions WHERE id = ?1", params![tid]);
        }
        Ok(())
    }

    // --- Invoices (partial payment & auto-sync to Ledger) ---

    fn load_invoice_items(&self, invoice_id: i64) -> SqlResult<Vec<InvoiceItemRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, invoice_id, description, quantity, unit_price_cents, is_labour
             FROM invoice_items WHERE invoice_id = ?1 ORDER BY id ASC",
        )?;
        let rows = stmt.query_map(params![invoice_id], |r| {
            Ok(InvoiceItemRecord {
                id: r.get(0)?,
                invoice_id: r.get(1)?,
                description: r.get(2)?,
                quantity: r.get(3)?,
                unit_price_cents: r.get(4)?,
                is_labour: r.get::<_, i64>(5)? != 0,
            })
        })?;
        rows.collect()
    }

    pub fn list_invoices(&self) -> SqlResult<Vec<InvoiceRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, number, customer, subtotal_cents, labour_cents, discount_cents, vat_rate_pct,
                    total_cents, paid_cents, issue_date, due_date, notes
             FROM invoices ORDER BY issue_date DESC, id DESC",
        )?;
        let rows = stmt.query_map([], |r| {
            Ok(InvoiceRecord {
                id: r.get(0)?,
                number: r.get(1)?,
                customer: r.get(2)?,
                subtotal_cents: r.get(3)?,
                labour_cents: r.get(4)?,
                discount_cents: r.get(5)?,
                vat_rate_pct: r.get(6)?,
                total_cents: r.get(7)?,
                paid_cents: r.get(8)?,
                issue_date: r.get(9)?,
                due_date: r.get(10)?,
                notes: r.get(11)?,
                items: Vec::new(),
            })
        })?;
        let mut out: Vec<InvoiceRecord> = rows.collect::<SqlResult<Vec<_>>>()?;
        for inv in &mut out {
            inv.items = self.load_invoice_items(inv.id).unwrap_or_default();
        }
        Ok(out)
    }

    pub fn add_invoice(&self, inv: &InvoiceRecord, channel: &str) -> SqlResult<i64> {
        let clamped_paid = inv.paid_cents.clamp(0, inv.total_cents.max(0));
        self.conn.execute(
            "INSERT INTO invoices(number, customer, subtotal_cents, labour_cents, discount_cents,
                                  vat_rate_pct, total_cents, paid_cents, issue_date, due_date, notes)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11)",
            params![
                inv.number,
                inv.customer,
                inv.subtotal_cents.max(0),
                inv.labour_cents.max(0),
                inv.discount_cents.max(0),
                inv.vat_rate_pct.clamp(0.0, 100.0),
                inv.total_cents.max(0),
                clamped_paid,
                inv.issue_date,
                inv.due_date,
                inv.notes
            ],
        )?;
        let id = self.conn.last_insert_rowid();
        for it in &inv.items {
            if it.description.trim().is_empty() && it.unit_price_cents <= 0 {
                continue;
            }
            self.conn.execute(
                "INSERT INTO invoice_items(invoice_id, description, quantity, unit_price_cents, is_labour)
                 VALUES (?1, ?2, ?3, ?4, ?5)",
                params![
                    id,
                    it.description.trim(),
                    it.quantity.max(0.0),
                    it.unit_price_cents.max(0),
                    if it.is_labour { 1 } else { 0 }
                ],
            )?;
        }
        if clamped_paid > 0 {
            let _ = self.add_transaction(&TxnRecord {
                id: 0,
                is_income: true,
                amount_cents: clamped_paid,
                category: "Malipo ya ankara".into(),
                party: inv.customer.clone(),
                channel: channel.into(),
                note: format!("Ankara {}", inv.number),
                date_iso: inv.issue_date.clone(),
                is_household: false,
                flow_kind: "normal".into(),
                reference: inv.number.clone(),
                linked_id: Some(id),
                source: "invoice".into(),
            });
        }
        Ok(id)
    }

    pub fn update_invoice(&self, inv: &InvoiceRecord, channel: &str) -> SqlResult<()> {
        let prev_paid: i64 = self
            .conn
            .query_row(
                "SELECT paid_cents FROM invoices WHERE id = ?1",
                params![inv.id],
                |r| r.get(0),
            )
            .unwrap_or(0);
        let new_paid = inv.paid_cents.clamp(0, inv.total_cents.max(0));
        self.conn.execute(
            "UPDATE invoices
             SET number = ?1, customer = ?2, subtotal_cents = ?3, labour_cents = ?4,
                 discount_cents = ?5, vat_rate_pct = ?6, total_cents = ?7, paid_cents = ?8,
                 issue_date = ?9, due_date = ?10, notes = ?11
             WHERE id = ?12",
            params![
                inv.number,
                inv.customer,
                inv.subtotal_cents.max(0),
                inv.labour_cents.max(0),
                inv.discount_cents.max(0),
                inv.vat_rate_pct.clamp(0.0, 100.0),
                inv.total_cents.max(0),
                new_paid,
                inv.issue_date,
                inv.due_date,
                inv.notes,
                inv.id
            ],
        )?;
        self.conn
            .execute("DELETE FROM invoice_items WHERE invoice_id = ?1", params![inv.id])?;
        for it in &inv.items {
            if it.description.trim().is_empty() && it.unit_price_cents <= 0 {
                continue;
            }
            self.conn.execute(
                "INSERT INTO invoice_items(invoice_id, description, quantity, unit_price_cents, is_labour)
                 VALUES (?1, ?2, ?3, ?4, ?5)",
                params![
                    inv.id,
                    it.description.trim(),
                    it.quantity.max(0.0),
                    it.unit_price_cents.max(0),
                    if it.is_labour { 1 } else { 0 }
                ],
            )?;
        }
        let delta = new_paid - prev_paid;
        if delta > 0 {
            let _ = self.add_transaction(&TxnRecord {
                id: 0,
                is_income: true,
                amount_cents: delta,
                category: "Malipo ya ankara".into(),
                party: inv.customer.clone(),
                channel: channel.into(),
                note: format!("Ankara {}", inv.number),
                date_iso: inv.issue_date.clone(),
                is_household: false,
                flow_kind: "normal".into(),
                reference: inv.number.clone(),
                linked_id: Some(inv.id),
                source: "invoice".into(),
            });
        } else if new_paid == 0 && prev_paid > 0 {
            let _ = self.conn.execute(
                "DELETE FROM transactions WHERE source = 'invoice' AND linked_id = ?1",
                params![inv.id],
            );
        }
        Ok(())
    }

    pub fn mark_invoice_unpaid(&self, id: i64) -> SqlResult<()> {
        self.conn
            .execute("UPDATE invoices SET paid_cents = 0 WHERE id = ?1", params![id])?;
        self.conn.execute(
            "DELETE FROM transactions WHERE source = 'invoice' AND linked_id = ?1",
            params![id],
        )?;
        Ok(())
    }

    pub fn duplicate_invoice(&self, id: i64, new_number: &str, today_iso: &str) -> SqlResult<i64> {
        let mut src = self.conn.query_row(
            "SELECT id, number, customer, subtotal_cents, labour_cents, discount_cents, vat_rate_pct,
                    total_cents, paid_cents, issue_date, due_date, notes
             FROM invoices WHERE id = ?1",
            params![id],
            |r| {
                Ok(InvoiceRecord {
                    id: r.get(0)?,
                    number: r.get(1)?,
                    customer: r.get(2)?,
                    subtotal_cents: r.get(3)?,
                    labour_cents: r.get(4)?,
                    discount_cents: r.get(5)?,
                    vat_rate_pct: r.get(6)?,
                    total_cents: r.get(7)?,
                    paid_cents: r.get(8)?,
                    issue_date: r.get(9)?,
                    due_date: r.get(10)?,
                    notes: r.get(11)?,
                    items: Vec::new(),
                })
            },
        )?;
        src.items = self.load_invoice_items(id).unwrap_or_default();
        src.id = 0;
        src.number = new_number.to_string();
        src.paid_cents = 0;
        src.issue_date = today_iso.to_string();
        self.add_invoice(&src, "M-Pesa")
    }

    pub fn record_invoice_payment(
        &self,
        id: i64,
        add_cents: i64,
        channel: &str,
        date_iso: &str,
    ) -> SqlResult<()> {
        let inv = self.conn.query_row(
            "SELECT number, customer, total_cents, paid_cents FROM invoices WHERE id = ?1",
            params![id],
            |r| {
                Ok((
                    r.get::<_, String>(0)?,
                    r.get::<_, String>(1)?,
                    r.get::<_, i64>(2)?,
                    r.get::<_, i64>(3)?,
                ))
            },
        )?;
        let max_add = (inv.2 - inv.3).max(0);
        let applied = add_cents.clamp(0, max_add);
        if applied <= 0 {
            return Ok(());
        }
        let new_paid = inv.3 + applied;
        self.conn.execute(
            "UPDATE invoices SET paid_cents = ?1 WHERE id = ?2",
            params![new_paid, id],
        )?;
        let _ = self.add_transaction(&TxnRecord {
            id: 0,
            is_income: true,
            amount_cents: applied,
            category: "Malipo ya ankara".into(),
            party: inv.1,
            channel: channel.into(),
            note: format!("Ankara {}", inv.0),
            date_iso: date_iso.into(),
            is_household: false,
            flow_kind: "normal".into(),
            reference: inv.0,
            linked_id: Some(id),
            source: "invoice".into(),
        });
        Ok(())
    }

    pub fn delete_invoice(&self, id: i64) -> SqlResult<()> {
        if let Ok(mut inv) = self.conn.query_row(
            "SELECT id, number, customer, subtotal_cents, labour_cents, discount_cents, vat_rate_pct,
                    total_cents, paid_cents, issue_date, due_date, notes
             FROM invoices WHERE id = ?1",
            params![id],
            |r| {
                Ok(InvoiceRecord {
                    id: r.get(0)?,
                    number: r.get(1)?,
                    customer: r.get(2)?,
                    subtotal_cents: r.get(3)?,
                    labour_cents: r.get(4)?,
                    discount_cents: r.get(5)?,
                    vat_rate_pct: r.get(6)?,
                    total_cents: r.get(7)?,
                    paid_cents: r.get(8)?,
                    issue_date: r.get(9)?,
                    due_date: r.get(10)?,
                    notes: r.get(11)?,
                    items: Vec::new(),
                })
            },
        ) {
            inv.items = self.load_invoice_items(id).unwrap_or_default();
            if let Ok(json) = serde_json::to_string(&inv) {
                self.archive_deleted(
                    "invoice",
                    inv.id,
                    &format!("{} · {}", inv.number, inv.customer),
                    &format!("Invoice · {}", inv.issue_date),
                    inv.total_cents,
                    &json,
                );
            }
        }
        let _ = self.conn.execute(
            "DELETE FROM transactions WHERE source = 'invoice' AND linked_id = ?1",
            params![id],
        );
        self.conn
            .execute("DELETE FROM invoice_items WHERE invoice_id = ?1", params![id])?;
        self.conn
            .execute("DELETE FROM invoices WHERE id = ?1", params![id])?;
        Ok(())
    }

    // --- Savings Goals & Logs (auto-synced to Ledger unless External) ---

    pub fn list_savings_goals(&self) -> SqlResult<Vec<SavingsGoal>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, title, target_cents, created_at FROM savings_goals ORDER BY id DESC",
        )?;
        let rows = stmt.query_map([], |r| {
            Ok(SavingsGoal {
                id: r.get(0)?,
                title: r.get(1)?,
                target_cents: r.get(2)?,
                created_at: r.get(3)?,
            })
        })?;
        rows.collect()
    }

    pub fn add_savings_goal(&self, title: &str, target_cents: i64, created_at: &str) -> SqlResult<i64> {
        self.conn.execute(
            "INSERT INTO savings_goals(title, target_cents, created_at) VALUES (?1, ?2, ?3)",
            params![title, target_cents.max(0), created_at],
        )?;
        Ok(self.conn.last_insert_rowid())
    }

    pub fn delete_savings_goal(&self, id: i64) -> SqlResult<()> {
        self.conn
            .execute("DELETE FROM savings_goals WHERE id = ?1", params![id])?;
        Ok(())
    }

    pub fn list_savings_logs(&self) -> SqlResult<Vec<SavingsLogRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, goal_id, is_deposit, amount_cents, note, date_iso, channel, is_external, linked_txn_id
             FROM savings_logs ORDER BY date_iso DESC, id DESC",
        )?;
        let rows = stmt.query_map([], |r| {
            Ok(SavingsLogRecord {
                id: r.get(0)?,
                goal_id: r.get(1)?,
                is_deposit: r.get::<_, i64>(2)? != 0,
                amount_cents: r.get(3)?,
                note: r.get(4)?,
                date_iso: r.get(5)?,
                channel: r.get(6)?,
                is_external: r.get::<_, i64>(7)? != 0,
                linked_txn_id: r.get(8)?,
            })
        })?;
        rows.collect()
    }

    pub fn add_savings_log(&self, log: &SavingsLogRecord, goal_title: &str) -> SqlResult<i64> {
        let linked = if !log.is_external && log.amount_cents > 0 {
            let tid = self.add_transaction(&TxnRecord {
                id: 0,
                is_income: !log.is_deposit,
                amount_cents: log.amount_cents,
                category: "Akiba".into(),
                party: goal_title.into(),
                channel: log.channel.clone(),
                note: if log.note.trim().is_empty() {
                    if log.is_deposit {
                        format!("Weka Akiba: {goal_title}")
                    } else {
                        format!("Toa Akiba: {goal_title}")
                    }
                } else {
                    log.note.trim().to_string()
                },
                date_iso: log.date_iso.clone(),
                is_household: false,
                flow_kind: if log.is_deposit {
                    "savings_deposit".into()
                } else {
                    "savings_withdraw".into()
                },
                reference: "SAV".into(),
                linked_id: Some(log.goal_id),
                source: "savings".into(),
            })?;
            Some(tid)
        } else {
            None
        };
        self.conn.execute(
            "INSERT INTO savings_logs(goal_id, is_deposit, amount_cents, note, date_iso, channel, is_external, linked_txn_id)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8)",
            params![
                log.goal_id,
                if log.is_deposit { 1 } else { 0 },
                log.amount_cents.max(0),
                log.note,
                log.date_iso,
                log.channel,
                if log.is_external { 1 } else { 0 },
                linked
            ],
        )?;
        Ok(self.conn.last_insert_rowid())
    }

    pub fn delete_savings_log(&self, id: i64) -> SqlResult<()> {
        if let Ok(log) = self.conn.query_row(
            "SELECT id, goal_id, is_deposit, amount_cents, note, date_iso, channel, is_external, linked_txn_id
             FROM savings_logs WHERE id = ?1",
            params![id],
            |r| {
                Ok(SavingsLogRecord {
                    id: r.get(0)?,
                    goal_id: r.get(1)?,
                    is_deposit: r.get::<_, i64>(2)? != 0,
                    amount_cents: r.get(3)?,
                    note: r.get(4)?,
                    date_iso: r.get(5)?,
                    channel: r.get(6)?,
                    is_external: r.get::<_, i64>(7)? != 0,
                    linked_txn_id: r.get(8)?,
                })
            },
        ) {
            if let Ok(json) = serde_json::to_string(&log) {
                self.archive_deleted(
                    "savings_log",
                    log.id,
                    &format!("Savings ({})", log.channel),
                    &format!("{} · {}", log.date_iso, log.note),
                    log.amount_cents,
                    &json,
                );
            }
        }
        let linked: Option<i64> = self
            .conn
            .query_row(
                "SELECT linked_txn_id FROM savings_logs WHERE id = ?1",
                params![id],
                |r| r.get(0),
            )
            .ok()
            .flatten();
        self.conn
            .execute("DELETE FROM savings_logs WHERE id = ?1", params![id])?;
        if let Some(tid) = linked {
            let _ = self
                .conn
                .execute("DELETE FROM transactions WHERE id = ?1", params![tid]);
        }
        Ok(())
    }

    // --- Network Fees (auto-synced to Ledger) ---

    pub fn list_network_fees(&self) -> SqlResult<Vec<NetworkFeeRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, channel, fee_cents, note, date_iso, linked_txn_id
             FROM network_fees ORDER BY date_iso DESC, id DESC",
        )?;
        let rows = stmt.query_map([], |r| {
            Ok(NetworkFeeRecord {
                id: r.get(0)?,
                channel: r.get(1)?,
                fee_cents: r.get(2)?,
                note: r.get(3)?,
                date_iso: r.get(4)?,
                linked_txn_id: r.get(5)?,
            })
        })?;
        rows.collect()
    }

    pub fn add_network_fee_with_ledger(
        &self,
        channel: &str,
        fee_cents: i64,
        note: &str,
        date_iso: &str,
    ) -> SqlResult<i64> {
        let tid = self.add_transaction(&TxnRecord {
            id: 0,
            is_income: false,
            amount_cents: fee_cents.max(0),
            category: "Makato ya mtandao".into(),
            party: channel.into(),
            channel: channel.into(),
            note: if note.trim().is_empty() {
                format!("Ada: {channel}")
            } else {
                note.trim().to_string()
            },
            date_iso: date_iso.into(),
            is_household: false,
            flow_kind: "network_fee".into(),
            reference: "FEE".into(),
            linked_id: None,
            source: "network_fee".into(),
        })?;
        self.conn.execute(
            "INSERT INTO network_fees(channel, fee_cents, note, date_iso, linked_txn_id)
             VALUES (?1, ?2, ?3, ?4, ?5)",
            params![channel, fee_cents.max(0), note.trim(), date_iso, tid],
        )?;
        Ok(self.conn.last_insert_rowid())
    }

    pub fn delete_network_fee(&self, id: i64) -> SqlResult<()> {
        if let Ok(fee) = self.conn.query_row(
            "SELECT id, channel, fee_cents, note, date_iso, linked_txn_id
             FROM network_fees WHERE id = ?1",
            params![id],
            |r| {
                Ok(NetworkFeeRecord {
                    id: r.get(0)?,
                    channel: r.get(1)?,
                    fee_cents: r.get(2)?,
                    note: r.get(3)?,
                    date_iso: r.get(4)?,
                    linked_txn_id: r.get(5)?,
                })
            },
        ) {
            if let Ok(json) = serde_json::to_string(&fee) {
                self.archive_deleted(
                    "network_fee",
                    fee.id,
                    &format!("Ada ({})", fee.channel),
                    &format!("{} · {}", fee.date_iso, fee.note),
                    fee.fee_cents,
                    &json,
                );
            }
        }
        let linked: Option<i64> = self
            .conn
            .query_row(
                "SELECT linked_txn_id FROM network_fees WHERE id = ?1",
                params![id],
                |r| r.get(0),
            )
            .ok()
            .flatten();
        self.conn
            .execute("DELETE FROM network_fees WHERE id = ?1", params![id])?;
        if let Some(tid) = linked {
            let _ = self
                .conn
                .execute("DELETE FROM transactions WHERE id = ?1", params![tid]);
        }
        Ok(())
    }

    // --- Backup, Restore & Reports ---

    fn build_bundle(&self, currency: &str) -> Result<BackupBundle, String> {
        Ok(BackupBundle {
            version: env!("CARGO_PKG_VERSION").to_string(),
            exported_at: Local::now().format("%Y-%m-%d %H:%M:%S").to_string(),
            currency: currency.to_string(),
            business_profile: self.load_profile(),
            transactions: self.list_transactions().map_err(|e| e.to_string())?,
            pending_transactions: self.list_pending().map_err(|e| e.to_string())?,
            categories: self.list_categories().map_err(|e| e.to_string())?,
            bills: self.list_bills().map_err(|e| e.to_string())?,
            invoices: self.list_invoices().map_err(|e| e.to_string())?,
            savings_goals: self.list_savings_goals().map_err(|e| e.to_string())?,
            savings_logs: self.list_savings_logs().map_err(|e| e.to_string())?,
            network_fees: self.list_network_fees().map_err(|e| e.to_string())?,
        })
    }

    pub fn export_backup_json(&self, currency: &str) -> Result<String, String> {
        let bundle = self.build_bundle(currency)?;
        serde_json::to_string_pretty(&bundle).map_err(|e| e.to_string())
    }

    pub fn export_android_compat_json(&self, currency: &str) -> Result<String, String> {
        let bundle = self.build_bundle(currency)?;
        build_android_v4_json(&bundle)
    }

    pub fn import_backup_json(&mut self, raw_json: &str) -> Result<RestoreSummary, String> {
        let cleaned_json = raw_json.trim_start_matches('\u{FEFF}').trim();
        if cleaned_json.is_empty() {
            return Err("Faili la JSON ni tupu (Empty JSON file).".to_string());
        }
        let val: serde_json::Value = serde_json::from_str(cleaned_json)
            .map_err(|e| format!("Muundo wa JSON si sahihi: {e}"))?;
        let bundle: BackupBundle = if is_android_v4_value(&val) {
            parse_android_v4_to_bundle(&val)?
        } else {
            let root = unwrap_backup_root(&val).clone();
            match serde_json::from_value::<BackupBundle>(root) {
                Ok(b) => b,
                Err(pc_err) => parse_android_v4_to_bundle(&val)
                    .map_err(|_| format!("Faili la backup halikubaliki: {pc_err}"))?,
            }
        };

        let tx = self.conn.transaction().map_err(|e| e.to_string())?;
        tx.execute_batch(
            "DELETE FROM savings_logs;
             DELETE FROM savings_goals;
             DELETE FROM network_fees;
             DELETE FROM invoice_items;
             DELETE FROM invoices;
             DELETE FROM bills;
             DELETE FROM pending_transactions;
             DELETE FROM transactions;",
        )
        .map_err(|e| e.to_string())?;

        // 1. Categories (dedup & fresh sequential IDs so PRIMARY KEY never collides)
        if !bundle.categories.is_empty() {
            tx.execute("DELETE FROM categories", []).map_err(|e| e.to_string())?;
            for (idx, c) in bundle.categories.iter().enumerate() {
                if c.name.trim().is_empty() {
                    continue;
                }
                let new_id = (idx as i64) + 1;
                let hex = if c.color_hex.trim().is_empty() {
                    if c.is_income { "#3FB984" } else { "#EF5370" }
                } else {
                    c.color_hex.trim()
                };
                tx.execute(
                    "INSERT INTO categories(id, name, is_income, color_hex) VALUES (?1, ?2, ?3, ?4)",
                    params![new_id, c.name.trim(), if c.is_income { 1 } else { 0 }, hex],
                )
                .map_err(|e| e.to_string())?;
            }
        }

        // 2. Transactions with clean sequential ID remapping (preserves linked_id)
        let mut txn_id_remap: std::collections::HashMap<i64, i64> = std::collections::HashMap::new();
        for (idx, t) in bundle.transactions.iter().enumerate() {
            let new_id = (idx as i64) + 1;
            if t.id > 0 {
                txn_id_remap.entry(t.id).or_insert(new_id);
            }
        }
        for (idx, t) in bundle.transactions.iter().enumerate() {
            let new_id = (idx as i64) + 1;
            let mapped_linked = t.linked_id.and_then(|old| txn_id_remap.get(&old).copied());
            let fk = if t.flow_kind.trim().is_empty() {
                "normal"
            } else {
                t.flow_kind.trim()
            };
            let src = if t.source.trim().is_empty() {
                "manual"
            } else {
                t.source.trim()
            };
            let ch = if t.channel.trim().is_empty() {
                "M-Pesa"
            } else {
                t.channel.trim()
            };
            tx.execute(
                "INSERT INTO transactions(id, is_income, amount_cents, category, party, channel, note,
                                          date_iso, is_household, flow_kind, reference, linked_id, source)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13)",
                params![
                    new_id,
                    if t.is_income { 1 } else { 0 },
                    t.amount_cents.max(0),
                    t.category,
                    t.party,
                    ch,
                    t.note,
                    t.date_iso,
                    if t.is_household { 1 } else { 0 },
                    fk,
                    t.reference,
                    mapped_linked,
                    src
                ],
            )
            .map_err(|e| e.to_string())?;
        }

        // 3. Pending Transactions
        for (idx, p) in bundle.pending_transactions.iter().enumerate() {
            let new_id = (idx as i64) + 1;
            let mapped_linked = p.linked_txn_id.and_then(|old| txn_id_remap.get(&old).copied());
            let ch = if p.channel.trim().is_empty() {
                "M-Pesa"
            } else {
                p.channel.trim()
            };
            tx.execute(
                "INSERT INTO pending_transactions(id, is_income, amount_cents, paid_cents, category, party,
                                                  phone, location, expected_date, note, channel, linked_txn_id)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12)",
                params![
                    new_id,
                    if p.is_income { 1 } else { 0 },
                    p.amount_cents.max(0),
                    p.paid_cents.max(0),
                    p.category,
                    p.party,
                    p.phone,
                    p.location,
                    p.expected_date,
                    p.note,
                    ch,
                    mapped_linked
                ],
            )
            .map_err(|e| e.to_string())?;
        }

        // 4. Bills
        for (idx, b) in bundle.bills.iter().enumerate() {
            let new_id = (idx as i64) + 1;
            let mapped_linked = b.linked_txn_id.and_then(|old| txn_id_remap.get(&old).copied());
            let ch = if b.channel.trim().is_empty() {
                "M-Pesa"
            } else {
                b.channel.trim()
            };
            tx.execute(
                "INSERT INTO bills(id, payee, category, amount_cents, due_date, paid, paid_date, is_household, channel, linked_txn_id)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10)",
                params![
                    new_id,
                    b.payee,
                    b.category,
                    b.amount_cents.max(0),
                    b.due_date,
                    if b.paid { 1 } else { 0 },
                    b.paid_date,
                    if b.is_household { 1 } else { 0 },
                    ch,
                    mapped_linked
                ],
            )
            .map_err(|e| e.to_string())?;
        }

        // 5. Invoices + itemized line items
        for (idx, inv) in bundle.invoices.iter().enumerate() {
            let new_id = (idx as i64) + 1;
            tx.execute(
                "INSERT INTO invoices(id, number, customer, subtotal_cents, labour_cents, discount_cents,
                                      vat_rate_pct, total_cents, paid_cents, issue_date, due_date, notes)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12)",
                params![
                    new_id,
                    inv.number,
                    inv.customer,
                    inv.subtotal_cents.max(0),
                    inv.labour_cents.max(0),
                    inv.discount_cents.max(0),
                    inv.vat_rate_pct,
                    inv.total_cents.max(0),
                    inv.paid_cents.max(0),
                    inv.issue_date,
                    inv.due_date,
                    inv.notes
                ],
            )
            .map_err(|e| e.to_string())?;
            for it in &inv.items {
                if it.description.trim().is_empty() && it.unit_price_cents <= 0 {
                    continue;
                }
                tx.execute(
                    "INSERT INTO invoice_items(invoice_id, description, quantity, unit_price_cents, is_labour)
                     VALUES (?1, ?2, ?3, ?4, ?5)",
                    params![
                        new_id,
                        it.description.trim(),
                        it.quantity.max(0.0),
                        it.unit_price_cents.max(0),
                        if it.is_labour { 1 } else { 0 }
                    ],
                )
                .map_err(|e| e.to_string())?;
            }
        }

        // 6. Savings Goals & Logs (safe against missing goal_id foreign keys)
        let mut goal_id_remap: std::collections::HashMap<i64, i64> = std::collections::HashMap::new();
        let mut next_goal_id = 1i64;
        for g in &bundle.savings_goals {
            let new_gid = next_goal_id;
            next_goal_id += 1;
            if g.id > 0 {
                goal_id_remap.entry(g.id).or_insert(new_gid);
            }
            tx.execute(
                "INSERT INTO savings_goals(id, title, target_cents, created_at) VALUES (?1, ?2, ?3, ?4)",
                params![new_gid, g.title, g.target_cents.max(0), g.created_at],
            )
            .map_err(|e| e.to_string())?;
        }
        let mut fallback_goal_id: Option<i64> = None;
        let mut actual_goals = bundle.savings_goals.len();
        for (idx, l) in bundle.savings_logs.iter().enumerate() {
            let new_id = (idx as i64) + 1;
            let gid = if let Some(&mapped) = goal_id_remap.get(&l.goal_id) {
                mapped
            } else if let Some(fb) = fallback_goal_id {
                fb
            } else if next_goal_id > 1 {
                1
            } else {
                let created_gid = next_goal_id;
                next_goal_id += 1;
                actual_goals += 1;
                fallback_goal_id = Some(created_gid);
                tx.execute(
                    "INSERT INTO savings_goals(id, title, target_cents, created_at) VALUES (?1, ?2, ?3, ?4)",
                    params![
                        created_gid,
                        "Akiba (Imerejeshwa)",
                        l.amount_cents.max(0),
                        l.date_iso
                    ],
                )
                .map_err(|e| e.to_string())?;
                created_gid
            };
            let mapped_linked = l.linked_txn_id.and_then(|old| txn_id_remap.get(&old).copied());
            let ch = if l.channel.trim().is_empty() {
                "M-Pesa"
            } else {
                l.channel.trim()
            };
            tx.execute(
                "INSERT INTO savings_logs(id, goal_id, is_deposit, amount_cents, note, date_iso, channel, is_external, linked_txn_id)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9)",
                params![
                    new_id,
                    gid,
                    if l.is_deposit { 1 } else { 0 },
                    l.amount_cents.max(0),
                    l.note,
                    l.date_iso,
                    ch,
                    if l.is_external { 1 } else { 0 },
                    mapped_linked
                ],
            )
            .map_err(|e| e.to_string())?;
        }

        // 7. Network Fees
        for (idx, f) in bundle.network_fees.iter().enumerate() {
            let new_id = (idx as i64) + 1;
            let mapped_linked = f.linked_txn_id.and_then(|old| txn_id_remap.get(&old).copied());
            tx.execute(
                "INSERT INTO network_fees(id, channel, fee_cents, note, date_iso, linked_txn_id)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6)",
                params![
                    new_id,
                    f.channel,
                    f.fee_cents.max(0),
                    f.note,
                    f.date_iso,
                    mapped_linked
                ],
            )
            .map_err(|e| e.to_string())?;
        }

        // Reset autoincrement counters cleanly to max inserted IDs
        let _ = tx.execute_batch(
            "DELETE FROM sqlite_sequence;
             INSERT INTO sqlite_sequence(name, seq) SELECT 'transactions', COALESCE(MAX(id), 0) FROM transactions;
             INSERT INTO sqlite_sequence(name, seq) SELECT 'pending_transactions', COALESCE(MAX(id), 0) FROM pending_transactions;
             INSERT INTO sqlite_sequence(name, seq) SELECT 'bills', COALESCE(MAX(id), 0) FROM bills;
             INSERT INTO sqlite_sequence(name, seq) SELECT 'invoices', COALESCE(MAX(id), 0) FROM invoices;
             INSERT INTO sqlite_sequence(name, seq) SELECT 'invoice_items', COALESCE(MAX(id), 0) FROM invoice_items;
             INSERT INTO sqlite_sequence(name, seq) SELECT 'savings_goals', COALESCE(MAX(id), 0) FROM savings_goals;
             INSERT INTO sqlite_sequence(name, seq) SELECT 'savings_logs', COALESCE(MAX(id), 0) FROM savings_logs;
             INSERT INTO sqlite_sequence(name, seq) SELECT 'network_fees', COALESCE(MAX(id), 0) FROM network_fees;
             INSERT INTO sqlite_sequence(name, seq) SELECT 'categories', COALESCE(MAX(id), 0) FROM categories;",
        );

        tx.commit().map_err(|e| e.to_string())?;

        let safe_currency = if bundle.currency.trim().is_empty() {
            "TZS"
        } else {
            bundle.currency.trim()
        };
        self.set_pref("currency", safe_currency)
            .map_err(|e| e.to_string())?;
        let _ = self.save_profile(&bundle.business_profile);

        Ok(RestoreSummary {
            transactions: bundle.transactions.len(),
            bills: bundle.bills.len(),
            invoices: bundle.invoices.len(),
            pending: bundle.pending_transactions.len(),
            savings_goals: actual_goals,
            savings_logs: bundle.savings_logs.len(),
            network_fees: bundle.network_fees.len(),
        })
    }

    pub fn export_transactions_csv(txns: &[TxnRecord], currency: &str) -> String {
        let mut out =
            String::from("Date,Flow,Type,Channel,Category,Party,Household,Reference,Amount,Currency,Note\n");
        for t in txns {
            let kind = if t.is_income { "Income" } else { "Expense" };
            let major = (t.amount_cents as f64) / 100.0;
            out.push_str(&format!(
                "{},{},{},{},{},{},{},{},{:.2},{},{}\n",
                csv_escape(&t.date_iso),
                csv_escape(&t.flow_kind),
                kind,
                csv_escape(&t.channel),
                csv_escape(&t.category),
                csv_escape(&t.party),
                if t.is_household { "Yes" } else { "No" },
                csv_escape(&t.reference),
                major,
                csv_escape(currency),
                csv_escape(&t.note)
            ));
        }
        out
    }

    pub fn export_category_analytics_csv(
        rows: &[(String, bool, i64, usize)],
        currency: &str,
    ) -> String {
        let mut out = String::from("Category,Type,Entries,Total,Currency\n");
        for (cat, is_inc, total_cents, count) in rows {
            out.push_str(&format!(
                "{},{},{},{:.2},{}\n",
                csv_escape(cat),
                if *is_inc { "Income" } else { "Expense" },
                count,
                (*total_cents as f64) / 100.0,
                csv_escape(currency)
            ));
        }
        out
    }

    pub fn export_invoice_html(
        inv: &InvoiceRecord,
        profile: &BusinessProfile,
        currency: &str,
    ) -> String {
        let biz = if profile.business_name.trim().is_empty() {
            "VaultLedger"
        } else {
            profile.business_name.trim()
        };
        let fmt = |c: i64| format!("{currency} {:.2}", (c as f64) / 100.0);
        let mut lines_html = String::new();
        if !inv.items.is_empty() {
            for it in &inv.items {
                let tag = if it.is_labour { "Labour / Ufundi" } else { "Item / Bidhaa" };
                lines_html.push_str(&format!(
                    "<tr><td>{} <small style='color:#64748b'>({})</small></td><td class='r'>{:.2}</td><td class='r'>{}</td><td class='r'>{}</td></tr>",
                    html_escape(&it.description),
                    tag,
                    it.quantity,
                    fmt(it.unit_price_cents),
                    fmt(it.line_total_cents()),
                ));
            }
        } else {
            if inv.subtotal_cents > 0 {
                lines_html.push_str(&format!(
                    "<tr><td>Goods / Services Subtotal</td><td class='r'>1</td><td class='r'>{}</td><td class='r'>{}</td></tr>",
                    fmt(inv.subtotal_cents),
                    fmt(inv.subtotal_cents),
                ));
            }
            if inv.labour_cents > 0 {
                lines_html.push_str(&format!(
                    "<tr><td>Labour / Installation Charge</td><td class='r'>1</td><td class='r'>{}</td><td class='r'>{}</td></tr>",
                    fmt(inv.labour_cents),
                    fmt(inv.labour_cents),
                ));
            }
        }
        let vat_cents = ((inv.subtotal_cents + inv.labour_cents - inv.discount_cents).max(0) as f64
            * (inv.vat_rate_pct / 100.0))
            .round() as i64;
        format!(
            "<!doctype html><html><head><meta charset='utf-8'><title>{}</title>\
            <style>body{{font-family:Segoe UI,sans-serif;max-width:760px;margin:40px auto;color:#0f172a}}\
            table{{width:100%;border-collapse:collapse;margin-top:20px}}td,th{{border-bottom:1px solid #e2e8f0;padding:10px;text-align:left}}\
            th{{background:#f8fafc;color:#475569;font-size:12px;text-transform:uppercase}}\
            .r{{text-align:right}}.tot{{font-size:18px;font-weight:700;background:#fff1f2;color:#9e1938}}</style></head><body>\
            <div style='background:#1f2127;color:#fff;padding:24px;border-radius:14px'>\
            <h1 style='margin:0'>{}</h1><p style='margin:6px 0 0;color:#cbd5e1'>{} · {} · {}</p></div>\
            <h2>Invoice {}</h2><p>Customer: <b>{}</b> | Issued: {} | Due: {}</p>\
            <table><tr><th>Description</th><th class='r'>Qty</th><th class='r'>Unit Price</th><th class='r'>Amount</th></tr>\
            {}\
            <tr><td colspan='3'>Subtotal (Goods + Labour)</td><td class='r'>{}</td></tr>\
            <tr><td colspan='3'>Discount</td><td class='r'>-{}</td></tr>\
            <tr><td colspan='3'>VAT ({:.1}%)</td><td class='r'>{}</td></tr>\
            <tr class='tot'><td colspan='3'>Total</td><td class='r'>{}</td></tr>\
            <tr><td colspan='3'>Paid</td><td class='r'>{}</td></tr>\
            <tr><td colspan='3'>Balance Due</td><td class='r'><b>{}</b></td></tr></table>\
            <p style='margin-top:24px;color:#475569'>{}</p></body></html>",
            html_escape(&inv.number),
            html_escape(biz),
            html_escape(&profile.phone),
            html_escape(&profile.email),
            html_escape(&profile.address),
            html_escape(&inv.number),
            html_escape(&inv.customer),
            html_escape(&inv.issue_date),
            html_escape(&inv.due_date),
            lines_html,
            fmt(inv.subtotal_cents + inv.labour_cents),
            fmt(inv.discount_cents),
            inv.vat_rate_pct,
            fmt(vat_cents),
            fmt(inv.total_cents),
            fmt(inv.paid_cents),
            fmt(inv.balance_cents()),
            html_escape(&inv.notes)
        )
    }

    pub fn checkpoint_wal(&self) -> SqlResult<()> {
        self.conn.execute_batch("PRAGMA wal_checkpoint(TRUNCATE); ANALYZE;")
    }
}

fn csv_escape(s: &str) -> String {
    let clean = s.replace('"', "\"\"");
    if clean.contains(',') || clean.contains('"') || clean.contains('\n') {
        format!("\"{clean}\"")
    } else {
        clean
    }
}

fn html_escape(s: &str) -> String {
    s.replace('&', "&amp;")
        .replace('<', "&lt;")
        .replace('>', "&gt;")
        .replace('"', "&quot;")
}

fn default_db_path() -> PathBuf {
    if let Some(proj) = ProjectDirs::from("tz", "mengidata", "VaultLedger") {
        proj.data_local_dir().join("vaultledger.sqlite")
    } else {
        PathBuf::from("vaultledger.sqlite")
    }
}
