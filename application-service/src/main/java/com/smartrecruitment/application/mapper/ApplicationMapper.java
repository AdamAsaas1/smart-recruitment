package com.smartrecruitment.application.mapper;

import com.smartrecruitment.application.dto.ApplicationDto;
import com.smartrecruitment.application.entity.Application;
import org.springframework.stereotype.Component;

@Component
public class ApplicationMapper {

    public ApplicationDto toDto(Application application) {
        return new ApplicationDto(
                application.getId(),
                application.getOfferId(),
                application.getCandidateId(),
                application.getStatus(),
                application.getCoverLetter(),
                application.getAppliedAt(),
                application.getJobTitle(),
                application.getCandidateName(),
                application.getCandidateEmail(),
                application.getCvFileName()
        );
    }
}
