# VaultLedger — Windows 11 x64 (Rust Native)

Native desktop build powered directly by `vaultledger_core` (`../rust_core`) + `eframe`/`egui` + bundled SQLite (`rusqlite` WAL).

## Build on Windows 11 x64

```powershell
# 1. Install Rust (https://rustup.rs) with x86_64-pc-windows-msvc
cd rust_core
cargo test

cd ..\windows_desktop
cargo build --release
```

Output executable:
`windows_desktop\target\release\VaultLedger.exe`

## Automated Build (GitHub Actions)

Push to GitHub and run the **Build Windows x64 EXE** workflow (`.github/workflows/build-windows-exe.yml`) to download `VaultLedger-Windows-x64.exe` as an artifact.

## Included Modules

- Dashboard (Hero Wallet Card + Redesigned 37-tick Business Health Dial)
- Wallet (6 channels + Rust SMS/Alert Paste Parser)
- Transactions (strict single-month isolation: Day / Week / Month / Past Months)
- Bills, Invoices (VAT/Discount math via `vaultledger_core`), Savings, Network Fees
- Settings (Swahili / English, Dark 60/30/10 & Light Mode, CSV export, JSON Backup/Restore, SQLite WAL Checkpoint)

## Android-Only Notes

Windows 11 cannot run background Android SMS listeners (`NotificationListenerService`), Device Admin Uninstall Guard, or Android All Files Access. On Windows, Bank/Mobile Money alerts can be pasted into the Wallet SMS parser backed by `vaultledger_core::parse_alert`.
