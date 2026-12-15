package app.model;

import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes Book rows; Spring Data implements it. */
public interface BookRepository extends JpaRepository<Book, Long> {}
