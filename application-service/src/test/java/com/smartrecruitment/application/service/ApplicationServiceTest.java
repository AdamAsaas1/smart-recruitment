package com.smartrecruitment.application.service;

import com.smartrecruitment.application.client.*;
import com.smartrecruitment.application.dto.ApplicationDto;
import com.smartrecruitment.application.dto.CreateApplicationRequest;
import com.smartrecruitment.application.dto.UpdateApplicationStatusRequest;
import com.smartrecruitment.application.entity.Application;
import com.smartrecruitment.application.entity.ApplicationStatus;
import com.smartrecruitment.application.mapper.ApplicationMapper;
import com.smartrecruitment.application.messaging.ApplicationEventPublisher;
import com.smartrecruitment.application.repository.ApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private ExternalServiceClient externalServiceClient;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private ApplicationService applicationService;

    @BeforeEach
    void setUp() {
        applicationService = new ApplicationService(
                applicationRepository, new ApplicationMapper(), externalServiceClient, eventPublisher
        );
    }

    @Test
    void apply_whenOfferOpen_shouldSaveAndPublishEvent() {
        CreateApplicationRequest req = new CreateApplicationRequest(10L, 5L, "Motivé", null);
        OfferDto offer = new OfferDto(10L, "Java Dev", 3L, "ACME", 2L, OfferStatus.PUBLISHED);
        CandidateDto candidate = new CandidateDto(5L, 100L, "Chafiq", "Mouyah",
                "chafiq@mail.com", null, "Casa", List.of("Java"), true);

        when(applicationRepository.existsByOfferIdAndCandidateId(10L, 5L)).thenReturn(false);
        when(externalServiceClient.getOfferById(10L)).thenReturn(offer);
        when(externalServiceClient.getCandidateById(5L)).thenReturn(candidate);
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> {
            Application a = inv.getArgument(0);
            a.setId(1L);
            return a;
        });

        ApplicationDto dto = applicationService.apply(100L, "CANDIDATE", req);

        assertEquals(1L, dto.id());
        assertEquals(ApplicationStatus.SUBMITTED, dto.status());
        verify(eventPublisher).publishSubmitted(any());
    }

    @Test
    void apply_whenOfferClosed_shouldThrowBadRequest() {
        CreateApplicationRequest req = new CreateApplicationRequest(10L, 5L, "Motivé", null);
        OfferDto offer = new OfferDto(10L, "Java Dev", 3L, "ACME", 2L, OfferStatus.CLOSED);

        when(applicationRepository.existsByOfferIdAndCandidateId(10L, 5L)).thenReturn(false);
        when(externalServiceClient.getOfferById(10L)).thenReturn(offer);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> applicationService.apply(100L, "CANDIDATE", req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void apply_whenAlreadyApplied_shouldThrowConflict() {
        CreateApplicationRequest req = new CreateApplicationRequest(10L, 5L, "Motivé", null);
        when(applicationRepository.existsByOfferIdAndCandidateId(10L, 5L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> applicationService.apply(100L, "CANDIDATE", req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void updateStatus_shouldUpdateAndPublishEvent() {
        Application existing = new Application();
        existing.setId(1L);
        existing.setOfferId(10L);
        existing.setCandidateId(5L);
        existing.setCandidateUserId(100L);
        existing.setStatus(ApplicationStatus.SUBMITTED);
        existing.setAppliedAt(LocalDateTime.now());

        when(applicationRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(externalServiceClient.getOfferById(10L)).thenReturn(new OfferDto(10L, "Java Dev", 3L, "ACME", 2L, OfferStatus.PUBLISHED));
        when(externalServiceClient.getRecruiter(2L)).thenReturn(new RecruiterDto(1L, new RecruiterDto.Company(3L, "ACME")));
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> inv.getArgument(0));

        ApplicationDto dto = applicationService.updateStatus(1L, 2L, "RECRUITER", new UpdateApplicationStatusRequest(ApplicationStatus.ACCEPTED));

        assertEquals(ApplicationStatus.ACCEPTED, dto.status());
        verify(eventPublisher).publishStatusChanged(any());
    }

    @Test
    void apply_withSomeoneElsesProfile_shouldThrowForbidden() {
        CreateApplicationRequest req = new CreateApplicationRequest(10L, 5L, "Motivé", 7L);
        when(externalServiceClient.getOfferById(10L)).thenReturn(
                new OfferDto(10L, "Java Dev", 3L, "ACME", 2L, OfferStatus.PUBLISHED));
        when(externalServiceClient.getCandidateById(5L)).thenReturn(new CandidateDto(5L, 100L, "Chafiq", "Mouyah",
                "chafiq@mail.com", null, "Casa", List.of("Java"), true));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> applicationService.apply(999L, "CANDIDATE", req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(externalServiceClient, never()).submitCv(any(), any());
    }
}
