import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { api } from "@/api/client";
import { clearSessionToken, getSessionToken, setSessionToken } from "@/lib/api";

// Needed so src/App.tsx's module-level `api.use(sessionGuard)` runs before any test
// here calls the client: importing App registers the middleware this file exercises.
import "@/App";

// The client captures `globalThis.fetch` once, when it is created (see
// openapi-fetch's `createClient`), so a later `vi.stubGlobal("fetch", ...)` would
// replace a reference the client never looks at again. test-setup.ts already installs
// a `vi.fn` there before the client is built: reconfigure that same mock instead.
function stubFetch(status: number, body: unknown = {}) {
  vi.mocked(fetch).mockResolvedValue(
    new Response(JSON.stringify(body), {
      status,
      headers: { "Content-Type": "application/json" },
    }),
  );
}

function stubLocation(pathname: string) {
  const assign = vi.fn();
  Object.defineProperty(window, "location", {
    configurable: true,
    value: { ...window.location, pathname, assign },
  });
  return assign;
}

describe("api client - session guard (AC-010)", () => {
  const originalLocation = window.location;

  beforeEach(() => {
    stubLocation("/shelves");
  });

  afterEach(() => {
    Object.defineProperty(window, "location", { configurable: true, value: originalLocation });
    vi.mocked(fetch).mockReset();
    clearSessionToken();
  });

  it("[AC-010] clears the stored session and routes to Sign In when a request comes back 401", async () => {
    setSessionToken(crypto.randomUUID());
    stubFetch(401, { code: "SESSION_INVALID", message: "You must be signed in." });

    await api.GET("/me");

    expect(getSessionToken()).toBeNull();
    expect(window.location.assign).toHaveBeenCalledWith("/sign-in");
  });

  it("[AC-010] does not clear the session or redirect for a 401 rejecting a sign-in attempt", async () => {
    const token = crypto.randomUUID();
    setSessionToken(token);
    stubFetch(401, { code: "INVALID_CREDENTIALS", message: "Invalid email or password." });

    await api.POST("/auth/signin", {
      body: { email: "reader@fastmail.com", password: "wrong-password" },
    });

    expect(getSessionToken()).toBe(token);
    expect(window.location.assign).not.toHaveBeenCalled();
  });

  it("[AC-010] does not redirect again when already on the Sign In screen", async () => {
    stubLocation("/sign-in");
    setSessionToken(crypto.randomUUID());
    stubFetch(401, { code: "SESSION_INVALID", message: "You must be signed in." });

    await api.GET("/me");

    expect(getSessionToken()).toBeNull();
    expect(window.location.assign).not.toHaveBeenCalled();
  });

  it("leaves a successful response untouched", async () => {
    setSessionToken(crypto.randomUUID());
    stubFetch(200, { id: "u1", email: "reader@fastmail.com" });

    const { data, error } = await api.GET("/me");

    expect(error).toBeUndefined();
    expect(data).toEqual({ id: "u1", email: "reader@fastmail.com" });
    expect(getSessionToken()).not.toBeNull();
    expect(window.location.assign).not.toHaveBeenCalled();
  });
});
