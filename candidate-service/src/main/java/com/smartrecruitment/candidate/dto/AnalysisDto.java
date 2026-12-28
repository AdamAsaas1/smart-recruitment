package com.smartrecruitment.candidate.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

public record AnalysisDto(Long id, Long offerId, Long cvId, String cvFileName, Instant createdAt, JsonNode report) {}
