package app.auth;

import app.api.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Handlers for the auth component. */
@RestController
public class AuthController {

  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  /**
   * Create an account with email and password (both required, email unique); hashes password and
   * returns a session token.
   */
  @Operation(
      operationId = "post_auth_signup",
      summary =
          "Create an account with email and password (both required, email unique); hashes"
              + " password and returns a session token.")
  @ApiResponse(
      responseCode = "400",
      description = "Email and password are both required.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "409",
      description = "The email is already registered.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PostMapping("/auth/signup")
  @ResponseStatus(HttpStatus.CREATED)
  public SignupResponse postAuthSignup(@Valid @RequestBody SignupRequest body) {
    return authService.signup(body);
  }
}
