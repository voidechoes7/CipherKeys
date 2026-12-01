# CipherKeys — Zero-Knowledge 2FA Authenticator (Travel Mode Edition)

Standalone offline-first **TOTP / HOTP / Steam Guard** 2FA vault engineered to reduce attack surface (completely isolated from password managers) and surpass Aegis on all 6 security pillars:

1. **Argon2id High-Cost KDF** — 64 MiB (`t=4, p=1`) Standard or 128 MiB (`t=5, p=1`) Paranoid with 256-bit CSPRNG salt.
2. **AEAD XChaCha20-Poly1305** — Two-layer 256-bit KEK/DEK key hierarchy with 192-bit nonces and header-bound AAD. Zero plaintext metadata on disk.
3. **Android Keystore Hardware + Passphrase** — Local Android vaults support dual-factor `HKDF(Argon2id(passphrase) || AndroidKeystorePepper)` wrapping (never biometrics alone). Portable backups always stay cross-platform.
4. **Zero `INTERNET` Permission** — `android.permission.INTERNET` is explicitly removed (`tools:node="remove"`) and audited on every release APK via `aapt2`, paired with `android:allowBackup="false"` and strict CSP `connect-src 'none'`.
5. **Anti-Capture & Anti-Shoulder-Surfing** — Unconditional `FLAG_SECURE` on Android, `set_content_protected(true)` (`WDA_EXCLUDEFROMCAPTURE`) on Windows, and Tap-to-Reveal (`••• •••`, 8s auto-remask).
6. **Travel Mode & Verified Encrypted Exports** — Tag essential travel accounts, export physically stripped **Travel-Only `.ckeys`** vaults or **Aegis-compatible encrypted JSON** (`scrypt + AES-256-GCM`, zero vendor lock-in), import from Aegis / Google Authenticator (`otpauth-migration://`) / 2FAS / QR images offline, and verify backups before traveling using the built-in **Pre-Trip Dry-Run Restore Verifier**.
