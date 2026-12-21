package com.smartrecruitment.candidate.mapper;

import com.smartrecruitment.candidate.dto.CandidateDto;
import com.smartrecruitment.candidate.entity.Candidate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CandidateMapper {

    public CandidateDto toDto(Candidate candidate) {
        return new CandidateDto(
                candidate.getId(),
                candidate.getUserId(),
                candidate.getFirstName(),
                candidate.getLastName(),
                candidate.getEmail(),
                candidate.getPhone(),
                candidate.getCity(),
                candidate.getSkills() != null ? List.copyOf(candidate.getSkills()) : List.of(),
                candidate.hasCv()
        );
    }
}
