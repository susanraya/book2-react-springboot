package app.api;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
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
    ErrorCode code = resolveValidationErrorCode(ex);
    return ResponseEntity.status(code.getStatus()).body(new ApiError(code, code.getMessage()));
  }

  /**
   * Picks the error reported for a failed request body validation: a shelf name that is blank
   * (AC-014) or too long (AC-013) gets its own message; every other field falls back to the generic
   * required-fields message.
   */
  private ErrorCode resolveValidationErrorCode(MethodArgumentNotValidException ex) {
    if (ex.getBindingResult().getTarget() instanceof ShelfRequest) {
      FieldError nameError = ex.getBindingResult().getFieldError("name");
      if (nameError != null && "Size".equals(nameError.getCode())) {
        return ErrorCode.SHELF_NAME_TOO_LONG;
      }
      return ErrorCode.SHELF_NAME_REQUIRED;
    }
    if (ex.getBindingResult().getTarget() instanceof BookRequest) {
      return ErrorCode.BOOK_FIELDS_REQUIRED;
    }
    return ErrorCode.VALIDATION_REQUIRED_FIELDS;
  }
}
