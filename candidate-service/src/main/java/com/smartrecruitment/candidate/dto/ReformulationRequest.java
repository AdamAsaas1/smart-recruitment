package com.smartrecruitment.candidate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** useAi = true seulement si le candidat accepte l'envoi de sa réponse au fournisseur affiché. */
public record ReformulationRequest(
        @NotBlank @Size(max = 300) String criterion,
        @NotBlank @Size(min = 3, max = 500) String what,
        @NotNull @Size(max = 150) String where,
        @NotNull @Size(max = 300) String result,
        boolean useAi) {}
