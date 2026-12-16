package app.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * US-004: Signed-out visitors see only the sign-in page. Integration tests proving that every shelf
 * or book endpoint refuses a request made with no session (AC-008), and that GET /me, the endpoint
 * the SPA uses to gate private views, confirms there is no signed-in user when no session exists
 * (AC-009).
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us004SignedOutAccessIT {

  @Autowired private MockMvc mockMvc;

  private static final String SHELF_ID = "shelf-123";
  private static final String BOOK_ID = "book-456";

  private static String shelfJson(String name) {
    return "{\"name\":\"" + name + "\"}";
  }

  private static String bookJson(String title, String author) {
    return "{\"title\":\"" + title + "\",\"author\":\"" + author + "\"}";
  }

  @Test
  void testTc065AllPrivateEndpointsRejectRequestsWithNoSession() throws Exception {
    mockMvc.perform(get("/shelves")).andExpect(status().isUnauthorized());

    mockMvc
        .perform(
            post("/shelves").contentType(MediaType.APPLICATION_JSON).content(shelfJson("My Shelf")))
        .andExpect(status().isUnauthorized());

    mockMvc.perform(get("/shelves/" + SHELF_ID + "/books")).andExpect(status().isUnauthorized());

    mockMvc
        .perform(
            post("/shelves/" + SHELF_ID + "/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("Dune", "Frank Herbert")))
        .andExpect(status().isUnauthorized());

    mockMvc
        .perform(
            patch("/shelves/" + SHELF_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(shelfJson("Renamed Shelf")))
        .andExpect(status().isUnauthorized());

    mockMvc.perform(delete("/shelves/" + SHELF_ID)).andExpect(status().isUnauthorized());

    mockMvc
        .perform(
            patch("/books/" + BOOK_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"read\":true}"))
        .andExpect(status().isUnauthorized());

    mockMvc.perform(delete("/books/" + BOOK_ID)).andExpect(status().isUnauthorized());
  }

  @Test
  void testTc068RootLevelIdentityCheckFailsWithNoSession() throws Exception {
    mockMvc.perform(get("/me")).andExpect(status().isUnauthorized());
  }
}
