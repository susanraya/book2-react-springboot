package app.api;

import org.springframework.http.HttpStatus;

/** One constant per error an endpoint can return, with its HTTP status and a short message. */
public enum ErrorCode {
  EMAIL_ALREADY_REGISTERED(HttpStatus.CONFLICT, "This email is already registered."),
  VALIDATION_REQUIRED_FIELDS(HttpStatus.BAD_REQUEST, "Email and password are both required."),
  INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Invalid email or password."),
  SESSION_INVALID(HttpStatus.UNAUTHORIZED, "You must be signed in."),
  NOT_FOUND(HttpStatus.NOT_FOUND, "Not found."),
  SHELF_FULL(HttpStatus.CONFLICT, "This shelf is full.");

  private final HttpStatus status;
  private final String message;

  ErrorCode(HttpStatus status, String message) {
    this.status = status;
    this.message = message;
  }

  public HttpStatus getStatus() {
    return status;
  }

  public String getMessage() {
    return message;
  }
}
