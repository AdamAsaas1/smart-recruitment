package com.smartrecruitment.application.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartrecruitment.application.client.*;
import com.smartrecruitment.application.dto.CreateApplicationRequest;
import com.smartrecruitment.application.dto.UpdateApplicationStatusRequest;
import com.smartrecruitment.application.entity.ApplicationStatus;
import com.smartrecruitment.application.repository.ApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ApplicationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ApplicationRepository applicationRepository;

    @MockitoBean
    private JobOfferClient jobOfferClient;

    @MockitoBean
    private CandidateClient candidateClient;

    @MockitoBean
    private RecruiterClient recruiterClient;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void setUp() {
        applicationRepository.deleteAll();
    }

    @Test
    void applyListAndUpdateStatus_flow() throws Exception {
        when(jobOfferClient.getOfferById(10L)).thenReturn(new OfferDto(
                10L, "Spring Dev", 3L, "Tech", 2L, OfferStatus.PUBLISHED
        ));
        when(candidateClient.getCandidateById(5L)).thenReturn(new CandidateDto(
                5L, 100L, "Chafiq", "Mouyah", "chafiq@mail.com", null, "Casablanca", List.of("Java"), true
        ));

        when(recruiterClient.getMe(2L)).thenReturn(new RecruiterDto(1L, new RecruiterDto.Company(3L, "Tech")));
        when(recruiterClient.getMe(3L)).thenReturn(new RecruiterDto(2L, new RecruiterDto.Company(4L, "Autre")));

        when(candidateClient.submitCv(7L, 5L)).thenReturn(new CvDto(7L, "cv-chafiq.pdf"));
        when(candidateClient.getCvFile(7L)).thenReturn(ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "attachment; filename=\"cv-chafiq.pdf\"")
                .body("%PDF-envoye".getBytes()));

        CreateApplicationRequest req = new CreateApplicationRequest(10L, 5L, "Ma lettre de motivation", 7L);

        String response = mockMvc.perform(post("/api/applications")
                        .header("X-User-Id", "100")
                        .header("X-User-Role", "CANDIDATE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn().getResponse().getContentAsString();

        Long appId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(get("/api/applications/candidate/{candidateId}", 5L)
                        .header("X-User-Id", "100")
                        .header("X-User-Role", "CANDIDATE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(appId));

        // le recruteur reçoit exactement le CV choisi, un autre candidat n'a pas accès
        mockMvc.perform(get("/api/applications/{id}/cv", appId)
                        .header("X-User-Id", "2").header("X-User-Role", "RECRUITER"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes("%PDF-envoye".getBytes()));
        mockMvc.perform(get("/api/applications/{id}/cv", appId)
                        .header("X-User-Id", "999").header("X-User-Role", "CANDIDATE"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/applications/me")
                        .header("X-User-Id", "999").header("X-User-Role", "CANDIDATE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        // un recruteur d'une autre entreprise ne lit et ne change rien
        for (String url : List.of("/api/applications/offer/10", "/api/applications/" + appId, "/api/applications/" + appId + "/cv")) {
            mockMvc.perform(get(url).header("X-User-Id", "3").header("X-User-Role", "RECRUITER")).andExpect(status().isForbidden());
        }
        mockMvc.perform(patch("/api/applications/{id}/status", appId)
                        .header("X-User-Id", "3").header("X-User-Role", "RECRUITER")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/applications/offer/10").header("X-User-Id", "2").header("X-User-Role", "RECRUITER"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("SUBMITTED"));

        mockMvc.perform(patch("/api/applications/{id}/status", appId)
                        .header("X-User-Id", "2")
                        .header("X-User-Role", "RECRUITER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateApplicationStatusRequest(ApplicationStatus.ACCEPTED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
    }

    @Test
    void apply_whenJobOfferServiceDown_shouldReturn503ViaResilience4jFallback() throws Exception {
        when(jobOfferClient.getOfferById(99L)).thenThrow(new RuntimeException("Connection refused"));

        CreateApplicationRequest req = new CreateApplicationRequest(99L, 5L, "Test", null);

        mockMvc.perform(post("/api/applications")
                        .header("X-User-Id", "100")
                        .header("X-User-Role", "CANDIDATE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Service des offres indisponible, réessayez plus tard"));
    }
}
