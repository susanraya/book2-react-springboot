package app.integration;

import static org.hamcrest.Matchers.containsStringIgnoringCase;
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
 * US-006: Create a shelf. Integration tests for POST /shelves, covering successful creation of a
 * uniquely-named shelf appearing in the user's shelf list (AC-011), rejection of a duplicate name
 * (AC-012), rejection of a name over 100 characters (AC-013), and rejection of an empty name
 * (AC-014).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us006CreateShelfIT {

  @Autowired private MockMvc mockMvc;

  private static String signupJson(String email, String password) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  private static String shelfJson(String name) {
    return "{\"name\":\"" + name + "\"}";
  }

  private String signUpAndGetToken(String email) throws Exception {
    String pw = UUID.randomUUID().toString();

    MvcResult signupResult =
        mockMvc
            .perform(
                post("/auth/signup")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(signupJson(email, pw)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.sessionToken").exists())
            .andReturn();

    return JsonPath.read(signupResult.getResponse().getContentAsString(), "$.sessionToken");
  }

  @Test
  void testTc051CreateAShelfWithAUniqueName() throws Exception {
    String email = "alice@example.com";
    String token = signUpAndGetToken(email);

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));

    mockMvc
        .perform(
            post("/shelves")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson("To Read")))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.name").value("To Read"));

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].name").value("To Read"));
  }

  @Test
  void testTc053RejectADuplicateShelfName() throws Exception {
    String email = "carol@example.com";
    String token = signUpAndGetToken(email);

    mockMvc
        .perform(
            post("/shelves")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson("To Read")))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.name").value("To Read"));

    mockMvc
        .perform(
            post("/shelves")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson("To Read")))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value(containsStringIgnoringCase("name is taken")));

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].name").value("To Read"));
  }

  @Test
  void testTc055RejectAShelfNameOver100Characters() throws Exception {
    String email = "eve@example.com";
    String token = signUpAndGetToken(email);
    String tooLongName = "A".repeat(101);

    mockMvc
        .perform(
            post("/shelves")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson(tooLongName)))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.message").value(containsStringIgnoringCase("at most 100 characters")));

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void testTc057RejectAnEmptyShelfName() throws Exception {
    String email = "grace@example.com";
    String token = signUpAndGetToken(email);

    mockMvc
        .perform(
            post("/shelves")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson("")))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value(containsStringIgnoringCase("name is required")));

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));
  }
}
