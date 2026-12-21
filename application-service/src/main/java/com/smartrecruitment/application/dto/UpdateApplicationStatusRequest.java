package com.smartrecruitment.application.dto;

import com.smartrecruitment.application.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateApplicationStatusRequest(
        @NotNull(message = "Le statut est obligatoire") ApplicationStatus status
) {
}
