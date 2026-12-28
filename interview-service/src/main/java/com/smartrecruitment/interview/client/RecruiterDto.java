package com.smartrecruitment.interview.client;

public record RecruiterDto(Long id, Company company) {

    public record Company(Long id, String name) {}
}
