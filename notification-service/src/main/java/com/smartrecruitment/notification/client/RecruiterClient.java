package com.smartrecruitment.notification.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "RECRUITER-SERVICE")
public interface RecruiterClient {
    record Company(Long id) {}
    record Profile(Company company) {}

    @GetMapping("/api/recruiters/me")
    Profile getMe(@RequestHeader("X-User-Id") Long userId);
}
