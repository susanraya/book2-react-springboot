package app.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
 * US-015: Access only my own shelves and books. Integration tests calling the shelves and books
 * endpoints as two different signed-in users, covering that another user's shelf is reported as not
 * found when viewed, renamed or deleted (AC-031), that another user's book is reported as not found
 * when toggled or deleted (AC-032), and that listing shelves and a shelf's books returns only the
 * signed-in user's own data (AC-033).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us015OwnershipIT {

  @Autowired private MockMvc mockMvc;

  private static String signupJson(String email, String password) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  private static String signinJson(String email, String password) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  private static String shelfJson(String name) {
    return "{\"name\":\"" + name + "\"}";
  }

  private static String bookJson(String title, String author) {
    return "{\"title\":\"" + title + "\",\"author\":\"" + author + "\"}";
  }

  private String signUp(String email, String pw) throws Exception {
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

  private String signIn(String email, String pw) throws Exception {
    MvcResult signinResult =
        mockMvc
            .perform(
                post("/auth/signin")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(signinJson(email, pw)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sessionToken").isNotEmpty())
            .andReturn();

    return JsonPath.read(signinResult.getResponse().getContentAsString(), "$.sessionToken");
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
  void testTc102ViewingAnotherUsersShelfReturnsNotFound() throws Exception {
    String aliceEmail = "alice.tc102@example.com";
    String alicePw = UUID.randomUUID().toString();
    String aliceToken = signUp(aliceEmail, alicePw);
    aliceToken = signIn(aliceEmail, alicePw);

    String shelfId = createShelf(aliceToken, "Alice's Fiction");

    String bobEmail = "bob.tc102@example.com";
    String bobPw = UUID.randomUUID().toString();
    signUp(bobEmail, bobPw);
    String bobToken = signIn(bobEmail, bobPw);

    mockMvc
        .perform(
            get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + bobToken))
        .andExpect(status().isNotFound());
  }

  @Test
  void testTc103RenamingAnotherUsersShelfReturnsNotFound() throws Exception {
    String aliceEmail = "alice.tc103@example.com";
    String alicePw = UUID.randomUUID().toString();
    String aliceToken = signUp(aliceEmail, alicePw);
    aliceToken = signIn(aliceEmail, alicePw);

    String shelfId = createShelf(aliceToken, "Alice's Fiction");

    String bobEmail = "bob.tc103@example.com";
    String bobPw = UUID.randomUUID().toString();
    signUp(bobEmail, bobPw);
    String bobToken = signIn(bobEmail, bobPw);

    mockMvc
        .perform(
            patch("/shelves/" + shelfId)
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson("Bob's Takeover")))
        .andExpect(status().isNotFound());

    aliceToken = signIn(aliceEmail, alicePw);

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + aliceToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.name == 'Alice\\'s Fiction')]").exists())
        .andExpect(jsonPath("$[?(@.name == 'Bob\\'s Takeover')]").doesNotExist());
  }

  @Test
  void testTc104DeletingAnotherUsersShelfReturnsNotFound() throws Exception {
    String aliceEmail = "alice.tc104@example.com";
    String alicePw = UUID.randomUUID().toString();
    String aliceToken = signUp(aliceEmail, alicePw);
    aliceToken = signIn(aliceEmail, alicePw);

    String shelfId = createShelf(aliceToken, "Alice's Fiction");
    addBook(aliceToken, shelfId, "Pride and Prejudice", "Jane Austen");

    String bobEmail = "bob.tc104@example.com";
    String bobPw = UUID.randomUUID().toString();
    signUp(bobEmail, bobPw);
    String bobToken = signIn(bobEmail, bobPw);

    mockMvc
        .perform(delete("/shelves/" + shelfId).header("Authorization", "Bearer " + bobToken))
        .andExpect(status().isNotFound());

    aliceToken = signIn(aliceEmail, alicePw);

    mockMvc
        .perform(
            get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + aliceToken))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$[?(@.title == 'Pride and Prejudice' && @.author == 'Jane Austen')]")
                .exists());
  }

  @Test
  void testTc106TogglingAnotherUsersBookReturnsNotFound() throws Exception {
    String aliceEmail = "alice.tc106@example.com";
    String alicePw = UUID.randomUUID().toString();
    String aliceToken = signUp(aliceEmail, alicePw);
    aliceToken = signIn(aliceEmail, alicePw);

    String shelfId = createShelf(aliceToken, "Alice's Fiction");
    String bookId = addBook(aliceToken, shelfId, "Pride and Prejudice", "Jane Austen");

    String bobEmail = "bob.tc106@example.com";
    String bobPw = UUID.randomUUID().toString();
    signUp(bobEmail, bobPw);
    String bobToken = signIn(bobEmail, bobPw);

    mockMvc
        .perform(
            patch("/books/" + bookId)
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"read\":true}"))
        .andExpect(status().isNotFound());

    aliceToken = signIn(aliceEmail, alicePw);

    mockMvc
        .perform(
            get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + aliceToken))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath(
                    "$[?(@.title == 'Pride and Prejudice' && @.author == 'Jane Austen'"
                        + " && @.read == false)]")
                .exists());
  }

  @Test
  void testTc107DeletingAnotherUsersBookReturnsNotFound() throws Exception {
    String aliceEmail = "alice.tc107@example.com";
    String alicePw = UUID.randomUUID().toString();
    String aliceToken = signUp(aliceEmail, alicePw);
    aliceToken = signIn(aliceEmail, alicePw);

    String shelfId = createShelf(aliceToken, "Alice's Fiction");
    String bookId = addBook(aliceToken, shelfId, "Pride and Prejudice", "Jane Austen");

    String bobEmail = "bob.tc107@example.com";
    String bobPw = UUID.randomUUID().toString();
    signUp(bobEmail, bobPw);
    String bobToken = signIn(bobEmail, bobPw);

    mockMvc
        .perform(delete("/books/" + bookId).header("Authorization", "Bearer " + bobToken))
        .andExpect(status().isNotFound());

    aliceToken = signIn(aliceEmail, alicePw);

    mockMvc
        .perform(
            get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + aliceToken))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$[?(@.title == 'Pride and Prejudice' && @.author == 'Jane Austen')]")
                .exists());
  }

  @Test
  void testTc109ListingShelvesAndBooksReturnsOnlyTheSignedInUsersOwnData() throws Exception {
    String aliceEmail = "alice.tc109@example.com";
    String alicePw = UUID.randomUUID().toString();
    String aliceToken = signUp(aliceEmail, alicePw);
    aliceToken = signIn(aliceEmail, alicePw);

    String shelfOneId = createShelf(aliceToken, "Alice's Fiction");
    createShelf(aliceToken, "Alice's Nonfiction");
    addBook(aliceToken, shelfOneId, "Pride and Prejudice", "Jane Austen");

    String bobEmail = "bob.tc109@example.com";
    String bobPw = UUID.randomUUID().toString();
    String bobToken = signUp(bobEmail, bobPw);
    bobToken = signIn(bobEmail, bobPw);

    String bobShelfId = createShelf(bobToken, "Bob's Shelf");
    addBook(bobToken, bobShelfId, "Dune", "Frank Herbert");

    aliceToken = signIn(aliceEmail, alicePw);

    MvcResult shelvesResult =
        mockMvc
            .perform(get("/shelves").header("Authorization", "Bearer " + aliceToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andReturn();

    List<String> names =
        JsonPath.read(shelvesResult.getResponse().getContentAsString(), "$[*].name");
    Assertions.assertThat(names).containsExactlyInAnyOrder("Alice's Fiction", "Alice's Nonfiction");
    Assertions.assertThat(names).doesNotContain("Bob's Shelf");

    MvcResult booksResult =
        mockMvc
            .perform(
                get("/shelves/" + shelfOneId + "/books")
                    .header("Authorization", "Bearer " + aliceToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andReturn();

    List<String> titles =
        JsonPath.read(booksResult.getResponse().getContentAsString(), "$[*].title");
    Assertions.assertThat(titles).containsExactly("Pride and Prejudice");
    Assertions.assertThat(titles).doesNotContain("Dune");
  }

  @Test
  void testTc110ListingShelvesExcludesAnotherUsersShelfEvenWithAdjacentIds() throws Exception {
    String bobEmail = "bob.tc110@example.com";
    String bobPw = UUID.randomUUID().toString();
    String bobToken = signUp(bobEmail, bobPw);
    bobToken = signIn(bobEmail, bobPw);

    createShelf(bobToken, "Bob's Shelf");

    String aliceEmail = "alice.tc110@example.com";
    String alicePw = UUID.randomUUID().toString();
    signUp(aliceEmail, alicePw);
    String aliceToken = signIn(aliceEmail, alicePw);

    createShelf(aliceToken, "Alice's Travel");

    bobToken = signIn(bobEmail, bobPw);

    MvcResult shelvesResult =
        mockMvc
            .perform(get("/shelves").header("Authorization", "Bearer " + bobToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andReturn();

    List<String> names =
        JsonPath.read(shelvesResult.getResponse().getContentAsString(), "$[*].name");
    Assertions.assertThat(names).containsExactly("Bob's Shelf");
    Assertions.assertThat(names).doesNotContain("Alice's Travel");
  }
}
