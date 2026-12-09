package com.smartrecruitment.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Comptes utilisateurs, inscription, connexion, emission des jetons JWT et roles (CANDIDATE, RECRUITER, ADMIN). */
@SpringBootApplication
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
