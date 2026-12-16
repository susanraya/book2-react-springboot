import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { afterEach, describe, expect, it, vi } from "vitest";

import { api } from "@/api/client";

import Screen from "./ShelfDetail";

vi.mock("@/api/client", () => ({
  api: {
    GET: vi.fn(),
    POST: vi.fn(),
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

function mockShelfAndBooks(shelves, books) {
  vi.mocked(api.GET).mockImplementation((path) => {
    if (path === "/shelves") {
      return Promise.resolve({ data: shelves, error: undefined });
    }
    if (path === "/shelves/{shelfId}/books") {
      return Promise.resolve({ data: books, error: undefined });
    }
    return Promise.resolve({ data: undefined, error: undefined });
  });
}

describe("ShelfDetail", () => {
  afterEach(() => {
    vi.mocked(api.GET).mockReset();
    vi.mocked(api.POST).mockReset();
    vi.mocked(api.DELETE).mockReset();
  });

  it("[AC-025] lists books newest-first even when the server sends them out of order", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [
        {
          id: "bk_1",
          title: "Older book",
          author: "A. Writer",
          isRead: false,
          createdAt: "2026-01-01T00:00:00Z",
        },
        {
          id: "bk_2",
          title: "Newest book",
          author: "B. Writer",
          isRead: true,
          createdAt: "2026-06-01T00:00:00Z",
        },
        {
          id: "bk_3",
          title: "Middle book",
          author: "C. Writer",
          isRead: false,
          createdAt: "2026-03-01T00:00:00Z",
        },
      ],
    );

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Newest book")).toBeInTheDocument();
    });

    const titles = screen
      .getAllByRole("row")
      .map((row) => row.textContent)
      .filter((text) => text && /book/i.test(text));
    const order = ["Newest book", "Middle book", "Older book"].map((title) =>
      titles.findIndex((t) => t?.includes(title)),
    );
    expect(order[0]).toBeLessThan(order[1]);
    expect(order[1]).toBeLessThan(order[2]);
  });

  it("[AC-025] shows each book's title, author and read/unread status", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [
        { id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true },
        { id: "bk_2", title: "Piranesi", author: "Susanna Clarke", isRead: false },
      ],
    );

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });

    expect(screen.getByText("Samantha Harvey")).toBeInTheDocument();
    expect(screen.getByText("Piranesi")).toBeInTheDocument();
    expect(screen.getByText("Susanna Clarke")).toBeInTheDocument();
    expect(screen.getByText("Read")).toBeInTheDocument();
    expect(screen.getByText("Not read")).toBeInTheDocument();
  });

  it("[AC-026] shows an empty state indicating there are no books yet", async () => {
    mockShelfAndBooks([{ id: "shl_7", name: "Currently reading" }], []);

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("This shelf is empty")).toBeInTheDocument();
    });
    expect(screen.getByText(/yet/i)).toBeInTheDocument();
  });

  it("[AC-034] fetches the saved shelf and its books from the server on entry", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [
        { id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true },
        { id: "bk_2", title: "Piranesi", author: "Susanna Clarke", isRead: false },
      ],
    );

    renderScreen();

    expect(api.GET).toHaveBeenCalledWith("/shelves");
    await waitFor(() => {
      expect(screen.getByText("Currently reading")).toBeInTheDocument();
      expect(screen.getByText("Orbital")).toBeInTheDocument();
      expect(screen.getByText("Piranesi")).toBeInTheDocument();
    });
    expect(api.GET).toHaveBeenCalledWith("/shelves/{shelfId}/books", {
      params: { path: { shelfId: "shl_7" } },
    });
  });

  it("[AC-035] fetches the books again on every entry, not stale client state", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [{ id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true }],
    );
    const { unmount } = renderScreen();
    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });
    unmount();

    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [{ id: "bk_9", title: "Restarted find", author: "A. Writer", isRead: false }],
    );

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Restarted find")).toBeInTheDocument();
    });
    expect(screen.queryByText("Orbital")).not.toBeInTheDocument();
  });

  it("[AC-034] shows the empty message when the shelf has no saved books", async () => {
    mockShelfAndBooks([{ id: "shl_7", name: "Currently reading" }], []);

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("This shelf is empty")).toBeInTheDocument();
    });
  });

  it("[AC-034] shows a way to retry when the shelf cannot be loaded from the server", async () => {
    vi.mocked(api.GET).mockRejectedValue(new Error("network error"));

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByRole("button", { name: "Try again" })).toBeInTheDocument();
    });

    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [{ id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true }],
    );
    await user.click(screen.getByRole("button", { name: "Try again" }));

    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });
  });

  it("[AC-037] exposes no per-user UI control for the shelf's book limit", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [{ id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true }],
    );

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });

    // The limit is shown as server-enforced text, never as a setting the user can change.
    expect(screen.queryAllByRole("spinbutton")).toHaveLength(0);
    expect(screen.queryByLabelText(/capacity|limit/i)).not.toBeInTheDocument();
    expect(
      screen.queryByRole("textbox", { name: /capacity|limit|max.*books/i }),
    ).not.toBeInTheDocument();
    expect(screen.queryByRole("spinbutton", { name: /capacity|limit/i })).not.toBeInTheDocument();
    expect(screen.getAllByRole("textbox")).toHaveLength(2); // only Title and Author
    const footerText = Array.from(document.querySelectorAll("footer p")).map((p) => p.textContent);
    expect(footerText.some((t) => t?.includes("The limit is set on the server, not per"))).toBe(
      true,
    );
  });

  it("[AC-038] never asks for payment, billing or subscription details", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [{ id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true }],
    );

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });

    expect(
      screen.queryByLabelText(/card number|billing address|subscription plan|cvv/i),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /pay|subscribe|upgrade|checkout/i }),
    ).not.toBeInTheDocument();
  });

  it("[AC-039] never offers email sending, cover-image upload, password reset or account deletion", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [{ id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true }],
    );

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });

    expect(document.querySelector('input[type="file"]')).not.toBeInTheDocument();
    expect(screen.queryByLabelText(/cover image|cover photo/i)).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /delete account|close account/i }),
    ).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /send email|resend/i })).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /forgot password|reset password/i }),
    ).not.toBeInTheDocument();
  });

  it("[AC-022] adds a book with a title and an author, marked unread by default", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [{ id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true }],
    );
    vi.mocked(api.POST).mockResolvedValue({
      data: { id: "bk_2", title: "Piranesi", author: "Susanna Clarke", isRead: false },
      error: undefined,
    });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });

    await user.type(screen.getByLabelText("Title *"), "Piranesi");
    await user.type(screen.getByLabelText("Author *"), "Susanna Clarke");
    await user.click(screen.getByRole("button", { name: "Add book" }));

    expect(api.POST).toHaveBeenCalledWith("/shelves/{shelfId}/books", {
      params: { path: { shelfId: "shl_7" } },
      body: { title: "Piranesi", author: "Susanna Clarke" },
    });
    await waitFor(() => {
      expect(screen.getByText("Piranesi")).toBeInTheDocument();
      expect(screen.getByText("Not read")).toBeInTheDocument();
    });
  });

  it("[AC-023] tells the user title and author are both required when either is left blank", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [{ id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true }],
    );

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });

    await user.type(screen.getByLabelText("Author *"), "Susanna Clarke");
    await user.click(screen.getByRole("button", { name: "Add book" }));

    await waitFor(() => {
      expect(screen.getByText("Enter title.")).toBeInTheDocument();
    });
    expect(api.POST).not.toHaveBeenCalled();
  });

  it("[AC-023] does not add the book when submitted with both fields blank", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [{ id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true }],
    );

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Add book" }));

    await waitFor(() => {
      expect(screen.getByText("Enter title.")).toBeInTheDocument();
      expect(screen.getByText("Enter author.")).toBeInTheDocument();
    });
    expect(api.POST).not.toHaveBeenCalled();
  });

  it("[AC-024] tells the user the shelf is full and does not add the book", async () => {
    const fullBooks = Array.from({ length: 50 }).map((_, i) => ({
      id: "bk_" + i,
      title: "Book " + i,
      author: "Author " + i,
      isRead: false,
    }));
    mockShelfAndBooks([{ id: "shl_7", name: "Currently reading" }], fullBooks);

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Shelf is full.")).toBeInTheDocument();
    });
    expect(screen.queryByRole("button", { name: "Add book" })).not.toBeInTheDocument();
    expect(api.POST).not.toHaveBeenCalled();
  });

  it("[AC-024] shows the shelf-full message from the server when adding to a shelf that filled up elsewhere", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [{ id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true }],
    );
    vi.mocked(api.POST).mockResolvedValue({
      data: undefined,
      error: { code: "SHELF_FULL", message: "This shelf is full." },
    });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });

    await user.type(screen.getByLabelText("Title *"), "Piranesi");
    await user.type(screen.getByLabelText("Author *"), "Susanna Clarke");
    await user.click(screen.getByRole("button", { name: "Add book" }));

    await waitFor(() => {
      expect(screen.getByText(/Shelf is full\./)).toBeInTheDocument();
    });
    expect(screen.queryByText("Piranesi")).not.toBeInTheDocument();
  });

  it("[AC-029] deletes a book on the server and removes it from the shelf", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [
        { id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true },
        { id: "bk_2", title: "Piranesi", author: "Susanna Clarke", isRead: false },
      ],
    );
    vi.mocked(api.DELETE).mockResolvedValue({ data: {}, error: undefined });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Delete Orbital" }));
    await user.click(screen.getByRole("button", { name: "Delete book" }));

    expect(api.DELETE).toHaveBeenCalledWith("/books/{bookId}", {
      params: { path: { bookId: "bk_1" } },
    });
    await waitFor(() => {
      expect(screen.queryByText("Orbital")).not.toBeInTheDocument();
    });
    expect(screen.getByText("Piranesi")).toBeInTheDocument();
    expect(screen.getByText("“Orbital” was deleted from Currently reading.")).toBeInTheDocument();
  });

  it("[AC-030] offers only a read-status toggle and delete for a book, no edit of title or author", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [{ id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true }],
    );

    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });

    const bookRow = screen.getByText("Orbital").closest("tr");
    expect(bookRow).not.toBeNull();
    const rowButtons = within(bookRow).getAllByRole("button");
    expect(rowButtons.map((b) => b.getAttribute("aria-label") || b.textContent)).toEqual([
      "Mark not read",
      "Delete Orbital",
    ]);

    // No control anywhere lets the title or author be edited: only the two
    // "Add a book" textboxes exist, and there is no Edit action or input in the row.
    expect(within(bookRow).queryByRole("button", { name: /edit/i })).not.toBeInTheDocument();
    expect(within(bookRow).queryAllByRole("textbox")).toHaveLength(0);
    expect(screen.getAllByRole("textbox")).toHaveLength(2); // only Title and Author of the add form
  });

  it("[AC-029] keeps the book on the shelf when the server cannot delete it", async () => {
    mockShelfAndBooks(
      [{ id: "shl_7", name: "Currently reading" }],
      [{ id: "bk_1", title: "Orbital", author: "Samantha Harvey", isRead: true }],
    );
    vi.mocked(api.DELETE).mockResolvedValue({
      data: undefined,
      error: { code: "NOT_FOUND", message: "Book not found" },
    });

    const user = userEvent.setup();
    renderScreen();

    await waitFor(() => {
      expect(screen.getByText("Orbital")).toBeInTheDocument();
    });

    await user.click(screen.getByRole("button", { name: "Delete Orbital" }));
    await user.click(screen.getByRole("button", { name: "Delete book" }));

    await waitFor(() => {
      expect(screen.getByText("The book could not be deleted. Try again.")).toBeInTheDocument();
    });
    expect(screen.getAllByText("Orbital").length).toBeGreaterThan(0);
  });
});
