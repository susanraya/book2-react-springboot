package app.model;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes Book rows; Spring Data implements it. */
public interface BookRepository extends JpaRepository<Book, Long> {

  List<Book> findByShelfOrderByCreatedAtDesc(Shelve shelf);

  long countByShelf(Shelve shelf);

  void deleteByShelf(Shelve shelf);

  Optional<Book> findByIdAndUser(Long id, User user);
}
