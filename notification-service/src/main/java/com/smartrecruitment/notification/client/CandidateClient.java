package com.smartrecruitment.notification.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "CANDIDATE-SERVICE")
public interface CandidateClient {

    @GetMapping("/api/candidates/me")
    CandidateDto getMe(@RequestHeader("X-User-Id") Long userId);
}
