import { createI18n } from "vue-i18n";
import enMessages from "./lang/index-en.json";
import deMessages from "./lang/index-de.json";
import chMessages from "./lang/index-ch.json";

const savedLocale = localStorage.getItem("voteflow_locale");
const defaultLocale = savedLocale ?? (navigator.language?.toLowerCase().startsWith("de") ? "de" : "en");

export const i18n = createI18n({
  legacy: false,
  locale: defaultLocale,
  fallbackLocale: "en",
  messages: {
    en: enMessages,
    de: deMessages,
    ch: chMessages,
  },
});
