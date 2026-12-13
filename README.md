<div align="center">
  <img src="public/keys-logo.png" alt="CipherKeys Logo" width="140" />
  <h1>CipherKeys</h1>
  <p><strong>Autenticador 2FA Ultra Seguro (TOTP / HOTP / Steam) · Zero-INTERNET · Modo Viaje · Post-Cuántico</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Versi%C3%B3n-v1.0.2-00f5d4?style=for-the-badge" alt="Version v1.0.2" />
    <img src="https://img.shields.io/badge/Android-Zero%20INTERNET%20%2B%20FLAG__SECURE-10b981?style=for-the-badge" alt="Zero INTERNET + FLAG_SECURE" />
    <img src="https://img.shields.io/badge/Cifrado-Argon2id%20%2B%20XChaCha20--Poly1305-7c3aed?style=for-the-badge" alt="Argon2id + XChaCha20-Poly1305" />
    <img src="https://img.shields.io/badge/N%C3%BAcleo-Pure%20Rust-f97316?style=for-the-badge" alt="Pure Rust" />
  </p>
</div>

---

## ¿Qué es CipherKeys?

**CipherKeys** es un autenticador 2FA independiente de estética cyberpunk diseñado para reducir al mínimo tu superficie de ataque (separando tus códigos 2FA de tu gestor de contraseñas).

En Android, el binario compilado **elimina físicamente `android.permission.INTERNET`** del manifiesto (verificado automáticamente con `aapt2` en cada release), activa **`FLAG_SECURE`** (bloqueo de capturas y grabación de pantalla), desactiva respaldos en nube (`allowBackup=false`) y vincula la bóveda a un **pepper de hardware en Android Keystore**.

---

## Todo lo que puedes hacer

- **Soporte Completo de Estándares 2FA**:
  - **TOTP (RFC 6238)** con SHA-1, SHA-256 y SHA-512 (6, 7 u 8 dígitos y periodo configurable).
  - **HOTP (RFC 4226)** basado en contador.
  - **Steam Guard** (códigos alfanuméricos de 5 caracteres).
- **Modo Viaje (Travel Mode)**:
  - Marca qué cuentas son seguras/necesarias para viajar (badge de viaje).
  - Activa el **Modo Viaje** para ocultar al instante tus cuentas críticas (bancos, exchanges, correos maestros) o exportar una bóveda reducida solo con códigos de viaje.
- **Interoperabilidad Total (Importación y Exportación Cifrada)**:
  - Importa desde **Aegis** (`.json` cifrado con AES-256-GCM/scrypt o plano), **Google Authenticator** (`otpauth-migration://`), **2FAS**, URIs `otpauth://` y respaldos nativos **`.ckeys`**.
  - **Lectura nativa de Android SAF (`content://`)**: importa archivos cifrados directamente desde Descargas/Archivos sin permisos invasivos de almacenamiento.
  - **Exportación Cifrada**: guarda respaldos `.ckeys` (Argon2id + XChaCha20-Poly1305) o **Aegis Encrypted JSON** vía selector nativo Android SAF (`CreateDocument`).
- **Verificador de Respaldos en Seco (Dry-Run Backup Verifier)**:
  - Prueba cualquier archivo `.ckeys` o `.json` cifrado y su contraseña **antes** de cambiar de teléfono o borrar nada, confirmando cuántas cuentas descifra sin tocar tu bóveda activa.
- **OPSEC Avanzado**:
  - Anti-duplicados inteligente, temporizador visual en tiempo real, ocultación de códigos hasta tocar, auto-bloqueo y purga de RAM (`Zeroize`).

---

## Seguridad Criptográfica (Post-Cuántica 256-bit)

| Capa | Algoritmo / Control | Nivel |
|---|---|---|
| Cifrado de Bóveda `.ckeys` | `XChaCha20-Poly1305` (clave de 256 bits + AAD completo) | **128 bits efectivos post-cuánticos** (Grover-safe) |
| Derivación de Clave | `Argon2id v19` (`64 MiB t=4` Móvil · `128 MiB t=5` Alto) | Superior a OWASP y Aegis por defecto |
| Vinculación a Hardware (Android) | `HKDF-SHA256` + Pepper de 256 bits sellado en **Android Keystore (`AES-256-GCM`)** | Resistente a clonación offline del archivo |
| Aislamiento de Red (Android) | `android.permission.INTERNET` removido (`tools:node="remove"`) | **0% tráfico de red posible por diseño** |
| Protección de Pantalla | `WindowManager.LayoutParams.FLAG_SECURE` | Bloquea screenshots, grabación y miniaturas recientes |

---

## Manual Rápido de Instrucciones

### 1. Instalación
- **Android (Recomendada)**: descarga e instala `CipherKeys-v1.0.2-android-signed.apk` desde **Releases** *(firmado con keystore persistente para actualizaciones limpias encima de `v1.0.1`)*.
- **Windows**: ejecuta `CipherKeys_1.0.2_x64-setup.exe`.
- **iOS**: instala `CipherKeys-v1.0.2-unsigned.ipa` con **Sideloadly** (o usa el módulo integrado en **CipherOne**).
- **Linux**: `.deb` o `.AppImage`.

### 2. Crear tu Bóveda e Importar desde Aegis / Google
1. Abre **CipherKeys**, define tu frase maestra (≥12 caracteres), elige perfil (`Standard 64 MiB` o `Fortress 128 MiB`) y pulsa **Crear Bóveda**.
2. Para importar tu respaldo cifrado de Aegis: ve a **Importar / Exportar** → **Importar Archivo** → escribe la contraseña de tu respaldo Aegis → elige tu `.json` cifrado.
3. Para importar desde Google Authenticator: pega el enlace `otpauth-migration://offline?data=...` en la sección de importación de URI.

### 3. Configurar Modo Viaje y Verificar tu Respaldo
1. Edita tus cuentas no sensibles (o esenciales de viaje) y activa el interruptor **Travel Safe**.
2. Exporta un respaldo cifrado `.ckeys` (o Aegis JSON) y guárdalo en un USB/nube.
3. Usa **Verify Backup (Dry-Run)** sobre el archivo exportado para confirmar al 100% que tu respaldo y tu contraseña funcionan correctamente.

---

## Compilación Local

```bash
cargo test -p cipherkeys-core --release
npm install && npm run build
npx tauri dev
```
