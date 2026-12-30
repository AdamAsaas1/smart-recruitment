package com.smartrecruitment.common.events;

import java.io.Serializable;
import java.time.Instant;

public record ApplicationStatusChangedEvent(
        Long applicationId,
        Long jobOfferId,
        String jobTitle,
        Long candidateId,
        String candidateEmail,
        String oldStatus,
        String newStatus,
        String comment,
        Instant changedAt
) implements Serializable {}
