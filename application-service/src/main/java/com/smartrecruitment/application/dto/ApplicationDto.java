package com.smartrecruitment.application.dto;

import com.smartrecruitment.application.entity.ApplicationStatus;
import java.time.LocalDateTime;

public record ApplicationDto(
        Long id,
        Long offerId,
        Long candidateId,
        ApplicationStatus status,
        String coverLetter,
        LocalDateTime appliedAt,
        String jobTitle,
        String candidateName,
        String candidateEmail,
        String cvFileName
) {
}
