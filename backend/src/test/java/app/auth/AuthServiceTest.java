package app.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import app.api.ApiException;
import app.api.ErrorCode;
import app.auth.dto.SignInRequest;
import app.auth.dto.SignInResponse;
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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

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

  @Test
  void testAc004StartsASessionOnCorrectCredentials() {
    String rawPassword = "Passw0rd!2026";
    User user = new User();
    user.setId(1L);
    user.setEmail("luis@example.com");
    user.setPasswordHash(new BCryptPasswordEncoder().encode(rawPassword));
    when(userRepository.findByEmail("luis@example.com")).thenReturn(Optional.of(user));
    when(sessionRepository.save(any(Session.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    SignInResponse response =
        authService.signIn(new SignInRequest("luis@example.com", rawPassword));

    assertThat(response.sessionToken()).isNotBlank();

    ArgumentCaptor<Session> sessionCaptor = ArgumentCaptor.forClass(Session.class);
    verify(sessionRepository).save(sessionCaptor.capture());
    assertThat(sessionCaptor.getValue().getUser()).isEqualTo(user);
    assertThat(sessionCaptor.getValue().getToken()).isEqualTo(response.sessionToken());
  }

  @Test
  void testAc005RejectsAWrongPasswordGenerically() {
    User user = new User();
    user.setId(1L);
    user.setEmail("luis@example.com");
    user.setPasswordHash(new BCryptPasswordEncoder().encode("Passw0rd!2026"));
    when(userRepository.findByEmail("luis@example.com")).thenReturn(Optional.of(user));

    assertThatThrownBy(
            () -> authService.signIn(new SignInRequest("luis@example.com", "WrongPass1!")))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
  }

  @Test
  void testAc005RejectsAnUnregisteredEmailWithTheSameGenericError() {
    when(userRepository.findByEmail("nancy@example.com")).thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> authService.signIn(new SignInRequest("nancy@example.com", "AnyPass1!")))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
  }

  @Test
  void testAc006SignOutDeletesTheSessionSoItStopsGrantingAccess() {
    Session session = new Session();
    session.setToken("a-valid-session-token");

    var response = authService.signOut(session);

    assertThat(response.signedOut()).isTrue();
    verify(sessionRepository).deleteById("a-valid-session-token");
  }

  @Test
  void testAc006SignOutNeverSavesAReplacementSession() {
    Session session = new Session();
    session.setToken("another-session-token");

    authService.signOut(session);

    verify(sessionRepository, never()).save(any(Session.class));
  }
}
