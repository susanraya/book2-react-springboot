package app.integration;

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
 * US-014: Book title and author are fixed after adding. Integration tests for PATCH
 * /books/{bookId}, covering that toggling a book's read status leaves its title and author
 * unchanged (AC-030), and that sending title or author fields in the request has no effect on the
 * stored values.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us014BookImmutableFieldsIT {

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

  private String addBook(String token, String shelfId, String title, String author)
      throws Exception {
    MvcResult bookResult =
        mockMvc
            .perform(
                post("/shelves/" + shelfId + "/books")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(bookJson(title, author)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andReturn();

    return JsonPath.read(bookResult.getResponse().getContentAsString(), "$.id");
  }

  @Test
  void testTc099TogglingReadStatusDoesNotChangeTitleOrAuthor() throws Exception {
    String token = signUpAndGetToken("carla.tc099@example.com");
    String shelfId = createShelf(token, "Fiction");
    String bookId = addBook(token, shelfId, "Dune", "Frank Herbert");

    mockMvc
        .perform(
            patch("/books/" + bookId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"read\":true}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.read").value(true));

    mockMvc
        .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.title == 'Dune')]").exists())
        .andExpect(
            jsonPath("$[?(@.title == 'Dune' && @.author == 'Frank Herbert' && @.read == true)]")
                .exists());
  }

  @Test
  void testTc100AttemptingToChangeTitleOrAuthorViaTheApiHasNoEffect() throws Exception {
    String token = signUpAndGetToken("carla.tc100@example.com");
    String shelfId = createShelf(token, "Fiction");
    String bookId = addBook(token, shelfId, "Dune", "Frank Herbert");

    mockMvc
        .perform(
            patch("/books/" + bookId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Dune Messiah\",\"author\":\"Someone Else\",\"read\":true}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.read").value(true))
        .andExpect(jsonPath("$.title").value("Dune"))
        .andExpect(jsonPath("$.author").value("Frank Herbert"));

    mockMvc
        .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.title == 'Dune' && @.author == 'Frank Herbert')]").exists())
        .andExpect(jsonPath("$[?(@.title == 'Dune Messiah')]").doesNotExist())
        .andExpect(jsonPath("$[?(@.author == 'Someone Else')]").doesNotExist());
  }
}
