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
 * US-010: Add a book to a shelf. Integration tests for POST /shelves/{shelfId}/books, covering a
 * successful add that defaults to unread on a shelf with room (AC-022), rejection when the title or
 * the author is left blank (AC-023), and rejection when the shelf already holds MAX_BOOKS_PER_SHELF
 * books (AC-024).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us010AddBookIT {

  @Autowired private MockMvc mockMvc;

  private static String signupJson(String email, String password) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  private static String shelfJson(String name) {
    return "{\"name\":\"" + name + "\"}";
  }

  private static String bookJson(String title, String author) {
    return "{\"title\":\"" + title + "\",\"author\":\"" + author + "\"}";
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
  void testTc091AddABookToAShelfWithRoomSucceedsAndDefaultsToUnread() throws Exception {
    String token = signUpAndGetToken("maria@example.com");
    String shelfId = createShelf(token, "Fiction");

    mockMvc
        .perform(
            post("/shelves/" + shelfId + "/books")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("Dune", "Frank Herbert")))
        .andExpect(status().isCreated());

    mockMvc
        .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].title").value("Dune"))
        .andExpect(jsonPath("$[0].author").value("Frank Herbert"))
        .andExpect(jsonPath("$[0].read").value(false));
  }

  @Test
  void testTc093AddingABookWithABlankTitleIsRejected() throws Exception {
    String token = signUpAndGetToken("maria@example.com");
    String shelfId = createShelf(token, "Fiction");

    mockMvc
        .perform(
            post("/shelves/" + shelfId + "/books")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("", "Frank Herbert")))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.message")
                .value(containsStringIgnoringCase("title and author are required")));

    mockMvc
        .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void testTc094AddingABookWithABlankAuthorIsRejected() throws Exception {
    String token = signUpAndGetToken("maria@example.com");
    String shelfId = createShelf(token, "Fiction");

    mockMvc
        .perform(
            post("/shelves/" + shelfId + "/books")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("Dune", "")))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.message")
                .value(containsStringIgnoringCase("title and author are required")));

    mockMvc
        .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void testTc097AddingABookToAFullShelfIsRejected() throws Exception {
    String token = signUpAndGetToken("maria@example.com");
    String shelfId = createShelf(token, "Classics");

    for (int i = 1; i <= 50; i++) {
      mockMvc
          .perform(
              post("/shelves/" + shelfId + "/books")
                  .header("Authorization", "Bearer " + token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(bookJson("Book " + i, "Author " + i)))
          .andExpect(status().isCreated());
    }

    mockMvc
        .perform(
            post("/shelves/" + shelfId + "/books")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("New Book", "New Author")))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value(containsStringIgnoringCase("shelf is full")));

    mockMvc
        .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(50))
        .andExpect(jsonPath("$[?(@.title == 'New Book')]").doesNotExist());
  }
}
