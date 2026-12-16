package app.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.model.Session;
import app.model.SessionRepository;
import app.model.User;
import app.model.UserRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * US-005: Sessions end when they are no longer valid. Integration tests proving that once a session
 * is signed out or expires, any further request made with that session is treated as signed-out
 * (AC-010).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us005SessionExpiryIT {

  @Autowired private MockMvc mockMvc;
  @Autowired private UserRepository userRepository;
  @Autowired private SessionRepository sessionRepository;

  private static String signupJson(String email, String password) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  private static String signinJson(String email, String password) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  private static String shelfJson(String name) {
    return "{\"name\":\"" + name + "\"}";
  }

  @Test
  void testTc021SignOutRevokesTheActiveSession() throws Exception {
    String email = "alice@example.com";
    String pw = "Str0ngP@ss1";

    mockMvc
        .perform(
            post("/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signupJson(email, pw)))
        .andExpect(status().isCreated());

    MvcResult signinResult =
        mockMvc
            .perform(
                post("/auth/signin")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(signinJson(email, pw)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sessionToken").isNotEmpty())
            .andReturn();

    String token = JsonPath.read(signinResult.getResponse().getContentAsString(), "$.sessionToken");

    mockMvc
        .perform(get("/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value(email));

    mockMvc
        .perform(post("/auth/signout").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void testTc022SignedOutSessionCannotReachAnyProtectedEndpoint() throws Exception {
    String email = "alice@example.com";
    String pw = "Str0ngP@ss1";

    mockMvc
        .perform(
            post("/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signupJson(email, pw)))
        .andExpect(status().isCreated());

    MvcResult signinResult =
        mockMvc
            .perform(
                post("/auth/signin")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(signinJson(email, pw)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sessionToken").isNotEmpty())
            .andReturn();

    String token = JsonPath.read(signinResult.getResponse().getContentAsString(), "$.sessionToken");

    mockMvc
        .perform(
            post("/shelves")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson("Fiction")))
        .andExpect(status().isCreated());

    mockMvc
        .perform(post("/auth/signout").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void testTc023ExpiredSessionIsTreatedAsSignedOut() throws Exception {
    String email = "bob@example.com";
    String pw = "Str0ngP@ss1";

    mockMvc
        .perform(
            post("/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signupJson(email, pw)))
        .andExpect(status().isCreated());

    User bob =
        userRepository
            .findByEmail(email)
            .orElseThrow(() -> new IllegalStateException("bob was not created by signup"));

    String expiredToken = "expired-session-bob-" + UUID.randomUUID();
    Session expiredSession = new Session();
    expiredSession.setToken(expiredToken);
    expiredSession.setUser(bob);
    expiredSession.setExpiresAt(LocalDateTime.now().minusMinutes(1));
    sessionRepository.save(expiredSession);

    mockMvc
        .perform(get("/me").header("Authorization", "Bearer " + expiredToken))
        .andExpect(status().isUnauthorized());
  }
}
