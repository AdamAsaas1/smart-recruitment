package com.smartrecruitment.candidate.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartrecruitment.candidate.dto.AnalysisDto;
import com.smartrecruitment.candidate.dto.AnalysisRequest;
import com.smartrecruitment.candidate.dto.ComparisonDto;
import com.smartrecruitment.candidate.dto.RecommendedOfferDto;
import com.smartrecruitment.candidate.dto.ReformulationRequest;
import com.smartrecruitment.candidate.service.CvAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/candidates/me")
@Tag(name = "Analyse de CV", description = "Rapports privés du candidat connecté")
public class CvAnalysisController {

    private final CvAnalysisService analysisService;

    public CvAnalysisController(CvAnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    public record ExternalRequest(Long cvId, String title, String description, List<String> requiredSkills) {}

    @PostMapping("/analyses/external")
    public JsonNode external(@RequestHeader("X-User-Id") Long userId, @RequestBody ExternalRequest request) {
        return analysisService.external(userId, request.cvId(), request.title(), request.description(), request.requiredSkills());
    }

    @PostMapping("/analyses")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Analyser un de mes CV pour une offre")
    public AnalysisDto analyze(@RequestHeader("X-User-Id") Long userId, @Valid @RequestBody AnalysisRequest request) {
        return analysisService.analyze(userId, request);
    }

    @GetMapping("/analyses")
    @Operation(summary = "Mes analyses pour une offre")
    public List<AnalysisDto> list(@RequestHeader("X-User-Id") Long userId, @RequestParam Long offerId) {
        return analysisService.list(userId, offerId);
    }

    @GetMapping("/analyses/compare")
    @Operation(summary = "Comparer deux de mes analyses d'une même offre")
    public ComparisonDto compare(@RequestHeader("X-User-Id") Long userId, @RequestParam Long before, @RequestParam Long after) {
        return analysisService.compare(userId, before, after);
    }

    @GetMapping("/assistant")
    @Operation(summary = "Fournisseur d'IA externe configuré (name = null si aucun)")
    public JsonNode assistant(@RequestHeader("X-User-Id") Long userId) {
        return analysisService.assistant(userId);
    }

    @PostMapping("/reformulations")
    @Operation(summary = "Transformer ma réponse en ligne de CV")
    public JsonNode reformulate(@RequestHeader("X-User-Id") Long userId, @Valid @RequestBody ReformulationRequest request) {
        return analysisService.reformulate(userId, request);
    }

    @GetMapping("/analyses/{id}")
    @Operation(summary = "Relire une de mes analyses")
    public AnalysisDto get(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return analysisService.get(userId, id);
    }

    @DeleteMapping("/analyses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une de mes analyses")
    public void delete(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        analysisService.delete(userId, id);
    }

    @GetMapping("/cvs/{cvId}/recommended-offers")
    @Operation(summary = "Offres ouvertes triées selon la couverture de leurs critères par ce CV")
    public List<RecommendedOfferDto> recommend(@RequestHeader("X-User-Id") Long userId, @PathVariable Long cvId) {
        return analysisService.recommend(userId, cvId);
    }
}
