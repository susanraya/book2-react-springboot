package app.api;

/** The response of GET /me: the signed-in user's own id and email, never the password. */
public record MeResponse(String id, String email) {}
