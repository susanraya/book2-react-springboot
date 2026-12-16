package app.api;

/** A failure an endpoint reports as its stable {@link ErrorCode}, carried to the HTTP response. */
public class ApiException extends RuntimeException {

  private final ErrorCode code;

  public ApiException(ErrorCode code) {
    super(code.getMessage());
    this.code = code;
  }

  public ErrorCode getCode() {
    return code;
  }
}
