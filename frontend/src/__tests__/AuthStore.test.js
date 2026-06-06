import { beforeEach, describe, it, expect } from "vitest";
import { setActivePinia, createPinia } from "pinia";
import { useAuthStore } from "@/stores/AuthStore";

describe("AuthStore", () => {
  beforeEach(() => {
    setActivePinia(createPinia());
    localStorage.clear();
  });

  it("login stores token and localStorage", () => {
    const store = useAuthStore();
    store.login({ token: "tok", email: "a@a.com" });

    expect(store.token).toBe("tok");
    expect(store.email).toBe("a@a.com");
    expect(store.isLoggedIn).toBe(true);
    expect(localStorage.getItem("user_token")).toBe("tok");
  });

  it("restoreSession loads token from localStorage", () => {
    localStorage.setItem("user_token", "tok");

    const store = useAuthStore();
    store.restoreSession();

    expect(store.token).toBe("tok");
    expect(store.isLoggedIn).toBe(true);
  });

  it("logout clears state and localStorage", () => {
    const store = useAuthStore();
    store.login({ token: "tok", email: "a@a.com" });
    store.logout();

    expect(store.token).toBeNull();
    expect(store.email).toBeNull();
    expect(store.isLoggedIn).toBe(false);
    expect(localStorage.getItem("user_token")).toBeNull();
  });
});
