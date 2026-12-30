package com.smartrecruitment.common.events;

import java.io.Serializable;
import java.time.Instant;

public record ApplicationSubmittedEvent(
        Long applicationId,
        Long jobOfferId,
        String jobTitle,
        Long companyId,
        Long candidateId,
        String candidateName,
        String candidateEmail,
        Instant submittedAt
) implements Serializable {}
