package app.api;

/**
 * The body of PATCH /books/{bookId}. When {@code read} is given, the book's read status is set to
 * it; when it is omitted (or null), the current read status is toggled. Any other field (e.g. a
 * cover image) is accepted and ignored: no file or cover-image upload is part of this API (US-018).
 */
public record BookUpdateRequest(Boolean read) {}
