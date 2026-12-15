// Where a 401 response is turned from "this endpoint rejected the call" into "this
// session is over".
//
// Per NFR-002 / AC-010: once a signed-in session has expired or the user has signed
// out, any further request made with it is treated as signed-out, and the user must
// sign in again to continue. The backend enforces that by rejecting every such
// request with 401 (see SessionAuthenticationFilter), on every endpoint except the
// public sign-in/sign-up ones, where a 401 instead means rejected credentials. This
// middleware is the one place that distinction is made and acted on, so no screen has
// to notice a dead session on its own: it drops the stored token and sends the user
// back to Sign In.
import type { Middleware } from "openapi-fetch";

import { clearSessionToken } from "@/lib/api";

const SIGN_IN_PATH = "/sign-in";

// Endpoints reachable without a session: a 401 from one of these rejects a sign-in or
// sign-up attempt, not a session that has ended.
const PUBLIC_PATHS = ["/auth/signin", "/auth/signup"];

export function isSessionEndedResponse(pathname: string, status: number): boolean {
  return status === 401 && !PUBLIC_PATHS.some((publicPath) => pathname.endsWith(publicPath));
}

export const sessionGuard: Middleware = {
  onResponse({ request, response }) {
    const pathname = new URL(request.url).pathname;
    if (isSessionEndedResponse(pathname, response.status)) {
      clearSessionToken();
      if (typeof window !== "undefined" && window.location.pathname !== SIGN_IN_PATH) {
        window.location.assign(SIGN_IN_PATH);
      }
    }
    return response;
  },
};
