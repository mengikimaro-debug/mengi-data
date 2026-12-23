use std::fs;
use std::path::{Path, PathBuf};

use chrono::Local;
use directories::ProjectDirs;
use rusqlite::{params, Connection, Result as SqlResult};

use crate::models::{
    AppLanguage, BackupBundle, BillRecord, DesktopThemeMode, InvoiceRecord, NetworkFeeRecord,
    SavingsGoal, SavingsLogRecord, TxnRecord,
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
                is_household INTEGER NOT NULL DEFAULT 0
            );
            CREATE INDEX IF NOT EXISTS idx_txn_date ON transactions(date_iso);
            CREATE INDEX IF NOT EXISTS idx_txn_channel ON transactions(channel);

            CREATE TABLE IF NOT EXISTS bills (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                payee TEXT NOT NULL,
                category TEXT NOT NULL,
                amount_cents INTEGER NOT NULL,
                due_date TEXT NOT NULL,
                paid INTEGER NOT NULL DEFAULT 0,
                paid_date TEXT NOT NULL DEFAULT '',
                is_household INTEGER NOT NULL DEFAULT 0,
                channel TEXT NOT NULL DEFAULT 'M-Pesa'
            );
            CREATE INDEX IF NOT EXISTS idx_bills_due ON bills(due_date);

            CREATE TABLE IF NOT EXISTS invoices (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                number TEXT NOT NULL,
                customer TEXT NOT NULL,
                subtotal_cents INTEGER NOT NULL,
                discount_cents INTEGER NOT NULL DEFAULT 0,
                vat_rate_pct REAL NOT NULL DEFAULT 0.0,
                total_cents INTEGER NOT NULL,
                paid_cents INTEGER NOT NULL DEFAULT 0,
                issue_date TEXT NOT NULL,
                due_date TEXT NOT NULL DEFAULT ''
            );
            CREATE INDEX IF NOT EXISTS idx_inv_issue ON invoices(issue_date);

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
                FOREIGN KEY(goal_id) REFERENCES savings_goals(id) ON DELETE CASCADE
            );
            CREATE INDEX IF NOT EXISTS idx_slogs_date ON savings_logs(date_iso);

            CREATE TABLE IF NOT EXISTS network_fees (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                channel TEXT NOT NULL,
                fee_cents INTEGER NOT NULL,
                note TEXT NOT NULL,
                date_iso TEXT NOT NULL
            );
            CREATE INDEX IF NOT EXISTS idx_fees_date ON network_fees(date_iso);
            "#,
        )?;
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

    pub fn list_transactions(&self) -> SqlResult<Vec<TxnRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, is_income, amount_cents, category, party, channel, note, date_iso, is_household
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
            })
        })?;
        rows.collect()
    }

    pub fn add_transaction(&self, txn: &TxnRecord) -> SqlResult<i64> {
        self.conn.execute(
            "INSERT INTO transactions(is_income, amount_cents, category, party, channel, note, date_iso, is_household)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8)",
            params![
                if txn.is_income { 1 } else { 0 },
                txn.amount_cents.max(0),
                txn.category,
                txn.party,
                txn.channel,
                txn.note,
                txn.date_iso,
                if txn.is_household { 1 } else { 0 }
            ],
        )?;
        Ok(self.conn.last_insert_rowid())
    }

    pub fn delete_transaction(&self, id: i64) -> SqlResult<()> {
        self.conn
            .execute("DELETE FROM transactions WHERE id = ?1", params![id])?;
        Ok(())
    }

    pub fn list_bills(&self) -> SqlResult<Vec<BillRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, payee, category, amount_cents, due_date, paid, paid_date, is_household, channel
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
            })
        })?;
        rows.collect()
    }

    pub fn add_bill(&self, bill: &BillRecord) -> SqlResult<i64> {
        self.conn.execute(
            "INSERT INTO bills(payee, category, amount_cents, due_date, paid, paid_date, is_household, channel)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8)",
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
        self.conn.execute(
            "UPDATE bills SET paid = ?1, paid_date = ?2 WHERE id = ?3",
            params![if paid { 1 } else { 0 }, paid_date, id],
        )?;
        Ok(())
    }

    pub fn delete_bill(&self, id: i64) -> SqlResult<()> {
        self.conn
            .execute("DELETE FROM bills WHERE id = ?1", params![id])?;
        Ok(())
    }

    pub fn list_invoices(&self) -> SqlResult<Vec<InvoiceRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, number, customer, subtotal_cents, discount_cents, vat_rate_pct, total_cents, paid_cents, issue_date, due_date
             FROM invoices ORDER BY issue_date DESC, id DESC",
        )?;
        let rows = stmt.query_map([], |r| {
            Ok(InvoiceRecord {
                id: r.get(0)?,
                number: r.get(1)?,
                customer: r.get(2)?,
                subtotal_cents: r.get(3)?,
                discount_cents: r.get(4)?,
                vat_rate_pct: r.get(5)?,
                total_cents: r.get(6)?,
                paid_cents: r.get(7)?,
                issue_date: r.get(8)?,
                due_date: r.get(9)?,
            })
        })?;
        rows.collect()
    }

    pub fn add_invoice(&self, inv: &InvoiceRecord) -> SqlResult<i64> {
        self.conn.execute(
            "INSERT INTO invoices(number, customer, subtotal_cents, discount_cents, vat_rate_pct, total_cents, paid_cents, issue_date, due_date)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9)",
            params![
                inv.number,
                inv.customer,
                inv.subtotal_cents.max(0),
                inv.discount_cents.max(0),
                inv.vat_rate_pct.clamp(0.0, 100.0),
                inv.total_cents.max(0),
                inv.paid_cents.clamp(0, inv.total_cents.max(0)),
                inv.issue_date,
                inv.due_date
            ],
        )?;
        Ok(self.conn.last_insert_rowid())
    }

    pub fn mark_invoice_paid(&self, id: i64, total_cents: i64) -> SqlResult<()> {
        self.conn.execute(
            "UPDATE invoices SET paid_cents = ?1 WHERE id = ?2",
            params![total_cents.max(0), id],
        )?;
        Ok(())
    }

    pub fn delete_invoice(&self, id: i64) -> SqlResult<()> {
        self.conn
            .execute("DELETE FROM invoices WHERE id = ?1", params![id])?;
        Ok(())
    }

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
            "SELECT id, goal_id, is_deposit, amount_cents, note, date_iso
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
            })
        })?;
        rows.collect()
    }

    pub fn add_savings_log(&self, log: &SavingsLogRecord) -> SqlResult<i64> {
        self.conn.execute(
            "INSERT INTO savings_logs(goal_id, is_deposit, amount_cents, note, date_iso)
             VALUES (?1, ?2, ?3, ?4, ?5)",
            params![
                log.goal_id,
                if log.is_deposit { 1 } else { 0 },
                log.amount_cents.max(0),
                log.note,
                log.date_iso
            ],
        )?;
        Ok(self.conn.last_insert_rowid())
    }

    pub fn list_network_fees(&self) -> SqlResult<Vec<NetworkFeeRecord>> {
        let mut stmt = self.conn.prepare(
            "SELECT id, channel, fee_cents, note, date_iso
             FROM network_fees ORDER BY date_iso DESC, id DESC",
        )?;
        let rows = stmt.query_map([], |r| {
            Ok(NetworkFeeRecord {
                id: r.get(0)?,
                channel: r.get(1)?,
                fee_cents: r.get(2)?,
                note: r.get(3)?,
                date_iso: r.get(4)?,
            })
        })?;
        rows.collect()
    }

    pub fn add_network_fee(&self, fee: &NetworkFeeRecord) -> SqlResult<i64> {
        self.conn.execute(
            "INSERT INTO network_fees(channel, fee_cents, note, date_iso)
             VALUES (?1, ?2, ?3, ?4)",
            params![fee.channel, fee.fee_cents.max(0), fee.note, fee.date_iso],
        )?;
        Ok(self.conn.last_insert_rowid())
    }

    pub fn delete_network_fee(&self, id: i64) -> SqlResult<()> {
        self.conn
            .execute("DELETE FROM network_fees WHERE id = ?1", params![id])?;
        Ok(())
    }

    pub fn export_backup_json(&self, currency: &str) -> Result<String, String> {
        let bundle = BackupBundle {
            version: env!("CARGO_PKG_VERSION").to_string(),
            exported_at: Local::now().format("%Y-%m-%d %H:%M:%S").to_string(),
            currency: currency.to_string(),
            transactions: self.list_transactions().map_err(|e| e.to_string())?,
            bills: self.list_bills().map_err(|e| e.to_string())?,
            invoices: self.list_invoices().map_err(|e| e.to_string())?,
            savings_goals: self.list_savings_goals().map_err(|e| e.to_string())?,
            savings_logs: self.list_savings_logs().map_err(|e| e.to_string())?,
            network_fees: self.list_network_fees().map_err(|e| e.to_string())?,
        };
        serde_json::to_string_pretty(&bundle).map_err(|e| e.to_string())
    }

    pub fn import_backup_json(&mut self, json: &str) -> Result<(), String> {
        let bundle: BackupBundle = serde_json::from_str(json).map_err(|e| e.to_string())?;
        let tx = self.conn.transaction().map_err(|e| e.to_string())?;
        tx.execute_batch(
            "DELETE FROM savings_logs;
             DELETE FROM savings_goals;
             DELETE FROM network_fees;
             DELETE FROM invoices;
             DELETE FROM bills;
             DELETE FROM transactions;",
        )
        .map_err(|e| e.to_string())?;

        for t in &bundle.transactions {
            tx.execute(
                "INSERT INTO transactions(id, is_income, amount_cents, category, party, channel, note, date_iso, is_household)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9)",
                params![
                    t.id,
                    if t.is_income { 1 } else { 0 },
                    t.amount_cents.max(0),
                    t.category,
                    t.party,
                    t.channel,
                    t.note,
                    t.date_iso,
                    if t.is_household { 1 } else { 0 }
                ],
            )
            .map_err(|e| e.to_string())?;
        }
        for b in &bundle.bills {
            tx.execute(
                "INSERT INTO bills(id, payee, category, amount_cents, due_date, paid, paid_date, is_household, channel)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9)",
                params![
                    b.id,
                    b.payee,
                    b.category,
                    b.amount_cents.max(0),
                    b.due_date,
                    if b.paid { 1 } else { 0 },
                    b.paid_date,
                    if b.is_household { 1 } else { 0 },
                    b.channel
                ],
            )
            .map_err(|e| e.to_string())?;
        }
        for inv in &bundle.invoices {
            tx.execute(
                "INSERT INTO invoices(id, number, customer, subtotal_cents, discount_cents, vat_rate_pct, total_cents, paid_cents, issue_date, due_date)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10)",
                params![
                    inv.id,
                    inv.number,
                    inv.customer,
                    inv.subtotal_cents.max(0),
                    inv.discount_cents.max(0),
                    inv.vat_rate_pct,
                    inv.total_cents.max(0),
                    inv.paid_cents.max(0),
                    inv.issue_date,
                    inv.due_date
                ],
            )
            .map_err(|e| e.to_string())?;
        }
        for g in &bundle.savings_goals {
            tx.execute(
                "INSERT INTO savings_goals(id, title, target_cents, created_at) VALUES (?1, ?2, ?3, ?4)",
                params![g.id, g.title, g.target_cents.max(0), g.created_at],
            )
            .map_err(|e| e.to_string())?;
        }
        for l in &bundle.savings_logs {
            tx.execute(
                "INSERT INTO savings_logs(id, goal_id, is_deposit, amount_cents, note, date_iso)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6)",
                params![
                    l.id,
                    l.goal_id,
                    if l.is_deposit { 1 } else { 0 },
                    l.amount_cents.max(0),
                    l.note,
                    l.date_iso
                ],
            )
            .map_err(|e| e.to_string())?;
        }
        for f in &bundle.network_fees {
            tx.execute(
                "INSERT INTO network_fees(id, channel, fee_cents, note, date_iso)
                 VALUES (?1, ?2, ?3, ?4, ?5)",
                params![f.id, f.channel, f.fee_cents.max(0), f.note, f.date_iso],
            )
            .map_err(|e| e.to_string())?;
        }
        tx.commit().map_err(|e| e.to_string())?;
        self.set_pref("currency", &bundle.currency).map_err(|e| e.to_string())?;
        Ok(())
    }

    pub fn export_transactions_csv(
        txns: &[TxnRecord],
        currency: &str,
    ) -> String {
        let mut out = String::from("Date,Type,Channel,Category,Party,Household,Amount,Currency,Note\n");
        for t in txns {
            let kind = if t.is_income { "Income" } else { "Expense" };
            let major = (t.amount_cents as f64) / 100.0;
            out.push_str(&format!(
                "{},{},{},{},{},{},{:.2},{},{}\n",
                csv_escape(&t.date_iso),
                kind,
                csv_escape(&t.channel),
                csv_escape(&t.category),
                csv_escape(&t.party),
                if t.is_household { "Yes" } else { "No" },
                major,
                csv_escape(currency),
                csv_escape(&t.note)
            ));
        }
        out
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

fn default_db_path() -> PathBuf {
    if let Some(proj) = ProjectDirs::from("tz", "mengidata", "VaultLedger") {
        proj.data_local_dir().join("vaultledger.sqlite")
    } else {
        PathBuf::from("vaultledger.sqlite")
    }
}
