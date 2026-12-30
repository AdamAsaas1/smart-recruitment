package com.smartrecruitment.candidate.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartrecruitment.candidate.client.CvAgentClient;
import com.smartrecruitment.candidate.client.JobOfferClient;
import com.smartrecruitment.candidate.client.OfferDto;
import com.smartrecruitment.candidate.dto.AnalysisDto;
import com.smartrecruitment.candidate.dto.AnalysisRequest;
import com.smartrecruitment.candidate.dto.ComparisonDto;
import com.smartrecruitment.candidate.dto.RecommendedOfferDto;
import com.smartrecruitment.candidate.dto.ReformulationRequest;
import com.smartrecruitment.candidate.entity.CvAnalysis;
import com.smartrecruitment.candidate.repository.CvAnalysisRepository;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Analyses de CV du candidat connecté : une aide privée, sans effet sur ses candidatures. */
@Service
public class CvAnalysisService {

    private static final List<String> RANK = List.of("NOT_MENTIONED", "TO_CLARIFY", "DOCUMENTED");

    private final CvDocumentService cvService;
    private final CvAnalysisRepository repository;
    private final JobOfferClient jobOfferClient;
    private final CvAgentClient agentClient;
    private final ObjectMapper objectMapper;

    public CvAnalysisService(CvDocumentService cvService, CvAnalysisRepository repository,
                             JobOfferClient jobOfferClient, CvAgentClient agentClient, ObjectMapper objectMapper) {
        this.cvService = cvService;
        this.repository = repository;
        this.jobOfferClient = jobOfferClient;
        this.agentClient = agentClient;
        this.objectMapper = objectMapper;
    }

    public JsonNode external(Long userId, Long cvId, String title, String description, List<String> skills) {
        if (cvId == null || description == null || description.isBlank() || description.length() > 20000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description ou CV manquant");
        }
        var cv = cvService.download(userId, cvId);
        return agentClient.analyze(cv.content(), new OfferDto(0L, title, description, "", "EXTERNAL", skills));
    }

    public AnalysisDto analyze(Long userId, AnalysisRequest request) {
        CvDocumentService.CvFile cv = cvService.download(userId, request.cvId()); // vérifie le propriétaire
        OfferDto offer = fromOffers(() -> jobOfferClient.getOffer(request.offerId()));
        if (!offer.isOpen()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette offre n'est pas ouverte aux candidatures");
        }

        CvAnalysis analysis = new CvAnalysis();
        analysis.setCandidateId(cvService.candidateOf(userId).getId());
        analysis.setOfferId(offer.id());
        analysis.setCvId(request.cvId());
        analysis.setCvFileName(cv.fileName());
        analysis.setCreatedAt(Instant.now());
        analysis.setOfferVersion(offer.version());
        analysis.setReport(agentClient.analyze(cv.content(), offer).toString());
        return toDto(repository.save(analysis));
    }

    public List<AnalysisDto> list(Long userId, Long offerId) {
        return repository.findByCandidateIdAndOfferIdOrderByCreatedAtDesc(cvService.candidateOf(userId).getId(), offerId)
                .stream().map(this::toDto).toList();
    }

    public AnalysisDto get(Long userId, Long id) {
        return toDto(owned(userId, id));
    }

    public void delete(Long userId, Long id) {
        repository.delete(owned(userId, id));
    }

    /** Compare deux analyses d'une même offre, seulement si elles ont utilisé les mêmes critères. */
    public ComparisonDto compare(Long userId, Long beforeId, Long afterId) {
        CvAnalysis first = owned(userId, beforeId);
        CvAnalysis second = owned(userId, afterId);
        if (!first.getOfferId().equals(second.getOfferId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ces analyses concernent deux offres différentes");
        }
        AnalysisDto before = toDto(first);
        AnalysisDto after = toDto(second);
        String currentVersion = fromOffers(() -> jobOfferClient.getOffer(first.getOfferId())).version();
        boolean sameOffer = currentVersion.equals(first.getOfferVersion()) && currentVersion.equals(second.getOfferVersion());
        if (!sameOffer || !Objects.equals(before.report().path("method"), after.report().path("method"))) {
            return new ComparisonDto(before, after, false, List.of(), List.of(), List.of());
        }

        Map<String, String> previous = new HashMap<>();
        for (JsonNode criterion : before.report().path("criteria")) {
            previous.put(key(criterion), criterion.path("conclusion").asText());
        }
        List<ComparisonDto.Change> documented = new ArrayList<>();
        List<ComparisonDto.Change> lost = new ArrayList<>();
        List<ComparisonDto.Change> remaining = new ArrayList<>();
        for (JsonNode criterion : after.report().path("criteria")) {
            String old = previous.getOrDefault(key(criterion), "NOT_MENTIONED");
            String now = criterion.path("conclusion").asText();
            ComparisonDto.Change change = new ComparisonDto.Change(criterion.path("label").asText(), old, now);
            if (RANK.indexOf(now) < RANK.indexOf(old)) {
                lost.add(change);
            } else if (!now.equals("DOCUMENTED")) {
                remaining.add(change);
            } else if (!old.equals(now)) {
                documented.add(change);
            }
        }
        return new ComparisonDto(before, after, true, documented, remaining, lost);
    }

    public JsonNode assistant(Long userId) {
        cvService.candidateOf(userId);
        return agentClient.provider();
    }

    /** La réponse du candidat n'est ni enregistrée, ni écrite dans les logs. */
    public JsonNode reformulate(Long userId, ReformulationRequest request) {
        cvService.candidateOf(userId);
        return agentClient.reformulate(request);
    }

    private static String key(JsonNode criterion) {
        return criterion.path("kind").asText() + '|' + criterion.path("label").asText() + '|' + criterion.path("source").asText();
    }

    /** Offres ouvertes, de la mieux couverte à la moins bien couverte par ce CV. */
    public List<RecommendedOfferDto> recommend(Long userId, Long cvId) {
        CvDocumentService.CvFile cv = cvService.download(userId, cvId);
        Map<Long, OfferDto> offers = fromOffers(jobOfferClient::getOffers).stream().filter(OfferDto::isOpen)
                .collect(Collectors.toMap(OfferDto::id, Function.identity()));
        List<RecommendedOfferDto> result = new ArrayList<>();
        for (JsonNode match : agentClient.match(cv.content(), List.copyOf(offers.values()))) {
            OfferDto offer = offers.get(match.path("offerId").asLong());
            if (offer != null) {
                result.add(new RecommendedOfferDto(offer.id(), offer.title(), offer.companyName(),
                        match.path("coverage"), match.path("strengths")));
            }
        }
        return result;
    }

    // 404 et non 403 : on ne révèle pas qu'un rapport existe chez un autre candidat
    private CvAnalysis owned(Long userId, Long id) {
        return repository.findByIdAndCandidateId(id, cvService.candidateOf(userId).getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Analyse introuvable"));
    }

    private static <T> T fromOffers(Supplier<T> call) {
        try {
            return call.get();
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Le service des offres ne répond pas");
        }
    }

    private AnalysisDto toDto(CvAnalysis a) {
        try {
            return new AnalysisDto(a.getId(), a.getOfferId(), a.getCvId(), a.getCvFileName(), a.getCreatedAt(),
                    objectMapper.readTree(a.getReport()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Rapport illisible : " + a.getId(), e);
        }
    }
}
