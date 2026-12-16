package app.api;

import app.auth.AuthService;
import app.auth.dto.SignInRequest;
import app.auth.dto.SignInResponse;
import app.model.Session;
import app.model.User;
import app.security.SessionAuthenticationFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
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
  private final ShelfService shelfService;

  public ApiController(AuthService authService, ShelfService shelfService) {
    this.authService = authService;
    this.shelfService = shelfService;
  }

  private User currentUser(HttpServletRequest request) {
    Session session =
        (Session) request.getAttribute(SessionAuthenticationFilter.CURRENT_SESSION_ATTRIBUTE);
    // The session's user is a lazy proxy resolved outside any open Hibernate session
    // (spring.jpa.open-in-view=false); navigating it here (e.g. for its email) would throw
    // LazyInitializationException. Loading it fresh by id - which a Hibernate proxy always
    // knows without hitting the database - returns a fully initialized entity instead.
    return authService.requireUserById(session.getUser().getId());
  }

  private Long parseShelfId(String shelfId) {
    try {
      return Long.valueOf(shelfId);
    } catch (NumberFormatException e) {
      throw new ApiException(ErrorCode.NOT_FOUND);
    }
  }

  private Long parseBookId(String bookId) {
    try {
      return Long.valueOf(bookId);
    } catch (NumberFormatException e) {
      throw new ApiException(ErrorCode.NOT_FOUND);
    }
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
  @ApiResponse(
      responseCode = "401",
      description = "You must be signed in.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @GetMapping("/me")
  public MeResponse getMe(HttpServletRequest request) {
    User user = currentUser(request);
    return new MeResponse(String.valueOf(user.getId()), user.getEmail());
  }

  /** List the signed-in user's own shelves. */
  @Operation(operationId = "get_shelves", summary = "List the signed-in user's own shelves.")
  @GetMapping("/shelves")
  public List<ShelfResponse> getShelves(HttpServletRequest request) {
    return shelfService.listShelves(currentUser(request));
  }

  /** Create a shelf (name required, max 100 chars, unique per user). */
  @Operation(
      operationId = "post_shelves",
      summary = "Create a shelf (name required, max 100 chars, unique per user).")
  @ApiResponse(
      responseCode = "400",
      description = "Name is required or too long.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "409",
      description = "A shelf with this name already exists for the signed-in user.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PostMapping("/shelves")
  @ResponseStatus(HttpStatus.CREATED)
  public ShelfResponse postShelves(
      HttpServletRequest request, @Valid @RequestBody ShelfRequest body) {
    return shelfService.createShelf(currentUser(request), body);
  }

  /** Rename an owned shelf under the same rules as creation. */
  @Operation(
      operationId = "patch_shelves_by_shelfid",
      summary = "Rename an owned shelf under the same rules as creation.")
  @ApiResponse(
      responseCode = "400",
      description = "Name is required or too long.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "404",
      description = "The shelf does not exist or is not owned by the signed-in user.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "409",
      description = "Another of the signed-in user's shelves already uses this name.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PatchMapping("/shelves/{shelfId}")
  public ShelfResponse patchShelvesByShelfid(
      HttpServletRequest request,
      @PathVariable("shelfId") String shelfId,
      @Valid @RequestBody ShelfRequest body) {
    return shelfService.renameShelf(currentUser(request), parseShelfId(shelfId), body);
  }

  /** Delete an owned shelf and all its books. */
  @Operation(
      operationId = "delete_shelves_by_shelfid",
      summary = "Delete an owned shelf and all its books.")
  @ApiResponse(
      responseCode = "404",
      description = "The shelf does not exist or is not owned by the signed-in user.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @DeleteMapping("/shelves/{shelfId}")
  public Map<String, String> deleteShelvesByShelfid(
      HttpServletRequest request, @PathVariable("shelfId") String shelfId) {
    shelfService.deleteShelf(currentUser(request), parseShelfId(shelfId));
    return Map.of("status", "deleted");
  }

  /** List books on an owned shelf newest-first with title, author, read status. */
  @Operation(
      operationId = "get_shelves_by_shelfid_books",
      summary = "List books on an owned shelf newest-first with title, author, read status.")
  @ApiResponse(
      responseCode = "404",
      description = "The shelf does not exist or is not owned by the signed-in user.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @GetMapping("/shelves/{shelfId}/books")
  public List<BookResponse> getShelvesByShelfidBooks(
      HttpServletRequest request, @PathVariable("shelfId") String shelfId) {
    return shelfService.listBooks(currentUser(request), parseShelfId(shelfId));
  }

  /** Add a book (title and author required) to an owned shelf; blocked when full. */
  @Operation(
      operationId = "post_shelves_by_shelfid_books",
      summary = "Add a book (title and author required) to an owned shelf; blocked when full.")
  @ApiResponse(
      responseCode = "400",
      description = "Title and author are both required.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "404",
      description = "The shelf does not exist or is not owned by the signed-in user.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "409",
      description = "The shelf already holds the configured maximum number of books.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PostMapping("/shelves/{shelfId}/books")
  @ResponseStatus(HttpStatus.CREATED)
  public BookResponse postShelvesByShelfidBooks(
      HttpServletRequest request,
      @PathVariable("shelfId") String shelfId,
      @Valid @RequestBody BookRequest body) {
    return shelfService.addBook(currentUser(request), parseShelfId(shelfId), body);
  }

  /** Toggle an owned book's read status (title and author are immutable). */
  @Operation(
      operationId = "patch_books_by_bookid",
      summary = "Toggle an owned book's read status (title and author are immutable).")
  @ApiResponse(
      responseCode = "404",
      description = "The book does not exist or is not owned by the signed-in user.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PatchMapping("/books/{bookId}")
  public BookResponse patchBooksByBookid(
      HttpServletRequest request,
      @PathVariable("bookId") String bookId,
      @Valid @RequestBody BookUpdateRequest body) {
    return shelfService.updateBookReadStatus(currentUser(request), parseBookId(bookId), body);
  }

  /** Delete an owned book. */
  @Operation(operationId = "delete_books_by_bookid", summary = "Delete an owned book.")
  @ApiResponse(
      responseCode = "404",
      description = "The book does not exist or is not owned by the signed-in user.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @DeleteMapping("/books/{bookId}")
  public Map<String, String> deleteBooksByBookid(
      HttpServletRequest request, @PathVariable("bookId") String bookId) {
    shelfService.deleteBook(currentUser(request), parseBookId(bookId));
    return Map.of("status", "deleted");
  }
}
