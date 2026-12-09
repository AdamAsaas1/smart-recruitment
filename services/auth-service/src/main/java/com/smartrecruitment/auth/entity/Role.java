package com.smartrecruitment.auth.entity;

/**
 * Les trois types d'utilisateurs de la plateforme.
 * Le rôle est mis dans le JWT : la Gateway et les autres services l'utilisent pour autoriser ou refuser une action.
 */
public enum Role {
    CANDIDATE,
    RECRUITER,
    ADMIN
}
