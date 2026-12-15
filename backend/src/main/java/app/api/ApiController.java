package app.api;

import app.Stubs;
import app.auth.AuthService;
import app.auth.dto.SignInRequest;
import app.auth.dto.SignInResponse;
import app.model.Session;
import app.security.SessionAuthenticationFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Handlers for API.
 *
 * <p>Endpoints the approved API spec declares without naming a component that owns them.
 *
 * <p>Every handler is a stub returning a placeholder. The shape comes from the approved API spec;
 * the behaviour does not exist yet.
 */
@RestController
public class ApiController {

  private final AuthService authService;

  public ApiController(AuthService authService) {
    this.authService = authService;
  }

  /** Verify credentials and start a server-side session; generic message on mismatch. */
  @Operation(
      operationId = "post_auth_signin",
      summary = "Verify credentials and start a server-side session; generic message on mismatch.")
  @ApiResponse(
      responseCode = "400",
      description = "Email and password are both required.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "401",
      description = "The email and password do not match a registered account.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PostMapping("/auth/signin")
  public SignInResponse postAuthSignin(@Valid @RequestBody SignInRequest body) {
    return authService.signIn(body);
  }

  /** Revoke the current session token on the server. */
  @Operation(
      operationId = "post_auth_signout",
      summary = "Revoke the current session token on the server.")
  @ApiResponse(
      responseCode = "401",
      description = "You must be signed in.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PostMapping("/auth/signout")
  public SignOutResponse postAuthSignout(HttpServletRequest request) {
    Session session =
        (Session) request.getAttribute(SessionAuthenticationFilter.CURRENT_SESSION_ATTRIBUTE);
    return authService.signOut(session);
  }

  /** Return the current signed-in user; used by the SPA to gate private views. */
  @Operation(
      operationId = "get_me",
      summary = "Return the current signed-in user; used by the SPA to gate private views.")
  @GetMapping("/me")
  public Map<String, String> getMe() {
    return Stubs.notImplemented("GET /me");
  }

  /** List the signed-in user's own shelves. */
  @Operation(operationId = "get_shelves", summary = "List the signed-in user's own shelves.")
  @GetMapping("/shelves")
  public Map<String, String> getShelves() {
    return Stubs.notImplemented("GET /shelves");
  }

  /** Create a shelf (name required, max 100 chars, unique per user). */
  @Operation(
      operationId = "post_shelves",
      summary = "Create a shelf (name required, max 100 chars, unique per user).")
  @PostMapping("/shelves")
  public Map<String, String> postShelves() {
    return Stubs.notImplemented("POST /shelves");
  }

  /** Rename an owned shelf under the same rules as creation. */
  @Operation(
      operationId = "patch_shelves_by_shelfid",
      summary = "Rename an owned shelf under the same rules as creation.")
  @PatchMapping("/shelves/{shelfId}")
  public Map<String, String> patchShelvesByShelfid(@PathVariable("shelfId") String shelfId) {
    return Stubs.notImplemented("PATCH /shelves/{shelfId}");
  }

  /** Delete an owned shelf and all its books. */
  @Operation(
      operationId = "delete_shelves_by_shelfid",
      summary = "Delete an owned shelf and all its books.")
  @DeleteMapping("/shelves/{shelfId}")
  public Map<String, String> deleteShelvesByShelfid(@PathVariable("shelfId") String shelfId) {
    return Stubs.notImplemented("DELETE /shelves/{shelfId}");
  }

  /** List books on an owned shelf newest-first with title, author, read status. */
  @Operation(
      operationId = "get_shelves_by_shelfid_books",
      summary = "List books on an owned shelf newest-first with title, author, read status.")
  @GetMapping("/shelves/{shelfId}/books")
  public Map<String, String> getShelvesByShelfidBooks(@PathVariable("shelfId") String shelfId) {
    return Stubs.notImplemented("GET /shelves/{shelfId}/books");
  }

  /** Add a book (title and author required) to an owned shelf; blocked when full. */
  @Operation(
      operationId = "post_shelves_by_shelfid_books",
      summary = "Add a book (title and author required) to an owned shelf; blocked when full.")
  @PostMapping("/shelves/{shelfId}/books")
  public Map<String, String> postShelvesByShelfidBooks(@PathVariable("shelfId") String shelfId) {
    return Stubs.notImplemented("POST /shelves/{shelfId}/books");
  }

  /** Toggle an owned book's read status (title and author are immutable). */
  @Operation(
      operationId = "patch_books_by_bookid",
      summary = "Toggle an owned book's read status (title and author are immutable).")
  @PatchMapping("/books/{bookId}")
  public Map<String, String> patchBooksByBookid(@PathVariable("bookId") String bookId) {
    return Stubs.notImplemented("PATCH /books/{bookId}");
  }

  /** Delete an owned book. */
  @Operation(operationId = "delete_books_by_bookid", summary = "Delete an owned book.")
  @DeleteMapping("/books/{bookId}")
  public Map<String, String> deleteBooksByBookid(@PathVariable("bookId") String bookId) {
    return Stubs.notImplemented("DELETE /books/{bookId}");
  }
}
