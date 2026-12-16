package app.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

  @Mock private MethodArgumentNotValidException ex;
  @Mock private BindingResult bindingResult;

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  @BeforeEach
  void setUp() {
    when(ex.getBindingResult()).thenReturn(bindingResult);
  }

  @Test
  void testAc014ReportsANameIsRequiredForABlankShelfName() {
    when(bindingResult.getTarget()).thenReturn(new ShelfRequest(""));
    when(bindingResult.getFieldError("name"))
        .thenReturn(
            new FieldError(
                "shelfRequest", "name", "", false, new String[] {"NotBlank"}, null, null));

    ResponseEntity<ApiError> response = handler.handleValidation(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.SHELF_NAME_REQUIRED);
  }

  @Test
  void testAc013ReportsTheHundredCharacterLimitForAnOverLongShelfName() {
    String longName = "A".repeat(101);
    when(bindingResult.getTarget()).thenReturn(new ShelfRequest(longName));
    when(bindingResult.getFieldError("name"))
        .thenReturn(
            new FieldError(
                "shelfRequest", "name", longName, false, new String[] {"Size"}, null, null));

    ResponseEntity<ApiError> response = handler.handleValidation(ex);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.SHELF_NAME_TOO_LONG);
  }

  @Test
  void testFallsBackToTheGenericRequiredFieldsMessageForOtherRequests() {
    when(bindingResult.getTarget()).thenReturn(new Object());

    ResponseEntity<ApiError> response = handler.handleValidation(ex);

    assertThat(response.getBody().code()).isEqualTo(ErrorCode.VALIDATION_REQUIRED_FIELDS);
  }
}
