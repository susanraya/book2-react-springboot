// @ts-nocheck -- generated from the approved design under its JS runtime contract; not hand-written TypeScript.
/* eslint-disable @typescript-eslint/no-unused-vars */
import React from "react";

import * as UI from "@/lib/ui";
import { Icons } from "@/lib/icons";
import { brand } from "@/lib/brand";
import { useNavigate } from "@/lib/navigate";
import { api } from "@/api/client";
import { clearSessionToken } from "@/lib/api";
import { DataList } from "@/blocks";

const { Button, Input, Label } = UI;

const { Plus, X, Trash, AlertCircle, CheckCircle } = Icons;

const MAX_BOOKS_PER_SHELF = 50;
const ACCOUNT_EMAIL = "susan.raya@quorq.ai";
const TODAY = "15 Dec 2026";

// AC-017: the name is required and may be at most 100 characters; checked locally
// before anything is sent to the server, the same as shelf creation. AC-016's
// taken-name rejection is left to the server response in saveRename below, since the
// server is the source of truth for whether another of this account's shelves
// already uses the target name.
function checkName(raw) {
  const value = raw.trim();
  if (!value) return "A name is required.";
  if (value.length > 100) return "The name may be at most 100 characters.";
  return "";
}

function formatDate(value) {
  if (!value) return "";
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return "";
  return d.toLocaleDateString(undefined, { day: "2-digit", month: "short", year: "numeric" });
}

function formatTime(date) {
  return date.toLocaleTimeString(undefined, { hour: "2-digit", minute: "2-digit" });
}

function normalizeShelf(s) {
  return {
    id: String(s.id),
    name: s.name,
    books: typeof s.books === "number" ? s.books : undefined,
    read: typeof s.read === "number" ? s.read : undefined,
    created: formatDate(s.createdAt ?? s.created_at),
  };
}

export default function Screen() {
  const navigate = useNavigate();
  const fg = brand.primaryColor;
  const muted = brand.neutralColor;
  const hairline = "rgba(23, 23, 23, 0.12)";
  const tint = "rgba(23, 23, 23, 0.035)";

  const [shelves, setShelves] = React.useState([]);
  const [name, setName] = React.useState("");
  const [createError, setCreateError] = React.useState("");
  const [createdName, setCreatedName] = React.useState("");
  const [renaming, setRenaming] = React.useState(null);
  const [confirmId, setConfirmId] = React.useState(null);
  const [deleting, setDeleting] = React.useState(false);
  const [deleteError, setDeleteError] = React.useState("");
  const [listState, setListState] = React.useState("loading");
  const [synced, setSynced] = React.useState("");
  const [creating, setCreating] = React.useState(false);
  const nameInput = React.useRef(null);

  const loadShelves = React.useCallback(async () => {
    setListState("loading");
    try {
      const { data, error } = await api.GET("/shelves");
      if (error) throw new Error("request failed");
      const list = Array.isArray(data) ? data : [];
      setShelves(list.map(normalizeShelf));
      setListState("ready");
      setSynced(formatTime(new Date()));
    } catch {
      setListState("error");
    }
  }, []);

  // AC-034 / AC-035: whatever was saved is fetched fresh every time this screen is
  // entered - after sign-in, or after the application has restarted - instead of
  // relying on whatever shelves happened to be sitting in client state already.
  React.useEffect(() => {
    loadShelves();
  }, [loadShelves]);

  const totals = shelves.reduce(
    (acc, s) => ({ books: acc.books + (s.books ?? 0), read: acc.read + (s.read ?? 0) }),
    { books: 0, read: 0 },
  );

  const createShelf = async (e) => {
    e.preventDefault();
    const value = name.trim();
    // AC-014: an empty name is never sent to the server.
    if (!value) {
      setCreateError("A name is required.");
      setCreatedName("");
      return;
    }
    // AC-013: a name longer than 100 characters is never sent to the server.
    if (value.length > 100) {
      setCreateError("The name may be at most 100 characters.");
      setCreatedName("");
      return;
    }
    setCreating(true);
    try {
      const { data, error } = await api.POST("/shelves", { body: { name: value } });
      if (error) {
        // AC-012: the server is the source of truth for whether the name is already used.
        setCreateError(
          error.code === "SHELF_NAME_TAKEN" ? "name is taken" : error.message || "name is taken",
        );
        setCreatedName("");
        return;
      }
      setShelves((prev) => [normalizeShelf(data ?? { id: value, name: value }), ...prev]);
      setName("");
      setCreateError("");
      setCreatedName(value);
    } catch {
      setCreateError("The shelf could not be created. Try again.");
      setCreatedName("");
    } finally {
      setCreating(false);
    }
  };

  const saveRename = async (e) => {
    e.preventDefault();
    const value = renaming.value.trim();
    // AC-017: an empty name, or one longer than 100 characters, is never sent to the
    // server.
    const error = checkName(renaming.value);
    if (error) {
      setRenaming({ ...renaming, error });
      return;
    }
    setRenaming({ ...renaming, saving: true, error: "" });
    try {
      const { data, error: apiError } = await api.PATCH("/shelves/{shelfId}", {
        params: { path: { shelfId: renaming.id } },
        body: { name: value },
      });
      if (apiError) {
        // AC-016: the server is the source of truth for whether the name is already
        // used by another of this account's shelves.
        setRenaming({
          ...renaming,
          saving: false,
          error:
            apiError.code === "SHELF_NAME_TAKEN"
              ? "name is taken"
              : apiError.message || "name is taken",
        });
        return;
      }
      setShelves(
        shelves.map((s) =>
          s.id === renaming.id ? normalizeShelf(data ?? { id: renaming.id, name: value }) : s,
        ),
      );
      setRenaming(null);
      setCreatedName("");
    } catch {
      setRenaming({
        ...renaming,
        saving: false,
        error: "The shelf could not be renamed. Try again.",
      });
    }
  };

  // AC-018 / AC-019: the shelf and its books are removed on the server before they
  // disappear from the list, so the list the user sees next always matches what the
  // account actually holds.
  const deleteShelf = async (id) => {
    setDeleting(true);
    setDeleteError("");
    try {
      const { error } = await api.DELETE("/shelves/{shelfId}", {
        params: { path: { shelfId: id } },
      });
      if (error) {
        setDeleteError("The shelf could not be deleted. Try again.");
        return;
      }
      setShelves((prev) => prev.filter((s) => s.id !== id));
      setConfirmId(null);
      setCreatedName("");
    } catch {
      setDeleteError("The shelf could not be deleted. Try again.");
    } finally {
      setDeleting(false);
    }
  };

  const items = shelves.map((s) => {
    const hasCounts = typeof s.books === "number";
    return {
      id: s.id,
      title: s.name,
      subtitle: hasCounts
        ? (s.books === 1 ? "1 book" : s.books + " books") + ", " + (s.read ?? 0) + " read"
        : undefined,
      meta: s.created ? "Created " + s.created : undefined,
      badge: hasCounts
        ? s.books >= MAX_BOOKS_PER_SHELF
          ? "Full"
          : s.books === 0
            ? "No books yet"
            : undefined
        : undefined,
    };
  });

  const confirmShelf = shelves.find((s) => s.id === confirmId);
  const nameCount = name.trim().length;

  const signOut = async () => {
    try {
      await api.POST("/auth/signout");
    } catch {
      // Even if the server call fails, the session ends on this device.
    }
    clearSessionToken();
    navigate("sign-in");
  };

  const panelStyle = {
    border: "1px solid " + hairline,
    borderRadius: brand.radius,
    backgroundColor: brand.backgroundColor,
  };

  // The top banner above already carries the error message and its own "Try again"
  // button when a fetch fails; the list itself just shows what it currently has (empty
  // while nothing has loaded yet) so there is a single retry affordance on screen.
  const listDataState =
    listState === "loading" ? "loading" : shelves.length === 0 ? "empty" : "ready";

  return (
    <div
      className="shelves-screen mx-auto w-full max-w-[1024px] px-6 py-10"
      style={{ fontFamily: brand.fontBody, color: fg, backgroundColor: brand.backgroundColor }}
    >
      <style>{`
        .shelves-screen :is(button, input, a, [tabindex]):focus-visible {
          outline: 2px solid ${fg};
          outline-offset: 2px;
          border-radius: ${brand.radius};
        }
        .shelves-screen [data-rise] { animation: shelfRise 220ms ease-in-out both; }
        @keyframes shelfRise {
          from { opacity: 0; transform: translateY(6px); }
          to { opacity: 1; transform: none; }
        }
        @media (prefers-reduced-motion: reduce) {
          .shelves-screen [data-rise] { animation: none; }
          .shelves-screen * { transition-duration: 1ms !important; }
        }
      `}</style>

      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="leading-tight" style={{ fontFamily: brand.fontHeading, fontSize: "24px" }}>
            My shelves
          </h1>
          <p
            className="mt-2 text-[14px]"
            style={{ color: muted, fontVariantNumeric: "tabular-nums" }}
          >
            {ACCOUNT_EMAIL}. {shelves.length} shelves, {totals.books} books, {totals.read} read.
          </p>
        </div>
        <div className="flex items-center gap-3">
          <span
            className="text-[13px]"
            style={{ color: muted, fontVariantNumeric: "tabular-nums" }}
          >
            {listState === "error" ? "Could not refresh" : synced ? "Synced " + synced : "Loading…"}
          </span>
          <Button
            variant="ghost"
            className="min-h-[44px] text-[14px]"
            style={{ color: fg }}
            onClick={loadShelves}
            disabled={listState === "loading"}
          >
            {listState === "loading" ? "Refreshing" : "Refresh"}
          </Button>
          <Button
            variant="secondary"
            className="min-h-[44px] text-[14px]"
            style={{ border: "1px solid " + hairline, borderRadius: brand.radius, color: fg }}
            onClick={signOut}
          >
            Sign out
          </Button>
        </div>
      </header>

      {listState === "error" ? (
        <div
          data-rise
          role="status"
          className="mt-6 flex flex-wrap items-center justify-between gap-4 p-4"
          style={{ ...panelStyle, backgroundColor: tint }}
        >
          <p className="max-w-[60ch] text-[14px]">
            <AlertCircle size={14} aria-hidden="true" className="mr-2 inline-block align-[-2px]" />
            The shelves could not be loaded from the server. Try again to fetch your saved shelves
            and books.
          </p>
          <Button
            className="min-h-[44px] text-[14px]"
            style={{
              backgroundColor: fg,
              color: brand.backgroundColor,
              borderRadius: brand.radius,
            }}
            onClick={loadShelves}
          >
            Try again
          </Button>
        </div>
      ) : null}

      <section
        aria-labelledby="create-heading"
        className="mt-10 p-6"
        style={{ ...panelStyle, backgroundColor: tint }}
      >
        <h2 id="create-heading" style={{ fontFamily: brand.fontHeading, fontSize: "21px" }}>
          Create a shelf
        </h2>
        <p className="mt-1 text-[14px]" style={{ color: muted }}>
          Up to 100 characters, and each name is used once on your account.
        </p>
        <form onSubmit={createShelf} noValidate className="mt-4 flex flex-wrap items-end gap-4">
          <div className="min-w-[260px] flex-1">
            <Label htmlFor="shelf-name" className="text-[13px]">
              Shelf name
            </Label>
            <Input
              id="shelf-name"
              ref={nameInput}
              value={name}
              onChange={(e) => {
                setName(e.target.value);
                if (createError) setCreateError("");
              }}
              aria-invalid={createError ? "true" : undefined}
              aria-describedby={createError ? "shelf-name-error" : "shelf-name-hint"}
              className="mt-2 h-[44px] w-full text-[16px]"
              style={{
                border: "1px solid " + hairline,
                borderRadius: brand.radius,
                backgroundColor: brand.backgroundColor,
              }}
            />
          </div>
          <Button
            type="submit"
            disabled={creating}
            className="min-h-[44px] px-6 text-[14px] transition-opacity duration-200 ease-in-out hover:opacity-90"
            style={{
              backgroundColor: fg,
              color: brand.backgroundColor,
              borderRadius: brand.radius,
            }}
          >
            <Plus size={14} aria-hidden="true" className="mr-2 inline-block align-[-2px]" />
            {creating ? "Creating…" : "Create shelf"}
          </Button>
        </form>
        <div className="mt-2 min-h-[20px]">
          {createError ? (
            <p
              id="shelf-name-error"
              role="alert"
              className="text-[13px] font-medium"
              style={{ color: fg }}
            >
              <X size={13} aria-hidden="true" className="mr-1 inline-block align-[-2px]" />
              {createError}
            </p>
          ) : (
            <p
              id="shelf-name-hint"
              className="text-[13px]"
              style={{ color: muted, fontVariantNumeric: "tabular-nums" }}
            >
              {nameCount > 80
                ? nameCount + " of 100 characters used."
                : "For example: Poetry, or Read with Theo."}
            </p>
          )}
        </div>
      </section>

      <div aria-live="polite" className="min-h-[24px]">
        {createdName ? (
          <p data-rise className="mt-4 text-[14px]" style={{ color: fg }}>
            <CheckCircle size={14} aria-hidden="true" className="mr-2 inline-block align-[-2px]" />
            {createdName} is on your shelf list. Open it to add the first book.
          </p>
        ) : null}
      </div>

      <section aria-labelledby="list-heading" className="mt-10">
        <div className="flex items-baseline justify-between gap-4">
          <h2 id="list-heading" style={{ fontFamily: brand.fontHeading, fontSize: "21px" }}>
            Your shelves
          </h2>
          <p className="text-[13px]" style={{ color: muted, fontVariantNumeric: "tabular-nums" }}>
            {MAX_BOOKS_PER_SHELF} books per shelf
          </p>
        </div>

        {renaming ? (
          <div
            data-rise
            role="dialog"
            aria-label="Rename shelf"
            className="mt-4 p-6"
            style={panelStyle}
            onKeyDown={(e) => {
              if (e.key === "Escape") setRenaming(null);
            }}
          >
            <form onSubmit={saveRename} noValidate>
              <Label htmlFor="rename-field" className="text-[13px]">
                New name for {renaming.original}
              </Label>
              <div className="mt-2 flex flex-wrap items-center gap-3">
                <Input
                  id="rename-field"
                  autoFocus
                  value={renaming.value}
                  onChange={(e) => setRenaming({ ...renaming, value: e.target.value, error: "" })}
                  aria-invalid={renaming.error ? "true" : undefined}
                  aria-describedby={renaming.error ? "rename-error" : undefined}
                  className="h-[44px] min-w-[240px] flex-1 text-[16px]"
                  style={{ border: "1px solid " + hairline, borderRadius: brand.radius }}
                />
                <Button
                  type="submit"
                  disabled={renaming.saving}
                  className="min-h-[44px] text-[14px]"
                  style={{
                    backgroundColor: fg,
                    color: brand.backgroundColor,
                    borderRadius: brand.radius,
                  }}
                >
                  {renaming.saving ? "Saving…" : "Save name"}
                </Button>
                <Button
                  type="button"
                  variant="ghost"
                  className="min-h-[44px] text-[14px]"
                  style={{ color: muted }}
                  onClick={() => setRenaming(null)}
                >
                  Cancel
                </Button>
              </div>
              {renaming.error ? (
                <p
                  id="rename-error"
                  role="alert"
                  className="mt-2 text-[13px] font-medium"
                  style={{ color: fg }}
                >
                  <X size={13} aria-hidden="true" className="mr-1 inline-block align-[-2px]" />
                  {renaming.error}
                </p>
              ) : null}
            </form>
          </div>
        ) : null}

        {confirmShelf ? (
          <div
            data-rise
            role="alertdialog"
            aria-label={"Delete " + confirmShelf.name}
            className="mt-4 flex flex-wrap items-center justify-between gap-4 p-6"
            style={{ ...panelStyle, backgroundColor: tint }}
            onKeyDown={(e) => {
              if (e.key === "Escape") setConfirmId(null);
            }}
          >
            <p className="max-w-[60ch] text-[14px]">
              Delete {confirmShelf.name}? The{" "}
              <span style={{ fontVariantNumeric: "tabular-nums" }}>{confirmShelf.books ?? 0}</span>{" "}
              books on it are deleted with the shelf, and that cannot be undone.
            </p>
            <span className="flex items-center gap-3">
              <Button
                variant="ghost"
                className="min-h-[44px] text-[14px]"
                style={{ color: muted }}
                onClick={() => setConfirmId(null)}
              >
                Keep shelf
              </Button>
              <Button
                autoFocus
                disabled={deleting}
                className="min-h-[44px] text-[14px]"
                style={{
                  backgroundColor: fg,
                  color: brand.backgroundColor,
                  borderRadius: brand.radius,
                }}
                onClick={() => deleteShelf(confirmShelf.id)}
              >
                <Trash size={14} aria-hidden="true" className="mr-2 inline-block align-[-2px]" />
                {deleting ? "Deleting…" : "Delete shelf and books"}
              </Button>
            </span>
            {deleteError ? (
              <p role="alert" className="w-full text-[13px] font-medium" style={{ color: fg }}>
                <X size={13} aria-hidden="true" className="mr-1 inline-block align-[-2px]" />
                {deleteError}
              </p>
            ) : null}
          </div>
        ) : null}

        <div className="mt-4">
          <DataList
            items={items}
            layout="rows"
            searchable
            state={listDataState}
            emptyText="No shelves yet. Name your first one above, say To Read or Finished in 2026, and it appears here."
            actions={[
              { key: "rename", label: "Rename" },
              { key: "delete", label: "Delete" },
            ]}
            onAction={(key, item) => {
              if (key === "rename") {
                setConfirmId(null);
                setRenaming({ id: item.id, original: item.title, value: item.title, error: "" });
              } else {
                setRenaming(null);
                setDeleteError("");
                setConfirmId(item.id);
              }
            }}
            onItemClick={(item) => navigate("shelf-detail")}
          />
        </div>
      </section>

      <footer className="mt-10 pt-6" style={{ borderTop: "1px solid " + hairline }}>
        <p className="text-[13px]" style={{ color: muted }}>
          book2 react springboot. Shelves and books belong to one account: a shelf created by anyone
          else is not found here, and yours stay here between sign-ins.
        </p>
      </footer>
    </div>
  );
}
