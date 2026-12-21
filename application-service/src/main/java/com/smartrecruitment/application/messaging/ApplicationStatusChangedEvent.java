package com.smartrecruitment.application.messaging;

import com.smartrecruitment.application.entity.ApplicationStatus;
import java.time.LocalDateTime;

public record ApplicationStatusChangedEvent(
        Long applicationId,
        Long offerId,
        Long candidateUserId,
        ApplicationStatus oldStatus,
        ApplicationStatus newStatus,
        LocalDateTime occurredAt
) {
}
