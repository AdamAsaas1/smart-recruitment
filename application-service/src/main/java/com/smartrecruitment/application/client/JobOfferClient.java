package com.smartrecruitment.application.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "JOB-OFFER-SERVICE")
public interface JobOfferClient {

    @GetMapping("/api/offers/{id}")
    OfferDto getOfferById(@PathVariable("id") Long id);
}
