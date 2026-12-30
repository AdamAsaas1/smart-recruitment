package com.smartrecruitment.candidate.controller;

import com.smartrecruitment.candidate.dto.CandidateDto;
import com.smartrecruitment.candidate.service.CandidateService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.*;

/** Appels entre services seulement : le Gateway n'a pas de route vers /internal. */
@Hidden
@RestController
@RequestMapping("/internal/candidates")
public class InternalCandidateController {

    private final CandidateService candidateService;

    public InternalCandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    @GetMapping("/{id}")
    public CandidateDto get(@PathVariable Long id) {
        return candidateService.getCandidateById(id);
    }
}
