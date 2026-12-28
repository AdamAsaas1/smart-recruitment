package com.smartrecruitment.candidate.client;

import java.util.List;

/** Ce que l'analyse utilise d'une offre de job-offer-service. */
public record OfferDto(Long id, String title, String description, String companyName, String status,
                       List<String> requiredSkills) {

    public OfferDto {
        title = title == null ? "" : title;
        requiredSkills = requiredSkills == null ? List.of() : requiredSkills;
    }

    public boolean isOpen() {
        return "PUBLISHED".equals(status);
    }
}
