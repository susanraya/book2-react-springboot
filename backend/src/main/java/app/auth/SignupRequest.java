package app.auth;

import jakarta.validation.constraints.NotBlank;

/** The body of POST /auth/signup. */
public record SignupRequest(@NotBlank String email, @NotBlank String password) {}
