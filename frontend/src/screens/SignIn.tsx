// @ts-nocheck -- generated from the approved design under its JS runtime contract; not hand-written TypeScript.
/* eslint-disable @typescript-eslint/no-unused-vars */
import React from "react";

import * as UI from "@/lib/ui";
import { Icons } from "@/lib/icons";
import { brand } from "@/lib/brand";
import { useNavigate } from "@/lib/navigate";
import { api } from "@/api/client";
import { setSessionToken } from "@/lib/api";

const { Button, Input, Label } = UI;

const { Check, X, Clock, AlertCircle, CheckCircle } = Icons;

const PRODUCT = "Marginalia";

const NOTICE = {
  title: "Your session ended",
  body: "You were signed out at 14:20 today, after 14 days without activity. Nothing on your shelves changed.",
};

const PROMISES = [
  {
    head: "Your shelves stay yours",
    body: "Every shelf and book belongs to one account. Another reader's shelf is simply not found, and yours is not found by them.",
  },
  {
    head: "Two states, nothing more",
    body: "A book is read or not read. A title, an author, and the date you added it. That is the whole record.",
  },
  {
    head: "Free, and quiet about it",
    body: "No payment details, no billing, no mail from us, no cover uploads. Sign in and go straight to a shelf.",
  },
];

const SPINES = [
  { h: 22, w: 5, o: 1 },
  { h: 16, w: 3, o: 0.55 },
  { h: 24, w: 6, o: 0.85 },
  { h: 13, w: 4, o: 0.35 },
  { h: 20, w: 3, o: 0.7 },
  { h: 24, w: 5, o: 0.45 },
  { h: 17, w: 6, o: 0.25 },
];

const CSS = `
.mg-root .mg-hair{border-color:color-mix(in srgb, var(--ink) 14%, transparent)}
.mg-root .mg-soft{background-color:color-mix(in srgb, var(--ink) 4%, transparent)}
.mg-focus:focus-visible{outline:2px solid var(--ink);outline-offset:2px;border-radius:6px}
.mg-btn{transition:opacity 200ms ease-in-out,background-color 200ms ease-in-out}
.mg-btn:hover:not(:disabled){opacity:.86}
.mg-btn:active:not(:disabled){opacity:.95;transform:translateY(1px)}
.mg-btn:disabled{opacity:.45;cursor:not-allowed}
.mg-link{transition:opacity 200ms ease-in-out}
.mg-link:hover{opacity:.65;text-decoration:underline;text-underline-offset:3px}
.mg-input{transition:border-color 200ms ease-in-out}
.mg-input:focus{outline:2px solid var(--ink);outline-offset:1px}
@keyframes mg-spine{from{transform:scaleY(.12)}to{transform:scaleY(1)}}
@keyframes mg-rise{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
@keyframes mg-spin{to{transform:rotate(360deg)}}
.mg-spine{transform-origin:bottom;animation:mg-spine 300ms ease-in-out backwards}
.mg-enter{animation:mg-rise 220ms ease-in-out}
.mg-spin{animation:mg-spin 700ms linear infinite}
@media (prefers-reduced-motion: reduce){.mg-root *{animation:none!important;transition:none!important}}
`;

export default function Screen() {
  const navigate = useNavigate();
  const [values, setValues] = React.useState({ email: "", password: "" });
  const [fieldErrors, setFieldErrors] = React.useState({});
  const [formError, setFormError] = React.useState("");
  const [status, setStatus] = React.useState("idle"); // idle | signing-in | signed-in
  const [showPassword, setShowPassword] = React.useState(false);
  const [noticeOpen, setNoticeOpen] = React.useState(true);

  const emailRef = React.useRef(null);
  const passwordRef = React.useRef(null);
  const timers = React.useRef([]);

  React.useEffect(() => () => timers.current.forEach(clearTimeout), []);

  const busy = status === "signing-in";
  const hair = { borderColor: "color-mix(in srgb, " + brand.primaryColor + " 14%, transparent)" };

  function setField(key, value) {
    setValues((v) => ({ ...v, [key]: value }));
    if (fieldErrors[key]) setFieldErrors((e) => ({ ...e, [key]: "" }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (busy) return;

    const next = {};
    const email = values.email.trim();
    if (!email) next.email = "Enter the email you signed up with.";
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email))
      next.email = "That is missing an @ or a domain. Check it once.";
    if (!values.password) next.password = "Enter your password.";

    setFormError("");
    setFieldErrors(next);

    if (next.email) {
      if (emailRef.current) emailRef.current.focus();
      return;
    }
    if (next.password) {
      if (passwordRef.current) passwordRef.current.focus();
      return;
    }

    setStatus("signing-in");

    function failWithGenericMessage(message) {
      setStatus("idle");
      setFormError(message);
      timers.current.push(
        setTimeout(() => {
          if (passwordRef.current) {
            passwordRef.current.focus();
            passwordRef.current.select();
          }
        }, 0),
      );
    }

    try {
      const { data, error } = await api.POST("/auth/signin", {
        body: { email, password: values.password },
      });

      if (error) {
        failWithGenericMessage(error.message || "Invalid email or password.");
        return;
      }

      const token = data && data.sessionToken;
      if (token) setSessionToken(token);
      setStatus("signed-in");
      timers.current.push(setTimeout(() => navigate("shelves"), 850));
    } catch (err) {
      failWithGenericMessage("We could not reach the server. Try again.");
    }
  }

  const inputStyle = {
    borderRadius: "6px",
    borderWidth: "1px",
    borderStyle: "solid",
    borderColor: "color-mix(in srgb, " + brand.primaryColor + " 20%, transparent)",
    backgroundColor: brand.backgroundColor,
    color: brand.primaryColor,
    fontSize: "16px",
    height: "44px",
    width: "100%",
    paddingLeft: "12px",
    paddingRight: "12px",
  };

  function errorStyle(key) {
    return fieldErrors[key]
      ? { ...inputStyle, borderColor: brand.primaryColor, borderWidth: "2px" }
      : inputStyle;
  }

  return (
    <div
      className="mg-root min-h-screen flex flex-col"
      style={{
        "--ink": brand.primaryColor,
        "--muted": brand.neutralColor,
        backgroundColor: brand.backgroundColor,
        color: brand.primaryColor,
        fontFamily: brand.fontBody,
      }}
    >
      <style>{CSS}</style>

      <header className="w-full border-b mg-hair" style={hair}>
        <div className="mx-auto flex w-full max-w-[1024px] items-center justify-between gap-[16px] px-[24px] py-[16px]">
          <span style={{ fontFamily: brand.fontHeading, fontSize: "21px", lineHeight: 1.2 }}>
            {PRODUCT}
          </span>
          <Button
            type="button"
            onClick={() => navigate("sign-up")}
            className="mg-btn mg-focus h-11 rounded-full px-[16px] text-[14px]"
            style={{
              backgroundColor: "transparent",
              color: brand.primaryColor,
              border: "1px solid color-mix(in srgb, " + brand.primaryColor + " 20%, transparent)",
            }}
          >
            Create an account
          </Button>
        </div>
      </header>

      <main className="mx-auto grid w-full max-w-[1024px] flex-1 grid-cols-1 items-start gap-[40px] px-[24px] py-[40px] md:grid-cols-[1.1fr_0.9fr]">
        <section>
          <div className="rounded-[6px] border mg-hair p-[24px]" style={hair}>
            <div aria-hidden="true" className="mb-[16px] flex h-[24px] items-end gap-[4px]">
              {SPINES.map((s, i) => (
                <span
                  key={i}
                  className="mg-spine block rounded-[4px]"
                  style={{
                    height: s.h + "px",
                    width: s.w + "px",
                    opacity: s.o,
                    backgroundColor: brand.primaryColor,
                    animationDelay: i * 40 + "ms",
                  }}
                />
              ))}
            </div>

            <h1 style={{ fontFamily: brand.fontHeading, fontSize: "24px", lineHeight: 1.25 }}>
              Sign in to your shelves
            </h1>
            <p
              className="mt-[8px] text-[14px] leading-relaxed"
              style={{ color: brand.neutralColor }}
            >
              Email and password. {PRODUCT} keeps the session on the server, so signing out here
              ends it everywhere on this device.
            </p>

            {noticeOpen && status !== "signed-in" ? (
              <div
                role="status"
                className="mg-enter mg-soft mt-[16px] flex items-start gap-[8px] rounded-[6px] border mg-hair p-[12px]"
                style={hair}
              >
                <Clock aria-hidden="true" className="mt-[2px] h-4 w-4 shrink-0" />
                <div className="flex-1">
                  <p className="text-[14px] font-medium">{NOTICE.title}</p>
                  <p
                    className="mt-[4px] text-[13px] leading-relaxed"
                    style={{ color: brand.neutralColor }}
                  >
                    {NOTICE.body}
                  </p>
                </div>
                <button
                  type="button"
                  aria-label="Dismiss the session notice"
                  onClick={() => setNoticeOpen(false)}
                  className="mg-btn mg-focus -mr-[4px] -mt-[4px] flex h-11 w-11 items-center justify-center rounded-[6px]"
                  style={{ color: brand.neutralColor }}
                >
                  <X aria-hidden="true" className="h-4 w-4" />
                </button>
              </div>
            ) : null}

            {status === "signed-in" ? (
              <div className="mg-enter mt-[24px]" role="status">
                <div className="flex items-center gap-[8px]">
                  <CheckCircle aria-hidden="true" className="h-5 w-5" />
                  <p className="text-[16px] font-medium">Signed in. Opening your shelves.</p>
                </div>
                <p className="mt-[8px] text-[13px]" style={{ color: brand.neutralColor }}>
                  Session started for {values.email.trim()}.
                </p>
                <div
                  className="mt-[16px] h-[4px] w-full overflow-hidden rounded-full"
                  style={{
                    backgroundColor:
                      "color-mix(in srgb, " + brand.primaryColor + " 12%, transparent)",
                  }}
                >
                  <div
                    className="h-full"
                    style={{
                      width: "100%",
                      backgroundColor: brand.primaryColor,
                      transformOrigin: "left",
                      animation: "mg-spine 300ms ease-in-out",
                    }}
                  />
                </div>
              </div>
            ) : (
              <form onSubmit={handleSubmit} noValidate className="mt-[24px]">
                {formError ? (
                  <div
                    role="alert"
                    className="mg-enter mb-[16px] flex items-start gap-[8px] rounded-[6px] border p-[12px]"
                    style={{
                      borderColor: brand.primaryColor,
                      backgroundColor:
                        "color-mix(in srgb, " + brand.primaryColor + " 6%, transparent)",
                    }}
                  >
                    <AlertCircle aria-hidden="true" className="mt-[2px] h-4 w-4 shrink-0" />
                    <p className="text-[13px] leading-relaxed">{formError}</p>
                  </div>
                ) : null}

                <div className="mb-[16px]">
                  <Label htmlFor="signin-email" className="mb-[4px] block text-[13px] font-medium">
                    Email
                  </Label>
                  <Input
                    id="signin-email"
                    ref={emailRef}
                    type="email"
                    name="email"
                    autoComplete="email"
                    inputMode="email"
                    value={values.email}
                    disabled={busy}
                    onChange={(e) => setField("email", e.target.value)}
                    aria-invalid={fieldErrors.email ? "true" : undefined}
                    aria-describedby={fieldErrors.email ? "signin-email-error" : undefined}
                    className="mg-input"
                    style={errorStyle("email")}
                  />
                  {fieldErrors.email ? (
                    <p
                      id="signin-email-error"
                      className="mg-enter mt-[4px] flex items-center gap-[4px] text-[13px]"
                    >
                      <AlertCircle aria-hidden="true" className="h-3.5 w-3.5 shrink-0" />
                      {fieldErrors.email}
                    </p>
                  ) : null}
                </div>

                <div className="mb-[24px]">
                  <div className="mb-[4px] flex items-end justify-between gap-[8px]">
                    <Label htmlFor="signin-password" className="block text-[13px] font-medium">
                      Password
                    </Label>
                    <button
                      type="button"
                      onClick={() => setShowPassword((s) => !s)}
                      className="mg-link mg-focus text-[13px]"
                      style={{ color: brand.neutralColor }}
                    >
                      {showPassword ? "Hide password" : "Show password"}
                    </button>
                  </div>
                  <Input
                    id="signin-password"
                    ref={passwordRef}
                    type={showPassword ? "text" : "password"}
                    name="password"
                    autoComplete="current-password"
                    value={values.password}
                    disabled={busy}
                    onChange={(e) => setField("password", e.target.value)}
                    aria-invalid={fieldErrors.password ? "true" : undefined}
                    aria-describedby={fieldErrors.password ? "signin-password-error" : undefined}
                    className="mg-input"
                    style={errorStyle("password")}
                  />
                  {fieldErrors.password ? (
                    <p
                      id="signin-password-error"
                      className="mg-enter mt-[4px] flex items-center gap-[4px] text-[13px]"
                    >
                      <AlertCircle aria-hidden="true" className="h-3.5 w-3.5 shrink-0" />
                      {fieldErrors.password}
                    </p>
                  ) : null}
                </div>

                <Button
                  type="submit"
                  disabled={busy}
                  className="mg-btn mg-focus flex h-11 w-full items-center justify-center gap-[8px] rounded-[6px] text-[14px] font-medium"
                  style={{ backgroundColor: brand.primaryColor, color: brand.backgroundColor }}
                >
                  {busy ? (
                    <React.Fragment>
                      <span
                        aria-hidden="true"
                        className="mg-spin inline-block h-4 w-4 rounded-full border-2 border-current"
                        style={{ borderTopColor: "transparent" }}
                      />
                      Signing in
                    </React.Fragment>
                  ) : (
                    "Sign in"
                  )}
                </Button>

                <p className="mt-[16px] text-[13px]" style={{ color: brand.neutralColor }}>
                  No account yet?{" "}
                  <button
                    type="button"
                    onClick={() => navigate("sign-up")}
                    className="mg-link mg-focus font-medium"
                    style={{ color: brand.primaryColor }}
                  >
                    Create one with an email and a password
                  </button>
                  .
                </p>
                <p
                  className="mt-[8px] text-[13px] leading-relaxed"
                  style={{ color: brand.neutralColor }}
                >
                  This version has no password reset.
                </p>
              </form>
            )}
          </div>
        </section>

        <aside>
          <h2 style={{ fontFamily: brand.fontHeading, fontSize: "21px", lineHeight: 1.3 }}>
            What is behind the sign-in
          </h2>
          <ul className="mt-[16px]">
            {PROMISES.map((p, i) => (
              <li
                key={p.head}
                className={"py-[16px] " + (i === 0 ? "" : "border-t mg-hair")}
                style={i === 0 ? undefined : hair}
              >
                <h3 className="text-[14px] font-medium">{p.head}</h3>
                <p
                  className="mt-[4px] text-[14px] leading-relaxed"
                  style={{ color: brand.neutralColor }}
                >
                  {p.body}
                </p>
              </li>
            ))}
          </ul>
          <div className="mt-[8px] border-t mg-hair pt-[16px]" style={hair}>
            <p className="text-[13px] leading-relaxed" style={{ color: brand.neutralColor }}>
              Signed out visitors see this page and the sign-up page. A saved link to a shelf brings
              you back here until a session is running.
            </p>
          </div>
        </aside>
      </main>

      <footer className="w-full border-t mg-hair" style={hair}>
        <div
          className="mx-auto flex w-full max-w-[1024px] flex-col gap-[8px] px-[24px] py-[24px] text-[13px] sm:flex-row sm:items-center sm:justify-between"
          style={{ color: brand.neutralColor, fontVariantNumeric: "tabular-nums" }}
        >
          <p>{PRODUCT} is free to use. No payments, no billing, no mail, no uploads.</p>
          <p>Shelves held in Frankfurt. Last deploy 12 Dec 2026.</p>
        </div>
      </footer>
    </div>
  );
}
