package com.smartrecruitment.interview.client;

public record ApplicationDto(Long id, Long offerId, Long candidateId, String candidateEmail, String status, String jobTitle) {
}
