package com.smartrecruitment.candidate.controller;

import com.smartrecruitment.candidate.dto.CvDto;
import com.smartrecruitment.candidate.service.CvDocumentService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Appels entre services seulement : le Gateway n'a pas de route vers /internal. */
@Hidden
@RestController
@RequestMapping("/internal/cvs")
public class InternalCvController {

    private final CvDocumentService cvService;

    public InternalCvController(CvDocumentService cvService) {
        this.cvService = cvService;
    }

    @PostMapping("/{cvId}/submit")
    public CvDto submit(@PathVariable Long cvId, @RequestParam Long candidateId) {
        return cvService.markSubmitted(cvId, candidateId);
    }

    @GetMapping("/{cvId}/file")
    public ResponseEntity<byte[]> file(@PathVariable Long cvId) {
        return CvController.toResponse(cvService.readSubmitted(cvId));
    }
}
