package app.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import app.model.Session;
import app.model.SessionRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SessionAuthenticationFilterTest {

  @Mock private SessionRepository sessionRepository;
  @Mock private HttpServletRequest request;
  @Mock private HttpServletResponse response;
  @Mock private FilterChain filterChain;

  private SessionAuthenticationFilter filter;

  @BeforeEach
  void setUp() {
    filter = new SessionAuthenticationFilter(sessionRepository);
  }

  @Test
  void testAc007RejectsARevokedTokenAsASignedOutVisitor() throws Exception {
    when(request.getRequestURI()).thenReturn("/shelves");
    when(request.getHeader("Authorization")).thenReturn("Bearer revoked-token");
    when(sessionRepository.findById("revoked-token")).thenReturn(Optional.empty());
    StringWriter body = new StringWriter();
    when(response.getWriter()).thenReturn(new PrintWriter(body));

    filter.doFilter(request, response, filterChain);

    verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    verify(filterChain, never()).doFilter(any(), any());
    assertThat(body.toString()).contains("SESSION_INVALID");
  }

  @Test
  void testAc007RejectsAnExpiredSession() throws Exception {
    when(request.getRequestURI()).thenReturn("/shelves");
    when(request.getHeader("Authorization")).thenReturn("Bearer expired-token");
    Session expired = new Session();
    expired.setToken("expired-token");
    expired.setExpiresAt(LocalDateTime.now().minusMinutes(1));
    when(sessionRepository.findById("expired-token")).thenReturn(Optional.of(expired));
    StringWriter body = new StringWriter();
    when(response.getWriter()).thenReturn(new PrintWriter(body));

    filter.doFilter(request, response, filterChain);

    verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    verify(filterChain, never()).doFilter(any(), any());
  }

  @Test
  void testAc007RejectsAMissingToken() throws Exception {
    when(request.getRequestURI()).thenReturn("/me");
    when(request.getHeader("Authorization")).thenReturn(null);
    StringWriter body = new StringWriter();
    when(response.getWriter()).thenReturn(new PrintWriter(body));

    filter.doFilter(request, response, filterChain);

    verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    verify(filterChain, never()).doFilter(any(), any());
  }

  @Test
  void testAc006LetsAValidSessionThrough() throws Exception {
    when(request.getRequestURI()).thenReturn("/me");
    when(request.getHeader("Authorization")).thenReturn("Bearer valid-token");
    Session session = new Session();
    session.setToken("valid-token");
    session.setExpiresAt(LocalDateTime.now().plusDays(1));
    when(sessionRepository.findById("valid-token")).thenReturn(Optional.of(session));

    filter.doFilter(request, response, filterChain);

    verify(filterChain).doFilter(request, response);
    verify(request).setAttribute(SessionAuthenticationFilter.CURRENT_SESSION_ATTRIBUTE, session);
  }

  @Test
  void testPublicPathsNeedNoSession() throws Exception {
    when(request.getRequestURI()).thenReturn("/auth/signin");

    filter.doFilter(request, response, filterChain);

    verify(filterChain).doFilter(request, response);
    verify(sessionRepository, never()).findById(any());
  }
}
