#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

mod app;
mod compat_backup;
mod health;
mod models;
mod motion;
mod storage;
mod theme;
mod ui_health;
mod ui_kit;
mod updater;
mod views;

use std::sync::Arc;

use app::VaultLedgerApp;

pub const WINDOWS_APP_USER_MODEL_ID: &str = "MengiData.VaultLedger.Desktop";

#[cfg(target_os = "windows")]
fn set_windows_app_user_model_id() {
    #[link(name = "shell32")]
    extern "system" {
        fn SetCurrentProcessExplicitAppUserModelID(app_id: *const u16) -> i32;
    }
    let wide: Vec<u16> = WINDOWS_APP_USER_MODEL_ID
        .encode_utf16()
        .chain(std::iter::once(0))
        .collect();
    unsafe {
        let _ = SetCurrentProcessExplicitAppUserModelID(wide.as_ptr());
    }
}

fn main() -> eframe::Result<()> {
    #[cfg(target_os = "windows")]
    set_windows_app_user_model_id();

    let native_options = eframe::NativeOptions {
        viewport: egui::ViewportBuilder::default()
            .with_title("VaultLedger")
            .with_app_id(WINDOWS_APP_USER_MODEL_ID)
            .with_icon(Arc::new(ui_kit::app_viewport_icon()))
            .with_inner_size([1320.0, 840.0])
            .with_min_inner_size([960.0, 640.0]),
        ..Default::default()
    };

    eframe::run_native(
        "VaultLedger",
        native_options,
        Box::new(|cc| Ok(Box::new(VaultLedgerApp::new(cc)))),
    )
}
