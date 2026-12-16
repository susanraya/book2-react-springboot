package app.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import app.auth.AuthService;
import app.model.Session;
import app.security.SessionAuthenticationFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ApiControllerTest {

  @Mock private AuthService authService;
  @Mock private ShelfService shelfService;
  @Mock private HttpServletRequest request;

  private ApiController apiController;

  @BeforeEach
  void setUp() {
    apiController = new ApiController(authService, shelfService);
  }

  @Test
  void testAc006SignOutRevokesTheSessionResolvedByTheAuthenticationFilter() {
    Session session = new Session();
    session.setToken("some-session-token");
    when(request.getAttribute(SessionAuthenticationFilter.CURRENT_SESSION_ATTRIBUTE))
        .thenReturn(session);
    when(authService.signOut(any(Session.class))).thenReturn(new SignOutResponse(true));

    SignOutResponse response = apiController.postAuthSignout(request);

    assertThat(response.signedOut()).isTrue();
    verify(authService).signOut(session);
  }
}
