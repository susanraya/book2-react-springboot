package app.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The body of POST /shelves and PATCH /shelves/{shelfId}. */
public record ShelfRequest(@NotBlank @Size(max = 100) String name) {}
