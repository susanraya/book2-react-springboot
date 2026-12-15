package app.model;

import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes Shelve rows; Spring Data implements it. */
public interface ShelveRepository extends JpaRepository<Shelve, Long> {}
