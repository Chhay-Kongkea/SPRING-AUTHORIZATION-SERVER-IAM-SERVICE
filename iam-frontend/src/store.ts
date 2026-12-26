import { create } from "zustand";

type UiState = { language: "en" | "km"; setLanguage: (language: "en" | "km") => void };

export const useUiStore = create<UiState>((set) => ({
  language: (localStorage.getItem("iam-language") as "en" | "km" | null) ?? "en",
  setLanguage: (language) => {
    localStorage.setItem("iam-language", language);
    set({ language });
  }
}));
