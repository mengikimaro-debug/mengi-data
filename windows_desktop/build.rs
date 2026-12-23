fn main() {
    println!("cargo:rerun-if-changed=assets/vaultledger.ico");
    println!("cargo:rerun-if-changed=assets/vaultledger_128.rgba");

    #[cfg(windows)]
    {
        if std::env::var_os("CARGO_CFG_WINDOWS").is_some() {
            let mut res = winresource::WindowsResource::new();
            res.set_icon("assets/vaultledger.ico");
            res.set("ProductName", "VaultLedger");
            res.set("FileDescription", "VaultLedger — Business Ledger & Wallet");
            res.set("CompanyName", "Mengi Data Ltd");
            res.set("OriginalFilename", "VaultLedger.exe");
            res.set("InternalName", "VaultLedger");
            if let Err(e) = res.compile() {
                eprintln!("cargo:warning=Failed to embed Windows icon resource: {e}");
            }
        }
    }
}
