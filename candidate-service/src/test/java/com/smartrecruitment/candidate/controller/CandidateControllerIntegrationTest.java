package com.smartrecruitment.candidate.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartrecruitment.candidate.dto.CreateCandidateRequest;
import com.smartrecruitment.candidate.repository.CandidateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CandidateControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CandidateRepository candidateRepository;

    @BeforeEach
    void setUp() {
        candidateRepository.deleteAll();
    }

    @Test
    void createGetUpdateAndUploadCv_flow() throws Exception {
        CreateCandidateRequest createReq = new CreateCandidateRequest(
                "Chafiq", "Mouyah", "chafiq@mail.com", "0611223344", "Casablanca", List.of("Java", "Angular")
        );

        String responseJson = mockMvc.perform(post("/api/candidates")
                        .header("X-User-Id", "10")
                        .header("X-User-Role", "CANDIDATE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.firstName").value("Chafiq"))
                .andExpect(jsonPath("$.hasCv").value(false))
                .andReturn().getResponse().getContentAsString();

        Long id = objectMapper.readTree(responseJson).get("id").asLong();

        mockMvc.perform(get("/api/candidates/{id}", id).header("X-User-Id", "11").header("X-User-Role", "CANDIDATE"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/candidates/{id}", id).header("X-User-Id", "12").header("X-User-Role", "RECRUITER"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/internal/candidates/{id}", id)).andExpect(status().isOk());
        mockMvc.perform(get("/api/candidates/{id}", id).header("X-User-Id", "10").header("X-User-Role", "CANDIDATE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("chafiq@mail.com"));

        MockMultipartFile pdfFile = new MockMultipartFile(
                "file", "cv.pdf", "application/pdf", "%PDF-1.4 sample".getBytes()
        );

        mockMvc.perform(multipart("/api/candidates/{id}/cv", id)
                        .file(pdfFile)
                        .header("X-User-Id", "10")
                        .header("X-User-Role", "CANDIDATE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasCv").value(true));

        mockMvc.perform(get("/api/candidates/{id}/cv", id).header("X-User-Id", "12").header("X-User-Role", "RECRUITER"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/candidates/{id}/cv", id).header("X-User-Id", "10").header("X-User-Role", "CANDIDATE"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }

    @Test
    void createCandidate_withRecruiterRole_shouldReturnForbidden() throws Exception {
        CreateCandidateRequest createReq = new CreateCandidateRequest(
                "Test", "User", "test@mail.com", null, null, List.of()
        );

        mockMvc.perform(post("/api/candidates")
                        .header("X-User-Id", "20")
                        .header("X-User-Role", "RECRUITER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isForbidden());
    }
}
