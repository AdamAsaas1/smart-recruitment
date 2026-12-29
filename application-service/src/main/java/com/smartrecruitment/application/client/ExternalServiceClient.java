package com.smartrecruitment.application.client;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ExternalServiceClient {

    private final JobOfferClient jobOfferClient;
    private final CandidateClient candidateClient;
    private final RecruiterClient recruiterClient;

    public ExternalServiceClient(JobOfferClient jobOfferClient, CandidateClient candidateClient,
                                 RecruiterClient recruiterClient) {
        this.jobOfferClient = jobOfferClient;
        this.candidateClient = candidateClient;
        this.recruiterClient = recruiterClient;
    }

    @CircuitBreaker(name = "jobOfferService", fallbackMethod = "offerFallback")
    public OfferDto getOfferById(Long offerId) {
        return jobOfferClient.getOfferById(offerId);
    }

    public java.util.List<Long> companyOfferIds(Long userId) {
        return jobOfferClient.companyOffers(userId, "RECRUITER").stream().map(OfferDto::id).toList();
    }

    @CircuitBreaker(name = "candidateService", fallbackMethod = "candidateFallback")
    public CandidateDto getCandidateById(Long candidateId) {
        return candidateClient.getCandidateById(candidateId);
    }

    @CircuitBreaker(name = "candidateService", fallbackMethod = "cvFallback")
    public CvDto submitCv(Long cvId, Long candidateId) {
        return candidateClient.submitCv(cvId, candidateId);
    }

    @CircuitBreaker(name = "candidateService", fallbackMethod = "cvFileFallback")
    public ResponseEntity<byte[]> getCvFile(Long cvId) {
        return candidateClient.getCvFile(cvId);
    }

    @CircuitBreaker(name = "recruiterService", fallbackMethod = "recruiterFallback")
    public RecruiterDto getRecruiter(Long userId) {
        return recruiterClient.getMe(userId);
    }

    @SuppressWarnings("unused")
    private RecruiterDto recruiterFallback(Long userId, Throwable throwable) {
        if (throwable instanceof FeignException.NotFound) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Complétez d'abord votre profil recruteur");
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service des recruteurs indisponible, réessayez plus tard");
    }

    @SuppressWarnings("unused")
    private CvDto cvFallback(Long cvId, Long candidateId, Throwable throwable) {
        throw cvError(throwable);
    }

    @SuppressWarnings("unused")
    private ResponseEntity<byte[]> cvFileFallback(Long cvId, Throwable throwable) {
        throw cvError(throwable);
    }

    private ResponseStatusException cvError(Throwable throwable) {
        if (throwable instanceof FeignException.NotFound) {
            return new ResponseStatusException(HttpStatus.NOT_FOUND, "CV introuvable");
        }
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service des candidats indisponible, réessayez plus tard");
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
