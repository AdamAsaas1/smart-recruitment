package com.smartrecruitment.candidate.service;

import com.smartrecruitment.candidate.dto.CandidateDto;
import com.smartrecruitment.candidate.dto.CreateCandidateRequest;
import com.smartrecruitment.candidate.dto.UpdateCandidateRequest;
import com.smartrecruitment.candidate.entity.Candidate;
import com.smartrecruitment.candidate.mapper.CandidateMapper;
import com.smartrecruitment.candidate.repository.CandidateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CandidateServiceTest {

    @Mock
    private CandidateRepository candidateRepository;

    private CandidateService candidateService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        candidateService = new CandidateService(candidateRepository, new CandidateMapper(), tempDir.toString());
    }

    @Test
    void createCandidate_shouldReturnDto() {
        CreateCandidateRequest req = new CreateCandidateRequest(
                "Chafiq", "Mouyah", "chafiq@mail.com", "0600000000", "Casablanca", List.of("Java", "Spring")
        );
        when(candidateRepository.existsByUserId(10L)).thenReturn(false);
        when(candidateRepository.existsByEmail("chafiq@mail.com")).thenReturn(false);
        when(candidateRepository.save(any(Candidate.class))).thenAnswer(inv -> {
            Candidate c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        CandidateDto dto = candidateService.createCandidate(10L, req);

        assertEquals(1L, dto.id());
        assertEquals(10L, dto.userId());
        assertEquals("Chafiq", dto.firstName());
        assertFalse(dto.hasCv());
    }

    @Test
    void createCandidate_whenDuplicateUser_shouldThrowConflict() {
        CreateCandidateRequest req = new CreateCandidateRequest(
                "Chafiq", "Mouyah", "chafiq@mail.com", null, null, List.of()
        );
        when(candidateRepository.existsByUserId(10L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> candidateService.createCandidate(10L, req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void updateCandidate_whenNotOwner_shouldThrowForbidden() {
        Candidate existing = new Candidate();
        existing.setId(1L);
        existing.setUserId(10L);
        existing.setEmail("chafiq@mail.com");
        when(candidateRepository.findById(1L)).thenReturn(Optional.of(existing));

        UpdateCandidateRequest req = new UpdateCandidateRequest(
                "Chafiq", "Mouyah", "chafiq@mail.com", null, "Rabat", List.of("Java")
        );

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> candidateService.updateCandidate(1L, 99L, "CANDIDATE", req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void uploadCv_whenPdf_shouldSetHasCvTrue() {
        Candidate existing = new Candidate();
        existing.setId(1L);
        existing.setUserId(10L);
        existing.setFirstName("Chafiq");
        existing.setLastName("Mouyah");
        existing.setEmail("chafiq@mail.com");

        when(candidateRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(candidateRepository.save(any(Candidate.class))).thenAnswer(inv -> inv.getArgument(0));

        MockMultipartFile file = new MockMultipartFile(
                "file", "mon-cv.pdf", "application/pdf", "%PDF-1.4 content".getBytes()
        );

        CandidateDto dto = candidateService.uploadCv(1L, 10L, "CANDIDATE", file);
        assertTrue(dto.hasCv());
    }
}
