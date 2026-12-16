package app.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import app.model.BookRepository;
import app.model.Shelve;
import app.model.ShelveRepository;
import app.model.User;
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

  private Shelve buildShelf(Long id) {
    Shelve shelf = new Shelve();
    shelf.setId(id);
    shelf.setUser(owner);
    shelf.setName("Puzzle Books");
    return shelf;
  }
}
