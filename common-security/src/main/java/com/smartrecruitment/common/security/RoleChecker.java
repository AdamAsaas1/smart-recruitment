package com.smartrecruitment.common.security;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Vérifie le rôle écrit par le Gateway dans l'en-tête X-User-Role. */
public final class RoleChecker {

    public static final String ROLE_HEADER = "X-User-Role";

    private RoleChecker() {
    }

    /** Laisse passer un recruteur ou un administrateur, sinon répond 403. */
    public static void requireRecruiter(String role) {
        requireRole(role, "RECRUITER", "ADMIN");
    }

    public static void requireRole(String role, String... allowedRoles) {
        if (role == null || !List.of(allowedRoles).contains(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Rôle insuffisant pour cette action");
        }
    }
}
