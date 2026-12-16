package app.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
 * US-013: Delete a book. Integration tests for DELETE /books/{bookId}, covering the permanent
 * removal of an owned book from its shelf (AC-029), that a non-owner cannot delete another user's
 * book, and that deleting an already-deleted book reports it as not found.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us013DeleteBookIT {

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
  void testTc086DeleteAnOwnedBookRemovesItFromTheShelf() throws Exception {
    String token = signUpAndGetToken("dana@example.com");
    String shelfId = createShelf(token, "To Read");
    String bookId = addBook(token, shelfId, "Dune", "Frank Herbert");

    mockMvc
        .perform(delete("/books/" + bookId).header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0))
        .andExpect(jsonPath("$[?(@.title == 'Dune')]").doesNotExist());
  }

  @Test
  void testTc087CannotDeleteABookOwnedByAnotherUser() throws Exception {
    String erinToken = signUpAndGetToken("erin@example.com");
    String shelfId = createShelf(erinToken, "Classics");
    String bookId = addBook(erinToken, shelfId, "1984", "George Orwell");

    String frankToken = signUpAndGetToken("frank@example.com");

    mockMvc
        .perform(delete("/books/" + bookId).header("Authorization", "Bearer " + frankToken))
        .andExpect(status().isNotFound());

    mockMvc
        .perform(
            get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + erinToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.title == '1984' && @.author == 'George Orwell')]").exists());
  }

  @Test
  void testTc088DeletingAnAlreadyDeletedBookFails() throws Exception {
    String token = signUpAndGetToken("gina@example.com");
    String shelfId = createShelf(token, "Favourites");
    String bookId = addBook(token, shelfId, "The Hobbit", "J.R.R. Tolkien");

    mockMvc
        .perform(delete("/books/" + bookId).header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());

    mockMvc
        .perform(delete("/books/" + bookId).header("Authorization", "Bearer " + token))
        .andExpect(status().isNotFound());
  }
}
