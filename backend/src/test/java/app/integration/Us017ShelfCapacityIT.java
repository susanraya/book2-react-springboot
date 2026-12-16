package app.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * US-017: Shelf capacity set by server configuration. Integration tests covering the default limit
 * of 50 books per shelf when MAX_BOOKS_PER_SHELF is not configured (AC-036), and a configured value
 * being enforced instead of the default (AC-037).
 */
class Us017ShelfCapacityIT {

  private static String signupJson(String email, String password) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  private static String shelfJson(String name) {
    return "{\"name\":\"" + name + "\"}";
  }

  private static String bookJson(String title, String author) {
    return "{\"title\":\"" + title + "\",\"author\":\"" + author + "\"}";
  }

  /** AC-036: no MAX_BOOKS_PER_SHELF configured, so the default of 50 applies. */
  @SpringBootTest
  @AutoConfigureMockMvc
  @Nested
  class DefaultLimit {

    @Autowired private MockMvc mockMvc;

    @Test
    void testTc026DefaultLimitBlocksThe51stBookWhenNoConfigurationIsSet() throws Exception {
      String email = "maria@example.com";
      String pw = UUID.randomUUID().toString();

      MvcResult signupResult =
          mockMvc
              .perform(
                  post("/auth/signup")
                      .contentType(MediaType.APPLICATION_JSON)
                      .content(signupJson(email, pw)))
              .andExpect(status().isCreated())
              .andReturn();

      String token =
          JsonPath.read(signupResult.getResponse().getContentAsString(), "$.sessionToken");

      MvcResult shelfResult =
          mockMvc
              .perform(
                  post("/shelves")
                      .header("Authorization", "Bearer " + token)
                      .contentType(MediaType.APPLICATION_JSON)
                      .content(shelfJson("To Read")))
              .andExpect(status().isCreated())
              .andExpect(jsonPath("$.id").isNotEmpty())
              .andReturn();

      String shelfId = JsonPath.read(shelfResult.getResponse().getContentAsString(), "$.id");

      for (int i = 1; i <= 50; i++) {
        mockMvc
            .perform(
                post("/shelves/" + shelfId + "/books")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(bookJson("Book-" + i, "Author-" + i)))
            .andExpect(status().isCreated());
      }

      mockMvc
          .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.length()").value(50));

      mockMvc
          .perform(
              post("/shelves/" + shelfId + "/books")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(bookJson("Book 51", "Author 51")))
          .andExpect(status().isConflict());

      mockMvc
          .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.length()").value(50))
          .andExpect(jsonPath("$[?(@.title == 'Book 51')]").doesNotExist());
    }

    @Test
    void testTc027DefaultLimitAllowsExactlyThe50thBook() throws Exception {
      String email = "maria@example.com";
      String pw = UUID.randomUUID().toString();

      MvcResult signupResult =
          mockMvc
              .perform(
                  post("/auth/signup")
                      .contentType(MediaType.APPLICATION_JSON)
                      .content(signupJson(email, pw)))
              .andExpect(status().isCreated())
              .andReturn();

      String token =
          JsonPath.read(signupResult.getResponse().getContentAsString(), "$.sessionToken");

      MvcResult shelfResult =
          mockMvc
              .perform(
                  post("/shelves")
                      .header("Authorization", "Bearer " + token)
                      .contentType(MediaType.APPLICATION_JSON)
                      .content(shelfJson("Classics")))
              .andExpect(status().isCreated())
              .andExpect(jsonPath("$.id").isNotEmpty())
              .andReturn();

      String shelfId = JsonPath.read(shelfResult.getResponse().getContentAsString(), "$.id");

      for (int i = 1; i <= 49; i++) {
        mockMvc
            .perform(
                post("/shelves/" + shelfId + "/books")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(bookJson("Book-" + i, "Author-" + i)))
            .andExpect(status().isCreated());
      }

      mockMvc
          .perform(
              post("/shelves/" + shelfId + "/books")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(bookJson("Book 50", "Author 50")))
          .andExpect(status().isCreated());

      mockMvc
          .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.length()").value(50))
          .andExpect(jsonPath("$[?(@.title == 'Book 50' && @.author == 'Author 50')]").exists());
    }
  }

  /** AC-037: MAX_BOOKS_PER_SHELF set to 3 on the server, enforced instead of the default. */
  @SpringBootTest(properties = "MAX_BOOKS_PER_SHELF=3")
  @AutoConfigureMockMvc
  @Nested
  class ConfiguredLimit {

    @Autowired private MockMvc mockMvc;

    @Test
    void testTc029ConfiguredLimitOf3IsEnforcedInsteadOfTheDefault() throws Exception {
      String email = "nina@example.com";
      String pw = UUID.randomUUID().toString();

      MvcResult signupResult =
          mockMvc
              .perform(
                  post("/auth/signup")
                      .contentType(MediaType.APPLICATION_JSON)
                      .content(signupJson(email, pw)))
              .andExpect(status().isCreated())
              .andReturn();

      String token =
          JsonPath.read(signupResult.getResponse().getContentAsString(), "$.sessionToken");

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
          .perform(
              post("/shelves/" + shelfId + "/books")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(bookJson("Book A", "Author A")))
          .andExpect(status().isCreated());

      mockMvc
          .perform(
              post("/shelves/" + shelfId + "/books")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(bookJson("Book B", "Author B")))
          .andExpect(status().isCreated());

      mockMvc
          .perform(
              post("/shelves/" + shelfId + "/books")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(bookJson("Book C", "Author C")))
          .andExpect(status().isCreated());

      mockMvc
          .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.length()").value(3));

      mockMvc
          .perform(
              post("/shelves/" + shelfId + "/books")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(bookJson("Book D", "Author D")))
          .andExpect(status().isConflict());

      mockMvc
          .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.length()").value(3))
          .andExpect(jsonPath("$[?(@.title == 'Book D')]").doesNotExist());
    }
  }
}
