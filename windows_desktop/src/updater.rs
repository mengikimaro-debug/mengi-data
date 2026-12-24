use std::path::PathBuf;
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::mpsc::{self, Receiver};
use std::sync::Arc;
use std::time::{SystemTime, UNIX_EPOCH};

use serde::Deserialize;

use crate::models::{tr, AppLanguage};

pub const RELEASES_LATEST_URL: &str =
    "https://github.com/mengikimaro-debug/mengi-data/releases/latest";
const RELEASES_API_URL: &str =
    "https://api.github.com/repos/mengikimaro-debug/mengi-data/releases/latest";
const RELEASES_LIST_API_URL: &str =
    "https://api.github.com/repos/mengikimaro-debug/mengi-data/releases?per_page=8";

#[derive(Debug, Clone)]
pub struct ReleaseInfo {
    pub tag: String,
    pub version: String,
    pub name: String,
    pub published_at: String,
    pub notes: String,
    pub notes_lines: Vec<String>,
    pub html_url: String,
    pub download_url: Option<String>,
    pub asset_name: Option<String>,
    pub asset_size_bytes: u64,
    pub is_installer: bool,
}

#[derive(Debug, Clone)]
pub struct DownloadedAsset {
    pub path: PathBuf,
    pub tag: String,
    pub is_installer: bool,
}

#[derive(Debug, Clone)]
pub enum UpdateEvent {
    Checked(Result<ReleaseInfo, String>, bool),
    Progress { downloaded: u64, total: u64, speed_bps: u64 },
    Downloaded(Result<DownloadedAsset, String>),
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum UpdateStage {
    Idle,
    Checking,
    UpToDate,
    Available,
    Downloading,
    ReadyToInstall,
    Failed,
}

pub struct UpdaterState {
    pub stage: UpdateStage,
    pub status_text: String,
    pub release: Option<ReleaseInfo>,
    pub downloaded: Option<DownloadedAsset>,
    pub dl_bytes: u64,
    pub dl_total_bytes: u64,
    pub dl_speed_bps: u64,
    pub last_checked_epoch: Option<u64>,
    pub cache_bytes: u64,
    pub cancel_flag: Option<Arc<AtomicBool>>,
    pub rx: Option<Receiver<UpdateEvent>>,
    pub startup_checked: bool,
}

impl Default for UpdaterState {
    fn default() -> Self {
        Self {
            stage: UpdateStage::Idle,
            status_text: String::new(),
            release: None,
            downloaded: None,
            dl_bytes: 0,
            dl_total_bytes: 0,
            dl_speed_bps: 0,
            last_checked_epoch: None,
            cache_bytes: update_cache_bytes(),
            cancel_flag: None,
            rx: None,
            startup_checked: false,
        }
    }
}

impl UpdaterState {
    pub fn is_busy(&self) -> bool {
        self.rx.is_some()
            && matches!(self.stage, UpdateStage::Checking | UpdateStage::Downloading)
    }

    pub fn has_newer_update(&self) -> bool {
        matches!(
            self.stage,
            UpdateStage::Available | UpdateStage::Downloading | UpdateStage::ReadyToInstall
        )
    }

    pub fn download_fraction(&self) -> f32 {
        if self.dl_total_bytes > 0 {
            (self.dl_bytes as f32 / self.dl_total_bytes as f32).clamp(0.0, 1.0)
        } else if self.stage == UpdateStage::ReadyToInstall {
            1.0
        } else {
            0.0
        }
    }

    pub fn eta_seconds(&self) -> u64 {
        if self.dl_speed_bps == 0 || self.dl_total_bytes <= self.dl_bytes {
            return 0;
        }
        (self.dl_total_bytes - self.dl_bytes) / self.dl_speed_bps.max(1)
    }

    pub fn format_last_checked(&self, lang: AppLanguage) -> String {
        let Some(ts) = self.last_checked_epoch else {
            return tr(lang, "Bado haijakaguliwa", "Never checked").to_string();
        };
        let now = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .map(|d| d.as_secs())
            .unwrap_or(ts);
        let delta = now.saturating_sub(ts);
        let mins = delta / 60;
        let hours = delta / 3600;
        if mins < 1 {
            tr(lang, "Sasa hivi", "Just now").to_string()
        } else if mins < 60 {
            if lang == AppLanguage::Sw {
                format!("Dakika {mins} zilizopita")
            } else {
                format!("{mins}m ago")
            }
        } else if hours < 24 {
            if lang == AppLanguage::Sw {
                format!("Saa {hours} zilizopita")
            } else {
                format!("{hours}h ago")
            }
        } else {
            let days = hours / 24;
            if lang == AppLanguage::Sw {
                format!("Siku {days} zilizopita")
            } else {
                format!("{days}d ago")
            }
        }
    }

    pub fn cancel(&mut self, lang: AppLanguage) {
        if let Some(flag) = &self.cancel_flag {
            flag.store(true, Ordering::Relaxed);
        }
        self.cancel_flag = None;
        self.rx = None;
        self.dl_speed_bps = 0;
        if self.release.is_some()
            && self
                .release
                .as_ref()
                .map(|r| is_newer_version(&r.version, env!("CARGO_PKG_VERSION")))
                .unwrap_or(false)
        {
            self.stage = UpdateStage::Available;
            self.status_text = tr(lang, "Upakuaji umesitishwa", "Download cancelled").to_string();
        } else {
            self.stage = UpdateStage::Idle;
            self.status_text.clear();
        }
    }

    pub fn clear_cache(&mut self, lang: AppLanguage) -> Result<u64, String> {
        let freed = clear_updates_cache()?;
        self.downloaded = None;
        self.cache_bytes = update_cache_bytes();
        if self.stage == UpdateStage::ReadyToInstall {
            self.stage = if self.release.is_some()
                && self
                    .release
                    .as_ref()
                    .map(|r| is_newer_version(&r.version, env!("CARGO_PKG_VERSION")))
                    .unwrap_or(false)
            {
                UpdateStage::Available
            } else {
                UpdateStage::UpToDate
            };
        }
        self.status_text = format!(
            "{}: {}",
            tr(lang, "Cache imesafishwa", "Cache cleared"),
            format_bytes_mb(freed)
        );
        Ok(freed)
    }

    pub fn start_check(&mut self, ctx: &egui::Context, lang: AppLanguage, silent_startup: bool) {
        if self.rx.is_some() {
            return;
        }
        let (tx, rx) = mpsc::channel();
        self.rx = Some(rx);
        self.stage = UpdateStage::Checking;
        if !silent_startup {
            self.status_text = tr(
                lang,
                "Inakagua toleo jipya GitHub...",
                "Checking GitHub Releases...",
            )
            .to_string();
        }
        let ctx_clone = ctx.clone();
        std::thread::spawn(move || {
            let res = fetch_latest_release();
            let _ = tx.send(UpdateEvent::Checked(res, silent_startup));
            ctx_clone.request_repaint();
        });
    }

    pub fn start_download(&mut self, ctx: &egui::Context, lang: AppLanguage) {
        if self.rx.is_some() {
            return;
        }
        let Some(rel) = self.release.clone() else {
            return;
        };
        let Some(url) = rel.download_url.clone() else {
            self.stage = UpdateStage::Failed;
            self.status_text = tr(
                lang,
                "Hakuna faili la Windows (.exe) kwenye toleo hili bado. Tumia 'Fungua Releases'.",
                "No Windows .exe asset found in this release yet. Use 'Open Releases'.",
            )
            .to_string();
            return;
        };
        let asset_name = rel
            .asset_name
            .clone()
            .unwrap_or_else(|| format!("VaultLedger_Setup_{}.exe", rel.tag));

        let (tx, rx) = mpsc::channel();
        let cancel_flag = Arc::new(AtomicBool::new(false));
        self.rx = Some(rx);
        self.cancel_flag = Some(Arc::clone(&cancel_flag));
        self.stage = UpdateStage::Downloading;
        self.dl_bytes = 0;
        self.dl_speed_bps = 0;
        self.dl_total_bytes = rel.asset_size_bytes;
        self.status_text = format!(
            "{} {}...",
            tr(lang, "Inapakua", "Downloading"),
            asset_name
        );
        let tag = rel.tag.clone();
        let is_installer = rel.is_installer;
        let expected_size = rel.asset_size_bytes;
        let ctx_clone = ctx.clone();
        std::thread::spawn(move || {
            let res = download_release_asset(
                &url,
                &asset_name,
                &tag,
                is_installer,
                expected_size,
                &cancel_flag,
                &tx,
                &ctx_clone,
            );
            if !cancel_flag.load(Ordering::Relaxed) {
                let _ = tx.send(UpdateEvent::Downloaded(res));
                ctx_clone.request_repaint();
            }
        });
    }

    pub fn poll(&mut self, lang: AppLanguage) {
        let mut events = Vec::new();
        if let Some(rx) = &self.rx {
            while let Ok(ev) = rx.try_recv() {
                events.push(ev);
            }
        }
        if events.is_empty() {
            return;
        }
        for ev in events {
            match ev {
                UpdateEvent::Progress {
                    downloaded,
                    total,
                    speed_bps,
                } => {
                    self.dl_bytes = downloaded;
                    if total > 0 {
                        self.dl_total_bytes = total;
                    }
                    self.dl_speed_bps = speed_bps;
                }
                UpdateEvent::Checked(Ok(rel), silent_startup) => {
                    self.rx = None;
                    self.cancel_flag = None;
                    self.last_checked_epoch = SystemTime::now()
                        .duration_since(UNIX_EPOCH)
                        .ok()
                        .map(|d| d.as_secs());
                    let current_ver = env!("CARGO_PKG_VERSION");
                    let newer = is_newer_version(&rel.version, current_ver);
                    self.release = Some(rel.clone());
                    if newer {
                        self.stage = UpdateStage::Available;
                        self.status_text = format!(
                            "{}: {}",
                            tr(lang, "Toleo jipya lipo", "New update available"),
                            rel.tag
                        );
                    } else {
                        self.stage = UpdateStage::UpToDate;
                        self.status_text = if silent_startup {
                            String::new()
                        } else {
                            format!(
                                "{} (v{})",
                                tr(lang, "Unatumia toleo la kisasa zaidi", "You are up to date"),
                                current_ver
                            )
                        };
                    }
                }
                UpdateEvent::Checked(Err(err), silent_startup) => {
                    self.rx = None;
                    self.cancel_flag = None;
                    self.last_checked_epoch = SystemTime::now()
                        .duration_since(UNIX_EPOCH)
                        .ok()
                        .map(|d| d.as_secs());
                    if silent_startup {
                        self.stage = UpdateStage::Idle;
                        self.status_text.clear();
                    } else {
                        self.stage = UpdateStage::Failed;
                        self.status_text = format!(
                            "{}: {}",
                            tr(lang, "Imeshindwa kukagua", "Check failed"),
                            err
                        );
                    }
                }
                UpdateEvent::Downloaded(Ok(asset)) => {
                    self.rx = None;
                    self.cancel_flag = None;
                    self.dl_speed_bps = 0;
                    self.stage = UpdateStage::ReadyToInstall;
                    if self.dl_total_bytes == 0 {
                        self.dl_total_bytes = self.dl_bytes;
                    }
                    self.status_text = format!(
                        "{}: {}",
                        tr(lang, "Update iko tayari kusakinishwa", "Update ready to install"),
                        asset.tag
                    );
                    self.downloaded = Some(asset);
                    self.cache_bytes = update_cache_bytes();
                }
                UpdateEvent::Downloaded(Err(err)) => {
                    self.rx = None;
                    self.cancel_flag = None;
                    self.dl_speed_bps = 0;
                    self.stage = UpdateStage::Failed;
                    self.status_text = format!(
                        "{}: {}",
                        tr(lang, "Upakuaji umeshindwa", "Download failed"),
                        err
                    );
                }
            }
        }
    }
}

#[derive(Deserialize)]
struct GhAsset {
    name: String,
    browser_download_url: String,
    #[serde(default)]
    size: u64,
}

#[derive(Deserialize)]
struct GhRelease {
    tag_name: String,
    #[serde(default)]
    name: String,
    #[serde(default)]
    body: String,
    #[serde(default)]
    published_at: String,
    #[serde(default)]
    html_url: String,
    #[serde(default)]
    draft: bool,
    #[serde(default)]
    prerelease: bool,
    #[serde(default)]
    assets: Vec<GhAsset>,
}

pub fn normalize_version(raw: &str) -> (u64, u64, u64) {
    let cleaned = raw
        .trim()
        .trim_start_matches(['v', 'V'])
        .split(['-', '+'])
        .next()
        .unwrap_or("");
    let mut parts = cleaned
        .split('.')
        .map(|s| s.trim().parse::<u64>().unwrap_or(0));
    (
        parts.next().unwrap_or(0),
        parts.next().unwrap_or(0),
        parts.next().unwrap_or(0),
    )
}

pub fn is_newer_version(remote: &str, current: &str) -> bool {
    normalize_version(remote) > normalize_version(current)
}

pub fn format_bytes_mb(bytes: u64) -> String {
    if bytes == 0 {
        return "0 MB".to_string();
    }
    let mb = (bytes as f64) / (1024.0 * 1024.0);
    if mb >= 1.0 {
        format!("{:.1} MB", mb)
    } else {
        format!("{:.0} KB", (bytes as f64) / 1024.0)
    }
}

pub fn format_speed(bps: u64) -> String {
    if bps == 0 {
        return "--".to_string();
    }
    let mb = (bps as f64) / (1024.0 * 1024.0);
    if mb >= 1.0 {
        format!("{:.1} MB/s", mb)
    } else {
        format!("{:.0} KB/s", (bps as f64) / 1024.0)
    }
}

pub fn format_eta(seconds: u64) -> String {
    if seconds == 0 {
        return "--".to_string();
    }
    let mins = seconds / 60;
    let rem = seconds % 60;
    if mins > 0 {
        format!("{mins}m {rem}s")
    } else {
        format!("{rem}s")
    }
}

pub fn format_release_notes_lines(body: &str) -> Vec<String> {
    body.lines()
        .map(|l| l.trim())
        .filter(|l| !l.is_empty() && !l.starts_with("---"))
        .map(|l| {
            l.trim_start_matches(['#', '*', '-', '•', ' '])
                .replace("**", "")
                .trim()
                .to_string()
        })
        .filter(|l| !l.is_empty())
        .take(12)
        .collect()
}

fn gh_to_release_info(gh: GhRelease) -> Result<ReleaseInfo, String> {
    if gh.tag_name.trim().is_empty() {
        return Err("Empty release tag".into());
    }
    let version = gh
        .tag_name
        .trim()
        .trim_start_matches(['v', 'V'])
        .to_string();

    let mut picked: Option<(&GhAsset, bool)> = None;
    for asset in &gh.assets {
        let low = asset.name.to_ascii_lowercase();
        if low.ends_with(".exe") && (low.contains("setup") || low.contains("installer")) {
            picked = Some((asset, true));
            break;
        }
    }
    if picked.is_none() {
        for asset in &gh.assets {
            let low = asset.name.to_ascii_lowercase();
            if low.ends_with(".exe") && (low.contains("vaultledger") || low.contains("windows")) {
                picked = Some((asset, false));
                break;
            }
        }
    }

    let html_url = if gh.html_url.trim().is_empty() {
        RELEASES_LATEST_URL.to_string()
    } else {
        gh.html_url
    };
    let notes_lines = format_release_notes_lines(&gh.body);

    Ok(ReleaseInfo {
        tag: gh.tag_name,
        version,
        name: gh.name,
        published_at: gh.published_at.chars().take(10).collect(),
        notes: gh.body.lines().take(12).collect::<Vec<_>>().join("\n"),
        notes_lines,
        html_url,
        download_url: picked.map(|(a, _)| a.browser_download_url.clone()),
        asset_name: picked.map(|(a, _)| a.name.clone()),
        asset_size_bytes: picked.map(|(a, _)| a.size).unwrap_or(0),
        is_installer: picked.map(|(_, inst)| inst).unwrap_or(false),
    })
}

fn parse_release_json(raw: &str) -> Result<ReleaseInfo, String> {
    let trimmed = raw.trim_start_matches('\u{FEFF}').trim();
    if trimmed.starts_with('[') {
        let list: Vec<GhRelease> = serde_json::from_str(trimmed).map_err(|e| e.to_string())?;
        if let Some(best) = list
            .iter()
            .filter(|r| !r.draft && !r.prerelease)
            .find(|r| r.assets.iter().any(|a| a.name.to_ascii_lowercase().ends_with(".exe")))
        {
            return gh_to_release_info(GhRelease {
                tag_name: best.tag_name.clone(),
                name: best.name.clone(),
                body: best.body.clone(),
                published_at: best.published_at.clone(),
                html_url: best.html_url.clone(),
                draft: best.draft,
                prerelease: best.prerelease,
                assets: best
                    .assets
                    .iter()
                    .map(|a| GhAsset {
                        name: a.name.clone(),
                        browser_download_url: a.browser_download_url.clone(),
                        size: a.size,
                    })
                    .collect(),
            });
        }
        let first = list
            .into_iter()
            .find(|r| !r.draft)
            .ok_or_else(|| "No published GitHub release found.".to_string())?;
        return gh_to_release_info(first);
    }
    let gh: GhRelease = serde_json::from_str(trimmed).map_err(|e| e.to_string())?;
    gh_to_release_info(gh)
}

pub fn updates_folder() -> PathBuf {
    let base_dir = directories::ProjectDirs::from("tz", "mengidata", "VaultLedger")
        .map(|p| p.data_local_dir().to_path_buf())
        .unwrap_or_else(std::env::temp_dir);
    base_dir.join("updates")
}

// --- Pure Native Windows WinHTTP + ShellExecuteW (Zero terminal / zero PowerShell) ---

#[cfg(target_os = "windows")]
mod win_native {
    use std::ffi::c_void;
    use std::io::Write;
    use std::path::Path;
    use std::ptr::{null, null_mut};
    use std::sync::atomic::{AtomicBool, Ordering};
    use std::sync::mpsc::Sender;
    use std::time::Instant;

    use super::UpdateEvent;

    type HInternet = *mut c_void;

    const WINHTTP_ACCESS_TYPE_DEFAULT_PROXY: u32 = 0;
    const WINHTTP_ACCESS_TYPE_AUTOMATIC_PROXY: u32 = 4;
    const WINHTTP_FLAG_SECURE: u32 = 0x0080_0000;
    const WINHTTP_OPTION_REDIRECT_POLICY: u32 = 88;
    const WINHTTP_OPTION_REDIRECT_POLICY_ALWAYS: u32 = 2;
    const WINHTTP_OPTION_SECURE_PROTOCOLS: u32 = 84;
    const WINHTTP_FLAG_SECURE_PROTOCOL_TLS1_2: u32 = 0x0000_0800;
    const WINHTTP_FLAG_SECURE_PROTOCOL_TLS1_3: u32 = 0x0000_2000;
    const WINHTTP_QUERY_CONTENT_LENGTH: u32 = 5;
    const WINHTTP_QUERY_STATUS_CODE: u32 = 19;
    const WINHTTP_QUERY_FLAG_NUMBER: u32 = 0x2000_0000;
    const WINHTTP_ADDREQ_FLAG_ADD: u32 = 0x2000_0000;
    const WINHTTP_ADDREQ_FLAG_REPLACE: u32 = 0x8000_0000;

    #[link(name = "winhttp")]
    extern "system" {
        fn WinHttpOpen(
            psz_agent_w: *const u16,
            dw_access_type: u32,
            psz_proxy_w: *const u16,
            psz_proxy_bypass_w: *const u16,
            dw_flags: u32,
        ) -> HInternet;
        fn WinHttpConnect(
            h_session: HInternet,
            pswz_server_name: *const u16,
            n_server_port: u16,
            dw_reserved: u32,
        ) -> HInternet;
        fn WinHttpOpenRequest(
            h_connect: HInternet,
            pwsz_verb: *const u16,
            pwsz_object_name: *const u16,
            pwsz_version: *const u16,
            pwsz_referrer: *const u16,
            ppwsz_accept_types: *const *const u16,
            dw_flags: u32,
        ) -> HInternet;
        fn WinHttpSetOption(
            h_internet: HInternet,
            dw_option: u32,
            lp_buffer: *mut c_void,
            dw_buffer_length: u32,
        ) -> i32;
        fn WinHttpAddRequestHeaders(
            h_request: HInternet,
            lpsz_headers: *const u16,
            dw_headers_length: u32,
            dw_modifiers: u32,
        ) -> i32;
        fn WinHttpSendRequest(
            h_request: HInternet,
            lpsz_headers: *const u16,
            dw_headers_length: u32,
            lp_optional: *mut c_void,
            dw_optional_length: u32,
            dw_total_length: u32,
            dw_context: usize,
        ) -> i32;
        fn WinHttpReceiveResponse(h_request: HInternet, lp_reserved: *mut c_void) -> i32;
        fn WinHttpQueryHeaders(
            h_request: HInternet,
            dw_info_level: u32,
            pwsz_name: *const u16,
            lp_buffer: *mut c_void,
            lpdw_buffer_length: *mut u32,
            lpdw_index: *mut u32,
        ) -> i32;
        fn WinHttpQueryDataAvailable(
            h_request: HInternet,
            lpdw_number_of_bytes_available: *mut u32,
        ) -> i32;
        fn WinHttpReadData(
            h_request: HInternet,
            lp_buffer: *mut u8,
            dw_number_of_bytes_to_read: u32,
            lpdw_number_of_bytes_read: *mut u32,
        ) -> i32;
        fn WinHttpCloseHandle(h_internet: HInternet) -> i32;
    }

    #[link(name = "kernel32")]
    extern "system" {
        fn GetLastError() -> u32;
    }

    #[link(name = "shell32")]
    extern "system" {
        fn ShellExecuteW(
            hwnd: *mut c_void,
            lp_operation: *const u16,
            lp_file: *const u16,
            lp_parameters: *const u16,
            lp_directory: *const u16,
            n_show_cmd: i32,
        ) -> isize;
    }

    fn to_wide(s: &str) -> Vec<u16> {
        s.encode_utf16().chain(std::iter::once(0)).collect()
    }

    struct WinHandle(HInternet);
    impl Drop for WinHandle {
        fn drop(&mut self) {
            if !self.0.is_null() {
                unsafe {
                    let _ = WinHttpCloseHandle(self.0);
                }
            }
        }
    }

    fn parse_https_url(raw: &str) -> Result<(bool, String, u16, String), String> {
        let trimmed = raw.trim();
        let (is_https, rest) = if let Some(r) = trimmed.strip_prefix("https://") {
            (true, r)
        } else if let Some(r) = trimmed.strip_prefix("http://") {
            (false, r)
        } else {
            return Err("Invalid update URL scheme".into());
        };
        let (host_port, path) = match rest.find('/') {
            Some(idx) => (&rest[..idx], &rest[idx..]),
            None => (rest, "/"),
        };
        let (host, port) = match host_port.split_once(':') {
            Some((h, p)) => (h, p.parse::<u16>().unwrap_or(if is_https { 443 } else { 80 })),
            None => (host_port, if is_https { 443 } else { 80 }),
        };
        if host.is_empty() {
            return Err("Empty host in update URL".into());
        }
        Ok((is_https, host.to_string(), port, path.to_string()))
    }

    fn open_request(
        url: &str,
        extra_headers: &str,
    ) -> Result<(WinHandle, WinHandle, WinHandle, u64), String> {
        let (is_https, host, port, path) = parse_https_url(url)?;
        let ua = to_wide(concat!("VaultLedger-Windows-Updater/", env!("CARGO_PKG_VERSION")));
        let mut session_raw = unsafe {
            WinHttpOpen(
                ua.as_ptr(),
                WINHTTP_ACCESS_TYPE_AUTOMATIC_PROXY,
                null(),
                null(),
                0,
            )
        };
        if session_raw.is_null() {
            session_raw = unsafe {
                WinHttpOpen(
                    ua.as_ptr(),
                    WINHTTP_ACCESS_TYPE_DEFAULT_PROXY,
                    null(),
                    null(),
                    0,
                )
            };
        }
        if session_raw.is_null() {
            return Err(format!("WinHttpOpen failed ({})", unsafe { GetLastError() }));
        }
        let session = WinHandle(session_raw);

        let mut tls_flags = WINHTTP_FLAG_SECURE_PROTOCOL_TLS1_2 | WINHTTP_FLAG_SECURE_PROTOCOL_TLS1_3;
        unsafe {
            let _ = WinHttpSetOption(
                session.0,
                WINHTTP_OPTION_SECURE_PROTOCOLS,
                (&mut tls_flags as *mut u32).cast::<c_void>(),
                std::mem::size_of::<u32>() as u32,
            );
        }

        let host_w = to_wide(&host);
        let conn_raw = unsafe { WinHttpConnect(session.0, host_w.as_ptr(), port, 0) };
        if conn_raw.is_null() {
            return Err(format!("WinHttpConnect failed ({})", unsafe { GetLastError() }));
        }
        let conn = WinHandle(conn_raw);

        let verb_w = to_wide("GET");
        let path_w = to_wide(&path);
        let flags = if is_https { WINHTTP_FLAG_SECURE } else { 0 };
        let req_raw = unsafe {
            WinHttpOpenRequest(
                conn.0,
                verb_w.as_ptr(),
                path_w.as_ptr(),
                null(),
                null(),
                null(),
                flags,
            )
        };
        if req_raw.is_null() {
            return Err(format!("WinHttpOpenRequest failed ({})", unsafe { GetLastError() }));
        }
        let req = WinHandle(req_raw);

        let mut redir_policy = WINHTTP_OPTION_REDIRECT_POLICY_ALWAYS;
        unsafe {
            let _ = WinHttpSetOption(
                req.0,
                WINHTTP_OPTION_REDIRECT_POLICY,
                (&mut redir_policy as *mut u32).cast::<c_void>(),
                std::mem::size_of::<u32>() as u32,
            );
        }

        if !extra_headers.is_empty() {
            let hdr_w = to_wide(extra_headers);
            unsafe {
                let _ = WinHttpAddRequestHeaders(
                    req.0,
                    hdr_w.as_ptr(),
                    u32::MAX,
                    WINHTTP_ADDREQ_FLAG_ADD | WINHTTP_ADDREQ_FLAG_REPLACE,
                );
            }
        }

        let sent = unsafe { WinHttpSendRequest(req.0, null(), 0, null_mut(), 0, 0, 0) };
        if sent == 0 {
            return Err(format!("Network error ({})", unsafe { GetLastError() }));
        }
        let recvd = unsafe { WinHttpReceiveResponse(req.0, null_mut()) };
        if recvd == 0 {
            return Err(format!("Response error ({})", unsafe { GetLastError() }));
        }

        let mut status: u32 = 0;
        let mut status_len = std::mem::size_of::<u32>() as u32;
        let ok_status = unsafe {
            WinHttpQueryHeaders(
                req.0,
                WINHTTP_QUERY_STATUS_CODE | WINHTTP_QUERY_FLAG_NUMBER,
                null(),
                (&mut status as *mut u32).cast::<c_void>(),
                &mut status_len,
                null_mut(),
            )
        };
        if ok_status != 0 && !(200..300).contains(&status) {
            return Err(format!("HTTP {status}"));
        }

        let mut content_len: u32 = 0;
        let mut cl_len = std::mem::size_of::<u32>() as u32;
        let ok_cl = unsafe {
            WinHttpQueryHeaders(
                req.0,
                WINHTTP_QUERY_CONTENT_LENGTH | WINHTTP_QUERY_FLAG_NUMBER,
                null(),
                (&mut content_len as *mut u32).cast::<c_void>(),
                &mut cl_len,
                null_mut(),
            )
        };
        let total_len = if ok_cl != 0 { content_len as u64 } else { 0 };

        Ok((session, conn, req, total_len))
    }

    pub fn http_get_string(url: &str) -> Result<String, String> {
        let (_s, _c, req, _) = open_request(url, "Accept: application/vnd.github+json\r\n")?;
        let mut bytes: Vec<u8> = Vec::with_capacity(32 * 1024);
        let mut buf = vec![0u8; 16 * 1024];
        loop {
            let mut avail: u32 = 0;
            if unsafe { WinHttpQueryDataAvailable(req.0, &mut avail) } == 0 {
                return Err(format!("Read error ({})", unsafe { GetLastError() }));
            }
            if avail == 0 {
                break;
            }
            let to_read = avail.min(buf.len() as u32);
            let mut read_now: u32 = 0;
            if unsafe { WinHttpReadData(req.0, buf.as_mut_ptr(), to_read, &mut read_now) } == 0 {
                return Err(format!("Read error ({})", unsafe { GetLastError() }));
            }
            if read_now == 0 {
                break;
            }
            bytes.extend_from_slice(&buf[..read_now as usize]);
        }
        Ok(String::from_utf8_lossy(&bytes).into_owned())
    }

    pub fn http_download_file(
        url: &str,
        out_path: &Path,
        fallback_total: u64,
        cancel_flag: &AtomicBool,
        tx: &Sender<UpdateEvent>,
        ctx: &egui::Context,
    ) -> Result<u64, String> {
        let (_s, _c, req, header_total) = open_request(url, "Accept: application/octet-stream\r\n")?;
        let total = if header_total > 0 { header_total } else { fallback_total };
        let mut file = std::fs::File::create(out_path).map_err(|e| e.to_string())?;
        let mut buf = vec![0u8; 64 * 1024];
        let mut downloaded: u64 = 0;
        let mut last_notify: u64 = 0;
        let started_at = Instant::now();

        loop {
            if cancel_flag.load(Ordering::Relaxed) {
                return Err("Cancelled by user".into());
            }
            let mut avail: u32 = 0;
            if unsafe { WinHttpQueryDataAvailable(req.0, &mut avail) } == 0 {
                return Err(format!("Download read error ({})", unsafe { GetLastError() }));
            }
            if avail == 0 {
                break;
            }
            let to_read = avail.min(buf.len() as u32);
            let mut read_now: u32 = 0;
            if unsafe { WinHttpReadData(req.0, buf.as_mut_ptr(), to_read, &mut read_now) } == 0 {
                return Err(format!("Download read error ({})", unsafe { GetLastError() }));
            }
            if read_now == 0 {
                break;
            }
            file.write_all(&buf[..read_now as usize])
                .map_err(|e| e.to_string())?;
            downloaded += read_now as u64;
            if downloaded - last_notify >= 64 * 1024 || (total > 0 && downloaded >= total) {
                last_notify = downloaded;
                let elapsed = started_at.elapsed().as_secs_f64().max(0.05);
                let speed_bps = (downloaded as f64 / elapsed) as u64;
                let _ = tx.send(UpdateEvent::Progress {
                    downloaded,
                    total,
                    speed_bps,
                });
                ctx.request_repaint();
            }
        }
        file.flush().map_err(|e| e.to_string())?;
        let elapsed = started_at.elapsed().as_secs_f64().max(0.05);
        let speed_bps = (downloaded as f64 / elapsed) as u64;
        let _ = tx.send(UpdateEvent::Progress {
            downloaded,
            total,
            speed_bps,
        });
        ctx.request_repaint();
        Ok(downloaded)
    }

    pub fn shell_open(target: &str, params: Option<&str>, verb: &str) -> Result<(), String> {
        let verb_w = to_wide(verb);
        let file_w = to_wide(target);
        let params_w = params.map(to_wide);
        let params_ptr = params_w.as_ref().map(|v| v.as_ptr()).unwrap_or(null());
        let res = unsafe {
            ShellExecuteW(
                null_mut(),
                verb_w.as_ptr(),
                file_w.as_ptr(),
                params_ptr,
                null(),
                1,
            )
        };
        if res <= 32 {
            Err(format!("Windows ShellExecute failed (code {res})"))
        } else {
            Ok(())
        }
    }
}

pub fn open_path_or_url_natively(target: &str) -> Result<(), String> {
    #[cfg(target_os = "windows")]
    {
        match win_native::shell_open(target, None, "open") {
            Ok(()) => Ok(()),
            Err(first_err) => {
                // Fallback for clean Windows machines lacking a default PDF/HTML handler
                let trimmed = target.trim();
                let is_local = !trimmed.starts_with("http://") && !trimmed.starts_with("https://");
                if is_local {
                    let quoted = format!("\"{trimmed}\"");
                    if win_native::shell_open("msedge.exe", Some(&quoted), "open").is_ok() {
                        return Ok(());
                    }
                    if std::process::Command::new("explorer.exe")
                        .arg(format!("/select,{trimmed}"))
                        .spawn()
                        .is_ok()
                    {
                        return Ok(());
                    }
                }
                Err(first_err)
            }
        }
    }
    #[cfg(not(target_os = "windows"))]
    {
        let _ = target;
        Err("Native shell launch runs on Windows.".into())
    }
}

fn fetch_latest_release() -> Result<ReleaseInfo, String> {
    #[cfg(target_os = "windows")]
    {
        if let Ok(body) = win_native::http_get_string(RELEASES_API_URL) {
            if let Ok(rel) = parse_release_json(&body) {
                if rel.download_url.is_some() {
                    return Ok(rel);
                }
                if let Ok(list_body) = win_native::http_get_string(RELEASES_LIST_API_URL) {
                    if let Ok(list_rel) = parse_release_json(&list_body) {
                        if list_rel.download_url.is_some() {
                            return Ok(list_rel);
                        }
                    }
                }
                return Ok(rel);
            }
        }
        let body = win_native::http_get_string(RELEASES_LIST_API_URL)?;
        parse_release_json(&body)
    }
    #[cfg(not(target_os = "windows"))]
    {
        let _ = (RELEASES_API_URL, RELEASES_LIST_API_URL, parse_release_json);
        Err("In-app Windows updater runs on Windows 10/11.".into())
    }
}

fn download_release_asset(
    url: &str,
    asset_name: &str,
    tag: &str,
    is_installer: bool,
    expected_size: u64,
    cancel_flag: &AtomicBool,
    tx: &mpsc::Sender<UpdateEvent>,
    ctx: &egui::Context,
) -> Result<DownloadedAsset, String> {
    #[cfg(target_os = "windows")]
    {
        let updates_dir = updates_folder();
        std::fs::create_dir_all(&updates_dir).map_err(|e| e.to_string())?;
        let safe_name: String = asset_name
            .chars()
            .map(|c| {
                if c.is_ascii_alphanumeric() || matches!(c, '.' | '_' | '-') {
                    c
                } else {
                    '_'
                }
            })
            .collect();
        let dest = updates_dir.join(safe_name);
        let tmp_dest = updates_dir.join(format!("dl_{}.part", std::process::id()));
        if tmp_dest.exists() {
            let _ = std::fs::remove_file(&tmp_dest);
        }

        if let Err(err) =
            win_native::http_download_file(url, &tmp_dest, expected_size, cancel_flag, tx, ctx)
        {
            let _ = std::fs::remove_file(&tmp_dest);
            return Err(err);
        }

        let file_len = std::fs::metadata(&tmp_dest).map(|m| m.len()).unwrap_or(0);
        let mut magic = [0u8; 2];
        if let Ok(mut f) = std::fs::File::open(&tmp_dest) {
            use std::io::Read as _;
            let _ = f.read_exact(&mut magic);
        }
        if file_len < 100_000 || &magic != b"MZ" {
            let _ = std::fs::remove_file(&tmp_dest);
            return Err("Faili lililopakuliwa si programu halali ya Windows (.exe).".into());
        }
        if dest.exists() {
            let _ = std::fs::remove_file(&dest);
        }
        std::fs::rename(&tmp_dest, &dest).map_err(|e| e.to_string())?;
        Ok(DownloadedAsset {
            path: dest,
            tag: tag.to_string(),
            is_installer,
        })
    }
    #[cfg(not(target_os = "windows"))]
    {
        let _ = (url, asset_name, tag, is_installer, expected_size, cancel_flag, tx, ctx);
        Err("Available on Windows only.".into())
    }
}

pub fn update_cache_bytes() -> u64 {
    let dir = updates_folder();
    let Ok(rd) = std::fs::read_dir(&dir) else {
        return 0;
    };
    rd.filter_map(|e| e.ok())
        .filter_map(|e| e.metadata().ok())
        .filter(|m| m.is_file())
        .map(|m| m.len())
        .sum()
}

pub fn clear_updates_cache() -> Result<u64, String> {
    let dir = updates_folder();
    if !dir.exists() {
        return Ok(0);
    }
    let mut freed: u64 = 0;
    let rd = std::fs::read_dir(&dir).map_err(|e| e.to_string())?;
    for entry in rd.flatten() {
        let p = entry.path();
        if p.is_file() {
            let sz = entry.metadata().map(|m| m.len()).unwrap_or(0);
            if std::fs::remove_file(&p).is_ok() {
                freed = freed.saturating_add(sz);
            }
        }
    }
    Ok(freed)
}

pub fn open_updates_folder() -> Result<(), String> {
    #[cfg(target_os = "windows")]
    {
        let dir = updates_folder();
        let _ = std::fs::create_dir_all(&dir);
        let s = dir.to_string_lossy().into_owned();
        win_native::shell_open(&s, None, "open")
    }
    #[cfg(not(target_os = "windows"))]
    {
        Err("Available on Windows only.".into())
    }
}

pub fn create_windows_shortcuts_native(lang: AppLanguage) -> Result<String, String> {
    #[cfg(target_os = "windows")]
    {
        use std::ffi::c_void;
        use std::ptr::null_mut;

        #[repr(C)]
        struct Guid {
            data1: u32,
            data2: u16,
            data3: u16,
            data4: [u8; 8],
        }

        const CLSID_SHELL_LINK: Guid = Guid {
            data1: 0x0002_1401,
            data2: 0,
            data3: 0,
            data4: [0xC0, 0, 0, 0, 0, 0, 0, 0x46],
        };
        const IID_ISHELL_LINK_W: Guid = Guid {
            data1: 0x0002_14F9,
            data2: 0,
            data3: 0,
            data4: [0xC0, 0, 0, 0, 0, 0, 0, 0x46],
        };
        const IID_IPERSIST_FILE: Guid = Guid {
            data1: 0x0000_010B,
            data2: 0,
            data3: 0,
            data4: [0xC0, 0, 0, 0, 0, 0, 0, 0x46],
        };

        #[link(name = "ole32")]
        extern "system" {
            fn CoInitializeEx(pv_reserved: *mut c_void, dw_co_init: u32) -> i32;
            fn CoUninitialize();
            fn CoCreateInstance(
                rclsid: *const Guid,
                p_unk_outer: *mut c_void,
                dw_cls_context: u32,
                riid: *const Guid,
                ppv: *mut *mut c_void,
            ) -> i32;
        }
        #[link(name = "shell32")]
        extern "system" {
            fn SHGetFolderPathW(
                hwnd: *mut c_void,
                csidl: i32,
                h_token: *mut c_void,
                dw_flags: u32,
                psz_path: *mut u16,
            ) -> i32;
        }

        let exe = std::env::current_exe().map_err(|e| e.to_string())?;
        let exe_dir = exe.parent().map(|p| p.to_path_buf()).unwrap_or_else(|| exe.clone());
        let exe_w: Vec<u16> = exe.to_string_lossy().encode_utf16().chain(std::iter::once(0)).collect();
        let dir_w: Vec<u16> = exe_dir.to_string_lossy().encode_utf16().chain(std::iter::once(0)).collect();
        let desc_w: Vec<u16> = "VaultLedger - Business Ledger & Wallet"
            .encode_utf16()
            .chain(std::iter::once(0))
            .collect();

        let mut created = 0usize;
        unsafe {
            let hr_init = CoInitializeEx(null_mut(), 0x2);
            let need_uninit = hr_init == 0 || hr_init == 1;

            for csidl in [0x0010_i32, 0x0002_i32] {
                let mut folder_buf = [0u16; 260];
                if SHGetFolderPathW(null_mut(), csidl, null_mut(), 0, folder_buf.as_mut_ptr()) != 0 {
                    continue;
                }
                let end = folder_buf.iter().position(|&c| c == 0).unwrap_or(folder_buf.len());
                let folder = PathBuf::from(String::from_utf16_lossy(&folder_buf[..end]));
                let _ = std::fs::create_dir_all(&folder);
                let lnk_path = folder.join("VaultLedger.lnk");
                let lnk_w: Vec<u16> = lnk_path
                    .to_string_lossy()
                    .encode_utf16()
                    .chain(std::iter::once(0))
                    .collect();

                let mut sl_ptr: *mut c_void = null_mut();
                let hr = CoCreateInstance(
                    &CLSID_SHELL_LINK,
                    null_mut(),
                    1, // CLSCTX_INPROC_SERVER
                    &IID_ISHELL_LINK_W,
                    &mut sl_ptr,
                );
                if hr < 0 || sl_ptr.is_null() {
                    continue;
                }

                let vtbl = *(sl_ptr as *const *const usize);
                let qi: extern "system" fn(*mut c_void, *const Guid, *mut *mut c_void) -> i32 =
                    std::mem::transmute(*vtbl.add(0));
                let release_sl: extern "system" fn(*mut c_void) -> u32 =
                    std::mem::transmute(*vtbl.add(2));
                let set_desc: extern "system" fn(*mut c_void, *const u16) -> i32 =
                    std::mem::transmute(*vtbl.add(7));
                let set_dir: extern "system" fn(*mut c_void, *const u16) -> i32 =
                    std::mem::transmute(*vtbl.add(9));
                let set_icon: extern "system" fn(*mut c_void, *const u16, i32) -> i32 =
                    std::mem::transmute(*vtbl.add(17));
                let set_path: extern "system" fn(*mut c_void, *const u16) -> i32 =
                    std::mem::transmute(*vtbl.add(20));

                let _ = set_path(sl_ptr, exe_w.as_ptr());
                let _ = set_dir(sl_ptr, dir_w.as_ptr());
                let _ = set_icon(sl_ptr, exe_w.as_ptr(), 0);
                let _ = set_desc(sl_ptr, desc_w.as_ptr());

                let mut pf_ptr: *mut c_void = null_mut();
                if qi(sl_ptr, &IID_IPERSIST_FILE, &mut pf_ptr) >= 0 && !pf_ptr.is_null() {
                    let pf_vtbl = *(pf_ptr as *const *const usize);
                    let release_pf: extern "system" fn(*mut c_void) -> u32 =
                        std::mem::transmute(*pf_vtbl.add(2));
                    let save_pf: extern "system" fn(*mut c_void, *const u16, i32) -> i32 =
                        std::mem::transmute(*pf_vtbl.add(6));
                    if save_pf(pf_ptr, lnk_w.as_ptr(), 1) >= 0 {
                        created += 1;
                    }
                    release_pf(pf_ptr);
                }
                release_sl(sl_ptr);
            }

            if need_uninit {
                CoUninitialize();
            }
        }

        if created == 0 {
            return Err(tr(lang, "Imeshindwa kutengeneza shortcut.", "Shortcut creation failed.").into());
        }
        Ok(tr(
            lang,
            "Shortcut zimewekwa Desktop & Start Menu. Bofya kulia ikoni kwenye Taskbar -> 'Pin to taskbar'.",
            "Shortcuts created on Desktop & Start Menu. Right-click the Taskbar icon -> 'Pin to taskbar'.",
        )
        .into())
    }
    #[cfg(not(target_os = "windows"))]
    {
        let _ = lang;
        Err("Windows shortcuts are available on Windows 10/11.".into())
    }
}

pub fn install_downloaded_update(
    asset: &DownloadedAsset,
    ctx: &egui::Context,
) -> Result<(), String> {
    #[cfg(target_os = "windows")]
    {
        if !asset.path.exists() {
            return Err("Update file not found on disk. Please download again.".into());
        }
        if asset.is_installer {
            // Native ShellExecuteW triggers Inno Setup UAC cleanly without terminal/PowerShell.
            let target = asset.path.to_string_lossy().into_owned();
            win_native::shell_open(
                &target,
                Some("/SP- /SILENT /CLOSEAPPLICATIONS /RESTARTAPPLICATIONS"),
                "open",
            )?;
        } else {
            // Portable self-update natively via Win32 rename-in-use (no cmd/powershell):
            // Windows permits renaming a running .exe, then writing the new .exe in its place.
            let cur_exe = std::env::current_exe().map_err(|e| e.to_string())?;
            let old_exe = cur_exe.with_extension("exe.old");
            if old_exe.exists() {
                let _ = std::fs::remove_file(&old_exe);
            }
            std::fs::rename(&cur_exe, &old_exe).map_err(|e| {
                format!(
                    "Imeshindwa kubadilisha EXE (jaribu toleo la Setup .exe kama iko Program Files): {e}"
                )
            })?;
            if let Err(e) = std::fs::copy(&asset.path, &cur_exe) {
                let _ = std::fs::rename(&old_exe, &cur_exe);
                return Err(e.to_string());
            }
            std::process::Command::new(&cur_exe)
                .spawn()
                .map_err(|e| e.to_string())?;
        }
        ctx.send_viewport_cmd(egui::ViewportCommand::Close);
        Ok(())
    }
    #[cfg(not(target_os = "windows"))]
    {
        let _ = (asset, ctx);
        Err("Available on Windows only.".into())
    }
}
