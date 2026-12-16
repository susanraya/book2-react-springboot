package app.auth;

import app.api.ApiException;
import app.api.ErrorCode;
import app.api.SignOutResponse;
import app.auth.dto.SignInRequest;
import app.auth.dto.SignInResponse;
import app.model.Session;
import app.model.SessionRepository;
import app.model.User;
import app.model.UserRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates accounts: validates input, enforces unique email, hashes the password, opens a session.
 */
@Service
public class AuthService {

  private static final int SESSION_DURATION_DAYS = 30;
  private static final int TOKEN_BYTES = 48;

  private final UserRepository userRepository;
  private final SessionRepository sessionRepository;
  private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
  private final SecureRandom secureRandom = new SecureRandom();

  public AuthService(UserRepository userRepository, SessionRepository sessionRepository) {
    this.userRepository = userRepository;
    this.sessionRepository = sessionRepository;
  }

  /** Create the account for a signup request, and open its first session. */
  @Transactional
  public SignupResponse signup(SignupRequest request) {
    String email = request.email() == null ? null : request.email().trim();
    String password = request.password();
    if (email == null || email.isBlank() || password == null || password.isBlank()) {
      throw new ApiException(ErrorCode.VALIDATION_REQUIRED_FIELDS);
    }
    if (userRepository.findByEmail(email).isPresent()) {
      throw new ApiException(ErrorCode.EMAIL_ALREADY_REGISTERED);
    }

    User user = new User();
    user.setEmail(email);
    user.setPasswordHash(passwordEncoder.encode(password));
    user.setCreatedAt(LocalDateTime.now());
    user = userRepository.save(user);

    Session session = createSession(user);
    return new SignupResponse(session.getToken());
  }

  /**
   * Verify credentials and start a server-side session; a generic error on any mismatch, so an
   * unregistered email cannot be told apart from a wrong password.
   */
  @Transactional
  public SignInResponse signIn(SignInRequest request) {
    String email = request.email() == null ? null : request.email().trim();
    String password = request.password();
    if (email == null || email.isBlank() || password == null || password.isBlank()) {
      throw new ApiException(ErrorCode.VALIDATION_REQUIRED_FIELDS);
    }

    User user = userRepository.findByEmail(email).orElse(null);
    if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
      throw new ApiException(ErrorCode.INVALID_CREDENTIALS);
    }

    Session session = createSession(user);
    return new SignInResponse(session.getToken());
  }

  /**
   * Revoke the given session so it immediately stops granting access (AC-006); any later request
   * with its token is rejected by {@link app.security.SessionAuthenticationFilter} (AC-007).
   */
  @Transactional
  public SignOutResponse signOut(Session session) {
    sessionRepository.deleteById(session.getToken());
    return new SignOutResponse(true);
  }

  /**
   * Load a user fresh by id, rather than through a lazily-fetched association, so its fields (e.g.
   * email) are populated even outside an open Hibernate session.
   */
  @Transactional(readOnly = true)
  public User requireUserById(Long id) {
    return userRepository
        .findById(id)
        .orElseThrow(() -> new ApiException(ErrorCode.SESSION_INVALID));
  }

  private Session createSession(User user) {
    Session session = new Session();
    session.setToken(generateToken());
    session.setUser(user);
    LocalDateTime now = LocalDateTime.now();
    session.setCreatedAt(now);
    session.setExpiresAt(now.plusDays(SESSION_DURATION_DAYS));
    return sessionRepository.save(session);
  }

  private String generateToken() {
    byte[] bytes = new byte[TOKEN_BYTES];
    secureRandom.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
}
