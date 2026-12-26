import i18n from "i18next";
import { initReactI18next } from "react-i18next";
import en from "./locales/en/common.json";
import km from "./locales/km/common.json";

void i18n.use(initReactI18next).init({
  lng: localStorage.getItem("iam-language") || "en",
  fallbackLng: "en",
  interpolation: { escapeValue: false },
  resources: { en: { translation: en }, km: { translation: km } }
});

export default i18n;
