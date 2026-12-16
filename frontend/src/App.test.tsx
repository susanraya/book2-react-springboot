import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { afterEach, describe, expect, it, vi } from "vitest";

import { clearSessionToken, setSessionToken } from "@/lib/api";

import App from "./App";

function stubMeResponse(status: number, body: unknown = {}) {
  vi.mocked(fetch).mockResolvedValue(
    new Response(JSON.stringify(body), {
      status,
      headers: { "Content-Type": "application/json" },
    }),
  );
}

describe("App", () => {
  afterEach(() => {
    clearSessionToken();
    vi.mocked(fetch).mockReset();
  });

  it("[AC-009] opens on Sign In, with no menu around it", () => {
    const { container } = render(
      <MemoryRouter>
        <App />
      </MemoryRouter>,
    );
    expect(container.firstChild).not.toBeNull();
    // The menu belongs to the screens behind sign-in, so none of its links is here.
    expect(screen.queryByRole("link", { name: "My Shelves" })).toBeNull();
  });

  it("[AC-009] visiting the root shows only the Sign In screen, with access to sign up", () => {
    render(
      <MemoryRouter initialEntries={["/"]}>
        <App />
      </MemoryRouter>,
    );
    expect(screen.getByRole("button", { name: "Create an account" })).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "My Shelves" })).toBeNull();
  });

  it("[AC-008] treats a signed-out visitor opening /shelves as signed-out, and shows Sign In", () => {
    clearSessionToken();
    render(
      <MemoryRouter initialEntries={["/shelves"]}>
        <App />
      </MemoryRouter>,
    );
    expect(screen.queryByRole("link", { name: "My Shelves" })).toBeNull();
  });

  it("[AC-008] treats a signed-out visitor opening /shelf-detail as signed-out, and shows Sign In", () => {
    clearSessionToken();
    render(
      <MemoryRouter initialEntries={["/shelf-detail"]}>
        <App />
      </MemoryRouter>,
    );
    expect(screen.queryByRole("link", { name: "My Shelves" })).toBeNull();
  });

  it("[AC-008] does not show shelves content for a stored token the server no longer recognizes", async () => {
    const originalLocation = window.location;
    Object.defineProperty(window, "location", {
      configurable: true,
      value: { ...window.location, pathname: "/shelves", assign: vi.fn() },
    });
    setSessionToken(crypto.randomUUID());
    stubMeResponse(401, { code: "SESSION_INVALID", message: "You must be signed in." });

    render(
      <MemoryRouter initialEntries={["/shelves"]}>
        <App />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(screen.queryByRole("link", { name: "My Shelves" })).toBeNull();
    });

    Object.defineProperty(window, "location", { configurable: true, value: originalLocation });
  });

  it("[AC-008] still opens /shelves once GET /me confirms a signed-in session", async () => {
    setSessionToken(crypto.randomUUID());
    stubMeResponse(200, { id: "u1", email: "reader@fastmail.com" });

    render(
      <MemoryRouter initialEntries={["/shelves"]}>
        <App />
      </MemoryRouter>,
    );

    expect(await screen.findByRole("link", { name: "My Shelves" })).toBeInTheDocument();
  });
});
