package app.api;

/** The error body returned by every endpoint when it fails, naming a stable machine code. */
public record ApiError(ErrorCode code, String message) {}
