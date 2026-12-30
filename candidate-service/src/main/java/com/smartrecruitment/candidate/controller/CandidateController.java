package com.smartrecruitment.candidate.controller;

import com.smartrecruitment.candidate.dto.CandidateDto;
import com.smartrecruitment.candidate.dto.CreateCandidateRequest;
import com.smartrecruitment.candidate.dto.UpdateCandidateRequest;
import com.smartrecruitment.candidate.service.CandidateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/candidates")
@Tag(name = "Candidates", description = "Gestion des profils candidats et de leurs CV")
public class CandidateController {

    private final CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer son profil candidat")
    public CandidateDto createCandidate(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody CreateCandidateRequest request) {
        requireRole(role, "CANDIDATE", "ADMIN");
        return candidateService.createCandidate(userId, request);
    }

    @GetMapping("/me")
    @Operation(summary = "Consulter son propre profil candidat")
    public CandidateDto getMe(@RequestHeader("X-User-Id") Long userId) {
        return candidateService.getCandidateByUserId(userId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter le détail d'un candidat")
    public CandidateDto getCandidateById(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role) {
        candidateService.requireOwner(id, userId, role);
        return candidateService.getCandidateById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier son profil candidat")
    public CandidateDto updateCandidate(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody UpdateCandidateRequest request) {
        requireRole(role, "CANDIDATE", "ADMIN");
        return candidateService.updateCandidate(id, userId, role, request);
    }

    @PostMapping(value = "/{id}/cv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Déposer un CV au format PDF")
    public CandidateDto uploadCv(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role,
            @RequestParam("file") MultipartFile file) {
        requireRole(role, "CANDIDATE", "ADMIN");
        return candidateService.uploadCv(id, userId, role, file);
    }

    @GetMapping(value = "/{id}/cv", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Télécharger le CV d'un candidat")
    public ResponseEntity<Resource> downloadCv(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role) {
        // un recruteur reçoit le CV avec la candidature : /api/applications/{id}/cv
        candidateService.requireOwner(id, userId, role);
        Resource resource = candidateService.downloadCv(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"cv-candidat-" + id + ".pdf\"")
                .body(resource);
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
