package com.smartrecruitment.application.client;

public record OfferDto(
        Long id,
        String title,
        Long companyId,
        String companyName,
        Long recruiterId,
        OfferStatus status
) {
}
