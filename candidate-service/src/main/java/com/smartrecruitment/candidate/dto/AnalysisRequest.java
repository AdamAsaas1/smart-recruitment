package com.smartrecruitment.candidate.dto;

import jakarta.validation.constraints.NotNull;

public record AnalysisRequest(@NotNull Long offerId, @NotNull Long cvId) {}
