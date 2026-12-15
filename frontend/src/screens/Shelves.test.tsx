import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { afterEach, describe, expect, it, vi } from "vitest";

import { api } from "@/api/client";
import { clearSessionToken, getSessionToken, setSessionToken } from "@/lib/api";

import Screen from "./Shelves";

vi.mock("@/api/client", () => ({
  api: {
    POST: vi.fn(),
  },
}));

function renderScreen() {
  return render(
    <MemoryRouter>
      <Screen />
    </MemoryRouter>,
  );
}

describe("Shelves", () => {
  afterEach(() => {
    clearSessionToken();
    vi.mocked(api.POST).mockReset();
  });

  it("[AC-006] signs out: calls the sign-out endpoint and clears the local session", async () => {
    setSessionToken(crypto.randomUUID());
    vi.mocked(api.POST).mockResolvedValue({ data: {}, error: undefined });

    const user = userEvent.setup();
    renderScreen();

    await user.click(screen.getByRole("button", { name: "Sign out" }));

    await waitFor(() => {
      expect(api.POST).toHaveBeenCalledWith("/auth/signout");
    });
    expect(getSessionToken()).toBeNull();
  });

  it("[AC-006] signs out even when the sign-out call fails", async () => {
    setSessionToken(crypto.randomUUID());
    vi.mocked(api.POST).mockRejectedValue(new Error("network error"));

    const user = userEvent.setup();
    renderScreen();

    await user.click(screen.getByRole("button", { name: "Sign out" }));

    await waitFor(() => {
      expect(getSessionToken()).toBeNull();
    });
  });
});
