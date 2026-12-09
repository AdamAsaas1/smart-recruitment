package com.smartrecruitment.notification.exception;

import java.time.Instant;

/** Format d'erreur commun a tous les microservices (voir docs/CONTRATS-API.md). */
public record ApiError(Instant timestamp, int status, String error, String message, String path) {
}
