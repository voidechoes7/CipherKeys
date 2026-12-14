import React, { useState } from "react";
import pkg from "../package.json";
import { CipherKeysApp } from "./modules/keys/CipherKeysApp";
import {
  isValidUiLayout,
  loadSavedUiLayout,
  saveUiLayout,
  type ModuleUiLayoutChoice,
  type UiLayoutId,
} from "./lib/uiLayoutPrefs";

export default function App() {
  const [uiLayout, setUiLayout] = useState<UiLayoutId>(() => loadSavedUiLayout());

  const handleChangeLayout = (choice: ModuleUiLayoutChoice) => {
    const next: UiLayoutId = isValidUiLayout(choice) ? choice : "classic";
    setUiLayout(next);
    saveUiLayout(next);
  };

  return (
    <div className="h-full w-full overflow-hidden bg-[#060913]">
      <CipherKeysApp
        isActive
        standalone
        logoSrc="/keys-logo.png"
        appVersion={pkg.version}
        uiLayout={uiLayout}
        uiLayoutChoice={uiLayout}
        hubUiLayout={uiLayout}
        onChangeUiLayout={handleChangeLayout}
      />
    </div>
  );
}
