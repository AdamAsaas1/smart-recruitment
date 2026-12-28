package com.smartrecruitment.application.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "RECRUITER-SERVICE")
public interface RecruiterClient {

    @GetMapping("/api/recruiters/me")
    RecruiterDto getMe(@RequestHeader("X-User-Id") Long userId);
}
