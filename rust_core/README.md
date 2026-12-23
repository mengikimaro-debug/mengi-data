# VaultLedger Rust Core (`rust_core/`)

Hii ni injini halisi ya **Rust** isiyotegemea maktaba za nje (*zero-dependency*) inayoweza kuendeshwa na kupimwa kwenye kompyuta yako yenye Rust/Cargo, na baadaye kuunganishwa na Android kupitia **JNI / `cargo-ndk`** au **UniFFI**.

> **Kumbuka:** Jukwaa la Android la hapa linajenga APK kwa **Kotlin + Jetpack Compose** pekee, kwa hivyo folda hii ya `rust_core/` imetengwa nje ya `settings.gradle.kts` ili isivuruge build ya Android.

## Moduli Zilizomo
- `src/math.rs` — Hesabu sahihi za kifedha kwa `i128` minor units (`Money` bila makosa ya IEEE-754) + `compute_invoice_breakdown`.
- `src/period.rs` — Utengano wa **100% wa kila mwezi** (`Day`, `Week` iliyofungwa kuanzia tarehe 1 ya mwezi, `Month`, `LastMonth`).
- `src/wallet.rs` — Injini ya Wallet & Akiba ya mwezi mmoja pekee bila kuchanganya mwezi uliopita.
- `src/alert_parser.rs` — Kisoma SMS/taarifa za Benki na Mitandao ya Simu (M-Pesa, Mixx/Tigo Pesa, Airtel Money, HaloPesa, CRDB, NMB, NBC, Equity) + kuzuia OTP na taarifa zinazojirudia ndani ya sekunde 60.
- `src/lib.rs` — Muunganisho wa moduli na mfano wa C-FFI (`vl_compute_month_net_cents`).

## 1. Kuendesha na Kupima Kwenye Kompyuta Yako
```bash
cd rust_core
cargo test
```

## 2. Kujenga `.so` kwa Ajili ya Android (Rust + NDK)
```bash
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo install cargo-ndk
cargo ndk -t armeabi-v7a -t arm64-v8a -t x86_64 -o ../app/src/main/jniLibs build --release
```
Baada ya hapo, unaweza kupakia maktaba kwenye Kotlin kwa `System.loadLibrary("vaultledger_core")` au kutumia **UniFFI** kutengeneza Kotlin bindings moja kwa moja.
