import { createI18n } from "vue-i18n";
import enMessages from "./lang/index-en.json";
import deMessages from "./lang/index-de.json";
import chMessages from "./lang/index-ch.json";

// Branding is injected from env vars so the app name / contact address are not hard-coded.
// Note: Vite env vars are build-time, so changing these requires a rebuild.
const APP_NAME = import.meta.env.VITE_APP_NAME || "Pnyx";
const MAIL_FROM = import.meta.env.VITE_MAIL_FROM_ADDRESS || "pnyx@setman.at";
// vue-i18n treats "@" as a special character (linked messages), so escape it as {'@'}.
const MAIL_FROM_I18N = MAIL_FROM.replaceAll("@", "{'@'}");

// Replaces the {appName} / {mailFrom} placeholders in the translation files with the configured
// values before the messages are compiled by vue-i18n.
function applyBranding(node) {
  if (typeof node === "string") {
    return node.replaceAll("{appName}", APP_NAME).replaceAll("{mailFrom}", MAIL_FROM_I18N);
  }
  if (Array.isArray(node)) {
    return node.map(applyBranding);
  }
  if (node && typeof node === "object") {
    return Object.fromEntries(Object.entries(node).map(([key, value]) => [key, applyBranding(value)]));
  }
  return node;
}

const savedLocale = localStorage.getItem("voteflow_locale");
const defaultLocale = savedLocale ?? (navigator.language?.toLowerCase().startsWith("de") ? "de" : "en");

export const i18n = createI18n({
  legacy: false,
  locale: defaultLocale,
  fallbackLocale: "en",
  messages: {
    en: applyBranding(enMessages),
    de: applyBranding(deMessages),
    ch: applyBranding(chMessages),
  },
});
