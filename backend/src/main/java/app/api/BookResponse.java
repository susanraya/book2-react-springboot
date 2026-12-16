package app.api;

import java.time.LocalDateTime;

/** A book as returned by the books endpoints. */
public record BookResponse(
    String id, String title, String author, Boolean isRead, LocalDateTime createdAt) {}
