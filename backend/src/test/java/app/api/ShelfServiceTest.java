package app.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import app.model.Book;
import app.model.BookRepository;
import app.model.Shelve;
import app.model.ShelveRepository;
import app.model.User;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ShelfServiceTest {

  @Mock private ShelveRepository shelveRepository;
  @Mock private BookRepository bookRepository;

  private ShelfService shelfService;
  private User owner;

  @BeforeEach
  void setUp() {
    shelfService = new ShelfService(shelveRepository, bookRepository, 50);
    owner = new User();
    owner.setId(1L);
    owner.setEmail("alice@example.com");
  }

  @Test
  void testAc011CreatesAShelfUnderTheOwnersAccount() {
    when(shelveRepository.existsByUserAndName(owner, "To Read")).thenReturn(false);
    when(shelveRepository.save(any(Shelve.class)))
        .thenAnswer(invocation -> {
          Shelve saved = invocation.getArgument(0);
          saved.setId(10L);
          return saved;
        });

    ShelfResponse response = shelfService.createShelf(owner, new ShelfRequest("To Read"));

    assertThat(response.id()).isEqualTo("10");
    assertThat(response.name()).isEqualTo("To Read");
    verify(shelveRepository).save(any(Shelve.class));
  }

  @Test
  void testAc012RejectsATakenShelfName() {
    when(shelveRepository.existsByUserAndName(owner, "To Read")).thenReturn(true);

    assertThatThrownBy(() -> shelfService.createShelf(owner, new ShelfRequest("To Read")))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.SHELF_NAME_TAKEN);

    verify(shelveRepository, never()).save(any(Shelve.class));
  }

  @Test
  void testAc015RenamesAShelfToAnUnusedName() {
    Shelve shelf = new Shelve();
    shelf.setId(100L);
    shelf.setUser(owner);
    shelf.setName("Fiction");
    when(shelveRepository.findByIdAndUser(100L, owner)).thenReturn(java.util.Optional.of(shelf));
    when(shelveRepository.existsByUserAndName(owner, "Science Fiction")).thenReturn(false);
    when(shelveRepository.save(any(Shelve.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    ShelfResponse response =
        shelfService.renameShelf(owner, 100L, new ShelfRequest("Science Fiction"));

    assertThat(response.name()).isEqualTo("Science Fiction");
    verify(shelveRepository).save(shelf);
  }

  @Test
  void testAc016RejectsRenamingToATakenName() {
    Shelve shelf = new Shelve();
    shelf.setId(101L);
    shelf.setUser(owner);
    shelf.setName("Mystery");
    when(shelveRepository.findByIdAndUser(101L, owner)).thenReturn(java.util.Optional.of(shelf));
    when(shelveRepository.existsByUserAndName(owner, "Fiction")).thenReturn(true);

    assertThatThrownBy(() -> shelfService.renameShelf(owner, 101L, new ShelfRequest("Fiction")))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.SHELF_NAME_TAKEN);

    assertThat(shelf.getName()).isEqualTo("Mystery");
    verify(shelveRepository, never()).save(any(Shelve.class));
  }

  @Test
  void testAc015AllowsRenamingAShelfToItsOwnCurrentName() {
    Shelve shelf = new Shelve();
    shelf.setId(100L);
    shelf.setUser(owner);
    shelf.setName("Fiction");
    when(shelveRepository.findByIdAndUser(100L, owner)).thenReturn(java.util.Optional.of(shelf));
    when(shelveRepository.save(any(Shelve.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    ShelfResponse response = shelfService.renameShelf(owner, 100L, new ShelfRequest("Fiction"));

    assertThat(response.name()).isEqualTo("Fiction");
    verify(shelveRepository, never()).existsByUserAndName(any(), any());
  }

  @Test
  void testAc015RejectsRenamingAShelfNotOwnedByTheCaller() {
    when(shelveRepository.findByIdAndUser(999L, owner)).thenReturn(java.util.Optional.empty());

    assertThatThrownBy(() -> shelfService.renameShelf(owner, 999L, new ShelfRequest("Anything")))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.NOT_FOUND);
  }

  @Test
  void testAc011AllowsTheSameNameForDifferentUsers() {
    when(shelveRepository.existsByUserAndName(eq(owner), eq("To Read"))).thenReturn(false);
    when(shelveRepository.save(any(Shelve.class)))
        .thenAnswer(invocation -> {
          Shelve saved = invocation.getArgument(0);
          saved.setId(11L);
          return saved;
        });

    ShelfResponse response = shelfService.createShelf(owner, new ShelfRequest("To Read"));

    assertThat(response.name()).isEqualTo("To Read");
  }

  @Test
  void testAc018DeletesAnOwnedShelfAndItsBooks() {
    Shelve shelf = new Shelve();
    shelf.setId(200L);
    shelf.setUser(owner);
    shelf.setName("Mystery Picks");
    when(shelveRepository.findByIdAndUser(200L, owner)).thenReturn(java.util.Optional.of(shelf));

    shelfService.deleteShelf(owner, 200L);

    verify(bookRepository).deleteByShelf(shelf);
    verify(shelveRepository).delete(shelf);
  }

  @Test
  void testAc018RejectsDeletingAShelfNotOwnedByTheCaller() {
    when(shelveRepository.findByIdAndUser(999L, owner)).thenReturn(java.util.Optional.empty());

    assertThatThrownBy(() -> shelfService.deleteShelf(owner, 999L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.NOT_FOUND);

    verify(bookRepository, never()).deleteByShelf(any());
    verify(shelveRepository, never()).delete(any());
  }

  @Test
  void testAc018DeletingAnAlreadyDeletedShelfReturnsNotFound() {
    when(shelveRepository.findByIdAndUser(300L, owner))
        .thenReturn(java.util.Optional.of(buildShelf(300L)))
        .thenReturn(java.util.Optional.empty());

    shelfService.deleteShelf(owner, 300L);

    assertThatThrownBy(() -> shelfService.deleteShelf(owner, 300L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.NOT_FOUND);

    verify(bookRepository).deleteByShelf(any(Shelve.class));
    verify(shelveRepository).delete(any(Shelve.class));
  }

  @Test
  void testAc019ListedShelvesExcludeADeletedShelf() {
    Shelve remaining = buildShelf(400L);
    remaining.setName("Biographies");
    when(shelveRepository.findByUserOrderByCreatedAtDesc(owner)).thenReturn(List.of(remaining));

    List<ShelfResponse> response = shelfService.listShelves(owner);

    assertThat(response).hasSize(1);
    assertThat(response.get(0).name()).isEqualTo("Biographies");
  }

  @Test
  void testAc020ListsOnlyTheOwnersOwnShelves() {
    Shelve toRead = buildShelf(500L);
    toRead.setName("To Read");
    Shelve favorites = buildShelf(501L);
    favorites.setName("Favorites");
    when(shelveRepository.findByUserOrderByCreatedAtDesc(owner))
        .thenReturn(List.of(toRead, favorites));

    List<ShelfResponse> response = shelfService.listShelves(owner);

    assertThat(response).hasSize(2);
    assertThat(response).extracting(ShelfResponse::name).containsExactly("To Read", "Favorites");
    verify(shelveRepository).findByUserOrderByCreatedAtDesc(owner);
  }

  @Test
  void testAc021ReturnsAnEmptyListWhenTheUserOwnsNoShelves() {
    when(shelveRepository.findByUserOrderByCreatedAtDesc(owner)).thenReturn(List.of());

    List<ShelfResponse> response = shelfService.listShelves(owner);

    assertThat(response).isEmpty();
  }

  @Test
  void testAc025ListsBooksOnAnOwnedShelfNewestFirstWithStatus() {
    Shelve shelf = buildShelf(600L);
    when(shelveRepository.findByIdAndUser(600L, owner)).thenReturn(java.util.Optional.of(shelf));

    Book bookC = buildBook(3L, shelf, "Book C", "Author C", true);
    Book bookB = buildBook(2L, shelf, "Book B", "Author B", false);
    Book bookA = buildBook(1L, shelf, "Book A", "Author A", false);
    when(bookRepository.findByShelfOrderByCreatedAtDesc(shelf))
        .thenReturn(List.of(bookC, bookB, bookA));

    List<BookResponse> response = shelfService.listBooks(owner, 600L);

    assertThat(response)
        .extracting(BookResponse::title)
        .containsExactly("Book C", "Book B", "Book A");
    assertThat(response)
        .extracting(BookResponse::author)
        .containsExactly("Author C", "Author B", "Author A");
    assertThat(response).extracting(BookResponse::read).containsExactly(true, false, false);
  }

  @Test
  void testAc025RejectsListingBooksOnAShelfNotOwnedByTheCaller() {
    when(shelveRepository.findByIdAndUser(601L, owner)).thenReturn(java.util.Optional.empty());

    assertThatThrownBy(() -> shelfService.listBooks(owner, 601L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.NOT_FOUND);

    verify(bookRepository, never()).findByShelfOrderByCreatedAtDesc(any());
  }

  @Test
  void testAc026ReturnsAnEmptyListForAShelfWithNoBooks() {
    Shelve shelf = buildShelf(602L);
    when(shelveRepository.findByIdAndUser(602L, owner)).thenReturn(java.util.Optional.of(shelf));
    when(bookRepository.findByShelfOrderByCreatedAtDesc(shelf)).thenReturn(List.of());

    List<BookResponse> response = shelfService.listBooks(owner, 602L);

    assertThat(response).isEmpty();
  }

  @Test
  void testAc029DeletesAnOwnedBook() {
    Shelve shelf = buildShelf(700L);
    Book book = buildBook(7000L, shelf, "Dune", "Frank Herbert", false);
    when(bookRepository.findByIdAndUser(7000L, owner)).thenReturn(java.util.Optional.of(book));

    shelfService.deleteBook(owner, 7000L);

    verify(bookRepository).delete(book);
  }

  @Test
  void testAc029RejectsDeletingABookNotOwnedByTheCaller() {
    when(bookRepository.findByIdAndUser(7001L, owner)).thenReturn(java.util.Optional.empty());

    assertThatThrownBy(() -> shelfService.deleteBook(owner, 7001L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.NOT_FOUND);

    verify(bookRepository, never()).delete(any(Book.class));
  }

  @Test
  void testAc029DeletingAnAlreadyDeletedBookReturnsNotFound() {
    Shelve shelf = buildShelf(701L);
    Book book = buildBook(7002L, shelf, "1984", "George Orwell", false);
    when(bookRepository.findByIdAndUser(7002L, owner))
        .thenReturn(java.util.Optional.of(book))
        .thenReturn(java.util.Optional.empty());

    shelfService.deleteBook(owner, 7002L);

    assertThatThrownBy(() -> shelfService.deleteBook(owner, 7002L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.NOT_FOUND);

    verify(bookRepository).delete(book);
  }

  @Test
  void testAc031RejectsRenamingAShelfOwnedByAnotherUser() {
    when(shelveRepository.findByIdAndUser(800L, owner)).thenReturn(java.util.Optional.empty());

    assertThatThrownBy(
            () -> shelfService.renameShelf(owner, 800L, new ShelfRequest("Bob's Takeover")))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.NOT_FOUND);

    verify(shelveRepository, never()).save(any(Shelve.class));
  }

  @Test
  void testAc031RejectsDeletingAShelfOwnedByAnotherUser() {
    when(shelveRepository.findByIdAndUser(801L, owner)).thenReturn(java.util.Optional.empty());

    assertThatThrownBy(() -> shelfService.deleteShelf(owner, 801L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.NOT_FOUND);

    verify(bookRepository, never()).deleteByShelf(any());
    verify(shelveRepository, never()).delete(any());
  }

  @Test
  void testAc031RejectsViewingBooksOnAShelfOwnedByAnotherUser() {
    when(shelveRepository.findByIdAndUser(802L, owner)).thenReturn(java.util.Optional.empty());

    assertThatThrownBy(() -> shelfService.listBooks(owner, 802L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.NOT_FOUND);

    verify(bookRepository, never()).findByShelfOrderByCreatedAtDesc(any());
  }

  @Test
  void testAc032RejectsTogglingABookOwnedByAnotherUser() {
    when(bookRepository.findByIdAndUser(900L, owner)).thenReturn(java.util.Optional.empty());

    assertThatThrownBy(
            () -> shelfService.updateBookReadStatus(owner, 900L, new BookUpdateRequest(null)))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.NOT_FOUND);

    verify(bookRepository, never()).save(any(Book.class));
  }

  @Test
  void testAc032RejectsDeletingABookOwnedByAnotherUser() {
    when(bookRepository.findByIdAndUser(901L, owner)).thenReturn(java.util.Optional.empty());

    assertThatThrownBy(() -> shelfService.deleteBook(owner, 901L))
        .isInstanceOf(ApiException.class)
        .extracting(ex -> ((ApiException) ex).getCode())
        .isEqualTo(ErrorCode.NOT_FOUND);

    verify(bookRepository, never()).delete(any(Book.class));
  }

  @Test
  void testAc033ListsOnlyTheSignedInUsersOwnShelves() {
    Shelve mine = buildShelf(1000L);
    mine.setName("My Shelf");
    when(shelveRepository.findByUserOrderByCreatedAtDesc(owner)).thenReturn(List.of(mine));

    List<ShelfResponse> response = shelfService.listShelves(owner);

    assertThat(response).hasSize(1);
    assertThat(response.get(0).name()).isEqualTo("My Shelf");
    verify(shelveRepository).findByUserOrderByCreatedAtDesc(owner);
  }

  @Test
  void testAc033ListsOnlyBooksOnTheSignedInUsersOwnShelf() {
    Shelve shelf = buildShelf(1001L);
    when(shelveRepository.findByIdAndUser(1001L, owner)).thenReturn(java.util.Optional.of(shelf));
    Book mine = buildBook(2000L, shelf, "Pride and Prejudice", "Jane Austen", false);
    when(bookRepository.findByShelfOrderByCreatedAtDesc(shelf)).thenReturn(List.of(mine));

    List<BookResponse> response = shelfService.listBooks(owner, 1001L);

    assertThat(response).hasSize(1);
    assertThat(response.get(0).title()).isEqualTo("Pride and Prejudice");
  }

  private Book buildBook(Long id, Shelve shelf, String title, String author, boolean read) {
    Book book = new Book();
    book.setId(id);
    book.setShelf(shelf);
    book.setUser(owner);
    book.setTitle(title);
    book.setAuthor(author);
    book.setIsRead(read);
    book.setCreatedAt(LocalDateTime.now());
    return book;
  }

  private Shelve buildShelf(Long id) {
    Shelve shelf = new Shelve();
    shelf.setId(id);
    shelf.setUser(owner);
    shelf.setName("Puzzle Books");
    return shelf;
  }
}
