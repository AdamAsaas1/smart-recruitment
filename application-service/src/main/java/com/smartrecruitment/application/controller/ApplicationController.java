package com.smartrecruitment.application.controller;

import com.smartrecruitment.application.dto.ApplicationDto;
import com.smartrecruitment.application.dto.CreateApplicationRequest;
import com.smartrecruitment.application.dto.UpdateApplicationStatusRequest;
import com.smartrecruitment.application.service.ApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
@Tag(name = "Applications", description = "Gestion des candidatures")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Postuler à une offre")
    public ApplicationDto apply(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody CreateApplicationRequest request) {
        requireRole(role, "CANDIDATE", "ADMIN");
        return applicationService.apply(userId, request);
    }

    @GetMapping("/candidate/{candidateId}")
    @Operation(summary = "Lister les candidatures d'un candidat")
    public List<ApplicationDto> getByCandidateId(
            @PathVariable Long candidateId,
            @RequestHeader("X-User-Role") String role) {
        requireRole(role, "CANDIDATE", "ADMIN");
        return applicationService.getByCandidateId(candidateId);
    }

    @GetMapping("/offer/{offerId}")
    @Operation(summary = "Lister les candidatures reçues pour une offre")
    public List<ApplicationDto> getByOfferId(
            @PathVariable Long offerId,
            @RequestHeader("X-User-Role") String role) {
        requireRole(role, "RECRUITER", "ADMIN");
        return applicationService.getByOfferId(offerId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter le détail d'une candidature")
    public ApplicationDto getById(@PathVariable Long id) {
        return applicationService.getById(id);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Changer le statut d'une candidature")
    public ApplicationDto updateStatus(
            @PathVariable Long id,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody UpdateApplicationStatusRequest request) {
        requireRole(role, "RECRUITER", "ADMIN");
        return applicationService.updateStatus(id, request);
    }

    private void requireRole(String actualRole, String... allowedRoles) {
        for (String allowed : allowedRoles) {
            if (allowed.equalsIgnoreCase(actualRole)) {
                return;
            }
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Rôle insuffisant pour cette action");
    }
}
