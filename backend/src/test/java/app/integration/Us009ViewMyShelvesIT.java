package app.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * US-009: View my shelves. Integration tests for GET /shelves, covering that a user sees only their
 * own shelves and never another user's shelves (AC-020), and that a user who owns no shelves sees
 * an empty list (AC-021).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us009ViewMyShelvesIT {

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

  private void createShelf(String token, String name) throws Exception {
    mockMvc
        .perform(
            post("/shelves")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson(name)))
        .andExpect(status().isCreated());
  }

  @Test
  void testTc070ListShelvesReturnsOnlyTheSignedInUsersOwnShelves() throws Exception {
    String aliceEmail = "alice@example.com";
    String bobEmail = "bob@example.com";

    String aliceToken = signUpAndGetToken(aliceEmail);
    String bobToken = signUpAndGetToken(bobEmail);

    createShelf(aliceToken, "To Read");
    createShelf(aliceToken, "Favorites");
    createShelf(bobToken, "Classics");

    MvcResult result =
        mockMvc
            .perform(get("/shelves").header("Authorization", "Bearer " + aliceToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andReturn();

    List<String> names = JsonPath.read(result.getResponse().getContentAsString(), "$[*].name");

    Assertions.assertThat(names).containsExactlyInAnyOrder("To Read", "Favorites");
    Assertions.assertThat(names).doesNotContain("Classics");
  }

  @Test
  void testTc072ListShelvesReturnsAnEmptyListForAUserWithNoShelves() throws Exception {
    String carolEmail = "carol@example.com";
    String carolToken = signUpAndGetToken(carolEmail);

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + carolToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));
  }
}
