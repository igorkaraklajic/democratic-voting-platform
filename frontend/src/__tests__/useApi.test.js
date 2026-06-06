import { beforeEach, describe, it, expect, vi } from "vitest";

vi.mock("@/stores/AuthStore", () => {
  const logout = vi.fn();
  // expose mock for assertions
  globalThis.__mockLogout = logout;
  return {
    useAuthStore: () => ({ token: "mock-token", logout }),
  };
});

vi.mock("@/router", () => {
  const push = vi.fn();
  globalThis.__mockPush = push;
  return { default: { push } };
});

import { useApi } from "@/composables/useApi";

describe("useApi", () => {
  beforeEach(() => {
    globalThis.__mockLogout?.mockClear();
    globalThis.__mockPush?.mockClear();
    global.fetch = vi.fn();
  });

  it("returns parsed JSON on success", async () => {
    global.fetch.mockResolvedValue({
      ok: true,
      status: 200,
      headers: { get: () => "application/json" },
      json: () => Promise.resolve({ hello: "world" }),
      text: () => Promise.resolve(""),
    });

    const { apiFetch } = useApi();
    const res = await apiFetch("/test");
    expect(res).toEqual({ hello: "world" });
    expect(global.fetch).toHaveBeenCalled();
  });

  it("returns text on non-JSON success", async () => {
    global.fetch.mockResolvedValue({
      ok: true,
      status: 200,
      headers: { get: () => "text/plain" },
      json: () => Promise.resolve({}),
      text: () => Promise.resolve("ok"),
    });

    const { apiFetch } = useApi();
    const res = await apiFetch("/test");
    expect(res).toBe("ok");
  });

  it("handles 401 by logging out and redirecting", async () => {
    global.fetch.mockResolvedValue({
      ok: false,
      status: 401,
      headers: { get: () => "application/json" },
      json: () => Promise.resolve({ message: "Unauthorized" }),
      text: () => Promise.resolve(""),
    });

    const { apiFetch } = useApi();
    await expect(apiFetch("/test")).rejects.toHaveProperty("status", 401);
    expect(globalThis.__mockLogout).toHaveBeenCalled();
    expect(globalThis.__mockPush).toHaveBeenCalledWith({ name: "login" });
  });

  it("propagates backendErrors for JSON error responses", async () => {
    const backendErrors = [{ field: "name", message: "Required" }];
    global.fetch.mockResolvedValue({
      ok: false,
      status: 400,
      headers: { get: () => "application/json" },
      json: () => Promise.resolve({ message: "Bad Request", errors: backendErrors }),
      text: () => Promise.resolve(""),
    });

    const { apiFetch } = useApi();
    await expect(apiFetch("/test")).rejects.toMatchObject({
      status: 400,
      backendErrors,
      message: "Bad Request",
    });
    expect(globalThis.__mockLogout).not.toHaveBeenCalled();
    expect(globalThis.__mockPush).not.toHaveBeenCalled();
  });

  it("uses text error message for non-JSON errors", async () => {
    global.fetch.mockResolvedValue({
      ok: false,
      status: 500,
      headers: { get: () => "text/plain" },
      json: () => Promise.resolve({}),
      text: () => Promise.resolve("Server error"),
    });

    const { apiFetch } = useApi();
    await expect(apiFetch("/test")).rejects.toMatchObject({
      status: 500,
      message: "Server error",
    });
    expect(globalThis.__mockLogout).not.toHaveBeenCalled();
    expect(globalThis.__mockPush).not.toHaveBeenCalled();
  });

  it("wraps network errors with status 0", async () => {
    global.fetch.mockRejectedValue(new Error("network down"));

    const { apiFetch } = useApi();
    await expect(apiFetch("/test")).rejects.toMatchObject({ status: 0 });
    expect(globalThis.__mockLogout).toHaveBeenCalled();
  });
});
