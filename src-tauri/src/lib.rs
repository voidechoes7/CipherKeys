#![forbid(unsafe_code)]

pub mod keys;
pub mod path_guard;

use tauri::Manager;

use keys::KeysSharedState;

#[cfg_attr(mobile, tauri::mobile_entry_point)]
pub fn run() {
    let keys_state = KeysSharedState::new();

    let builder = tauri::Builder::default()
        .plugin(tauri_plugin_dialog::init())
        .plugin(tauri_plugin_fs::init())
        .plugin(tauri_plugin_clipboard_manager::init());

    #[cfg(any(target_os = "android", target_os = "ios"))]
    let builder = builder.plugin(tauri_plugin_biometric::init());

    builder
        .manage(keys_state)
        .setup(|app| {
            let handle = app.handle().clone();

            // Enable OS-level screen capture protection on Desktop (Windows WDA_EXCLUDEFROMCAPTURE / macOS NSWindowSharingNone)
            #[cfg(desktop)]
            if let Some(win) = app.get_webview_window("main") {
                let _ = win.set_content_protected(true);
            }

            if let Ok(base) = app
                .path()
                .app_local_data_dir()
                .or_else(|_| app.path().app_data_dir())
            {
                let _ = std::fs::create_dir_all(base.join("cipherkeys"));
            }

            let keys_bg = app.state::<KeysSharedState>().inner().clone();
            keys::spawn_keys_autolock_task(handle, keys_bg);
            Ok(())
        })
        .invoke_handler(tauri::generate_handler![
            keys::keys_default_vault_path,
            keys::keys_default_export_dir,
            keys::keys_vault_status,
            keys::keys_create_vault,
            keys::keys_unlock_vault,
            keys::keys_lock_vault,
            keys::keys_set_autolock_secs,
            keys::keys_set_clock_offset,
            keys::keys_change_passphrase,
            keys::keys_list_codes,
            keys::keys_upsert_entry,
            keys::keys_delete_entry,
            keys::keys_toggle_travel,
            keys::keys_toggle_favorite,
            keys::keys_increment_hotp,
            keys::keys_reveal_otpauth_uri,
            keys::keys_import_uri_text,
            keys::keys_import_bytes,
            keys::keys_import_file,
            keys::keys_export_ckeys,
            keys::keys_export_aegis_encrypted,
            keys::keys_verify_backup_bytes,
            keys::keys_verify_backup_file,
        ])
        .run(tauri::generate_context!())
        .expect("error while running CipherKeys");
}
