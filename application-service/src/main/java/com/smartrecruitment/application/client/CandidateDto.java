package com.smartrecruitment.application.client;

import java.util.List;

public record CandidateDto(
        Long id,
        Long userId,
        String firstName,
        String lastName,
        String email,
        String phone,
        String city,
        List<String> skills,
        boolean hasCv
) {
}
