import { defineStore } from "pinia";
import { i18n } from "@/i18n";

const LOCALE_KEY = "voteflow_locale";

export const useSettingsStore = defineStore("SettingsStore", {
  state: () => ({
    locale: localStorage.getItem(LOCALE_KEY) ?? (navigator.language?.toLowerCase().startsWith("de") ? "de" : "en"),
  }),
  actions: {
    setLocale(lang) {
      this.locale = lang;
      i18n.global.locale.value = lang;
      localStorage.setItem(LOCALE_KEY, lang);
    },
  },
});
