package com.smartrecruitment.common.events;

import java.io.Serializable;
import java.time.Instant;

public record InterviewScheduledEvent(
        Long interviewId,
        Long applicationId,
        Long jobOfferId,
        Long candidateId,
        String candidateEmail,
        Long recruiterId,
        Instant scheduledAt,
        Integer durationMinutes,
        String mode,
        String meetingLinkOrLocation
) implements Serializable {}
