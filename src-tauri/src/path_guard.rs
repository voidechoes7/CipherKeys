use std::fs;
use std::path::{Component, Path};

use tauri::AppHandle;

/// Validates a user-supplied I/O path against NUL bytes and `..` traversal.
pub fn validate_user_io_path(_app: &AppHandle, path: &Path) -> Result<(), String> {
    let raw = path.to_string_lossy();
    if raw.contains('\0') {
        return Err("File path contains invalid NUL byte".to_string());
    }
    for comp in path.components() {
        if matches!(comp, Component::ParentDir) {
            return Err("Path traversal ('..') components are forbidden".to_string());
        }
    }
    Ok(())
}

/// Rejects symbolic links on read/write targets.
pub fn reject_symlink(path: &Path) -> Result<(), String> {
    if let Ok(meta) = fs::symlink_metadata(path) {
        if meta.file_type().is_symlink() {
            return Err("Symbolic links are forbidden for this operation".to_string());
        }
    }
    Ok(())
}

/// No-op staged file guard (compatible with shared CipherOne keys/mod.rs).
pub struct StagedFileGuard;

impl StagedFileGuard {
    pub fn for_path(_path: &Path) -> Self {
        Self
    }
}
