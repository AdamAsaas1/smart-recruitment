package com.smartrecruitment.candidate.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartrecruitment.candidate.entity.Candidate;
import com.smartrecruitment.candidate.repository.CandidateRepository;
import com.smartrecruitment.candidate.repository.CvDocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CvControllerIntegrationTest {

    private static final String CVS = "/api/candidates/me/cvs";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private CandidateRepository candidateRepository;
    @Autowired private CvDocumentRepository cvRepository;

    private Long candidateId;

    @BeforeEach
    void setUp() {
        cvRepository.deleteAll();
        candidateRepository.deleteAll();
        candidateId = createCandidate(10L, "a@mail.com");
        createCandidate(20L, "b@mail.com");
    }

    @Test
    void versionsArePrivateAndKeptSeparately() throws Exception {
        Long first = upload("cv.pdf", "%PDF-1.4 version 1".getBytes());
        Long second = upload("cv.pdf", "%PDF-1.4 version 2".getBytes());

        mockMvc.perform(get(CVS).header("X-User-Id", "10"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get(CVS + "/{id}/file", first).header("X-User-Id", "10"))
                .andExpect(content().bytes("%PDF-1.4 version 1".getBytes()));
        mockMvc.perform(get(CVS + "/{id}/file", second).header("X-User-Id", "10"))
                .andExpect(content().bytes("%PDF-1.4 version 2".getBytes()));

        // un autre candidat ne voit ni ne supprime rien
        mockMvc.perform(get(CVS + "/{id}/file", first).header("X-User-Id", "20")).andExpect(status().isNotFound());
        mockMvc.perform(delete(CVS + "/{id}", first).header("X-User-Id", "20")).andExpect(status().isNotFound());
    }

    @Test
    void submittedCvSurvivesDeletionByCandidate() throws Exception {
        Long id = upload("cv.pdf", "%PDF-1.4 envoye".getBytes());
        mockMvc.perform(get("/internal/cvs/{id}/file", id)).andExpect(status().isNotFound());

        mockMvc.perform(post("/internal/cvs/{id}/submit", id).param("candidateId", candidateId.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fileName").value("cv.pdf"));
        mockMvc.perform(delete(CVS + "/{id}", id).header("X-User-Id", "10")).andExpect(status().isNoContent());

        mockMvc.perform(get(CVS).header("X-User-Id", "10")).andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/internal/cvs/{id}/file", id))
                .andExpect(status().isOk()).andExpect(content().bytes("%PDF-1.4 envoye".getBytes()));
    }

    @Test
    void realFormatIsChecked() throws Exception {
        ByteArrayOutputStream docx = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(docx)) {
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write("<w:document/>".getBytes());
        }
        upload("cv.docx", docx.toByteArray());

        mockMvc.perform(multipart(CVS).file(new MockMultipartFile("file", "faux.pdf", "application/pdf", "bonjour".getBytes()))
                        .header("X-User-Id", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Format non accepté : importez un fichier PDF ou DOCX"));
    }

    private Long upload(String name, byte[] content) throws Exception {
        String json = mockMvc.perform(multipart(CVS).file(new MockMultipartFile("file", name, null, content))
                        .header("X-User-Id", "10"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    private Long createCandidate(Long userId, String email) {
        Candidate candidate = new Candidate();
        candidate.setUserId(userId);
        candidate.setFirstName("Test");
        candidate.setLastName("Candidat");
        candidate.setEmail(email);
        return candidateRepository.save(candidate).getId();
    }
}
