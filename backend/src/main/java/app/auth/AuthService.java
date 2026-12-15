package app.auth;

import app.api.ApiException;
import app.api.ErrorCode;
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

    Session session = new Session();
    session.setToken(generateToken());
    session.setUser(user);
    LocalDateTime now = LocalDateTime.now();
    session.setCreatedAt(now);
    session.setExpiresAt(now.plusDays(SESSION_DURATION_DAYS));
    sessionRepository.save(session);

    return new SignupResponse(session.getToken());
  }

  private String generateToken() {
    byte[] bytes = new byte[TOKEN_BYTES];
    secureRandom.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
}
