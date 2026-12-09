package com.smartrecruitment.auth.repository;

import com.smartrecruitment.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Accès à la table "users".
 * JpaRepository fournit déjà save, findById, findAll, deleteById...
 * Spring écrit lui-même le SQL des méthodes ci-dessous à partir de leur nom.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    // SELECT * FROM users WHERE email = ?   → utilisé au login
    Optional<User> findByEmail(String email);

    // SELECT COUNT(*) > 0 FROM users WHERE email = ?   → utilisé à l'inscription (RG-01)
    boolean existsByEmail(String email);
}
