import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { afterEach, describe, expect, it, vi } from "vitest";

import { api } from "@/api/client";
import { clearSessionToken, getSessionToken } from "@/lib/api";

import Screen from "./SignIn";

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

async function fillAndSubmit(
  user: ReturnType<typeof userEvent.setup>,
  email: string,
  password: string,
) {
  if (email) {
    await user.type(screen.getByLabelText("Email"), email);
  }
  if (password) {
    await user.type(screen.getByLabelText("Password"), password);
  }
  await user.click(screen.getByRole("button", { name: /sign in/i }));
}

describe("SignIn", () => {
  afterEach(() => {
    clearSessionToken();
    vi.mocked(api.POST).mockReset();
  });

  it("[AC-004] signs in, starts the session and redirects to the shelves screen", async () => {
    const token = crypto.randomUUID();
    vi.mocked(api.POST).mockResolvedValue({ data: { sessionToken: token }, error: undefined });

    const user = userEvent.setup();
    renderScreen();

    await fillAndSubmit(user, "reader@fastmail.com", "a-strong-password");

    await waitFor(() => {
      expect(screen.getByText("Signed in. Opening your shelves.")).toBeInTheDocument();
    });

    expect(api.POST).toHaveBeenCalledWith("/auth/signin", {
      body: { email: "reader@fastmail.com", password: "a-strong-password" },
    });
    expect(getSessionToken()).toBe(token);
  });

  it("[AC-005] shows the generic invalid-credentials message and does not sign in", async () => {
    vi.mocked(api.POST).mockResolvedValue({
      data: undefined,
      error: { code: "INVALID_CREDENTIALS", message: "Invalid email or password." },
    });

    const user = userEvent.setup();
    renderScreen();

    await fillAndSubmit(user, "reader@fastmail.com", "wrong-password");

    await waitFor(() => {
      expect(screen.getByText("Invalid email or password.")).toBeInTheDocument();
    });

    expect(screen.queryByText("Signed in. Opening your shelves.")).not.toBeInTheDocument();
    expect(getSessionToken()).toBeNull();
  });

  it("[AC-005] shows the generic message regardless of whether the email is registered", async () => {
    vi.mocked(api.POST).mockResolvedValue({
      data: undefined,
      error: { code: "INVALID_CREDENTIALS", message: "Invalid email or password." },
    });

    const user = userEvent.setup();
    renderScreen();

    await fillAndSubmit(user, "unregistered@fastmail.com", "whatever-password");

    await waitFor(() => {
      expect(screen.getByText("Invalid email or password.")).toBeInTheDocument();
    });

    expect(getSessionToken()).toBeNull();
  });

  it("[AC-038] never asks for payment, billing or subscription details", async () => {
    renderScreen();

    expect(
      screen.queryByLabelText(/card number|billing address|subscription plan|cvv/i),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /pay|subscribe|upgrade|checkout/i }),
    ).not.toBeInTheDocument();
  });

  it("[AC-039] never offers email sending, uploads, password reset or account deletion", async () => {
    renderScreen();

    expect(document.querySelector('input[type="file"]')).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /forgot password|reset password/i }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("link", { name: /forgot password|reset password/i }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /delete account|close account/i }),
    ).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /send email|resend/i })).not.toBeInTheDocument();
  });
});
