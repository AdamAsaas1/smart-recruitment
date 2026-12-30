package com.smartrecruitment.interview;

import com.smartrecruitment.interview.client.*;
import com.smartrecruitment.interview.repository.InterviewRepository;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:interview_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.security.enabled=false",
        "app.seed.enabled=false"
})
class InterviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InterviewRepository repository;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @MockitoBean
    private RecruiterClient recruiterClient;

    @MockitoBean
    private CandidateClient candidateClient;

    @MockitoBean
    private ApplicationClient applicationClient;

    @BeforeEach
    void setUp() {
        when(recruiterClient.getMe(20L)).thenReturn(new RecruiterDto(2L, null));
        when(recruiterClient.getMe(30L)).thenReturn(new RecruiterDto(3L, null));
        when(candidateClient.getMe(50L)).thenReturn(new CandidateDto(5L));
        when(candidateClient.getMe(60L)).thenReturn(new CandidateDto(6L));
        when(applicationClient.getById(1L, 20L, "RECRUITER")).thenReturn(new ApplicationDto(1L, 10L, 5L, "amina@example.com", "SUBMITTED", "Analyste"));
        when(applicationClient.getById(1L, 30L, "RECRUITER")).thenThrow(mock(FeignException.Forbidden.class));
    }

    @Test
    void shouldScheduleInterviewAndDetectConflict() throws Exception {
        String slot = Instant.now().plus(2, ChronoUnit.DAYS).toString();
        String json = """
                {
                  "applicationId": 1,
                  "jobOfferId": 10,
                  "candidateId": 5,
                  "candidateEmail": "amina@example.com",
                  "recruiterId": 2,
                  "scheduledAt": "%s",
                  "durationMinutes": 45,
                  "mode": "VIDEO",
                  "meetingLinkOrLocation": "https://meet.jit.si/smartrecruitment-1"
                }
                """.formatted(slot);

        mockMvc.perform(post("/api/interviews")
                        .header("X-User-Id", "20").header("X-User-Role", "RECRUITER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.recruiterId").value(2));

        // le recruteur d'une autre entreprise et un autre candidat sont refusés
        mockMvc.perform(post("/api/interviews").header("X-User-Id", "30").header("X-User-Role", "RECRUITER")
                .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isForbidden());
        long id = repository.findAll().get(0).getId();
        expect(get("/api/interviews/" + id), 20, "RECRUITER", 200);
        expect(get("/api/interviews/" + id), 30, "RECRUITER", 403);
        expect(get("/api/interviews/" + id), 50, "CANDIDATE", 200);
        expect(get("/api/interviews/" + id), 60, "CANDIDATE", 403);
        expect(get("/api/interviews/candidate/5"), 50, "CANDIDATE", 200);
        expect(get("/api/interviews/candidate/5"), 60, "CANDIDATE", 403);
        expect(get("/api/interviews/recruiter/2"), 20, "RECRUITER", 200);
        expect(get("/api/interviews/recruiter/2"), 30, "RECRUITER", 403);
        expect(get("/api/interviews"), 20, "RECRUITER", 403);
        expect(patch("/api/interviews/" + id + "/cancel"), 30, "RECRUITER", 403);

        mockMvc.perform(post("/api/interviews")
                        .header("X-User-Id", "20").header("X-User-Role", "RECRUITER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/interviews")
                        .header("X-User-Id", "50").header("X-User-Role", "CANDIDATE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
    }

    private void expect(MockHttpServletRequestBuilder request, long userId, String role, int status) throws Exception {
        mockMvc.perform(request.header("X-User-Id", userId).header("X-User-Role", role)).andExpect(status().is(status));
    }
}
