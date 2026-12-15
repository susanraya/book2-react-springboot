package app.model;

import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes User rows; Spring Data implements it. */
public interface UserRepository extends JpaRepository<User, Long> {}
