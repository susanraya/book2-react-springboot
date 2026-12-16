import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { afterEach, describe, expect, it, vi } from "vitest";

import { api } from "@/api/client";
import { clearSessionToken, getSessionToken } from "@/lib/api";

import Screen from "./SignUp";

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
  await user.click(screen.getByRole("button", { name: /create account/i }));
}

describe("SignUp", () => {
  afterEach(() => {
    clearSessionToken();
    vi.mocked(api.POST).mockReset();
  });

  it("[AC-001] creates the account, signs the user in, and shows the success state", async () => {
    const token = crypto.randomUUID();
    vi.mocked(api.POST).mockResolvedValue({ data: { sessionToken: token }, error: undefined });

    const user = userEvent.setup();
    renderScreen();

    await fillAndSubmit(user, "reader@fastmail.com", "a-strong-password");

    await waitFor(() => {
      expect(screen.getByText("Account created. You are signed in.")).toBeInTheDocument();
    });

    expect(api.POST).toHaveBeenCalledWith("/auth/signup", {
      body: { email: "reader@fastmail.com", password: "a-strong-password" },
    });
    expect(getSessionToken()).toBe(token);
  });

  it("[AC-002] shows the taken-email message and does not sign in", async () => {
    vi.mocked(api.POST).mockResolvedValue({
      data: undefined,
      error: { code: "EMAIL_ALREADY_REGISTERED", message: "This email is already registered." },
    });

    const user = userEvent.setup();
    renderScreen();

    await fillAndSubmit(user, "susan.raya@quorq.ai", "a-strong-password");

    await waitFor(() => {
      expect(screen.getByText("That email is already registered.")).toBeInTheDocument();
    });

    expect(getSessionToken()).toBeNull();
  });

  it("[AC-003] shows the required-fields message when the password is left blank", async () => {
    const user = userEvent.setup();
    renderScreen();

    await fillAndSubmit(user, "reader@fastmail.com", "");

    expect(await screen.findAllByText("Email and password are both required.")).not.toHaveLength(0);
    expect(api.POST).not.toHaveBeenCalled();
  });

  it("[AC-003] shows the required-fields message when the email is left blank", async () => {
    const user = userEvent.setup();
    renderScreen();

    await fillAndSubmit(user, "", "a-strong-password");

    expect(await screen.findAllByText("Email and password are both required.")).not.toHaveLength(0);
    expect(api.POST).not.toHaveBeenCalled();
  });

  it("[AC-003] surfaces the API's required-fields message when the server rejects the submission", async () => {
    vi.mocked(api.POST).mockResolvedValue({
      data: undefined,
      error: {
        code: "VALIDATION_REQUIRED_FIELDS",
        message: "Email and password are both required.",
      },
    });

    const user = userEvent.setup();
    renderScreen();

    await fillAndSubmit(user, "reader@fastmail.com", "a-strong-password");

    await waitFor(() => {
      expect(screen.getAllByText("Email and password are both required.").length).toBeGreaterThan(
        0,
      );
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
