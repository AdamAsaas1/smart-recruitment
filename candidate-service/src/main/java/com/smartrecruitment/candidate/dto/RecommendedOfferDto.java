package com.smartrecruitment.candidate.dto;

import com.fasterxml.jackson.databind.JsonNode;

/** Une offre ouverte et la couverture de ses critères par le CV choisi. */
public record RecommendedOfferDto(Long offerId, String title, String companyName, JsonNode coverage, JsonNode strengths) {}
