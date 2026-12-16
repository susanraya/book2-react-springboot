package app.integration;

import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
 * US-007: Rename a shelf. Integration tests for PATCH /shelves/{shelfId}, covering a successful
 * rename to an unused name (AC-015), rejection of a name already used by another of the owner's
 * shelves (AC-016), and rejection of an empty or over-length name (AC-017).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us007RenameShelfIT {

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

  private String createShelf(String token, String name) throws Exception {
    MvcResult shelfResult =
        mockMvc
            .perform(
                post("/shelves")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(shelfJson(name)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andReturn();

    return JsonPath.read(shelfResult.getResponse().getContentAsString(), "$.id");
  }

  @Test
  void testTc043RenameAShelfToAnUnusedValidName() throws Exception {
    String token = signUpAndGetToken("mia@example.com");
    String shelfId = createShelf(token, "Fiction");

    mockMvc
        .perform(
            patch("/shelves/" + shelfId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson("Science Fiction")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Science Fiction"));

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.name == 'Science Fiction')]").exists())
        .andExpect(jsonPath("$[?(@.name == 'Fiction')]").doesNotExist());
  }

  @Test
  void testTc045RenameAShelfToANameAlreadyUsedByAnotherOwnedShelf() throws Exception {
    String token = signUpAndGetToken("mia2@example.com");
    createShelf(token, "Fiction");
    String mysteryId = createShelf(token, "Mystery");

    mockMvc
        .perform(
            patch("/shelves/" + mysteryId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson("Fiction")))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value(containsStringIgnoringCase("name is taken")));

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.name == 'Mystery')]").exists());
  }

  @Test
  void testTc047RenameAShelfToAnEmptyName() throws Exception {
    String token = signUpAndGetToken("mia3@example.com");
    String shelfId = createShelf(token, "Fiction");

    mockMvc
        .perform(
            patch("/shelves/" + shelfId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson("")))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value(containsStringIgnoringCase("name is required")));

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.name == 'Fiction')]").exists());
  }

  @Test
  void testTc048RenameAShelfToANameLongerThan100Characters() throws Exception {
    String token = signUpAndGetToken("mia4@example.com");
    String shelfId = createShelf(token, "Fiction");
    String tooLongName = "A".repeat(101);

    mockMvc
        .perform(
            patch("/shelves/" + shelfId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson(tooLongName)))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.message").value(containsStringIgnoringCase("at most 100 characters")));

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.name == 'Fiction')]").exists());
  }
}
