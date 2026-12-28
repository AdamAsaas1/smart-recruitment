package com.smartrecruitment.application.messaging;

import com.smartrecruitment.application.entity.ApplicationStatus;
import java.time.Instant;

// Mêmes champs que l'événement lu par notification-service
public record ApplicationStatusChangedEvent(
        Long applicationId,
        Long jobOfferId,
        String jobTitle,
        Long candidateId,
        String candidateEmail,
        ApplicationStatus oldStatus,
        ApplicationStatus newStatus,
        Instant changedAt
) {
}
