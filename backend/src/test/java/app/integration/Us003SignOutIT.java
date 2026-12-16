package app.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * US-003: Sign out of my account. Integration tests for POST /auth/signout, covering the session
 * being revoked and no longer granting access (AC-006), and a signed-out session being treated as a
 * signed-out visitor on the shelves and books endpoints (AC-007).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us003SignOutIT {

  @Autowired private MockMvc mockMvc;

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
  void testTc001SigningOutRevokesTheSessionToken() throws Exception {
    String email = "mia@example.com";
    String pw = UUID.randomUUID().toString();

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
        .perform(post("/auth/signout").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void testTc003SigningOutWhenAlreadySignedOutIsHandledSafely() throws Exception {
    String email = "lee@example.com";
    String pw = UUID.randomUUID().toString();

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
        .perform(post("/auth/signout").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());

    mockMvc
        .perform(post("/auth/signout").header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void testTc004ShelvesListIsUnreachableAfterSignOut() throws Exception {
    String email = "nora@example.com";
    String pw = UUID.randomUUID().toString();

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
        .perform(post("/auth/signout").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void testTc005AShelfsBooksAreUnreachableAfterSignOut() throws Exception {
    String email = "oliver@example.com";
    String pw = UUID.randomUUID().toString();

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

    MvcResult shelfResult =
        mockMvc
            .perform(
                post("/shelves")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(shelfJson("Mystery")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andReturn();

    String shelfId = JsonPath.read(shelfResult.getResponse().getContentAsString(), "$.id");

    mockMvc
        .perform(post("/auth/signout").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }
}
