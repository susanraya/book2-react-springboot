package app.api;

/** The response of POST /auth/signout: confirms the session was revoked. */
public record SignOutResponse(boolean signedOut) {}
