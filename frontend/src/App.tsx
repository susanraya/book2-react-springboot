import { useEffect, useState } from "react";
import { NavLink, Navigate, Outlet, Route, Routes } from "react-router-dom";

import SignIn from "@/screens/SignIn";
import SignUp from "@/screens/SignUp";
import Shelves from "@/screens/Shelves";
import ShelfDetail from "@/screens/ShelfDetail";
import { api } from "@/api/client";
import { sessionGuard } from "@/api/session-guard";
import { getSessionToken } from "@/lib/api";

// Registered once, here, so every call the generated client makes - from any screen -
// is covered: see src/api/session-guard.ts (AC-010).
api.use(sessionGuard);

// Guards the shelves and book pages and, through them, every shelf/book action a
// screen behind them makes. A stored token only means someone once signed in: it may
// belong to a session that has since ended, so before any private content renders it
// is checked against the server with GET /me (AC-008). Nothing is rendered while that
// check is in flight, so a stale or forged token never shows private content, if only
// for a moment.
function RequireSession() {
  const [session, setSession] = useState<"checking" | "authed" | "guest">(() =>
    getSessionToken() ? "checking" : "guest",
  );

  useEffect(() => {
    if (!getSessionToken()) {
      setSession("guest");
      return;
    }
    let cancelled = false;
    api.GET("/me").then(({ error }) => {
      if (!cancelled) setSession(error ? "guest" : "authed");
    });
    return () => {
      cancelled = true;
    };
  }, []);

  if (session === "checking") return null;
  return session === "authed" ? <Outlet /> : <Navigate to="/sign-in" replace />;
}

const navLinkClass = ({ isActive }: { isActive: boolean }) =>
  [
    "block rounded-[var(--brand-radius)] px-3 py-2 text-sm font-medium transition-colors",
    isActive ? "bg-[var(--brand-hover)] text-[var(--brand-fg)]" : "text-[var(--brand-fg-muted)]",
  ].join(" ");

// The screens behind sign-in render inside the side menu. Login and the other
// screens shown before sign-in render on their own, with no menu around them.
function Shell() {
  return (
    <div className="flex min-h-screen">
      <aside
        className="w-56 shrink-0 border-r p-4"
        style={{
          backgroundColor: "var(--brand-surface)",
          borderColor: "var(--brand-border)",
        }}
      >
        <p
          className="mb-4 px-3 text-sm font-semibold"
          style={{ fontFamily: "var(--brand-font-heading)" }}
        >
          {"book2 react springboot"}
        </p>
        <nav className="flex flex-col gap-1">
          <NavLink to="/shelves" className={navLinkClass}>
            {"My Shelves"}
          </NavLink>
          <NavLink to="/shelf-detail" className={navLinkClass}>
            {"Shelf"}
          </NavLink>
        </nav>
      </aside>
      <main className="flex-1 overflow-auto">
        <Outlet />
      </main>
    </div>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/sign-in" element={<SignIn />} />
      <Route path="/sign-up" element={<SignUp />} />
      <Route element={<RequireSession />}>
        <Route element={<Shell />}>
          <Route path="/shelves" element={<Shelves />} />
          <Route path="/shelf-detail" element={<ShelfDetail />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/sign-in" replace />} />
    </Routes>
  );
}
