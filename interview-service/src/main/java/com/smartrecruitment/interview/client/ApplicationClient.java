package com.smartrecruitment.interview.client;

import com.smartrecruitment.common.security.RoleChecker;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "APPLICATION-SERVICE")
public interface ApplicationClient {

    /** application-service répond 403 si l'offre est celle d'une autre entreprise. */
    @GetMapping("/api/applications/{id}")
    ApplicationDto getById(@PathVariable("id") Long id,
                           @RequestHeader("X-User-Id") Long userId,
                           @RequestHeader(RoleChecker.ROLE_HEADER) String role);
}
