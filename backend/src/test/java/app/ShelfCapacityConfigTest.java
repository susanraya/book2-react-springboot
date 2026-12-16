package app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import app.api.ApiException;
import app.api.BookRequest;
import app.api.BookResponse;
import app.api.ErrorCode;
import app.api.ShelfService;
import app.model.Book;
import app.model.BookRepository;
import app.model.Shelve;
import app.model.ShelveRepository;
import app.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * US-017: Shelf capacity set by server configuration. Unit tests for the per-shelf book limit
 * (NFR-007), covering both the entity's own capacity check (Shelve) and its enforcement by
 * ShelfService when a book is added.
 */
@ExtendWith(MockitoExtension.class)
class ShelfCapacityConfigTest {

  private static final int DEFAULT_MAX_BOOKS_PER_SHELF = 50;

  @Mock private ShelveRepository shelveRepository;
  @Mock private BookRepository bookRepository;

  private User owner;
  private Shelve shelf;

  @BeforeEach
  void setUp() {
    owner = new User();
    owner.setId(1L);
    shelf = new Shelve();
    shelf.setId(10L);
    shelf.setUser(owner);
    shelf.setName("To Read");
  }

  @Test
  void testAc036DefaultsToFiftyBooksPerShelf() {
    assertThat(shelf.canAcceptAnotherBook(49, DEFAULT_MAX_BOOKS_PER_SHELF)).isTrue();
    assertThat(shelf.canAcceptAnotherBook(50, DEFAULT_MAX_BOOKS_PER_SHELF)).isFalse();
  }

  @Test
  void testAc036AllowsTheFiftiethBookAtTheDefaultLimit() {
    ShelfService shelfService =
        new ShelfService(shelveRepository, bookRepository, DEFAULT_MAX_BOOKS_PER_SHELF);
    when(shelveRepository.findByIdAndUser(10L, owner)).thenReturn(java.util.Optional.of(shelf));
    when(bookRepository.countByShelf(shelf)).thenReturn(49L);
    when(bookRepository.save(any(Book.class)))
        .thenAnswer(invocation -> {
          Book book = invocation.getArgument(0);
          book.setId(99L);
          return book;
        });

    BookResponse response =
        shelfService.addBook(owner, 10L, new BookRequest("Book 50", "Author 50"));

    assertThat(response.title()).isEqualTo("Book 50");
  }

  @Test
  void testAc036RejectsThe51stBookAtTheDefaultLimit() {
    ShelfService shelfService =
        new ShelfService(shelveRepository, bookRepository, DEFAULT_MAX_BOOKS_PER_SHELF);
    when(shelveRepository.findByIdAndUser(10L, owner)).thenReturn(java.util.Optional.of(shelf));
    when(bookRepository.countByShelf(shelf)).thenReturn(50L);

    assertThatThrownBy(
            () -> shelfService.addBook(owner, 10L, new BookRequest("Book 51", "Author 51")))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.SHELF_FULL);
  }

  @Test
  void testAc037EnforcesAConfiguredLimitInsteadOfTheDefault() {
    ShelfService shelfService = new ShelfService(shelveRepository, bookRepository, 3);
    when(shelveRepository.findByIdAndUser(10L, owner)).thenReturn(java.util.Optional.of(shelf));
    when(bookRepository.countByShelf(shelf)).thenReturn(2L).thenReturn(3L);
    when(bookRepository.save(any(Book.class)))
        .thenAnswer(invocation -> {
          Book book = invocation.getArgument(0);
          book.setId(100L);
          return book;
        });

    BookResponse thirdBook =
        shelfService.addBook(owner, 10L, new BookRequest("Book C", "Author C"));
    assertThat(thirdBook.title()).isEqualTo("Book C");

    assertThatThrownBy(
            () -> shelfService.addBook(owner, 10L, new BookRequest("Book D", "Author D")))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.SHELF_FULL);
  }
}
