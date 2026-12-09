package com.smartrecruitment.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Un compte utilisateur : la table "users" de la base auth_db.
 * Ce service ne stocke que ce qui sert à se connecter. Le profil (nom, CV, entreprise...)
 * est dans candidate-service ou recruiter-service, qui gardent seulement le userId.
 */
@Entity
@Table(name = "users") // "user" est un mot réservé en PostgreSQL : on utilise "users"
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // PostgreSQL génère l'id : 1, 2, 3...
    private Long id;

    @Column(nullable = false, unique = true) // RG-01 : un e-mail = un seul compte
    private String email;

    @Column(nullable = false)
    private String passwordHash; // jamais le mot de passe en clair : seulement son hash BCrypt

    @Enumerated(EnumType.STRING) // stocke "CANDIDATE" et non 0 : lisible et sans risque si l'ordre change
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = true; // l'admin peut désactiver un compte (BF-14)

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist // exécuté automatiquement juste avant le premier INSERT
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
