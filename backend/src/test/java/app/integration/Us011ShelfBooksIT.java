package app.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
 * US-011: View a shelf's books newest-first. Integration tests for GET /shelves/{shelfId}/books,
 * covering that books are listed newest-first with title, author and read status (AC-025), and that
 * a shelf with no books returns an empty list (AC-026). Also covers that a shelf owned by another
 * user cannot be viewed.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us011ShelfBooksIT {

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

  private void markBookRead(String token, String bookId) throws Exception {
    mockMvc
        .perform(
            patch("/books/" + bookId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"read\":true}"))
        .andExpect(status().isOk());
  }

  @Test
  void testTc081ListBooksOnAShelfNewestFirstWithFullDetails() throws Exception {
    String token = signUpAndGetToken("maria.tc081@example.com");
    String shelfId = createShelf(token, "Fiction");

    addBook(token, shelfId, "Book A", "Author A");
    addBook(token, shelfId, "Book B", "Author B");
    String bookCId = addBook(token, shelfId, "Book C", "Author C");
    markBookRead(token, bookCId);

    MvcResult result =
        mockMvc
            .perform(
                get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3))
            .andReturn();

    String body = result.getResponse().getContentAsString();
    List<String> titles = JsonPath.read(body, "$[*].title");
    Assertions.assertThat(titles).containsExactly("Book C", "Book B", "Book A");

    List<String> authors = JsonPath.read(body, "$[*].author");
    Assertions.assertThat(authors).containsExactly("Author C", "Author B", "Author A");

    List<Boolean> readFlags = JsonPath.read(body, "$[*].read");
    Assertions.assertThat(readFlags).containsExactly(true, false, false);
  }

  @Test
  void testTc082CannotListBooksOfAShelfOwnedByAnotherUser() throws Exception {
    String mariaToken = signUpAndGetToken("maria.tc082@example.com");
    String tomToken = signUpAndGetToken("tom.tc082@example.com");

    String shelfId = createShelf(tomToken, "Nonfiction");
    addBook(tomToken, shelfId, "Sapiens", "Yuval Noah Harari");
    addBook(tomToken, shelfId, "Educated", "Tara Westover");

    mockMvc
        .perform(
            get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + mariaToken))
        .andExpect(status().isNotFound());

    mockMvc
        .perform(
            get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + tomToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2));
  }

  @Test
  void testTc084ListBooksOnAnEmptyShelf() throws Exception {
    String token = signUpAndGetToken("maria.tc084@example.com");
    String shelfId = createShelf(token, "Wishlist");

    mockMvc
        .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));
  }
}
