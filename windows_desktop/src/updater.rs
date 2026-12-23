use std::path::PathBuf;
use std::sync::mpsc::{self, Receiver};

use serde::Deserialize;

use crate::models::{tr, AppLanguage};

pub const RELEASES_LATEST_URL: &str =
    "https://github.com/mengikimaro-debug/mengi-data/releases/latest";
const RELEASES_API_URL: &str =
    "https://api.github.com/repos/mengikimaro-debug/mengi-data/releases/latest";

#[derive(Debug, Clone)]
pub struct ReleaseInfo {
    pub tag: String,
    pub version: String,
    pub name: String,
    pub notes: String,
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
            .unwrap_or_else(|| format!("VaultLedger_{}.exe", rel.tag));

        let (tx, rx) = mpsc::channel();
        self.rx = Some(rx);
        self.stage = UpdateStage::Downloading;
        self.status_text = format!(
            "{} {}...",
            tr(lang, "Inapakua", "Downloading"),
            asset_name
        );
        let tag = rel.tag.clone();
        let is_installer = rel.is_installer;
        let ctx_clone = ctx.clone();
        std::thread::spawn(move || {
            let res = download_release_asset(&url, &asset_name, &tag, is_installer);
            let _ = tx.send(UpdateEvent::Downloaded(res));
            ctx_clone.request_repaint();
        });
    }

    pub fn poll(&mut self, lang: AppLanguage) {
        let mut received = None;
        if let Some(rx) = &self.rx {
            if let Ok(ev) = rx.try_recv() {
                received = Some(ev);
            }
        }
        let Some(ev) = received else {
            return;
        };
        self.rx = None;
        match ev {
            UpdateEvent::Checked(Ok(rel), silent_startup) => {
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
                self.stage = UpdateStage::ReadyToInstall;
                self.status_text = format!(
                    "{}: {}",
                    tr(lang, "Update iko tayari kusakinishwa", "Update ready to install"),
                    asset.tag
                );
                self.downloaded = Some(asset);
            }
            UpdateEvent::Downloaded(Err(err)) => {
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
    html_url: String,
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
        return String::new();
    }
    format!("{:.1} MB", (bytes as f64) / (1024.0 * 1024.0))
}

fn parse_release_json(raw: &str) -> Result<ReleaseInfo, String> {
    let gh: GhRelease = serde_json::from_str(raw).map_err(|e| e.to_string())?;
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

    Ok(ReleaseInfo {
        tag: gh.tag_name,
        version,
        name: gh.name,
        notes: gh.body.lines().take(6).collect::<Vec<_>>().join("\n"),
        html_url,
        download_url: picked.map(|(a, _)| a.browser_download_url.clone()),
        asset_name: picked.map(|(a, _)| a.name.clone()),
        asset_size_bytes: picked.map(|(a, _)| a.size).unwrap_or(0),
        is_installer: picked.map(|(_, inst)| inst).unwrap_or(false),
    })
}

fn fetch_latest_release() -> Result<ReleaseInfo, String> {
    #[cfg(target_os = "windows")]
    {
        let script = r#"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12, [Net.SecurityProtocolType]::Tls13
$wc = New-Object System.Net.WebClient
$wc.Headers.Add('User-Agent', 'VaultLedger-Windows-Updater')
$wc.Headers.Add('Accept', 'application/vnd.github+json')
try {
    $json = $wc.DownloadString($env:VL_API_URL)
    Write-Output $json
} catch {
    Write-Error $_.Exception.Message
    exit 1
}
"#;
        let output = std::process::Command::new("powershell")
            .args(["-NoProfile", "-WindowStyle", "Hidden", "-Command", script])
            .env("VL_API_URL", RELEASES_API_URL)
            .output()
            .map_err(|e| e.to_string())?;
        if !output.status.success() {
            let err = String::from_utf8_lossy(&output.stderr).trim().to_string();
            return Err(if err.is_empty() {
                "GitHub API request failed".into()
            } else {
                err
            });
        }
        let body = String::from_utf8_lossy(&output.stdout);
        parse_release_json(&body)
    }
    #[cfg(not(target_os = "windows"))]
    {
        let _ = (RELEASES_API_URL, parse_release_json);
        Err("In-app Windows updater runs on Windows 10/11.".into())
    }
}

fn download_release_asset(
    url: &str,
    asset_name: &str,
    tag: &str,
    is_installer: bool,
) -> Result<DownloadedAsset, String> {
    #[cfg(target_os = "windows")]
    {
        let base_dir = directories::ProjectDirs::from("tz", "mengidata", "VaultLedger")
            .map(|p| p.data_local_dir().to_path_buf())
            .unwrap_or_else(std::env::temp_dir);
        let updates_dir = base_dir.join("updates");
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
        if dest.exists() {
            let _ = std::fs::remove_file(&dest);
        }

        let script = r#"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12, [Net.SecurityProtocolType]::Tls13
$wc = New-Object System.Net.WebClient
$wc.Headers.Add('User-Agent', 'VaultLedger-Windows-Updater')
try {
    $wc.DownloadFile($env:VL_DL_URL, $env:VL_DL_OUT)
} catch {
    Write-Error $_.Exception.Message
    exit 1
}
"#;
        let output = std::process::Command::new("powershell")
            .args(["-NoProfile", "-WindowStyle", "Hidden", "-Command", script])
            .env("VL_DL_URL", url)
            .env("VL_DL_OUT", &dest)
            .output()
            .map_err(|e| e.to_string())?;
        if !output.status.success() {
            let err = String::from_utf8_lossy(&output.stderr).trim().to_string();
            return Err(if err.is_empty() {
                "Download failed".into()
            } else {
                err
            });
        }
        let meta = std::fs::metadata(&dest).map_err(|e| e.to_string())?;
        if meta.len() < 50_000 {
            return Err("Downloaded file is incomplete.".into());
        }
        Ok(DownloadedAsset {
            path: dest,
            tag: tag.to_string(),
            is_installer,
        })
    }
    #[cfg(not(target_os = "windows"))]
    {
        let _ = (url, asset_name, tag, is_installer);
        Err("Available on Windows only.".into())
    }
}

pub fn install_downloaded_update(
    asset: &DownloadedAsset,
    ctx: &egui::Context,
) -> Result<(), String> {
    #[cfg(target_os = "windows")]
    {
        if asset.is_installer {
            std::process::Command::new(&asset.path)
                .args(["/SILENT", "/CLOSEAPPLICATIONS", "/RESTARTAPPLICATIONS"])
                .spawn()
                .map_err(|e| e.to_string())?;
        } else {
            let cur_exe = std::env::current_exe().map_err(|e| e.to_string())?;
            let pid = std::process::id().to_string();
            let script = r#"
$target = $env:VL_CUR_EXE
$newExe = $env:VL_NEW_EXE
$oldPid = [int]$env:VL_OLD_PID
try { Wait-Process -Id $oldPid -Timeout 15 -ErrorAction SilentlyContinue } catch {}
Start-Sleep -Milliseconds 600
Copy-Item -LiteralPath $newExe -Destination $target -Force
Start-Process -FilePath $target
"#;
            std::process::Command::new("powershell")
                .args(["-NoProfile", "-WindowStyle", "Hidden", "-Command", script])
                .env("VL_CUR_EXE", &cur_exe)
                .env("VL_NEW_EXE", &asset.path)
                .env("VL_OLD_PID", &pid)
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
