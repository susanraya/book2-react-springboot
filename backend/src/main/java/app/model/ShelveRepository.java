package app.model;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes Shelve rows; Spring Data implements it. */
public interface ShelveRepository extends JpaRepository<Shelve, Long> {

  List<Shelve> findByUserOrderByCreatedAtDesc(User user);

  Optional<Shelve> findByIdAndUser(Long id, User user);

  boolean existsByUserAndName(User user, String name);
}
