package com.smartrecruitment.candidate.client;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** Ce que l'analyse utilise d'une offre de job-offer-service. */
public record OfferDto(Long id, String title, String description, String companyName, String status,
                       List<String> requiredSkills) {

    public OfferDto {
        title = title == null ? "" : title;
        requiredSkills = requiredSkills == null ? List.of() : requiredSkills;
    }

    /** Change dès que le texte analysé change. */
    public String version() {
        String content = String.join("\u0000", title, String.valueOf(description), String.join("\u0000", requiredSkills));
        return UUID.nameUUIDFromBytes(content.getBytes(StandardCharsets.UTF_8)).toString();
    }

    public boolean isOpen() {
        return "PUBLISHED".equals(status);
    }
}
