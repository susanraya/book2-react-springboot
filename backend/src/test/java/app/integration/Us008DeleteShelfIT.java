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
 * US-008: Delete a shelf and its books. Integration tests for DELETE /shelves/{shelfId}, covering
 * the permanent removal of a shelf and all of its books (AC-018), and the deleted shelf no longer
 * appearing in the shelf list (AC-019).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us008DeleteShelfIT {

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

  private void addBook(String token, String shelfId, String title, String author) throws Exception {
    mockMvc
        .perform(
            post("/shelves/" + shelfId + "/books")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson(title, author)))
        .andExpect(status().isCreated());
  }

  @Test
  void testTc059DeleteAShelfWithBooksPermanentlyRemovesShelfAndBooks() throws Exception {
    String email = "alice.tc059@example.com";
    String pw = UUID.randomUUID().toString();
    String token = signUp(email, pw);
    token = signIn(email, pw);

    String shelfId = createShelf(token, "Mystery Picks");
    addBook(token, shelfId, "The Silent Patient", "Alex Michaelides");
    addBook(token, shelfId, "Gone Girl", "Gillian Flynn");

    mockMvc
        .perform(delete("/shelves/" + shelfId).header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/shelves/" + shelfId + "/books").header("Authorization", "Bearer " + token))
        .andExpect(status().isNotFound());

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.name == 'Mystery Picks')]").doesNotExist());
  }

  @Test
  void testTc060CannotDeleteAShelfOwnedByAnotherUser() throws Exception {
    String aliceEmail = "alice.tc060@example.com";
    String alicePw = UUID.randomUUID().toString();
    String aliceToken = signUp(aliceEmail, alicePw);
    aliceToken = signIn(aliceEmail, alicePw);

    String bobEmail = "bob.tc060@example.com";
    String bobPw = UUID.randomUUID().toString();
    String bobToken = signUp(bobEmail, bobPw);

    String classicsShelfId = createShelf(bobToken, "Classics");
    addBook(bobToken, classicsShelfId, "Pride and Prejudice", "Jane Austen");

    mockMvc
        .perform(
            delete("/shelves/" + classicsShelfId).header("Authorization", "Bearer " + aliceToken))
        .andExpect(status().isNotFound());

    bobToken = signIn(bobEmail, bobPw);

    mockMvc
        .perform(
            get("/shelves/" + classicsShelfId + "/books")
                .header("Authorization", "Bearer " + bobToken))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$[?(@.title == 'Pride and Prejudice' && @.author == 'Jane Austen')]")
                .exists());
  }

  @Test
  void testTc062DeletingAnAlreadyDeletedShelfFailsGracefully() throws Exception {
    String email = "alice.tc062@example.com";
    String pw = UUID.randomUUID().toString();
    String token = signUp(email, pw);
    token = signIn(email, pw);

    String shelfId = createShelf(token, "Puzzle Books");
    addBook(token, shelfId, "Sudoku Masters", "Wayne Gould");

    mockMvc
        .perform(delete("/shelves/" + shelfId).header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());

    mockMvc
        .perform(delete("/shelves/" + shelfId).header("Authorization", "Bearer " + token))
        .andExpect(status().isNotFound());
  }

  @Test
  void testTc063DeletedShelfNoLongerAppearsInShelfListWhileOthersRemain() throws Exception {
    String email = "alice.tc063@example.com";
    String pw = UUID.randomUUID().toString();
    String token = signUp(email, pw);
    token = signIn(email, pw);

    createShelf(token, "Biographies");
    String cookingShelfId = createShelf(token, "Cooking");
    createShelf(token, "Poetry");

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.name == 'Biographies')]").exists())
        .andExpect(jsonPath("$[?(@.name == 'Cooking')]").exists())
        .andExpect(jsonPath("$[?(@.name == 'Poetry')]").exists());

    mockMvc
        .perform(delete("/shelves/" + cookingShelfId).header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/shelves").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.name == 'Biographies')]").exists())
        .andExpect(jsonPath("$[?(@.name == 'Poetry')]").exists())
        .andExpect(jsonPath("$[?(@.name == 'Cooking')]").doesNotExist());
  }
}
