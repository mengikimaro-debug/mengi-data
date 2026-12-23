#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

mod app;
mod compat_backup;
mod health;
mod models;
mod motion;
mod storage;
mod theme;
mod ui_health;
mod views;

use app::VaultLedgerApp;

fn main() -> eframe::Result<()> {
    let native_options = eframe::NativeOptions {
        viewport: egui::ViewportBuilder::default()
            .with_title("VaultLedger")
            .with_inner_size([1240.0, 800.0])
            .with_min_inner_size([920.0, 620.0]),
        ..Default::default()
    };

    eframe::run_native(
        "VaultLedger",
        native_options,
        Box::new(|cc| Ok(Box::new(VaultLedgerApp::new(cc)))),
    )
}
