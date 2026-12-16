package app.model;

import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes Session rows; Spring Data implements it. */
public interface SessionRepository extends JpaRepository<Session, String> {}
