// @ts-nocheck -- generated from the approved design under its JS runtime contract; not hand-written TypeScript.
/* eslint-disable @typescript-eslint/no-unused-vars */
import React from "react";

import * as UI from "@/lib/ui";
import { Icons } from "@/lib/icons";
import { brand } from "@/lib/brand";
import { useNavigate } from "@/lib/navigate";
import { api } from "@/api/client";
import { setSessionToken } from "@/lib/api";

const { Button, Card, CardContent, Input, Label } = UI;

const { Check, AlertCircle, CheckCircle } = Icons;

// Sign Up — book2 react springboot
// Hand-built auth form: the stories ask for sign-up as the landing mode, email + password only,
// no SSO, no MFA, and specific copy for "email already registered" / "both are required".

const PRODUCT = "book2 react springboot";

// The shelf motif: book spines of varied width and height standing on a hairline.
const SPINES = [
  { w: 10, h: 72, o: 0.92 },
  { w: 6, h: 60, o: 0.55 },
  { w: 14, h: 80, o: 0.86 },
  { w: 8, h: 56, o: 0.38 },
  { w: 6, h: 68, o: 0.72 },
  { w: 12, h: 48, o: 0.5 },
  { w: 8, h: 76, o: 0.9 },
  { w: 16, h: 64, o: 0.3 },
];

const FACTS = [
  "Name your own shelves, up to 100 characters each.",
  "Every shelf holds up to 50 books, newest first.",
  "Private by default: no sharing, no email list, no payments.",
];

function rgba(hex, a) {
  const h = String(hex).replace("#", "");
  const n = parseInt(
    h.length === 3
      ? h
          .split("")
          .map((c) => c + c)
          .join("")
      : h,
    16,
  );
  return "rgba(" + ((n >> 16) & 255) + ", " + ((n >> 8) & 255) + ", " + (n & 255) + ", " + a + ")";
}

export default function Screen() {
  const navigate = useNavigate();
  const [email, setEmail] = React.useState("");
  const [password, setPassword] = React.useState("");
  const [showPassword, setShowPassword] = React.useState(false);
  const [errors, setErrors] = React.useState({});
  const [formError, setFormError] = React.useState(null);
  const [status, setStatus] = React.useState("idle"); // idle | submitting | done
  const [createdFor, setCreatedFor] = React.useState("");

  const timer = React.useRef(null);
  const emailRef = React.useRef(null);
  const doneRef = React.useRef(null);

  React.useEffect(() => () => clearTimeout(timer.current), []);
  React.useEffect(() => {
    if (status === "done" && doneRef.current) doneRef.current.focus();
  }, [status]);

  const fg = brand.primaryColor;
  const muted = brand.neutralColor;
  const line = rgba(brand.primaryColor, 0.12);
  const surface = rgba(brand.primaryColor, 0.03);

  const vars = {
    "--b2-fg": fg,
    "--b2-muted": muted,
    "--b2-bg": brand.backgroundColor,
    "--b2-line": line,
    "--b2-ring": rgba(brand.primaryColor, 0.16),
    fontFamily: brand.fontBody,
    backgroundColor: brand.backgroundColor,
    color: fg,
  };

  async function handleSubmit(e) {
    e.preventDefault();
    if (status === "submitting") return;
    const value = email.trim();
    const next = {};

    if (!value || !password) {
      const both = "Email and password are both required.";
      if (!value) next.email = both;
      if (!password) next.password = both;
    } else {
      if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)) {
        next.email = "Enter an email address like reader@fastmail.com.";
      }
      if (password.length < 8) {
        next.password = "Use at least 8 characters so the account stays yours.";
      }
    }

    setErrors(next);
    setFormError(null);

    if (Object.keys(next).length > 0) {
      if (next.email && emailRef.current) emailRef.current.focus();
      return;
    }

    setStatus("submitting");

    try {
      const { data, error } = await api.POST("/auth/signup", {
        body: { email: value, password },
      });

      if (error) {
        setStatus("idle");
        if (error.code === "EMAIL_ALREADY_REGISTERED") {
          setFormError("taken");
        } else {
          const both = error.message || "Email and password are both required.";
          setErrors({ email: both, password: both });
        }
        if (emailRef.current) emailRef.current.focus();
        return;
      }

      const token = data && data.sessionToken;
      if (token) setSessionToken(token);
      setCreatedFor(value);
      setStatus("done");
    } catch (err) {
      setStatus("idle");
      setErrors({});
      setFormError("network");
      if (emailRef.current) emailRef.current.focus();
    }
  }

  const busy = status === "submitting";

  const inputStyle = {
    borderRadius: "6px",
    border: "1px solid " + line,
    backgroundColor: brand.backgroundColor,
    color: fg,
    fontSize: "16px",
    height: "44px",
    width: "100%",
    padding: "0 12px",
  };

  const errorInputStyle = Object.assign({}, inputStyle, {
    border: "1px solid " + rgba(brand.primaryColor, 0.55),
    backgroundColor: rgba(brand.primaryColor, 0.04),
  });

  return (
    <div className="b2-root min-h-screen flex flex-col" style={vars}>
      <style>{`
        .b2-root :focus-visible { outline: 2px solid var(--b2-fg); outline-offset: 2px; border-radius: 6px; }
        .b2-field { transition: border-color 200ms ease-in-out, box-shadow 200ms ease-in-out; }
        .b2-field:focus { outline: none; border-color: var(--b2-fg); box-shadow: 0 0 0 3px var(--b2-ring); }
        .b2-primary { transition: opacity 200ms ease-in-out, transform 200ms ease-in-out; }
        .b2-primary:hover:not(:disabled) { opacity: .88; }
        .b2-primary:active:not(:disabled) { transform: translateY(1px); }
        .b2-primary:disabled { opacity: .55; cursor: not-allowed; }
        .b2-quiet { transition: background-color 200ms ease-in-out; }
        .b2-quiet:hover { background-color: ${rgba(brand.primaryColor, 0.06)}; }
        .b2-rise { animation: b2-rise 220ms ease-in-out both; }
        .b2-spin { animation: b2-spin 700ms linear infinite; }
        @keyframes b2-rise { from { opacity: 0; transform: translateY(6px); } to { opacity: 1; transform: none; } }
        @keyframes b2-spin { to { transform: rotate(360deg); } }
        @media (prefers-reduced-motion: reduce) {
          .b2-rise, .b2-spin { animation: none !important; }
          .b2-primary, .b2-field, .b2-quiet { transition: none !important; }
        }
      `}</style>

      <header className="w-full" style={{ borderBottom: "1px solid " + line }}>
        <div className="mx-auto flex w-full max-w-[1024px] items-center justify-between gap-4 px-6 py-4">
          <span style={{ fontFamily: brand.fontHeading, fontSize: "21px", lineHeight: 1.2 }}>
            {PRODUCT}
          </span>
          <Button
            type="button"
            onClick={() => navigate("sign-in")}
            className="b2-quiet"
            style={{
              background: "transparent",
              color: fg,
              border: "1px solid " + line,
              borderRadius: "999px",
              fontSize: "14px",
              height: "44px",
              padding: "0 16px",
            }}
          >
            I already have an account
          </Button>
        </div>
      </header>

      <main className="mx-auto w-full max-w-[1024px] flex-1 px-6 py-10">
        <div className="grid gap-10 lg:grid-cols-[1fr_minmax(0,420px)] lg:items-start">
          {/* Left: the pitch and the shelf motif */}
          <section>
            <h1 style={{ fontFamily: brand.fontHeading, fontSize: "24px", lineHeight: 1.25 }}>
              Start a bookshelf that is only yours
            </h1>
            <p
              className="mt-4 max-w-[52ch]"
              style={{ fontSize: "16px", lineHeight: 1.55, color: muted }}
            >
              An account takes an email and a password. Nothing else. From there you make shelves,
              add a title and an author, and mark what you have finished reading.
            </p>

            <div className="mt-10" aria-hidden="true">
              <div className="flex items-end gap-2" style={{ height: "80px" }}>
                {SPINES.map((s, i) => (
                  <div
                    key={i}
                    style={{
                      width: s.w + "px",
                      height: s.h + "px",
                      borderRadius: "4px",
                      backgroundColor: fg,
                      opacity: s.o,
                    }}
                  />
                ))}
              </div>
              <div
                style={{
                  height: "1px",
                  backgroundColor: rgba(brand.primaryColor, 0.45),
                  marginTop: "4px",
                }}
              />
            </div>

            <ul className="mt-6 space-y-3" style={{ fontVariantNumeric: "tabular-nums" }}>
              {FACTS.map((fact) => (
                <li key={fact} className="flex items-start gap-3">
                  <Check
                    aria-hidden="true"
                    className="mt-1 h-4 w-4 shrink-0"
                    style={{ color: fg }}
                  />
                  <span style={{ fontSize: "14px", lineHeight: 1.55, color: muted }}>{fact}</span>
                </li>
              ))}
            </ul>
          </section>

          {/* Right: the one thing to do here */}
          <Card
            className="w-full"
            style={{
              borderRadius: "6px",
              border: "1px solid " + line,
              backgroundColor: brand.backgroundColor,
              boxShadow:
                "rgba(0, 0, 0, 0.12) 0px 2px 4px 0px, rgba(0, 0, 0, 0.08) 0px 8px 12px 0px",
            }}
          >
            <CardContent className="p-6">
              {status === "done" ? (
                <div className="b2-rise">
                  <CheckCircle aria-hidden="true" className="h-6 w-6" style={{ color: fg }} />
                  <h2
                    className="mt-4"
                    style={{ fontFamily: brand.fontHeading, fontSize: "21px", lineHeight: 1.3 }}
                  >
                    Account created. You are signed in.
                  </h2>
                  <p className="mt-2" style={{ fontSize: "14px", lineHeight: 1.55, color: muted }}>
                    We saved {createdFor} and started your session. Your shelves are empty for now:
                    the first one takes a name and nothing more.
                  </p>
                  <Button
                    ref={doneRef}
                    type="button"
                    onClick={() => navigate("shelves")}
                    className="b2-primary mt-6 w-full"
                    style={{
                      backgroundColor: fg,
                      color: brand.backgroundColor,
                      borderRadius: "6px",
                      height: "44px",
                      fontSize: "16px",
                    }}
                  >
                    Go to my shelves
                  </Button>
                </div>
              ) : (
                <form onSubmit={handleSubmit} noValidate>
                  <h2 style={{ fontFamily: brand.fontHeading, fontSize: "21px", lineHeight: 1.3 }}>
                    Create your account
                  </h2>
                  <p className="mt-2" style={{ fontSize: "13px", lineHeight: 1.5, color: muted }}>
                    Free to use. We never ask for a card, and we do not send email.
                  </p>

                  {formError === "taken" ? (
                    <div
                      role="alert"
                      className="b2-rise mt-4 flex items-start gap-3 p-3"
                      style={{
                        borderRadius: "6px",
                        border: "1px solid " + rgba(brand.primaryColor, 0.45),
                        backgroundColor: surface,
                      }}
                    >
                      <AlertCircle
                        aria-hidden="true"
                        className="mt-0.5 h-4 w-4 shrink-0"
                        style={{ color: fg }}
                      />
                      <div>
                        <p style={{ fontSize: "14px", lineHeight: 1.5 }}>
                          That email is already registered.
                        </p>
                        <button
                          type="button"
                          onClick={() => navigate("sign-in")}
                          className="mt-1 underline underline-offset-4"
                          style={{ fontSize: "14px", color: fg, background: "none", padding: 0 }}
                        >
                          Sign in with this email instead
                        </button>
                      </div>
                    </div>
                  ) : null}

                  {formError === "network" ? (
                    <div
                      role="alert"
                      className="b2-rise mt-4 flex items-start gap-3 p-3"
                      style={{
                        borderRadius: "6px",
                        border: "1px solid " + rgba(brand.primaryColor, 0.45),
                        backgroundColor: surface,
                      }}
                    >
                      <AlertCircle
                        aria-hidden="true"
                        className="mt-0.5 h-4 w-4 shrink-0"
                        style={{ color: fg }}
                      />
                      <p style={{ fontSize: "14px", lineHeight: 1.5 }}>
                        We could not reach the server. Try again.
                      </p>
                    </div>
                  ) : null}

                  <div className="mt-6">
                    <Label htmlFor="signup-email" style={{ fontSize: "14px", color: fg }}>
                      Email
                    </Label>
                    <p
                      id="signup-email-hint"
                      className="mt-1"
                      style={{ fontSize: "13px", color: muted }}
                    >
                      You will sign in with this address.
                    </p>
                    <Input
                      ref={emailRef}
                      id="signup-email"
                      name="email"
                      type="email"
                      autoComplete="email"
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      aria-invalid={errors.email ? "true" : undefined}
                      aria-describedby={
                        errors.email ? "signup-email-hint signup-email-error" : "signup-email-hint"
                      }
                      className="b2-field mt-2"
                      style={errors.email ? errorInputStyle : inputStyle}
                    />
                    {errors.email ? (
                      <p
                        id="signup-email-error"
                        className="mt-2 flex items-start gap-2"
                        style={{ fontSize: "13px", lineHeight: 1.5, color: fg }}
                      >
                        <AlertCircle aria-hidden="true" className="mt-0.5 h-3.5 w-3.5 shrink-0" />
                        <span>{errors.email}</span>
                      </p>
                    ) : null}
                  </div>

                  <div className="mt-4">
                    <div className="flex items-baseline justify-between gap-4">
                      <Label htmlFor="signup-password" style={{ fontSize: "14px", color: fg }}>
                        Password
                      </Label>
                      <button
                        type="button"
                        onClick={() => setShowPassword((v) => !v)}
                        className="underline underline-offset-4"
                        style={{
                          fontSize: "13px",
                          color: muted,
                          background: "none",
                          padding: "4px",
                        }}
                      >
                        {showPassword ? "Hide password" : "Show password"}
                      </button>
                    </div>
                    <p
                      id="signup-password-hint"
                      className="mt-1"
                      style={{ fontSize: "13px", color: muted }}
                    >
                      At least 8 characters. Stored hashed, never in plain text.
                    </p>
                    <Input
                      id="signup-password"
                      name="password"
                      type={showPassword ? "text" : "password"}
                      autoComplete="new-password"
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      aria-invalid={errors.password ? "true" : undefined}
                      aria-describedby={
                        errors.password
                          ? "signup-password-hint signup-password-error"
                          : "signup-password-hint"
                      }
                      className="b2-field mt-2"
                      style={errors.password ? errorInputStyle : inputStyle}
                    />
                    {errors.password ? (
                      <p
                        id="signup-password-error"
                        className="mt-2 flex items-start gap-2"
                        style={{ fontSize: "13px", lineHeight: 1.5, color: fg }}
                      >
                        <AlertCircle aria-hidden="true" className="mt-0.5 h-3.5 w-3.5 shrink-0" />
                        <span>{errors.password}</span>
                      </p>
                    ) : null}
                  </div>

                  <Button
                    type="submit"
                    disabled={busy}
                    className="b2-primary mt-6 flex w-full items-center justify-center gap-2"
                    style={{
                      backgroundColor: fg,
                      color: brand.backgroundColor,
                      borderRadius: "6px",
                      height: "44px",
                      fontSize: "16px",
                    }}
                  >
                    {busy ? (
                      <span
                        className="b2-spin"
                        aria-hidden="true"
                        style={{
                          width: "16px",
                          height: "16px",
                          borderRadius: "999px",
                          border: "2px solid " + rgba(brand.backgroundColor, 0.4),
                          borderTopColor: brand.backgroundColor,
                          display: "inline-block",
                        }}
                      />
                    ) : null}
                    {busy ? "Creating account" : "Create account"}
                  </Button>

                  <p aria-live="polite" className="sr-only">
                    {busy ? "Creating your account" : ""}
                  </p>

                  <div className="mt-6" style={{ height: "1px", backgroundColor: line }} />

                  <p className="mt-4 text-center" style={{ fontSize: "14px", color: muted }}>
                    Already reading with us?{" "}
                    <button
                      type="button"
                      onClick={() => navigate("sign-in")}
                      className="underline underline-offset-4"
                      style={{ color: fg, background: "none", padding: "4px" }}
                    >
                      Sign in
                    </button>
                  </p>
                </form>
              )}
            </CardContent>
          </Card>
        </div>
      </main>

      <footer style={{ borderTop: "1px solid " + line }}>
        <div className="mx-auto flex w-full max-w-[1024px] flex-col gap-2 px-6 py-6 sm:flex-row sm:items-center sm:justify-between">
          <p style={{ fontSize: "13px", color: muted }}>
            {PRODUCT}. Shelves and books kept for you alone.
          </p>
          <p style={{ fontSize: "13px", color: muted }}>
            No payments, no password reset by email, no uploads.
          </p>
        </div>
      </footer>
    </div>
  );
}
