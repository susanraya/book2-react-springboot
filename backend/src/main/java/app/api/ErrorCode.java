package app.api;

import org.springframework.http.HttpStatus;

/** One constant per error an endpoint can return, with its HTTP status and a short message. */
public enum ErrorCode {
  EMAIL_ALREADY_REGISTERED(HttpStatus.CONFLICT, "This email is already registered."),
  VALIDATION_REQUIRED_FIELDS(HttpStatus.BAD_REQUEST, "Email and password are both required."),
  INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Invalid email or password."),
  SESSION_INVALID(HttpStatus.UNAUTHORIZED, "You must be signed in."),
  NOT_FOUND(HttpStatus.NOT_FOUND, "Not found."),
  BOOK_FIELDS_REQUIRED(HttpStatus.BAD_REQUEST, "Title and author are both required."),
  SHELF_FULL(HttpStatus.CONFLICT, "This shelf is full."),
  SHELF_NAME_TAKEN(HttpStatus.CONFLICT, "name is taken"),
  SHELF_NAME_REQUIRED(HttpStatus.BAD_REQUEST, "a name is required"),
  SHELF_NAME_TOO_LONG(HttpStatus.BAD_REQUEST, "the name may be at most 100 characters");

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
