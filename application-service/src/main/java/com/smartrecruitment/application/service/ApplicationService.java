package com.smartrecruitment.application.service;

import com.smartrecruitment.application.client.CandidateDto;
import com.smartrecruitment.application.client.CvDto;
import com.smartrecruitment.application.client.ExternalServiceClient;
import com.smartrecruitment.application.client.OfferDto;
import com.smartrecruitment.application.client.OfferStatus;
import com.smartrecruitment.application.client.RecruiterDto;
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
import org.springframework.http.ResponseEntity;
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

    public ApplicationDto apply(Long userId, String role, CreateApplicationRequest request) {
        if (applicationRepository.existsByOfferIdAndCandidateId(request.offerId(), request.candidateId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà postulé à cette offre");
        }

        OfferDto offer = externalServiceClient.getOfferById(request.offerId());
        if (offer.status() != OfferStatus.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de postuler : cette offre n'est pas publiée");
        }

        CandidateDto candidate = externalServiceClient.getCandidateById(request.candidateId());

        if (!isAdmin(role) && !userId.equals(candidate.userId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne pouvez postuler qu'avec votre propre profil");
        }

        Application application = new Application();
        if (request.cvId() != null) {
            CvDto cv = externalServiceClient.submitCv(request.cvId(), request.candidateId());
            application.setCvId(cv.id());
            application.setCvFileName(cv.fileName());
        }
        application.setOfferId(request.offerId());
        application.setCandidateId(request.candidateId());
        application.setCandidateUserId(candidate.userId() != null ? candidate.userId() : userId);
        application.setJobTitle(offer.title());
        application.setCandidateEmail(candidate.email());
        application.setCandidateName(candidate.firstName() + " " + candidate.lastName());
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
                saved.getCandidateName(),
                candidate.email(),
                Instant.now()
        ));

        return applicationMapper.toDto(saved);
    }

    public List<ApplicationDto> received(Long userId) {
        var ids = externalServiceClient.companyOfferIds(userId);
        return applicationRepository.findByOfferIdInOrderByAppliedAtDesc(ids).stream()
                .map(applicationMapper::toDto).toList();
    }

    public List<ApplicationDto> getMine(Long userId) {
        return applicationRepository.findByCandidateUserIdOrderByAppliedAtDesc(userId)
                .stream()
                .map(applicationMapper::toDto)
                .toList();
    }

    public List<ApplicationDto> getByCandidateId(Long candidateId, Long userId, String role) {
        return applicationRepository.findByCandidateIdOrderByAppliedAtDesc(candidateId)
                .stream()
                .filter(application -> isAdmin(role) || application.getCandidateUserId().equals(userId))
                .map(applicationMapper::toDto)
                .toList();
    }

    public List<ApplicationDto> getByOfferId(Long offerId, Long userId, String role) {
        requireOwnOffer(offerId, userId, role);
        return applicationRepository.findByOfferIdOrderByAppliedAtDesc(offerId)
                .stream()
                .map(applicationMapper::toDto)
                .toList();
    }

    public ApplicationDto getById(Long id, Long userId, String role) {
        return applicationMapper.toDto(findReadable(id, userId, role));
    }

    /** Le CV envoyé avec la candidature, tel qu'il était à ce moment-là. */
    public ResponseEntity<byte[]> getCv(Long id, Long userId, String role) {
        Application application = findReadable(id, userId, role);
        if (application.getCvId() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucun CV joint à cette candidature");
        }
        return externalServiceClient.getCvFile(application.getCvId());
    }

    // un candidat ne lit que ses candidatures ; un recruteur, celles des offres de son entreprise
    private Application findReadable(Long id, Long userId, String role) {
        Application application = findByIdOrThrow(id);
        if ("RECRUITER".equalsIgnoreCase(role)) {
            requireOwnOffer(application.getOfferId(), userId, role);
        } else if (!isAdmin(role) && !application.getCandidateUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette candidature ne vous appartient pas");
        }
        return application;
    }

    private void requireOwnOffer(Long offerId, Long userId, String role) {
        if (isAdmin(role)) {
            return;
        }
        RecruiterDto recruiter = externalServiceClient.getRecruiter(userId);
        Long companyId = externalServiceClient.getOfferById(offerId).companyId();
        if (recruiter.company() == null || !recruiter.company().id().equals(companyId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette offre appartient à une autre entreprise");
        }
    }

    private static boolean isAdmin(String role) {
        return "ADMIN".equalsIgnoreCase(role);
    }

    public ApplicationDto updateStatus(Long id, Long userId, String role, UpdateApplicationStatusRequest request) {
        Application application = findReadable(id, userId, role);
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
