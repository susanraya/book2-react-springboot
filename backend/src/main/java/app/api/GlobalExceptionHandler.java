package app.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns a thrown {@link ApiException}, or a failed request body validation, into an ApiError. */
@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ApiError> handleApiException(ApiException ex) {
    ErrorCode code = ex.getCode();
    return ResponseEntity.status(code.getStatus()).body(new ApiError(code, code.getMessage()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
    ErrorCode code = ErrorCode.VALIDATION_REQUIRED_FIELDS;
    return ResponseEntity.status(code.getStatus()).body(new ApiError(code, code.getMessage()));
  }
}
