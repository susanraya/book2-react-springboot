package app.auth.dto;

/** The response of POST /auth/signin: the session token for the session just started. */
public record SignInResponse(String sessionToken) {}
