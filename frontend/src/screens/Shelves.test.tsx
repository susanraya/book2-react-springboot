import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { afterEach, describe, expect, it, vi } from "vitest";

import { api } from "@/api/client";
import { clearSessionToken, getSessionToken, setSessionToken } from "@/lib/api";

import Screen from "./Shelves";

vi.mock("@/api/client", () => ({
  api: {
    GET: vi.fn(),
    POST: vi.fn(),
    PATCH: vi.fn(),
    DELETE: vi.fn(),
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
    vi.mocked(api.GET).mockReset();
    vi.mocked(api.POST).mockReset();
    vi.mocked(api.PATCH).mockReset();
    vi.mocked(api.DELETE).mockReset();
  });

  it("[AC-034] fetches the saved shelves from the server on entry and shows them", async () => {
    vi.mocked(api.GET).mockResolvedValue({
      data: [
        { id: "shf_1", name: "To Read" },
        { id: "shf_2", name: "Finished in 2026" },
      ],
      error: undefined,
    });

    renderScreen();

    expect(api.GET).toHaveBeenCalledWith("/shelves");
    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
      expect(screen.getByText("Finished in 2026")).toBeInTheDocument();
    });
  });

  it("[AC-035] fetches fresh shelves again on every entry, not stale client state", async () => {
    vi.mocked(api.GET).mockResolvedValueOnce({
      data: [{ id: "shf_1", name: "To Read" }],
      error: undefined,
    });

    const { unmount } = renderScreen();
    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
    });
    unmount();

    vi.mocked(api.GET).mockResolvedValueOnce({
      data: [{ id: "shf_9", name: "Restarted collection" }],
      error: undefined,
    });

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Restarted collection")).toBeInTheDocument();
    });
    expect(screen.queryByText("To Read")).not.toBeInTheDocument();
    expect(api.GET).toHaveBeenCalledTimes(2);
  });

  it("[AC-020] shows only the shelves the server returns for the signed-in user", async () => {
    vi.mocked(api.GET).mockResolvedValue({
      data: [
        { id: "shf_1", name: "To Read" },
        { id: "shf_2", name: "Finished in 2026" },
      ],
      error: undefined,
    });

    renderScreen();

    expect(api.GET).toHaveBeenCalledWith("/shelves");
    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
      expect(screen.getByText("Finished in 2026")).toBeInTheDocument();
    });
    expect(screen.getByText(/2 shelves, 0 books, 0 read\./)).toBeInTheDocument();
  });

  it("[AC-021] shows an empty state and the option to create a shelf when there are no shelves", async () => {
    vi.mocked(api.GET).mockResolvedValue({ data: [], error: undefined });

    renderScreen();

    await waitFor(() => {
      expect(
        screen.getByText(
          "No shelves yet. Name your first one above, say To Read or Finished in 2026, and it appears here.",
        ),
      ).toBeInTheDocument();
    });
    expect(screen.getByLabelText("Shelf name")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Create shelf" })).toBeInTheDocument();
  });

  it("[AC-034] shows the empty message when the account has no saved shelves", async () => {
    vi.mocked(api.GET).mockResolvedValue({ data: [], error: undefined });

    renderScreen();

    await waitFor(() => {
      expect(
        screen.getByText(
          "No shelves yet. Name your first one above, say To Read or Finished in 2026, and it appears here.",
        ),
      ).toBeInTheDocument();
    });
  });

  it("[AC-034] shows a way to retry when the shelves cannot be loaded from the server", async () => {
    vi.mocked(api.GET).mockRejectedValue(new Error("network error"));

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByRole("button", { name: "Try again" })).toBeInTheDocument();
    });

    vi.mocked(api.GET).mockResolvedValueOnce({
      data: [{ id: "shf_1", name: "To Read" }],
      error: undefined,
    });
    await user.click(screen.getByRole("button", { name: "Try again" }));

    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
    });
  });

  it("[AC-006] signs out: calls the sign-out endpoint and clears the local session", async () => {
    setSessionToken(crypto.randomUUID());
    vi.mocked(api.GET).mockResolvedValue({ data: [], error: undefined });
    vi.mocked(api.POST).mockResolvedValue({ data: {}, error: undefined });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText(/No shelves yet/)).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Sign out" }));

    await waitFor(() => {
      expect(api.POST).toHaveBeenCalledWith("/auth/signout");
    });
    expect(getSessionToken()).toBeNull();
  });

  it("[AC-006] signs out even when the sign-out call fails", async () => {
    setSessionToken(crypto.randomUUID());
    vi.mocked(api.GET).mockResolvedValue({ data: [], error: undefined });
    vi.mocked(api.POST).mockRejectedValue(new Error("network error"));

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText(/No shelves yet/)).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Sign out" }));

    await waitFor(() => {
      expect(getSessionToken()).toBeNull();
    });
  });

  it("[AC-011] creates a shelf and shows it in the shelf list", async () => {
    vi.mocked(api.GET).mockResolvedValue({ data: [], error: undefined });
    vi.mocked(api.POST).mockResolvedValue({
      data: { id: "shf_1", name: "To Read" },
      error: undefined,
    });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText(/No shelves yet/)).toBeInTheDocument();
    });

    await user.type(screen.getByLabelText("Shelf name"), "To Read");
    await user.click(screen.getByRole("button", { name: "Create shelf" }));

    expect(api.POST).toHaveBeenCalledWith("/shelves", { body: { name: "To Read" } });
    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
    });
  });

  it("[AC-012] does not create the shelf and says the name is taken", async () => {
    vi.mocked(api.GET).mockResolvedValue({
      data: [{ id: "shf_1", name: "To Read" }],
      error: undefined,
    });
    vi.mocked(api.POST).mockResolvedValue({
      data: undefined,
      error: { code: "SHELF_NAME_TAKEN", message: "name is taken" },
    });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
    });

    await user.type(screen.getByLabelText("Shelf name"), "To Read");
    await user.click(screen.getByRole("button", { name: "Create shelf" }));

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent("name is taken");
    });
    expect(api.GET).toHaveBeenCalledTimes(1);
  });

  it("[AC-013] does not create the shelf and says the name may be at most 100 characters", async () => {
    vi.mocked(api.GET).mockResolvedValue({ data: [], error: undefined });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText(/No shelves yet/)).toBeInTheDocument();
    });

    await user.type(screen.getByLabelText("Shelf name"), "a".repeat(101));
    await user.click(screen.getByRole("button", { name: "Create shelf" }));

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent(
        "The name may be at most 100 characters.",
      );
    });
    expect(api.POST).not.toHaveBeenCalled();
  });

  it("[AC-014] does not create the shelf and says a name is required", async () => {
    vi.mocked(api.GET).mockResolvedValue({ data: [], error: undefined });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText(/No shelves yet/)).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Create shelf" }));

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent("A name is required.");
    });
    expect(api.POST).not.toHaveBeenCalled();
  });

  it("[AC-015] renames a shelf and shows the updated name", async () => {
    vi.mocked(api.GET).mockResolvedValue({
      data: [{ id: "shf_1", name: "To Read" }],
      error: undefined,
    });
    vi.mocked(api.PATCH).mockResolvedValue({
      data: { id: "shf_1", name: "Finished" },
      error: undefined,
    });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Rename To Read" }));
    const field = screen.getByLabelText("New name for To Read");
    await user.clear(field);
    await user.type(field, "Finished");
    await user.click(screen.getByRole("button", { name: "Save name" }));

    expect(api.PATCH).toHaveBeenCalledWith("/shelves/{shelfId}", {
      params: { path: { shelfId: "shf_1" } },
      body: { name: "Finished" },
    });
    await waitFor(() => {
      expect(screen.getByText("Finished")).toBeInTheDocument();
    });
    expect(screen.queryByText("To Read")).not.toBeInTheDocument();
  });

  it("[AC-016] does not rename the shelf and says the name is taken", async () => {
    vi.mocked(api.GET).mockResolvedValue({
      data: [
        { id: "shf_1", name: "To Read" },
        { id: "shf_2", name: "Finished" },
      ],
      error: undefined,
    });
    vi.mocked(api.PATCH).mockResolvedValue({
      data: undefined,
      error: { code: "SHELF_NAME_TAKEN", message: "name is taken" },
    });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Rename To Read" }));
    const field = screen.getByLabelText("New name for To Read");
    await user.clear(field);
    await user.type(field, "Finished");
    await user.click(screen.getByRole("button", { name: "Save name" }));

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent("name is taken");
    });
    expect(screen.getByText("To Read")).toBeInTheDocument();
  });

  it("[AC-017] does not rename the shelf and says a name is required", async () => {
    vi.mocked(api.GET).mockResolvedValue({
      data: [{ id: "shf_1", name: "To Read" }],
      error: undefined,
    });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Rename To Read" }));
    const field = screen.getByLabelText("New name for To Read");
    await user.clear(field);
    await user.click(screen.getByRole("button", { name: "Save name" }));

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent("A name is required.");
    });
    expect(api.PATCH).not.toHaveBeenCalled();
  });

  it("[AC-017] does not rename the shelf and says the name may be at most 100 characters", async () => {
    vi.mocked(api.GET).mockResolvedValue({
      data: [{ id: "shf_1", name: "To Read" }],
      error: undefined,
    });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Rename To Read" }));
    const field = screen.getByLabelText("New name for To Read");
    await user.clear(field);
    await user.type(field, "a".repeat(101));
    await user.click(screen.getByRole("button", { name: "Save name" }));

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent(
        "The name may be at most 100 characters.",
      );
    });
    expect(api.PATCH).not.toHaveBeenCalled();
  });

  it("[AC-018] deletes a shelf and its books, and it no longer appears", async () => {
    vi.mocked(api.GET).mockResolvedValue({
      data: [
        { id: "shf_1", name: "To Read", books: 3 },
        { id: "shf_2", name: "Finished" },
      ],
      error: undefined,
    });
    vi.mocked(api.DELETE).mockResolvedValue({ data: {}, error: undefined });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Delete To Read" }));
    await user.click(screen.getByRole("button", { name: "Delete shelf and books" }));

    expect(api.DELETE).toHaveBeenCalledWith("/shelves/{shelfId}", {
      params: { path: { shelfId: "shf_1" } },
    });
    await waitFor(() => {
      expect(screen.queryByText("To Read")).not.toBeInTheDocument();
    });
    expect(screen.getByText("Finished")).toBeInTheDocument();
  });

  it("[AC-019] the deleted shelf no longer appears after viewing the shelf list again", async () => {
    vi.mocked(api.GET).mockResolvedValueOnce({
      data: [{ id: "shf_1", name: "To Read" }],
      error: undefined,
    });
    vi.mocked(api.DELETE).mockResolvedValue({ data: {}, error: undefined });

    const user = userEvent.setup();
    const { unmount } = renderScreen();

    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Delete To Read" }));
    await user.click(screen.getByRole("button", { name: "Delete shelf and books" }));

    await waitFor(() => {
      expect(screen.queryByText("To Read")).not.toBeInTheDocument();
    });
    unmount();

    vi.mocked(api.GET).mockResolvedValueOnce({ data: [], error: undefined });
    renderScreen();

    await waitFor(() => {
      expect(
        screen.getByText(
          "No shelves yet. Name your first one above, say To Read or Finished in 2026, and it appears here.",
        ),
      ).toBeInTheDocument();
    });
    expect(screen.queryByText("To Read")).not.toBeInTheDocument();
  });

  it("[AC-018] keeps the shelf and shows a message when deletion fails on the server", async () => {
    vi.mocked(api.GET).mockResolvedValue({
      data: [{ id: "shf_1", name: "To Read" }],
      error: undefined,
    });
    vi.mocked(api.DELETE).mockResolvedValue({
      data: undefined,
      error: { code: "NOT_FOUND", message: "not found" },
    });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Delete To Read" }));
    await user.click(screen.getByRole("button", { name: "Delete shelf and books" }));

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent(
        "The shelf could not be deleted. Try again.",
      );
    });
    expect(screen.getByText("To Read")).toBeInTheDocument();
  });

  it("[AC-038] never asks for payment, billing or subscription details", async () => {
    vi.mocked(api.GET).mockResolvedValue({ data: [], error: undefined });

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText(/No shelves yet/)).toBeInTheDocument();
    });

    expect(
      screen.queryByLabelText(/card number|billing address|subscription plan|cvv/i),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /pay|subscribe|upgrade|checkout/i }),
    ).not.toBeInTheDocument();
  });

  it("[AC-039] never offers email sending, uploads, password reset or account deletion", async () => {
    vi.mocked(api.GET).mockResolvedValue({
      data: [{ id: "shf_1", name: "To Read" }],
      error: undefined,
    });

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("To Read")).toBeInTheDocument();
    });

    expect(document.querySelector('input[type="file"]')).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /delete account|close account/i }),
    ).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /send email|resend/i })).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /forgot password|reset password/i }),
    ).not.toBeInTheDocument();
  });
});
