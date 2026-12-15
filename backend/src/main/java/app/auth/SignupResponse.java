package app.auth;

/** The response of POST /auth/signup: the session token for the account just created. */
public record SignupResponse(String sessionToken) {}
