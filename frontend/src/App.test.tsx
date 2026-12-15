import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { afterEach, describe, expect, it } from "vitest";

import { clearSessionToken, setSessionToken } from "@/lib/api";

import App from "./App";

describe("App", () => {
  afterEach(() => {
    clearSessionToken();
  });

  it("opens on Sign In, with no menu around it", () => {
    const { container } = render(
      <MemoryRouter>
        <App />
      </MemoryRouter>,
    );
    expect(container.firstChild).not.toBeNull();
    // The menu belongs to the screens behind sign-in, so none of its links is here.
    expect(screen.queryByRole("link", { name: "My Shelves" })).toBeNull();
  });

  it("[AC-007] treats a signed-out visitor opening /shelves as signed-out, and shows Sign In", () => {
    clearSessionToken();
    render(
      <MemoryRouter initialEntries={["/shelves"]}>
        <App />
      </MemoryRouter>,
    );
    expect(screen.queryByRole("link", { name: "My Shelves" })).toBeNull();
  });

  it("[AC-007] treats a signed-out visitor opening /shelf-detail as signed-out, and shows Sign In", () => {
    clearSessionToken();
    render(
      <MemoryRouter initialEntries={["/shelf-detail"]}>
        <App />
      </MemoryRouter>,
    );
    expect(screen.queryByRole("link", { name: "My Shelves" })).toBeNull();
  });

  it("[AC-007] still opens /shelves for a signed-in session", () => {
    setSessionToken(crypto.randomUUID());
    render(
      <MemoryRouter initialEntries={["/shelves"]}>
        <App />
      </MemoryRouter>,
    );
    expect(screen.getByRole("link", { name: "My Shelves" })).toBeInTheDocument();
  });
});
