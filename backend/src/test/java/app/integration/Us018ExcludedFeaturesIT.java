package app.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
 * US-018: Free app with excluded features honoured. Integration tests covering signup, shelves and
 * books never asking for payment, billing or subscription details (AC-038), and no email sending,
 * no file or cover-image upload, no password reset and no account deletion being exposed anywhere
 * in the API (AC-039).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us018ExcludedFeaturesIT {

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

  @Test
  void testTc032CoreFlowSucceedsUsingOnlyEmailPasswordShelfNameAndBookFields() throws Exception {
    String email = "bob.test18@example.com";
    String pw = UUID.randomUUID().toString();

    MvcResult signupResult =
        mockMvc
            .perform(
                post("/auth/signup")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(signupJson(email, pw)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.sessionToken").isNotEmpty())
            .andExpect(jsonPath("$.payment").doesNotExist())
            .andExpect(jsonPath("$.billing").doesNotExist())
            .andExpect(jsonPath("$.subscription").doesNotExist())
            .andReturn();

    String token = JsonPath.read(signupResult.getResponse().getContentAsString(), "$.sessionToken");

    MvcResult shelfResult =
        mockMvc
            .perform(
                post("/shelves")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(shelfJson("Travel")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.payment").doesNotExist())
            .andExpect(jsonPath("$.billing").doesNotExist())
            .andReturn();

    String shelfId = JsonPath.read(shelfResult.getResponse().getContentAsString(), "$.id");

    mockMvc
        .perform(
            post("/shelves/" + shelfId + "/books")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("Atlas", "Nat Geo")))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.title").value("Atlas"))
        .andExpect(jsonPath("$.author").value("Nat Geo"))
        .andExpect(jsonPath("$.payment").doesNotExist())
        .andExpect(jsonPath("$.billing").doesNotExist());
  }

  @Test
  void testTc033ExtraBillingFieldSentAtSignupIsNotRequiredOrStored() throws Exception {
    String email = "carol.test18@example.com";
    String pw = UUID.randomUUID().toString();
    String signupWithBilling =
        "{\"email\":\""
            + email
            + "\",\"password\":\""
            + pw
            + "\",\"billingAddress\":\"123 Main St\"}";

    MvcResult signupResult =
        mockMvc
            .perform(
                post("/auth/signup")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(signupWithBilling))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.sessionToken").isNotEmpty())
            .andReturn();

    String token = JsonPath.read(signupResult.getResponse().getContentAsString(), "$.sessionToken");

    mockMvc
        .perform(get("/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value(email))
        .andExpect(jsonPath("$.billingAddress").doesNotExist())
        .andExpect(jsonPath("$.billing").doesNotExist())
        .andExpect(jsonPath("$.payment").doesNotExist())
        .andExpect(jsonPath("$.subscription").doesNotExist());
  }

  @Test
  void testTc035BookUpdateEndpointAcceptsNoCoverImageAndKeepsTitleAndAuthorImmutable()
      throws Exception {
    String email = "erin.test18@example.com";
    String pw = UUID.randomUUID().toString();

    MvcResult signupResult =
        mockMvc
            .perform(
                post("/auth/signup")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(signupJson(email, pw)))
            .andExpect(status().isCreated())
            .andReturn();

    String token = JsonPath.read(signupResult.getResponse().getContentAsString(), "$.sessionToken");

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

    MvcResult bookResult =
        mockMvc
            .perform(
                post("/shelves/" + shelfId + "/books")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(bookJson("Moby Dick", "Herman Melville")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("Moby Dick"))
            .andExpect(jsonPath("$.author").value("Herman Melville"))
            .andExpect(jsonPath("$.read").value(false))
            .andExpect(jsonPath("$.coverImage").doesNotExist())
            .andReturn();

    String bookId = JsonPath.read(bookResult.getResponse().getContentAsString(), "$.id");

    mockMvc
        .perform(
            patch("/books/" + bookId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"read\":true,\"coverImage\":\"http://example.com/cover.jpg\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.read").value(true))
        .andExpect(jsonPath("$.title").value("Moby Dick"))
        .andExpect(jsonPath("$.author").value("Herman Melville"))
        .andExpect(jsonPath("$.coverImage").doesNotExist());
  }

  @Test
  void testTc036PasswordResetAndAccountDeletionAreNotExposedByTheApi() throws Exception {
    String email = "frank.test18@example.com";
    String pw = UUID.randomUUID().toString();

    MvcResult signupResult =
        mockMvc
            .perform(
                post("/auth/signup")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(signupJson(email, pw)))
            .andExpect(status().isCreated())
            .andReturn();

    String token = JsonPath.read(signupResult.getResponse().getContentAsString(), "$.sessionToken");

    mockMvc
        .perform(
            post("/auth/password-reset")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\"}"))
        .andExpect(result -> {
          int statusCode = result.getResponse().getStatus();
          if (statusCode != 404 && statusCode != 405) {
            throw new AssertionError(
                "Expected 404 or 405 for POST /auth/password-reset but got " + statusCode);
          }
        });

    mockMvc
        .perform(delete("/me").header("Authorization", "Bearer " + token))
        .andExpect(result -> {
          int statusCode = result.getResponse().getStatus();
          if (statusCode != 404 && statusCode != 405) {
            throw new AssertionError("Expected 404 or 405 for DELETE /me but got " + statusCode);
          }
        });

    mockMvc
        .perform(get("/me").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value(email));
  }
}
