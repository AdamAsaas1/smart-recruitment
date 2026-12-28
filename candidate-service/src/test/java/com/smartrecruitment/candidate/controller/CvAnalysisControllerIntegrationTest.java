package com.smartrecruitment.candidate.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartrecruitment.candidate.client.CvAgentClient;
import com.smartrecruitment.candidate.client.JobOfferClient;
import com.smartrecruitment.candidate.client.OfferDto;
import com.smartrecruitment.candidate.entity.Candidate;
import com.smartrecruitment.candidate.repository.CandidateRepository;
import com.smartrecruitment.candidate.repository.CvAnalysisRepository;
import com.smartrecruitment.candidate.repository.CvDocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CvAnalysisControllerIntegrationTest {

    private static final String ME = "/api/candidates/me";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private CandidateRepository candidateRepository;
    @Autowired private CvDocumentRepository cvRepository;
    @Autowired private CvAnalysisRepository analysisRepository;
    @MockitoBean private JobOfferClient jobOfferClient;
    @MockitoBean private CvAgentClient agentClient;

    private Long cvId;

    @BeforeEach
    void setUp() throws Exception {
        analysisRepository.deleteAll();
        cvRepository.deleteAll();
        candidateRepository.deleteAll();
        createCandidate(10L, "a@mail.com");
        createCandidate(20L, "b@mail.com");
        String json = mockMvc.perform(multipart(ME + "/cvs")
                        .file(new MockMultipartFile("file", "cv.pdf", null, "%PDF-1.4 test".getBytes())).header("X-User-Id", "10"))
                .andReturn().getResponse().getContentAsString();
        cvId = objectMapper.readTree(json).get("id").asLong();
        when(jobOfferClient.getOffer(3L)).thenReturn(offer(3L, "PUBLISHED"));
        when(agentClient.analyze(any(), any())).thenReturn(objectMapper.readTree("{\"coverage\":{\"percent\":50}}"));
    }

    @Test
    void reportIsKeptAndPrivate() throws Exception {
        String json = analyze(10, 3).andExpect(status().isCreated())
                .andExpect(jsonPath("$.report.coverage.percent").value(50))
                .andExpect(jsonPath("$.cvFileName").value("cv.pdf"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(json).get("id").asLong();

        mockMvc.perform(get(ME + "/analyses").param("offerId", "3").header("X-User-Id", "10"))
                .andExpect(jsonPath("$.length()").value(1));

        // un autre candidat, puis un recruteur (sans profil candidat)
        for (String other : List.of("20", "99")) {
            mockMvc.perform(get(ME + "/analyses/{id}", id).header("X-User-Id", other)).andExpect(status().isNotFound());
            mockMvc.perform(delete(ME + "/analyses/{id}", id).header("X-User-Id", other)).andExpect(status().isNotFound());
            mockMvc.perform(get(ME + "/cvs/{id}/recommended-offers", cvId).header("X-User-Id", other)).andExpect(status().isNotFound());
        }
        analyze(20, 3).andExpect(status().isNotFound());

        mockMvc.perform(delete(ME + "/analyses/{id}", id).header("X-User-Id", "10")).andExpect(status().isNoContent());
        assertEquals(0, analysisRepository.count());
    }

    @Test
    void deletingCvDeletesItsReports() throws Exception {
        analyze(10, 3).andExpect(status().isCreated());
        mockMvc.perform(delete(ME + "/cvs/{id}", cvId).header("X-User-Id", "10")).andExpect(status().isNoContent());
        assertEquals(0, analysisRepository.count());
    }

    @Test
    void failuresExplainWhatHappened() throws Exception {
        when(jobOfferClient.getOffer(4L)).thenReturn(offer(4L, "DRAFT"));
        analyze(10, 4).andExpect(status().isConflict());

        when(agentClient.analyze(any(), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Aucun texte lisible"));
        analyze(10, 3).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.message").value("Aucun texte lisible"));
        assertEquals(0, analysisRepository.count());
    }

    @Test
    void onlyOpenOffersAreRecommendedInAgentOrder() throws Exception {
        when(jobOfferClient.getOffers()).thenReturn(List.of(offer(1L, "PUBLISHED"), offer(2L, "CLOSED"), offer(3L, "PUBLISHED")));
        when(agentClient.match(any(), argThat(list -> list != null && list.size() == 2))).thenReturn(objectMapper.readTree(
                "[{\"offerId\":3,\"coverage\":{\"percent\":80},\"strengths\":[\"Java\"]},{\"offerId\":1,\"coverage\":{\"percent\":20},\"strengths\":[]}]"));

        mockMvc.perform(get(ME + "/cvs/{id}/recommended-offers", cvId).header("X-User-Id", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Offre 3"))
                .andExpect(jsonPath("$[0].coverage.percent").value(80))
                .andExpect(jsonPath("$[1].offerId").value(1));
    }

    private ResultActions analyze(long userId, long offerId) throws Exception {
        return mockMvc.perform(post(ME + "/analyses").header("X-User-Id", userId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"offerId\":" + offerId + ",\"cvId\":" + cvId + "}"));
    }

    private static OfferDto offer(Long id, String status) {
        return new OfferDto(id, "Offre " + id, "", "Atlas", status, null);
    }

    private void createCandidate(Long userId, String email) {
        Candidate candidate = new Candidate();
        candidate.setUserId(userId);
        candidate.setFirstName("Test");
        candidate.setLastName("Candidat");
        candidate.setEmail(email);
        candidateRepository.save(candidate);
    }
}
