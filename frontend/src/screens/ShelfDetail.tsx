// @ts-nocheck -- generated from the approved design under its JS runtime contract; not hand-written TypeScript.
/* eslint-disable @typescript-eslint/no-unused-vars */
import React from "react";

import * as UI from "@/lib/ui";
import { Icons } from "@/lib/icons";
import { brand } from "@/lib/brand";
import { useNavigate } from "@/lib/navigate";
import { DataForm } from "@/blocks";

const { Button, Switch, Table, THead, TBody, TR, TH, TD, Tabs, Empty } = UI;

const { Check, X, Trash, ArrowLeft, AlertCircle, CheckCircle } = Icons;

const SHELF = { id: "shl_7", name: "Currently reading", created_at: "2 Nov 2026" };
const MAX_BOOKS_PER_SHELF = 50;

const HAIRLINE = "rgba(23, 23, 23, 0.14)";
const SOFT = "rgba(23, 23, 23, 0.05)";

const INITIAL_BOOKS = [
  {
    id: "bk_91",
    title: "The Bee Sting",
    author: "Paul Murray",
    is_read: false,
    added: "14 Dec 2026",
  },
  { id: "bk_90", title: "Orbital", author: "Samantha Harvey", is_read: true, added: "12 Dec 2026" },
  {
    id: "bk_88",
    title: "Hamnet",
    author: "Maggie O'Farrell",
    is_read: false,
    added: "11 Dec 2026",
    stale: true,
  },
  { id: "bk_85", title: "Piranesi", author: "Susanna Clarke", is_read: true, added: "9 Dec 2026" },
  { id: "bk_83", title: "Trust", author: "Hernan Diaz", is_read: false, added: "6 Dec 2026" },
  {
    id: "bk_79",
    title: "Small Things Like These",
    author: "Claire Keegan",
    is_read: true,
    added: "3 Dec 2026",
  },
  {
    id: "bk_76",
    title: "The Vaster Wilds",
    author: "Lauren Groff",
    is_read: false,
    added: "30 Nov 2026",
  },
  {
    id: "bk_74",
    title: "Checkout 19",
    author: "Claire-Louise Bennett",
    is_read: true,
    added: "26 Nov 2026",
  },
];

const FOCUS =
  "focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-current";

export default function Screen() {
  const navigate = useNavigate();
  const [phase, setPhase] = React.useState("loading");
  const [books, setBooks] = React.useState(INITIAL_BOOKS);
  const [view, setView] = React.useState("all");
  const [confirmId, setConfirmId] = React.useState(null);
  const [flash, setFlash] = React.useState(null);
  const [synced, setSynced] = React.useState("12:04");
  const formRef = React.useRef(null);

  React.useEffect(() => {
    const t = setTimeout(() => setPhase("ready"), 420);
    return () => clearTimeout(t);
  }, []);

  React.useEffect(() => {
    if (!confirmId) return undefined;
    const onKey = (e) => {
      if (e.key === "Escape") setConfirmId(null);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [confirmId]);

  const readCount = books.filter((b) => b.is_read).length;
  const unreadCount = books.length - readCount;
  const full = books.length >= MAX_BOOKS_PER_SHELF;
  const shown =
    view === "read"
      ? books.filter((b) => b.is_read)
      : view === "unread"
        ? books.filter((b) => !b.is_read)
        : books;

  const notFound = (b) =>
    setFlash({
      tone: "problem",
      text:
        "“" +
        b.title +
        "” was not found on this shelf. It was removed from another device, so this list is out of date.",
      refresh: true,
    });

  const addBook = (values) => {
    const title = (values.title || "").trim();
    const author = (values.author || "").trim();
    if (full) {
      setFlash({
        tone: "problem",
        text:
          "Shelf is full. " +
          SHELF.name +
          " holds " +
          MAX_BOOKS_PER_SHELF +
          " books, the limit set on the server. Delete a book to make room.",
      });
      return;
    }
    setBooks([
      { id: "bk_" + Date.now(), title, author, is_read: false, added: "Just now", fresh: true },
      ...books,
    ]);
    setView("all");
    setFlash({ tone: "ok", text: "“" + title + "” is on " + SHELF.name + ", marked not read." });
  };

  const toggleRead = (b) => {
    if (b.stale) {
      notFound(b);
      return;
    }
    setBooks(books.map((x) => (x.id === b.id ? { ...x, is_read: !x.is_read } : x)));
    setFlash(null);
  };

  const removeBook = (b) => {
    setConfirmId(null);
    if (b.stale) {
      notFound(b);
      return;
    }
    setBooks(books.filter((x) => x.id !== b.id));
    setFlash({ tone: "ok", text: "“" + b.title + "” was deleted from " + SHELF.name + "." });
  };

  const refresh = () => {
    setBooks(books.filter((b) => !b.stale));
    setSynced("12:09");
    setFlash(null);
  };

  const spine = (isRead) => (
    <span
      aria-hidden="true"
      className="mt-1 inline-block h-9 w-[3px] shrink-0 rounded-[1px]"
      style={{
        backgroundColor: isRead ? brand.primaryColor : "transparent",
        border: isRead ? "none" : "1px solid " + HAIRLINE,
      }}
    />
  );

  const status = (isRead) => (
    <span
      className="inline-flex items-center gap-1 rounded-full px-3 py-1 text-[13px] whitespace-nowrap"
      style={
        isRead
          ? { backgroundColor: brand.primaryColor, color: brand.backgroundColor }
          : { border: "1px solid " + HAIRLINE, color: brand.neutralColor }
      }
    >
      {isRead ? <Check size={13} aria-hidden="true" /> : null}
      {isRead ? "Read" : "Not read"}
    </span>
  );

  return (
    <div
      className="mx-auto w-full max-w-[1024px] px-6 py-10"
      style={{
        fontFamily: brand.fontBody,
        color: brand.primaryColor,
        backgroundColor: brand.backgroundColor,
      }}
    >
      <style>{`
        @keyframes b2-rise { from { opacity: 0; transform: translateY(-6px); } to { opacity: 1; transform: none; } }
        .b2-rise { animation: b2-rise 220ms ease-in-out both; }
        @media (prefers-reduced-motion: reduce) { .b2-rise { animation: none; } }
      `}</style>

      <header className="mb-10">
        <button
          type="button"
          onClick={() => navigate("shelves")}
          className={
            "inline-flex items-center gap-2 rounded-[6px] py-2 text-[14px] transition-opacity duration-200 ease-in-out hover:opacity-70 " +
            FOCUS
          }
          style={{ color: brand.neutralColor }}
        >
          <ArrowLeft size={14} aria-hidden="true" />
          All shelves
        </button>

        <div className="mt-3 flex flex-wrap items-end justify-between gap-6">
          <div>
            <h1 className="text-[24px] leading-tight" style={{ fontFamily: brand.fontHeading }}>
              {SHELF.name}
            </h1>
            <p
              className="mt-1 text-[13px]"
              style={{ color: brand.neutralColor, fontVariantNumeric: "tabular-nums" }}
            >
              Shelf created {SHELF.created_at}. Private to you.
            </p>
          </div>
          <div className="text-right">
            <p className="text-[14px]" style={{ fontVariantNumeric: "tabular-nums" }}>
              {books.length} of {MAX_BOOKS_PER_SHELF} books
            </p>
            <div aria-hidden="true" className="mt-2 flex gap-[2px]">
              {Array.from({ length: MAX_BOOKS_PER_SHELF }).map((_, i) => (
                <span
                  key={i}
                  className="h-4 w-[2px] rounded-[1px] transition-colors duration-200 ease-in-out"
                  style={{ backgroundColor: i < books.length ? brand.primaryColor : HAIRLINE }}
                />
              ))}
            </div>
          </div>
        </div>
      </header>

      <section
        aria-labelledby="add-heading"
        ref={formRef}
        className="mb-10 rounded-[6px] p-6"
        style={{ border: "1px solid " + HAIRLINE }}
      >
        <h2 id="add-heading" className="text-[21px]" style={{ fontFamily: brand.fontHeading }}>
          Add a book
        </h2>
        <p className="mt-1 mb-6 text-[13px]" style={{ color: brand.neutralColor }}>
          Title and author are both required, and they stay as you enter them. After a book is on
          the shelf you can mark it read or delete it.
        </p>

        {full ? (
          <div
            className="flex items-start gap-3 rounded-[6px] p-4 text-[14px]"
            style={{ backgroundColor: SOFT }}
          >
            <AlertCircle size={16} aria-hidden="true" className="mt-[2px] shrink-0" />
            <p>
              <strong className="font-medium">Shelf is full.</strong>{" "}
              <span style={{ color: brand.neutralColor }}>
                {SHELF.name} holds {MAX_BOOKS_PER_SHELF} books, the limit set on the server. Delete
                a book here to make room for the next one.
              </span>
            </p>
          </div>
        ) : (
          <DataForm
            fields={[
              { key: "title", label: "Title", required: true, placeholder: "Birnam Wood" },
              { key: "author", label: "Author", required: true, placeholder: "Eleanor Catton" },
            ]}
            submitLabel="Add book"
            successMessage={"Added to " + SHELF.name + ", marked not read."}
            onSubmit={addBook}
          />
        )}
      </section>

      <section aria-labelledby="books-heading">
        <div className="mb-4 flex flex-wrap items-end justify-between gap-4">
          <h2 id="books-heading" className="text-[21px]" style={{ fontFamily: brand.fontHeading }}>
            Books, newest first
          </h2>
          <p
            className="text-[13px]"
            style={{ color: brand.neutralColor, fontVariantNumeric: "tabular-nums" }}
          >
            Last synced {synced}
          </p>
        </div>

        <Tabs
          tabs={[
            { key: "all", label: "All " + books.length },
            { key: "unread", label: "Not read " + unreadCount },
            { key: "read", label: "Read " + readCount },
          ]}
          active={view}
          onChange={setView}
          className="mb-6"
        />

        {flash ? (
          <div
            role={flash.tone === "ok" ? "status" : "alert"}
            className="b2-rise mb-6 flex items-start gap-3 rounded-[6px] p-4 text-[14px]"
            style={{ backgroundColor: SOFT, border: "1px solid " + HAIRLINE }}
          >
            {flash.tone === "ok" ? (
              <CheckCircle size={16} aria-hidden="true" className="mt-[2px] shrink-0" />
            ) : (
              <AlertCircle size={16} aria-hidden="true" className="mt-[2px] shrink-0" />
            )}
            <div className="flex-1">
              <p>{flash.text}</p>
              {flash.refresh ? (
                <Button size="sm" variant="secondary" className="mt-3" onClick={refresh}>
                  Refresh this shelf
                </Button>
              ) : null}
            </div>
            <button
              type="button"
              aria-label="Dismiss this message"
              onClick={() => setFlash(null)}
              className={
                "rounded-[4px] p-1 transition-opacity duration-200 ease-in-out hover:opacity-60 " +
                FOCUS
              }
              style={{ color: brand.neutralColor }}
            >
              <X size={14} aria-hidden="true" />
            </button>
          </div>
        ) : null}

        {phase === "loading" ? (
          <ul className="space-y-0" aria-label="Loading the books on this shelf">
            {[0, 1, 2, 3].map((i) => (
              <li
                key={i}
                className="flex items-center gap-4 py-4"
                style={{ borderTop: i === 0 ? "none" : "1px solid " + HAIRLINE }}
              >
                <span className="h-9 w-[3px] rounded-[1px]" style={{ backgroundColor: HAIRLINE }} />
                <span className="flex-1 space-y-2">
                  <span
                    className="block h-[14px] w-48 animate-pulse rounded-[4px]"
                    style={{ backgroundColor: SOFT }}
                  />
                  <span
                    className="block h-[13px] w-32 animate-pulse rounded-[4px]"
                    style={{ backgroundColor: SOFT }}
                  />
                </span>
                <span
                  className="h-7 w-24 animate-pulse rounded-full"
                  style={{ backgroundColor: SOFT }}
                />
              </li>
            ))}
          </ul>
        ) : books.length === 0 ? (
          <Empty
            title="This shelf is empty"
            description={
              "Nothing is on " +
              SHELF.name +
              " yet. Add a book with its title and author and it goes straight to the top of this list."
            }
            action={
              <Button
                onClick={() =>
                  formRef.current &&
                  formRef.current.scrollIntoView({ behavior: "smooth", block: "center" })
                }
              >
                Add the first book
              </Button>
            }
          />
        ) : shown.length === 0 ? (
          <Empty
            title={view === "unread" ? "Nothing left to read here" : "No finished books yet"}
            description={
              view === "unread"
                ? "Every one of the " +
                  books.length +
                  " books on this shelf is marked read. Switch to All to see them."
                : "You have not marked a book on this shelf read. Switch to All, then mark one read when you finish it."
            }
            action={
              <Button variant="secondary" onClick={() => setView("all")}>
                Show all books
              </Button>
            }
          />
        ) : (
          <div className="overflow-x-auto">
            <Table className="w-full" style={{ fontVariantNumeric: "tabular-nums" }}>
              <THead>
                <TR>
                  <TH className="text-left">Book</TH>
                  <TH className="text-left">Status</TH>
                  <TH className="hidden text-left sm:table-cell">Added</TH>
                  <TH className="text-right">
                    <span className="sr-only">Actions</span>
                  </TH>
                </TR>
              </THead>
              <TBody>
                {shown.map((b) => [
                  <TR key={b.id} className={b.fresh ? "b2-rise" : ""}>
                    <TD>
                      <span className="flex gap-4">
                        {spine(b.is_read)}
                        <span className="block">
                          <span className="block text-[16px] leading-snug">{b.title}</span>
                          <span className="block text-[13px]" style={{ color: brand.neutralColor }}>
                            {b.author}
                          </span>
                        </span>
                      </span>
                    </TD>
                    <TD>{status(b.is_read)}</TD>
                    <TD
                      className="hidden text-[14px] sm:table-cell"
                      style={{ color: brand.neutralColor }}
                    >
                      {b.added}
                    </TD>
                    <TD className="text-right">
                      <span className="inline-flex gap-2">
                        <Button size="sm" variant="secondary" onClick={() => toggleRead(b)}>
                          {b.is_read ? "Mark not read" : "Mark read"}
                        </Button>
                        <Button
                          size="sm"
                          variant="ghost"
                          onClick={() => {
                            setConfirmId(b.id);
                            setFlash(null);
                          }}
                          aria-label={"Delete " + b.title}
                        >
                          <Trash size={14} aria-hidden="true" />
                        </Button>
                      </span>
                    </TD>
                  </TR>,
                  confirmId === b.id ? (
                    <TR key={b.id + "-confirm"} className="b2-rise">
                      <TD colSpan={4} style={{ backgroundColor: SOFT }}>
                        <span
                          role="alertdialog"
                          aria-label={"Confirm deleting " + b.title}
                          className="flex flex-wrap items-center justify-between gap-4 text-[14px]"
                        >
                          <span>
                            Delete <strong className="font-medium">{b.title}</strong> from{" "}
                            {SHELF.name}? This cannot be undone.
                          </span>
                          <span className="flex gap-2">
                            <Button
                              size="sm"
                              variant="secondary"
                              onClick={() => setConfirmId(null)}
                            >
                              Keep it
                            </Button>
                            <Button size="sm" autoFocus onClick={() => removeBook(b)}>
                              Delete book
                            </Button>
                          </span>
                        </span>
                      </TD>
                    </TR>
                  ) : null,
                ])}
              </TBody>
            </Table>
          </div>
        )}
      </section>

      <footer className="mt-10 pt-6" style={{ borderTop: "1px solid " + HAIRLINE }}>
        <p
          className="text-[13px]"
          style={{ color: brand.neutralColor, fontVariantNumeric: "tabular-nums" }}
        >
          A shelf holds at most {MAX_BOOKS_PER_SHELF} books. The limit is set on the server, not per
          reader. Shelves and books belong to your account alone: anyone else asking for this shelf
          is told it does not exist.
        </p>
      </footer>
    </div>
  );
}
