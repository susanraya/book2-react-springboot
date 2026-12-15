package app.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** The body of POST /auth/signin. */
public record SignInRequest(@NotBlank String email, @NotBlank String password) {}
