package com.smartrecruitment.candidate.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "JOB-OFFER-SERVICE")
public interface JobOfferClient {

    @GetMapping("/api/jobs")
    List<OfferDto> getOffers();

    @GetMapping("/api/jobs/{id}")
    OfferDto getOffer(@PathVariable("id") Long id);
}
