package app.api;

import app.model.Book;
import app.model.BookRepository;
import app.model.Shelve;
import app.model.ShelveRepository;
import app.model.User;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates and lists a user's own shelves and books, and enforces the per-shelf book limit (US-017,
 * NFR-007): a server configuration value, defaulting to 50, with no per-user UI control.
 */
@Service
public class ShelfService {

  private final ShelveRepository shelveRepository;
  private final BookRepository bookRepository;
  private final int maxBooksPerShelf;

  public ShelfService(
      ShelveRepository shelveRepository,
      BookRepository bookRepository,
      @Value("${app.max-books-per-shelf}") int maxBooksPerShelf) {
    this.shelveRepository = shelveRepository;
    this.bookRepository = bookRepository;
    this.maxBooksPerShelf = maxBooksPerShelf;
  }

  /**
   * Create a shelf owned by the signed-in user, rejecting a name already used by one of their own
   * shelves (AC-012).
   */
  @Transactional
  public ShelfResponse createShelf(User owner, ShelfRequest request) {
    if (shelveRepository.existsByUserAndName(owner, request.name())) {
      throw new ApiException(ErrorCode.SHELF_NAME_TAKEN);
    }
    Shelve shelf = new Shelve();
    shelf.setUser(owner);
    shelf.setName(request.name());
    shelf.setCreatedAt(LocalDateTime.now());
    shelf = shelveRepository.save(shelf);
    return toResponse(shelf);
  }

  /**
   * Rename an owned shelf, rejecting a name already used by another of the owner's own shelves
   * (AC-015, AC-016, AC-017).
   */
  @Transactional
  public ShelfResponse renameShelf(User owner, Long shelfId, ShelfRequest request) {
    Shelve shelf = ownedShelf(owner, shelfId);
    if (!shelf.getName().equals(request.name())
        && shelveRepository.existsByUserAndName(owner, request.name())) {
      throw new ApiException(ErrorCode.SHELF_NAME_TAKEN);
    }
    shelf.setName(request.name());
    shelf = shelveRepository.save(shelf);
    return toResponse(shelf);
  }

  /** List the signed-in user's own shelves. */
  @Transactional(readOnly = true)
  public List<ShelfResponse> listShelves(User owner) {
    return shelveRepository.findByUserOrderByCreatedAtDesc(owner).stream()
        .map(this::toResponse)
        .toList();
  }

  /** List the books on an owned shelf, newest first. */
  @Transactional(readOnly = true)
  public List<BookResponse> listBooks(User owner, Long shelfId) {
    Shelve shelf = ownedShelf(owner, shelfId);
    return bookRepository.findByShelfOrderByCreatedAtDesc(shelf).stream()
        .map(this::toResponse)
        .toList();
  }

  /**
   * Add a book to an owned shelf, rejecting the request once the shelf already holds the configured
   * maximum (AC-036, AC-037).
   */
  @Transactional
  public BookResponse addBook(User owner, Long shelfId, BookRequest request) {
    Shelve shelf = ownedShelf(owner, shelfId);
    long currentBookCount = bookRepository.countByShelf(shelf);
    if (!shelf.canAcceptAnotherBook(currentBookCount, maxBooksPerShelf)) {
      throw new ApiException(ErrorCode.SHELF_FULL);
    }

    Book book = new Book();
    book.setShelf(shelf);
    book.setUser(owner);
    book.setTitle(request.title());
    book.setAuthor(request.author());
    book.setIsRead(false);
    book.setCreatedAt(LocalDateTime.now());
    book = bookRepository.save(book);
    return toResponse(book);
  }

  /** Delete an owned shelf and all of its books. */
  @Transactional
  public void deleteShelf(User owner, Long shelfId) {
    Shelve shelf = ownedShelf(owner, shelfId);
    bookRepository.deleteByShelf(shelf);
    shelveRepository.delete(shelf);
  }

  /**
   * Set an owned book's read status to the given value, or toggle it when none is given
   * (AC-039-adjacent PATCH /books/{bookId}: title and author stay immutable).
   */
  @Transactional
  public BookResponse updateBookReadStatus(User owner, Long bookId, BookUpdateRequest request) {
    Book book = ownedBook(owner, bookId);
    boolean newReadStatus =
        request.read() != null ? request.read() : !Boolean.TRUE.equals(book.getIsRead());
    book.setIsRead(newReadStatus);
    book = bookRepository.save(book);
    return toResponse(book);
  }

  /** Delete an owned book. */
  @Transactional
  public void deleteBook(User owner, Long bookId) {
    Book book = ownedBook(owner, bookId);
    bookRepository.delete(book);
  }

  private Shelve ownedShelf(User owner, Long shelfId) {
    return shelveRepository
        .findByIdAndUser(shelfId, owner)
        .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
  }

  private Book ownedBook(User owner, Long bookId) {
    return bookRepository
        .findByIdAndUser(bookId, owner)
        .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
  }

  private ShelfResponse toResponse(Shelve shelf) {
    return new ShelfResponse(String.valueOf(shelf.getId()), shelf.getName());
  }

  private BookResponse toResponse(Book book) {
    return new BookResponse(
        String.valueOf(book.getId()),
        book.getTitle(),
        book.getAuthor(),
        book.getIsRead(),
        book.getCreatedAt());
  }
}
