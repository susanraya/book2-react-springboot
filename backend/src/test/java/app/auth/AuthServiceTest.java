package app.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import app.api.ApiException;
import app.api.ErrorCode;
import app.model.Session;
import app.model.SessionRepository;
import app.model.User;
import app.model.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  @Mock private UserRepository userRepository;
  @Mock private SessionRepository sessionRepository;

  private AuthService authService;

  @BeforeEach
  void setUp() {
    authService = new AuthService(userRepository, sessionRepository);
  }

  @Test
  void testAc001CreatesAccountHashesPasswordAndIssuesSession() {
    when(userRepository.findByEmail("emma.hart@example.com")).thenReturn(Optional.empty());
    when(userRepository.save(any(User.class)))
        .thenAnswer(invocation -> {
          User user = invocation.getArgument(0);
          user.setId(1L);
          return user;
        });
    when(sessionRepository.save(any(Session.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    SignupResponse response =
        authService.signup(new SignupRequest("emma.hart@example.com", "Tr0ub4dor&3"));

    assertThat(response.sessionToken()).isNotBlank();

    ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(userCaptor.capture());
    User savedUser = userCaptor.getValue();
    assertThat(savedUser.getPasswordHash()).isNotEqualTo("Tr0ub4dor&3");
    assertThat(savedUser.getPasswordHash()).isNotBlank();

    ArgumentCaptor<Session> sessionCaptor = ArgumentCaptor.forClass(Session.class);
    verify(sessionRepository).save(sessionCaptor.capture());
    assertThat(sessionCaptor.getValue().getToken()).isEqualTo(response.sessionToken());
  }

  @Test
  void testAc002RejectsAnAlreadyRegisteredEmail() {
    when(userRepository.findByEmail("emma.hart@example.com")).thenReturn(Optional.of(new User()));

    assertThatThrownBy(
            () -> authService.signup(new SignupRequest("emma.hart@example.com", "AnotherPass1!")))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.EMAIL_ALREADY_REGISTERED);
  }

  @Test
  void testAc003RejectsABlankEmail() {
    assertThatThrownBy(() -> authService.signup(new SignupRequest(" ", "SomePass123!")))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.VALIDATION_REQUIRED_FIELDS);
  }

  @Test
  void testAc003RejectsABlankPassword() {
    assertThatThrownBy(() -> authService.signup(new SignupRequest("new.visitor@example.com", " ")))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.VALIDATION_REQUIRED_FIELDS);
  }
}
