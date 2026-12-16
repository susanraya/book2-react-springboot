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
 * US-001: Sign up with email and password. Integration tests for POST /auth/signup, covering
 * account creation with a hashed password and a started session (AC-001), duplicate-email rejection
 * (AC-002), and missing-field rejection (AC-003).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us001SignupIT {

  @Autowired private MockMvc mockMvc;

  private static String signupJson(String email, String password) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  @Test
  void testTc008SuccessfulSignupCreatesAccountAndHidesPassword() throws Exception {
    String pw = UUID.randomUUID().toString();
    String email = "emma.hart@example.com";

    MvcResult signupResult =
        mockMvc
            .perform(
                post("/auth/signup")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(signupJson(email, pw)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.sessionToken").exists())
            .andReturn();

    String token = JsonPath.read(signupResult.getResponse().getContentAsString(), "$.sessionToken");

    mockMvc
        .perform(get("/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value(email))
        .andExpect(jsonPath("$.password").doesNotExist())
        .andExpect(jsonPath("$.passwordHash").doesNotExist())
        .andExpect(jsonPath("$.hash").doesNotExist());
  }

  @Test
  void testTc010SignupRejectedWhenEmailAlreadyRegistered() throws Exception {
    String email = "emma.hart@example.com";
    String firstPw = UUID.randomUUID().toString();

    mockMvc
        .perform(
            post("/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signupJson(email, firstPw)))
        .andExpect(status().isCreated());

    String secondPw = UUID.randomUUID().toString();

    mockMvc
        .perform(
            post("/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signupJson(email, secondPw)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"));
  }

  @Test
  void testTc012SignupRejectedWhenEmailIsBlank() throws Exception {
    String pw = UUID.randomUUID().toString();

    mockMvc
        .perform(
            post("/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signupJson("", pw)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_REQUIRED_FIELDS"));
  }

  @Test
  void testTc013SignupRejectedWhenPasswordIsBlank() throws Exception {
    String email = "new.visitor@example.com";

    mockMvc
        .perform(
            post("/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signupJson(email, "")))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_REQUIRED_FIELDS"));
  }
}
