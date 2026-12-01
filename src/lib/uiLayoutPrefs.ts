export type UiLayoutId = "classic" | "vault-pro" | "touch-bento" | "neo-studio";
export type ModuleUiLayoutChoice = "inherit" | UiLayoutId;

const STORAGE_KEY = "cipherkeys_ui_layout_v1";

export function isValidUiLayout(value: unknown): value is UiLayoutId {
  return (
    value === "classic" ||
    value === "vault-pro" ||
    value === "touch-bento" ||
    value === "neo-studio"
  );
}

export function loadSavedUiLayout(): UiLayoutId {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (isValidUiLayout(raw)) return raw;
  } catch {
    // ignore
  }
  return "classic";
}

export function saveUiLayout(layout: UiLayoutId): void {
  try {
    localStorage.setItem(STORAGE_KEY, layout);
  } catch {
    // ignore
  }
}
