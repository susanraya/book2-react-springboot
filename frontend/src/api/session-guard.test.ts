import { afterEach, describe, expect, it, vi } from "vitest";

import { clearSessionToken, getSessionToken, setSessionToken } from "@/lib/api";

import { isSessionEndedResponse, sessionGuard } from "./session-guard";

// Pure checks: a 401 on a shelf or book path or action is a session that has ended
// (AC-008), never a rejected sign-in/sign-up attempt.
describe("isSessionEndedResponse", () => {
  it("[AC-008] treats a 401 on a shelves page/action as a session that has ended", () => {
    expect(isSessionEndedResponse("/shelves", 401)).toBe(true);
    expect(isSessionEndedResponse("/shelves/1", 401)).toBe(true);
  });

  it("[AC-008] treats a 401 on a book page/action as a session that has ended", () => {
    expect(isSessionEndedResponse("/shelves/1/books", 401)).toBe(true);
    expect(isSessionEndedResponse("/books/1", 401)).toBe(true);
  });

  it("[AC-008] treats a 401 on GET /me as a session that has ended", () => {
    expect(isSessionEndedResponse("/me", 401)).toBe(true);
  });

  it("does not treat a 401 rejecting a sign-in attempt as a session that has ended", () => {
    expect(isSessionEndedResponse("/auth/signin", 401)).toBe(false);
  });

  it("does not treat a 401 rejecting a sign-up attempt as a session that has ended", () => {
    expect(isSessionEndedResponse("/auth/signup", 401)).toBe(false);
  });

  it("does not treat a non-401 status as a session that has ended", () => {
    expect(isSessionEndedResponse("/shelves", 500)).toBe(false);
  });
});

describe("sessionGuard middleware", () => {
  const originalLocation = window.location;

  function stubLocation(pathname: string) {
    const assign = vi.fn();
    Object.defineProperty(window, "location", {
      configurable: true,
      value: { ...window.location, pathname, assign },
    });
    return assign;
  }

  afterEach(() => {
    Object.defineProperty(window, "location", { configurable: true, value: originalLocation });
    clearSessionToken();
  });

  it("[AC-008] drops the stored session and sends a signed-out visitor's shelf request to Sign In", async () => {
    stubLocation("/shelves");
    setSessionToken(crypto.randomUUID());

    const response = new Response(null, { status: 401 });
    await sessionGuard.onResponse?.({
      request: new Request("http://localhost/shelves"),
      response,
    } as Parameters<NonNullable<typeof sessionGuard.onResponse>>[0]);

    expect(getSessionToken()).toBeNull();
    expect(window.location.assign).toHaveBeenCalledWith("/sign-in");
  });

  it("[AC-008] drops the stored session and sends a signed-out visitor's book action to Sign In", async () => {
    stubLocation("/shelf-detail");
    setSessionToken(crypto.randomUUID());

    const response = new Response(null, { status: 401 });
    await sessionGuard.onResponse?.({
      request: new Request("http://localhost/books/1"),
      response,
    } as Parameters<NonNullable<typeof sessionGuard.onResponse>>[0]);

    expect(getSessionToken()).toBeNull();
    expect(window.location.assign).toHaveBeenCalledWith("/sign-in");
  });
});
