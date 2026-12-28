package com.smartrecruitment.application.service;

import com.smartrecruitment.application.client.CandidateDto;
import com.smartrecruitment.application.client.ExternalServiceClient;
import com.smartrecruitment.application.client.OfferDto;
import com.smartrecruitment.application.client.OfferStatus;
import com.smartrecruitment.application.dto.ApplicationDto;
import com.smartrecruitment.application.dto.CreateApplicationRequest;
import com.smartrecruitment.application.dto.UpdateApplicationStatusRequest;
import com.smartrecruitment.application.entity.Application;
import com.smartrecruitment.application.entity.ApplicationStatus;
import com.smartrecruitment.application.mapper.ApplicationMapper;
import com.smartrecruitment.application.messaging.ApplicationEventPublisher;
import com.smartrecruitment.application.messaging.ApplicationStatusChangedEvent;
import com.smartrecruitment.application.messaging.ApplicationSubmittedEvent;
import com.smartrecruitment.application.repository.ApplicationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationMapper applicationMapper;
    private final ExternalServiceClient externalServiceClient;
    private final ApplicationEventPublisher eventPublisher;

    public ApplicationService(ApplicationRepository applicationRepository,
                              ApplicationMapper applicationMapper,
                              ExternalServiceClient externalServiceClient,
                              ApplicationEventPublisher eventPublisher) {
        this.applicationRepository = applicationRepository;
        this.applicationMapper = applicationMapper;
        this.externalServiceClient = externalServiceClient;
        this.eventPublisher = eventPublisher;
    }

    public ApplicationDto apply(Long userId, CreateApplicationRequest request) {
        if (applicationRepository.existsByOfferIdAndCandidateId(request.offerId(), request.candidateId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà postulé à cette offre");
        }

        OfferDto offer = externalServiceClient.getOfferById(request.offerId());
        if (offer.status() != OfferStatus.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de postuler : cette offre n'est pas publiée");
        }

        CandidateDto candidate = externalServiceClient.getCandidateById(request.candidateId());

        Application application = new Application();
        application.setOfferId(request.offerId());
        application.setCandidateId(request.candidateId());
        application.setCandidateUserId(candidate.userId() != null ? candidate.userId() : userId);
        application.setJobTitle(offer.title());
        application.setCandidateEmail(candidate.email());
        application.setStatus(ApplicationStatus.SUBMITTED);
        application.setCoverLetter(request.coverLetter());
        application.setAppliedAt(LocalDateTime.now());

        Application saved = applicationRepository.save(application);

        eventPublisher.publishSubmitted(new ApplicationSubmittedEvent(
                saved.getId(),
                saved.getOfferId(),
                offer.title(),
                offer.companyId(),
                saved.getCandidateId(),
                candidate.firstName() + " " + candidate.lastName(),
                candidate.email(),
                Instant.now()
        ));

        return applicationMapper.toDto(saved);
    }

    public List<ApplicationDto> getByCandidateId(Long candidateId) {
        return applicationRepository.findByCandidateIdOrderByAppliedAtDesc(candidateId)
                .stream()
                .map(applicationMapper::toDto)
                .toList();
    }

    public List<ApplicationDto> getByOfferId(Long offerId) {
        return applicationRepository.findByOfferIdOrderByAppliedAtDesc(offerId)
                .stream()
                .map(applicationMapper::toDto)
                .toList();
    }

    public ApplicationDto getById(Long id) {
        return applicationMapper.toDto(findByIdOrThrow(id));
    }

    public ApplicationDto updateStatus(Long id, UpdateApplicationStatusRequest request) {
        Application application = findByIdOrThrow(id);
        ApplicationStatus oldStatus = application.getStatus();
        application.setStatus(request.status());
        Application saved = applicationRepository.save(application);

        eventPublisher.publishStatusChanged(new ApplicationStatusChangedEvent(
                saved.getId(),
                saved.getOfferId(),
                saved.getJobTitle(),
                saved.getCandidateId(),
                saved.getCandidateEmail(),
                oldStatus,
                saved.getStatus(),
                Instant.now()
        ));

        return applicationMapper.toDto(saved);
    }

    private Application findByIdOrThrow(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidature " + id + " introuvable"));
    }
}
