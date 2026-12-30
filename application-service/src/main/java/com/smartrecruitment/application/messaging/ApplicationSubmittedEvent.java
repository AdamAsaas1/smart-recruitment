package com.smartrecruitment.application.messaging;

import java.time.Instant;

// Mêmes champs que l'événement lu par notification-service
public record ApplicationSubmittedEvent(
        Long applicationId,
        Long jobOfferId,
        String jobTitle,
        Long companyId,
        Long candidateId,
        String candidateName,
        String candidateEmail,
        Instant submittedAt
) {
}
