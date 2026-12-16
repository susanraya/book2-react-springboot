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
 * US-002: Sign in to my account. Integration tests for POST /auth/signin, covering a correct
 * email/password starting a server-side session and granting access to /me (AC-004), and mismatched
 * credentials (wrong password, unregistered email) being rejected with the same generic
 * invalid-credentials response without a session being started (AC-005).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us002SignInIT {

  @Autowired private MockMvc mockMvc;

  private static String signupJson(String email, String password) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  private static String signinJson(String email, String password) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  @Test
  void testTc015SignInWithCorrectCredentialsStartsASession() throws Exception {
    String email = "luis@example.com";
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
        .perform(get("/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value(email));
  }

  @Test
  void testTc017SignInWithWrongPasswordIsRejectedGenerically() throws Exception {
    String email = "luis@example.com";
    String pw = UUID.randomUUID().toString();
    String wrongPw = UUID.randomUUID().toString();

    mockMvc
        .perform(
            post("/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signupJson(email, pw)))
        .andExpect(status().isCreated());

    mockMvc
        .perform(
            post("/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signinJson(email, wrongPw)))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
        .andExpect(jsonPath("$.sessionToken").doesNotExist());
  }

  @Test
  void testTc018SignInWithUnregisteredEmailGivesTheSameGenericMessage() throws Exception {
    String registeredEmail = "luis@example.com";
    String pw = UUID.randomUUID().toString();
    String wrongPw = UUID.randomUUID().toString();
    String unregisteredEmail = "nancy@example.com";

    mockMvc
        .perform(
            post("/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signupJson(registeredEmail, pw)))
        .andExpect(status().isCreated());

    MvcResult wrongPasswordResult =
        mockMvc
            .perform(
                post("/auth/signin")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(signinJson(registeredEmail, wrongPw)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
            .andReturn();

    MvcResult unregisteredEmailResult =
        mockMvc
            .perform(
                post("/auth/signin")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(signinJson(unregisteredEmail, wrongPw)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
            .andExpect(jsonPath("$.sessionToken").doesNotExist())
            .andReturn();

    String wrongPasswordBody = wrongPasswordResult.getResponse().getContentAsString();
    String unregisteredEmailBody = unregisteredEmailResult.getResponse().getContentAsString();

    org.assertj.core.api.Assertions.assertThat(unregisteredEmailBody).isEqualTo(wrongPasswordBody);
  }
}
