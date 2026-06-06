import { beforeEach, describe, it, expect, vi } from "vitest";
import { setActivePinia, createPinia } from "pinia";

vi.mock("@/i18n", () => ({
  i18n: { global: { locale: { value: "en" } } },
}));

import { i18n } from "@/i18n";
import { useSettingsStore } from "@/stores/SettingsStore";

const setNavigatorLanguage = (value) => {
  Object.defineProperty(globalThis.navigator, "language", {
    value,
    configurable: true,
  });
};

describe("SettingsStore", () => {
  beforeEach(() => {
    setActivePinia(createPinia());
    localStorage.clear();
    i18n.global.locale.value = "en";
    setNavigatorLanguage("en-US");
  });

  it("initializes locale from localStorage", () => {
    localStorage.setItem("voteflow_locale", "de");
    setNavigatorLanguage("en-US");

    const store = useSettingsStore();
    expect(store.locale).toBe("de");
  });

  it("falls back to navigator language when no saved locale", () => {
    setNavigatorLanguage("de-DE");

    const store = useSettingsStore();
    expect(store.locale).toBe("de");
  });

  it("setLocale updates store, i18n, and localStorage", () => {
    const store = useSettingsStore();
    store.setLocale("en");

    expect(store.locale).toBe("en");
    expect(i18n.global.locale.value).toBe("en");
    expect(localStorage.getItem("voteflow_locale")).toBe("en");
  });
});
