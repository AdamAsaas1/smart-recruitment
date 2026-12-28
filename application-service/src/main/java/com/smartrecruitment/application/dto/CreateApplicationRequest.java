package com.smartrecruitment.application.dto;

import jakarta.validation.constraints.NotNull;

public record CreateApplicationRequest(
        @NotNull(message = "L'identifiant de l'offre est obligatoire") Long offerId,
        @NotNull(message = "L'identifiant du candidat est obligatoire") Long candidateId,
        String coverLetter,
        Long cvId
) {
}
