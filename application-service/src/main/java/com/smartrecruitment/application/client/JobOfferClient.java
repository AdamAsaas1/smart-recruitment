package com.smartrecruitment.application.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "JOB-OFFER-SERVICE")
public interface JobOfferClient {
    @GetMapping("/api/jobs/linkedin/company")
    java.util.List<OfferDto> companyOffers(@org.springframework.web.bind.annotation.RequestHeader("X-User-Id") Long userId,
                                          @org.springframework.web.bind.annotation.RequestHeader("X-User-Role") String role);

    @GetMapping("/api/jobs/{id}")
    OfferDto getOfferById(@PathVariable("id") Long id);
}
