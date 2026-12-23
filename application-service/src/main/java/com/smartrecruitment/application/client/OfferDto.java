package com.smartrecruitment.application.client;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record OfferDto(
        Long id,
        String title,
        String description,
        String city,
        ContractType contractType,
        Long recruiterId,
        String companyName,
        OfferStatus status,
        LocalDateTime publishedAt,
        LocalDate deadline
) {
}
