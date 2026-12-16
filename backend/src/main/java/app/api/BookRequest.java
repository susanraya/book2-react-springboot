package app.api;

import jakarta.validation.constraints.NotBlank;

/** The body of POST /shelves/{shelfId}/books. */
public record BookRequest(@NotBlank String title, @NotBlank String author) {}
