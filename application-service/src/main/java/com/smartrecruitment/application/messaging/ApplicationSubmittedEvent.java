package com.smartrecruitment.application.messaging;

import java.time.LocalDateTime;

public record ApplicationSubmittedEvent(
        Long applicationId,
        Long offerId,
        Long candidateId,
        Long candidateUserId,
        Long recruiterId,
        LocalDateTime occurredAt
) {
}
