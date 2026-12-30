package com.smartrecruitment.common.events;

import java.io.Serializable;
import java.time.Instant;

public record InterviewReminderEvent(
        Long interviewId,
        Long candidateId,
        String candidateEmail,
        Long recruiterId,
        Instant scheduledAt,
        String mode,
        String meetingLinkOrLocation
) implements Serializable {}
