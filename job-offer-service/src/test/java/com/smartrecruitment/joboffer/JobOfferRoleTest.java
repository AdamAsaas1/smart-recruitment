package com.smartrecruitment.joboffer;

import com.smartrecruitment.joboffer.repository.JobOfferRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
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

    @Test
    void onlyRecruiterCanCreateAnOffer() throws Exception {
        mockMvc.perform(post("/api/jobs").header("X-User-Role", "CANDIDATE")
                        .contentType(MediaType.APPLICATION_JSON).content(OFFER))
                .andExpect(status().isForbidden());
        assertThat(offerRepository.count()).isZero();

        mockMvc.perform(post("/api/jobs").header("X-User-Role", "RECRUITER")
                        .contentType(MediaType.APPLICATION_JSON).content(OFFER))
                .andExpect(status().isCreated());
        assertThat(offerRepository.count()).isEqualTo(1);
    }
}
