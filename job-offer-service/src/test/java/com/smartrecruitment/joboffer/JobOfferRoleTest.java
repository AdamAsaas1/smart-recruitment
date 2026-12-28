package com.smartrecruitment.joboffer;

import com.smartrecruitment.joboffer.client.RecruiterClient;
import com.smartrecruitment.joboffer.client.RecruiterDto;
import com.smartrecruitment.joboffer.entity.JobOffer;
import com.smartrecruitment.joboffer.repository.JobOfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:joboffer_role_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.security.enabled=false",
        "app.seed.enabled=false"
})
class JobOfferRoleTest {

    private static final String OFFER = """
            {"title": "Dev Java", "description": "Spring Boot", "companyId": 1}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JobOfferRepository offerRepository;

    @MockitoBean
    private RecruiterClient recruiterClient;

    @BeforeEach
    void setUp() {
        when(recruiterClient.getMe(2L)).thenReturn(new RecruiterDto(5L, new RecruiterDto.Company(3L, "Atlas")));
        when(recruiterClient.getMe(3L)).thenReturn(new RecruiterDto(6L, new RecruiterDto.Company(4L, "Autre")));
    }

    @Test
    void onlyRecruiterCanCreateAnOffer() throws Exception {
        mockMvc.perform(post("/api/jobs").header("X-User-Id", "1").header("X-User-Role", "CANDIDATE")
                        .contentType(MediaType.APPLICATION_JSON).content(OFFER))
                .andExpect(status().isForbidden());
        assertThat(offerRepository.count()).isZero();

        mockMvc.perform(post("/api/jobs").header("X-User-Id", "2").header("X-User-Role", "RECRUITER")
                        .contentType(MediaType.APPLICATION_JSON).content(OFFER))
                .andExpect(status().isCreated());
        assertThat(offerRepository.count()).isEqualTo(1);

        // l'entreprise vient du compte connecté (3), pas de la requête (1)
        JobOffer offer = offerRepository.findAll().get(0);
        assertThat(offer.getCompanyId()).isEqualTo(3L);
        assertThat(offer.getRecruiterId()).isEqualTo(5L);

        // une autre entreprise ne peut ni publier, ni fermer
        for (String action : List.of("publish", "close")) {
            mockMvc.perform(patch("/api/jobs/" + offer.getId() + "/" + action).header("X-User-Id", "3").header("X-User-Role", "RECRUITER"))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(patch("/api/jobs/" + offer.getId() + "/publish").header("X-User-Id", "2").header("X-User-Role", "RECRUITER"))
                .andExpect(status().isOk());
    }
}
