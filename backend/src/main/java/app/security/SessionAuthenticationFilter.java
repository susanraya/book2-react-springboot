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
import org.springframework.web.servlet.HandlerMapping;

/**
 * Resolves the session for every request that is not one of the public auth/health endpoints.
 *
 * <p>Per NFR-002, a session that has been revoked (signed out) or that has expired stops granting
 * access: this filter rejects such a request with 401 before it reaches a controller, so a revoked
 * token is treated exactly as a signed-out visitor on any endpoint, including ones a later story
 * still implements as a stub.
 *
 * <p>Per AC-039, a capability the API never exposes at all (password reset, account deletion, ...)
 * must answer 404/405 like any other unmapped route, not 401: a 401 would wrongly suggest the
 * endpoint exists but needs a session. When a {@link HandlerMapping} is supplied, a request that no
 * controller method would handle (no path match, or a path match on the wrong HTTP method) is
 * passed straight through so the dispatcher can answer with its own 404/405, instead of being
 * stopped here for lack of a session.
 */
public class SessionAuthenticationFilter extends OncePerRequestFilter {

  /** Request attribute holding the resolved {@link Session}, set once it is validated. */
  public static final String CURRENT_SESSION_ATTRIBUTE = "app.currentSession";

  private static final List<String> PUBLIC_PATHS =
      List.of("/health", "/auth/signup", "/auth/signin");

  private final SessionRepository sessionRepository;

  private HandlerMapping handlerMapping;

  public SessionAuthenticationFilter(SessionRepository sessionRepository) {
    this.sessionRepository = sessionRepository;
  }

  /**
   * Optional: lets the filter tell an endpoint the API does not expose at all apart from one that
   * exists and requires a session. Left unset, every non-public path still requires a valid
   * session, exactly as before.
   */
  public void setHandlerMapping(HandlerMapping handlerMapping) {
    this.handlerMapping = handlerMapping;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    if (PUBLIC_PATHS.contains(request.getRequestURI())) {
      filterChain.doFilter(request, response);
      return;
    }

    if (handlerMapping != null && !isMappedEndpoint(request)) {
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

  private boolean isMappedEndpoint(HttpServletRequest request) {
    try {
      return handlerMapping.getHandler(request) != null;
    } catch (Exception e) {
      // The path matches a mapping but no handler accepts this HTTP method (would be a 405):
      // still not something to guard behind a session.
      return false;
    }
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
