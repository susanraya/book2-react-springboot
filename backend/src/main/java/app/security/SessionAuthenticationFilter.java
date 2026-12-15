package app.security;

import app.model.Session;
import app.model.SessionRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Resolves the session for every request that is not one of the public auth/health endpoints.
 *
 * <p>Per NFR-002, a session that has been revoked (signed out) or that has expired stops granting
 * access: this filter rejects such a request with 401 before it reaches a controller, so a revoked
 * token is treated exactly as a signed-out visitor on any endpoint, including ones a later story
 * still implements as a stub.
 */
public class SessionAuthenticationFilter extends OncePerRequestFilter {

  /** Request attribute holding the resolved {@link Session}, set once it is validated. */
  public static final String CURRENT_SESSION_ATTRIBUTE = "app.currentSession";

  private static final List<String> PUBLIC_PATHS =
      List.of("/health", "/auth/signup", "/auth/signin");

  private final SessionRepository sessionRepository;

  public SessionAuthenticationFilter(SessionRepository sessionRepository) {
    this.sessionRepository = sessionRepository;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    if (PUBLIC_PATHS.contains(request.getRequestURI())) {
      filterChain.doFilter(request, response);
      return;
    }

    String token = extractToken(request);
    Optional<Session> session =
        token == null ? Optional.empty() : sessionRepository.findById(token);
    if (session.isEmpty() || session.get().getExpiresAt().isBefore(LocalDateTime.now())) {
      writeUnauthorized(response);
      return;
    }

    request.setAttribute(CURRENT_SESSION_ATTRIBUTE, session.get());
    filterChain.doFilter(request, response);
  }

  private String extractToken(HttpServletRequest request) {
    String header = request.getHeader("Authorization");
    if (header == null || !header.startsWith("Bearer ")) {
      return null;
    }
    String token = header.substring("Bearer ".length()).trim();
    return token.isEmpty() ? null : token;
  }

  private void writeUnauthorized(HttpServletResponse response) throws IOException {
    response.setStatus(HttpStatus.UNAUTHORIZED.value());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response
        .getWriter()
        .write("{\"code\":\"SESSION_INVALID\",\"message\":\"You must be signed in.\"}");
  }
}
