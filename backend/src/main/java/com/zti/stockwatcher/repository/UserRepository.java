package com.zti.stockwatcher.repository;

import com.zti.stockwatcher.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// Repozytorium JPA dla encji User.
// Udostępnia operacje CRUD oraz wyszukiwanie użytkownika po emailu.
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}
