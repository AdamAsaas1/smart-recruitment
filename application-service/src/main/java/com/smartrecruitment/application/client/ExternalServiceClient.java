package com.smartrecruitment.application.client;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ExternalServiceClient {

    private final JobOfferClient jobOfferClient;
    private final CandidateClient candidateClient;

    public ExternalServiceClient(JobOfferClient jobOfferClient, CandidateClient candidateClient) {
        this.jobOfferClient = jobOfferClient;
        this.candidateClient = candidateClient;
    }

    @CircuitBreaker(name = "jobOfferService", fallbackMethod = "offerFallback")
    public OfferDto getOfferById(Long offerId) {
        return jobOfferClient.getOfferById(offerId);
    }

    @CircuitBreaker(name = "candidateService", fallbackMethod = "candidateFallback")
    public CandidateDto getCandidateById(Long candidateId) {
        return candidateClient.getCandidateById(candidateId);
    }

    @SuppressWarnings("unused")
    private OfferDto offerFallback(Long offerId, Throwable throwable) {
        if (throwable instanceof FeignException.NotFound) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre " + offerId + " introuvable");
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service des offres indisponible, réessayez plus tard");
    }

    @SuppressWarnings("unused")
    private CandidateDto candidateFallback(Long candidateId, Throwable throwable) {
        if (throwable instanceof FeignException.NotFound) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidat " + candidateId + " introuvable");
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service des candidats indisponible, réessayez plus tard");
    }
}
